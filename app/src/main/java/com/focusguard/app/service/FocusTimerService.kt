package com.focusguard.app.service

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.CountDownTimer
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.focusguard.app.R
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.data.ExtraTimeRequest
import com.focusguard.app.data.ProfileManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Runs a countdown while the user has an active time grant for a watched
 * app, shows an optional live countdown overlay, and fires the chosen
 * alert(s) when it ends. Runtime state (which session is active/paused,
 * its target packages, live per-app grants) is kept in SharedPreferences
 * so the Accessibility Service can read it without binding to this service.
 */
class FocusTimerService : Service() {

    private val timers = mutableMapOf<String, CountDownTimer>()
    private val scope = CoroutineScope(Dispatchers.IO)

    private var windowManager: WindowManager? = null
    private var overlayView: TextView? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE) ?: return START_NOT_STICKY
        val seconds = intent.getIntExtra(EXTRA_SECONDS, 0)
        if (seconds <= 0) return START_NOT_STICKY

        startForeground(NOTIF_ID_FOREGROUND, buildForegroundNotification(pkg, seconds))
        grant(this, pkg, seconds)
        showOverlayIfEnabled()

        scope.launch {
            val db = AppDatabase.get(this@FocusTimerService)
            db.usageDao().insertExtraTimeRequest(ExtraTimeRequest(packageName = pkg, secondsGranted = seconds))
        }

        timers[pkg]?.cancel()
        timers[pkg] = object : CountDownTimer(seconds * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                updateOverlay(millisUntilFinished)
            }
            override fun onFinish() {
                clearGrant(this@FocusTimerService, pkg)
                hideOverlay()
                AlertFirer.fire(
                    this@FocusTimerService, activeAlertTypes(this@FocusTimerService),
                    "Time's up", "Your time for ${AlertFirer.appLabel(this@FocusTimerService, pkg)} has ended.",
                    pkg.hashCode()
                )
            }
        }.start()

        return START_NOT_STICKY
    }

    private fun buildForegroundNotification(pkg: String, seconds: Int): Notification {
        AlertFirer.ensureChannel(this)
        return NotificationCompat.Builder(this, "focus_guard_alerts")
            .setContentTitle("Focus Guard")
            .setContentText("${formatClock(seconds)} timer running for ${AlertFirer.appLabel(this, pkg)}")
            .setSmallIcon(R.drawable.ic_notification)
            .setOngoing(true)
            .build()
    }

    private fun formatClock(totalSeconds: Long): String {
        val m = totalSeconds / 60
        val s = totalSeconds % 60
        return String.format("%d:%02d", m, s)
    }
    private fun formatClock(totalSeconds: Int): String = formatClock(totalSeconds.toLong())

    // ---- Countdown overlay (top bar / island), customizable in Settings ----

    private fun showOverlayIfEnabled() {
        if (!ProfileManager.getOverlayEnabled(this)) return
        if (!Settings.canDrawOverlays(this)) return
        if (overlayView != null) return

        windowManager = getSystemService(WindowManager::class.java)
        val style = ProfileManager.getOverlayStyle(this)

        val pill = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 12f
            setPadding(24, 8, 24, 8)
            background = GradientDrawable().apply {
                cornerRadius = 40f
                setColor(Color.parseColor("#0F1B3D"))
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            android.graphics.PixelFormat.TRANSLUCENT
        )
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        when (style) {
            "TOPBAR" -> {
                params.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                params.y = 6
            }
            else -> { // ISLAND — tucked top-right, near a front camera cutout
                params.gravity = Gravity.TOP or Gravity.END
                params.x = 16
                params.y = 10
            }
        }

        try {
            windowManager?.addView(pill, params)
            overlayView = pill
        } catch (e: Exception) {
            overlayView = null // overlay is a nice-to-have; never crash the timer over it
        }
    }

    private fun updateOverlay(millisRemaining: Long) {
        overlayView?.text = "⏱ ${formatClock((millisRemaining + 999) / 1000)}"
    }

    private fun hideOverlay() {
        overlayView?.let { view ->
            try { windowManager?.removeView(view) } catch (e: Exception) { /* already gone */ }
        }
        overlayView = null
    }

    override fun onDestroy() {
        super.onDestroy()
        timers.values.forEach { it.cancel() }
        timers.clear()
        hideOverlay()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_SECONDS = "extra_seconds"
        private const val NOTIF_ID_FOREGROUND = 1001
        private const val PREFS = "focus_guard_runtime"

        fun start(context: Context, pkg: String, seconds: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                putExtra(EXTRA_PACKAGE, pkg)
                putExtra(EXTRA_SECONDS, seconds)
            }
            context.startForegroundService(intent)
        }

        private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun grant(context: Context, pkg: String, seconds: Int) {
            val expiresAt = System.currentTimeMillis() + seconds * 1000L
            prefs(context).edit().putLong("grant_$pkg", expiresAt).apply()
        }

        fun clearGrant(context: Context, pkg: String) {
            prefs(context).edit().remove("grant_$pkg").apply()
        }

        fun hasActiveGrant(context: Context, pkg: String): Boolean =
            prefs(context).getLong("grant_$pkg", 0L) > System.currentTimeMillis()

        // ---- Session runtime state ----

        fun isSessionActive(context: Context): Boolean = prefs(context).getBoolean("session_active", false)
        fun isSessionPaused(context: Context): Boolean = prefs(context).getBoolean("session_paused", false)
        fun activeSessionId(context: Context): Long = prefs(context).getLong("active_session_id", -1L)
        fun activeSessionMode(context: Context): String = prefs(context).getString("session_mode", "BLOCK") ?: "BLOCK"

        /** Marks a session as the running one, with its watch-list, alert types, and mode. */
        fun activate(
            context: Context, sessionId: Long, packages: Set<String>, alertTypes: Set<String>,
            mode: String, reminderIntervalMinutes: Int, repeatReminder: Boolean
        ) {
            prefs(context).edit()
                .putLong("active_session_id", sessionId)
                .putBoolean("session_active", true)
                .putBoolean("session_paused", false)
                .putStringSet("target_packages", packages)
                .putStringSet("alert_types", alertTypes)
                .putString("session_mode", mode)
                .putInt("reminder_interval_minutes", reminderIntervalMinutes)
                .putBoolean("repeat_reminder", repeatReminder)
                .remove("wander_last_alert_at")
                .apply()
        }

        fun activeReminderIntervalMinutes(context: Context): Int = prefs(context).getInt("reminder_interval_minutes", 10)
        fun activeRepeatReminder(context: Context): Boolean = prefs(context).getBoolean("repeat_reminder", true)

        fun pause(context: Context) {
            prefs(context).edit().putBoolean("session_active", false).putBoolean("session_paused", true).apply()
        }

        fun resume(context: Context) {
            prefs(context).edit().putBoolean("session_active", true).putBoolean("session_paused", false).apply()
        }

        /** Fully stops enforcement — used on delete, and on pause-then-delete, so blocking can't outlive its session. */
        fun stopAndClear(context: Context, sessionId: Long) {
            if (activeSessionId(context) != sessionId) return
            val packages = prefs(context).getStringSet("target_packages", emptySet()) ?: emptySet()
            packages.forEach { clearGrant(context, it) }
            prefs(context).edit()
                .remove("active_session_id")
                .putBoolean("session_active", false)
                .putBoolean("session_paused", false)
                .remove("target_packages")
                .remove("alert_types")
                .remove("session_mode")
                .remove("wander_last_alert_at")
                .apply()
            context.stopService(Intent(context, FocusTimerService::class.java))
        }

        fun isTargetPackage(context: Context, pkg: String): Boolean =
            prefs(context).getStringSet("target_packages", emptySet())?.contains(pkg) ?: false

        fun activeAlertTypes(context: Context): Set<String> =
            prefs(context).getStringSet("alert_types", setOf("NOTIFICATION")) ?: setOf("NOTIFICATION")

        // ---- "Stay focused in an app" (class mode) wander tracking ----

        /** True if enough time has passed to alert again (first time away, or after the reminder interval). */
        fun shouldAlertForWander(context: Context, reminderIntervalMinutes: Int): Boolean {
            val lastAlertAt = prefs(context).getLong("wander_last_alert_at", 0L)
            val intervalMs = reminderIntervalMinutes.coerceAtLeast(1) * 60_000L
            return System.currentTimeMillis() - lastAlertAt >= intervalMs
        }

        fun markWanderAlerted(context: Context) {
            prefs(context).edit().putLong("wander_last_alert_at", System.currentTimeMillis()).apply()
        }

        fun hasWanderAlerted(context: Context): Boolean = prefs(context).contains("wander_last_alert_at")

        fun clearWanderState(context: Context) {
            prefs(context).edit().remove("wander_last_alert_at").apply()
        }

        /** Display name of the (first) app the active STAY_IN session wants the user to stay in. */
        fun activeTargetAppLabel(context: Context): String {
            val pkg = (prefs(context).getStringSet("target_packages", emptySet()) ?: emptySet()).firstOrNull()
                ?: return "your class app"
            return AlertFirer.appLabel(context, pkg)
        }
    }
}
