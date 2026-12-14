package com.focusguard.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Schedules a daily, repeating (inexact) alarm that activates a session at
 * a clock time the user picked, e.g. 9:30 AM. Inexact + setAndAllowWhileIdle
 * is used deliberately so the app never needs the "exact alarm" permission —
 * Android may fire it up to a couple of minutes late to save battery.
 */
object SessionScheduler {

    private fun pendingIntent(context: Context, sessionId: Long): PendingIntent {
        val intent = Intent(context, SessionAlarmReceiver::class.java).apply {
            putExtra(SessionAlarmReceiver.EXTRA_SESSION_ID, sessionId)
        }
        return PendingIntent.getBroadcast(
            context, sessionId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(context: Context, sessionId: Long, hour: Int, minute: Int) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val triggerAt = nextTriggerTime(hour, minute)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent(context, sessionId))
    }

    fun cancel(context: Context, sessionId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.cancel(pendingIntent(context, sessionId))
    }

    /** Called again by the receiver itself after each firing, so it keeps repeating daily. */
    fun rescheduleForTomorrow(context: Context, sessionId: Long, hour: Int, minute: Int) {
        schedule(context, sessionId, hour, minute)
    }

    private fun nextTriggerTime(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (next.before(now)) next.add(Calendar.DAY_OF_MONTH, 1)
        return next.timeInMillis
    }
}
