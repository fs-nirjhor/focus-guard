package com.focusguard.app.data

import androidx.room.*

@Dao
interface SessionDao {
    @Insert
    suspend fun insertSession(session: FocusSession): Long

    @Update
    suspend fun updateSession(session: FocusSession)

    @Query("SELECT * FROM focus_sessions ORDER BY createdAt DESC")
    suspend fun getAllSessions(): List<FocusSession>

    @Query("SELECT * FROM focus_sessions WHERE id = :id")
    suspend fun getSession(id: Long): FocusSession?

    @Query("SELECT * FROM focus_sessions WHERE scheduleEnabled = 1")
    suspend fun getScheduledSessions(): List<FocusSession>

    @Delete
    suspend fun deleteSession(session: FocusSession)

    @Insert
    suspend fun insertRun(run: SessionRun): Long

    @Query("UPDATE session_runs SET endedAt = :endedAt, status = :status WHERE id = :runId")
    suspend fun closeRun(runId: Long, endedAt: Long, status: String)

    @Query("SELECT * FROM session_runs ORDER BY startedAt DESC LIMIT 100")
    suspend fun getHistory(): List<SessionRun>

    @Query("SELECT COUNT(*) FROM session_runs")
    suspend fun historyCount(): Int

    @Query("DELETE FROM session_runs WHERE id IN (SELECT id FROM session_runs ORDER BY startedAt ASC LIMIT :n)")
    suspend fun trimOldestRuns(n: Int)

    /** Keeps session_runs capped at 100 rows — call after every insertRun(). */
    suspend fun enforceHistoryLimit() {
        val count = historyCount()
        if (count > 100) trimOldestRuns(count - 100)
    }
}

@Dao
interface UsageDao {
    @Insert
    suspend fun insertExtraTimeRequest(request: ExtraTimeRequest)

    @Query("SELECT * FROM extra_time_requests ORDER BY requestedAt DESC LIMIT 50")
    suspend fun recentExtraTimeRequests(): List<ExtraTimeRequest>
}
