package com.focusguard.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A named focus session template, e.g. "Physics reading", "Pomodoro 25/5". */
@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sessionMode: String = "BLOCK", // BLOCK: watch & limit distracting apps. STAY_IN: alert when the user leaves the chosen app (e.g. a class app).
    val durationMinutes: Int,
    val reminderIntervalMinutes: Int,
    val repeatReminder: Boolean,
    val alertTypes: String, // comma-separated: NOTIFICATION, SOUND, VIBRATION, FULL_SCREEN
    val targetPackages: String, // comma-separated package names watched during this session
    val scheduleEnabled: Boolean = false,
    val scheduleHour: Int = 9,   // 24h clock, paired with scheduleMinute for a "9:30 AM"-style picker
    val scheduleMinute: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/** One record of a completed, paused, or ongoing focus session run. Capped at 100 rows total. */
@Entity(tableName = "session_runs")
data class SessionRun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val sessionNameSnapshot: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: String = "RUNNING" // RUNNING, PAUSED, COMPLETED, DELETED
)

/** Logged every time the user requests extra time to re-enter a blocked app. */
@Entity(tableName = "extra_time_requests")
data class ExtraTimeRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val secondsGranted: Int,
    val requestedAt: Long = System.currentTimeMillis()
)
