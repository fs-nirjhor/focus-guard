package com.focusguard.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Stored once per account, inside that account's own .db file. */
@Entity(tableName = "account_settings")
data class AccountSettings(
    @PrimaryKey val id: Int = 1,
    val username: String,
    val passwordHash: String,
    val salt: String,
    val createdAt: Long = System.currentTimeMillis()
)

/** A named focus session template, e.g. "Physics reading", "Pomodoro 25/5". */
@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val durationMinutes: Int,
    val reminderIntervalMinutes: Int,
    val repeatReminder: Boolean,
    val alertType: String, // NOTIFICATION, SOUND, VIBRATION, FULL_SCREEN
    val targetPackages: String, // comma-separated package names being watched/blocked during this session
    val createdAt: Long = System.currentTimeMillis()
)

/** One record of a completed or ongoing focus session run. */
@Entity(tableName = "session_runs")
data class SessionRun(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val startedAt: Long,
    val endedAt: Long? = null,
    val completed: Boolean = false
)

/** Logged every time the user requests extra time to re-enter a blocked app. */
@Entity(tableName = "extra_time_requests")
data class ExtraTimeRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val minutesGranted: Int,
    val requestedAt: Long = System.currentTimeMillis()
)

/** Daily aggregated usage per watched app, for the dashboard. */
@Entity(tableName = "app_usage_daily")
data class AppUsageDaily(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val dateKey: String, // yyyy-MM-dd
    val totalMinutes: Int,
    val timesOpened: Int
)
