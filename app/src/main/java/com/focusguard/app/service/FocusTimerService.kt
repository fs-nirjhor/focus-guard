package com.focusguard.app.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.RingtoneManager
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.focusguard.app.AlarmFullScreenActivity
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.data.ExtraTimeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Runs a countdown while the user has an active time grant for a watched
 * app, and fires the chosen alert(s) when it ends. Runtime state (which
 * session is active/paused, its target packages, live per-app grants) is
 * kept in SharedPreferences so the Accessibility Service can read it
 * without binding to this service.
 */
class FocusTimerService : Service() {

    private val timers = mutableMapOf<String, CountDownTimer>()
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pkg = intent?.getStringExtra(EXTRA_PACKAGE) ?: return START_NOT_STICKY
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)
        if (minutes <= 0) return START_NOT_STICKY

        startForeground(NOTIF_ID_FOREGROUND, buildForegroundNotification(pkg, minutes))
        grant(this, pkg, minutes)

        if (minutes > 0) {
            scope.launch {
                val db = AppDatabase.get(this@FocusTimerService)
                db.usageDao().insertExtraTimeRequest(ExtraTimeRequest(packageName = pkg, minutesGranted = minutes))
            }
        }

        timers[pkg]?.cancel()
        timers[pkg] = object : CountDownTimer(minutes * 60_000L, 60_000L) {
            override fun onTick(millisUntilFinished: Long) {}
            override fun onFinish() {
                clearGrant(this@FocusTimerService, pkg)
                fireExpiryAlert(pkg)
            }
        }.start()

        return START_NOT_STICKY
    }

    private fun buildForegroundNotification(pkg: String, minutes: Int): Notification {
        ensureChannel()
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Focus Guard")
            .setContentText("$minutes min timer running for ${appLabel(pkg)}")
            .setSmallIcon(com.focusguard.app.R.drawable.ic_notification)
            .setOngoing(true)
            .build()
    }

    private fun fireExpiryAlert(pkg: String) {
        ensureChannel()
        val alertTypes = activeAlertTypes(this)

        if (alertTypes.contains("FULL_SCREEN")) {
            val fullScreenIntent = Intent(this, AlarmFullScreenActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(AlarmFullScreenActivity.EXTRA_APP_LABEL, appLabel(pkg))
            }
            startActivity(fullScreenIntent)
        }

        if (alertTypes.contains("VIBRATION")) {
            vibrate()
        }

        // Baseline notification always shown; "SOUND" adds an alarm-style sound to it.
        val pendingIntent = PendingIntent.getActivity(
            this, pkg.hashCode(),
            Intent(this, com.focusguard.app.DashboardActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Time's up")
            .setContentText("Your time for ${appLabel(pkg)} has ended.")
            .setSmallIcon(com.focusguard.app.R.drawable.ic_notification)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
        if (alertTypes.contains("SOUND")) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }
        getSystemService(NotificationManager::class.java).notify(pkg.hashCode(), builder.build())
    }

    private fun vibrate() {
        val pattern = longArrayOf(0, 400, 200, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(VibratorManager::class.java)
            vm?.defaultVibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            val v = getSystemService(Vibrator::class.java)
            v?.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
        }
    }

    private fun appLabel(pkg: String): String = try {
        val pm = packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) { pkg }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Focus Guard alerts", NotificationManager.IMPORTANCE_HIGH)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_PACKAGE = "extra_package"
        const val EXTRA_MINUTES = "extra_minutes"
        private const val CHANNEL_ID = "focus_guard_alerts"
        private const val NOTIF_ID_FOREGROUND = 1001
        private const val PREFS = "focus_guard_runtime"

        fun start(context: Context, pkg: String, minutes: Int) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                putExtra(EXTRA_PACKAGE, pkg)
                putExtra(EXTRA_MINUTES, minutes)
            }
            context.startForegroundService(intent)
        }

        private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        fun grant(context: Context, pkg: String, minutes: Int) {
            val expiresAt = System.currentTimeMillis() + minutes * 60_000L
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

        /** Marks a session as the running one, with its watch-list and alert types. */
        fun activate(context: Context, sessionId: Long, packages: Set<String>, alertTypes: Set<String>) {
            prefs(context).edit()
                .putLong("active_session_id", sessionId)
                .putBoolean("session_active", true)
                .putBoolean("session_paused", false)
                .putStringSet("target_packages", packages)
                .putStringSet("alert_types", alertTypes)
                .apply()
        }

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
                .apply()
            context.stopService(Intent(context, FocusTimerService::class.java))
        }

        fun isTargetPackage(context: Context, pkg: String): Boolean =
            prefs(context).getStringSet("target_packages", emptySet())?.contains(pkg) ?: false

        fun activeAlertTypes(context: Context): Set<String> =
            prefs(context).getStringSet("alert_types", setOf("NOTIFICATION")) ?: setOf("NOTIFICATION")
    }
}
