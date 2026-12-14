package com.focusguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.focusguard.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Re-arms all scheduled sessions after a reboot, since AlarmManager alarms don't survive one. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.get(context)
                db.sessionDao().getScheduledSessions().forEach { session ->
                    SessionScheduler.schedule(context, session.id, session.scheduleHour, session.scheduleMinute)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
