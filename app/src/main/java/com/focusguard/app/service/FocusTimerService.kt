package com.focusguard.app.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.CountDownTimer
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focusguard.app.LoginActivity
import com.focusguard.app.data.AccountManager
import com.focusguard.app.data.ExtraTimeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Runs a countdown while the user has an active time grant for a blocked
 * app, and fires a reminder/alarm when it ends. Grants are kept in memory
 * (cleared if the service is killed) plus a small SharedPreferences record
 * so the Accessibility Service can check them without binding.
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

        if (minutes > 1) {
            scope.launch {
                AccountManager.currentDatabase(this@FocusTimerService)?.let { db ->
                    db.usageDao().insertExtraTimeRequest(
                        ExtraTimeRequest(packageName = pkg, minutesGranted = minutes)
                    )
                    db.close()
                }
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
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
    }

    private fun fireExpiryAlert(pkg: String) {
        ensureChannel()
        val openAppIntent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, pkg.hashCode(), openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Time's up")
            .setContentText("Your time for ${appLabel(pkg)} has ended.")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        getSystemService(NotificationManager::class.java)
            .notify(pkg.hashCode(), notification)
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

        fun hasActiveGrant(context: Context, pkg: String): Boolean {
            val expiresAt = prefs(context).getLong("grant_$pkg", 0L)
            return expiresAt > System.currentTimeMillis()
        }

        fun isSessionActive(context: Context): Boolean =
            prefs(context).getBoolean("session_active", false)

        fun setSessionActive(context: Context, active: Boolean) {
            prefs(context).edit().putBoolean("session_active", active).apply()
        }

        fun setTargetPackages(context: Context, packages: Set<String>) {
            prefs(context).edit().putStringSet("target_packages", packages).apply()
        }

        fun isTargetPackage(context: Context, pkg: String): Boolean =
            prefs(context).getStringSet("target_packages", emptySet())?.contains(pkg) ?: false
    }
}
