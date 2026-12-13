package com.focusguard.app.data

import androidx.room.*

@Dao
interface AccountDao {
    @Query("SELECT * FROM account_settings LIMIT 1")
    suspend fun get(): AccountSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(settings: AccountSettings)
}

@Dao
interface SessionDao {
    @Insert
    suspend fun insertSession(session: FocusSession): Long

    @Query("SELECT * FROM focus_sessions ORDER BY createdAt DESC")
    suspend fun getAllSessions(): List<FocusSession>

    @Query("SELECT * FROM focus_sessions WHERE id = :id")
    suspend fun getSession(id: Long): FocusSession?

    @Delete
    suspend fun deleteSession(session: FocusSession)

    @Insert
    suspend fun insertRun(run: SessionRun): Long

    @Query("UPDATE session_runs SET endedAt = :endedAt, completed = :completed WHERE id = :runId")
    suspend fun closeRun(runId: Long, endedAt: Long, completed: Boolean)

    @Query("SELECT * FROM session_runs WHERE sessionId = :sessionId ORDER BY startedAt DESC")
    suspend fun getRunsForSession(sessionId: Long): List<SessionRun>
}

@Dao
interface UsageDao {
    @Insert
    suspend fun insertExtraTimeRequest(request: ExtraTimeRequest)

    @Query("SELECT COUNT(*) FROM extra_time_requests WHERE packageName = :pkg")
    suspend fun extraTimeCountFor(pkg: String): Int

    @Query("SELECT * FROM extra_time_requests ORDER BY requestedAt DESC LIMIT 50")
    suspend fun recentExtraTimeRequests(): List<ExtraTimeRequest>

    @Query("SELECT * FROM app_usage_daily WHERE dateKey = :dateKey")
    suspend fun usageForDate(dateKey: String): List<AppUsageDaily>

    @Query("SELECT * FROM app_usage_daily WHERE packageName = :pkg AND dateKey = :dateKey LIMIT 1")
    suspend fun usageRow(pkg: String, dateKey: String): AppUsageDaily?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsage(row: AppUsageDaily)
}
