package com.focusguard.app.service

import android.content.Context
import com.focusguard.app.data.AppDatabase
import com.focusguard.app.data.FocusSession
import com.focusguard.app.data.SessionRun
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Shared by the manual "Activate" button and the scheduled alarm, so both behave identically. */
object SessionActivator {
    fun activate(context: Context, session: FocusSession) {
        val packages = session.targetPackages.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val alertTypes = session.alertTypes.split(",").map { it.trim() }.filter { it.isNotBlank() }.toSet()
        FocusTimerService.activate(
            context, session.id, packages, alertTypes,
            session.sessionMode, session.reminderIntervalMinutes, session.repeatReminder
        )

        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.get(context)
            db.sessionDao().insertRun(
                SessionRun(
                    sessionId = session.id,
                    sessionNameSnapshot = session.name,
                    startedAt = System.currentTimeMillis(),
                    status = "RUNNING"
                )
            )
            db.sessionDao().enforceHistoryLimit()
        }
    }
}
