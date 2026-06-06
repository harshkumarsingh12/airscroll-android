package com.example.auto_scroll.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.auto_scroll.data.local.entity.GestureStatEntity
import com.example.auto_scroll.data.local.entity.SessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AnalyticsDao {

    //Gesture counters

    @Query("SELECT count FROM gesture_stats WHERE gestureType = :type")
    suspend fun getCount(type: String): Long?

    @Upsert
    suspend fun upsertStat(stat: GestureStatEntity)

    /**
     * Increments a gesture counter, creating the row if needed. Wrapped in a
     * transaction so the read-modify-write is consistent. Writes are serialised
     * (the engine fires at most one action per cooldown window).
     */
    @Transaction
    suspend fun incrementGesture(type: String) {
        val current = getCount(type) ?: 0L
        upsertStat(GestureStatEntity(gestureType = type, count = current + 1L))
    }

    @Query("SELECT * FROM gesture_stats")
    fun observeGestureStats(): Flow<List<GestureStatEntity>>

    @Query("SELECT COALESCE(SUM(count), 0) FROM gesture_stats")
    fun observeTotalGestures(): Flow<Long>

    @Query("SELECT * FROM gesture_stats ORDER BY count DESC LIMIT 1")
    fun observeMostUsedGesture(): Flow<List<GestureStatEntity>>

    //Sessions

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity): Long

    @Query("SELECT COALESCE(SUM(endedAtMs - startedAtMs), 0) FROM sessions WHERE endedAtMs >= startedAtMs")
    fun observeTotalSessionDurationMs(): Flow<Long>

    @Query("SELECT COUNT(*) FROM sessions")
    fun observeSessionCount(): Flow<Int>

    @Query("DELETE FROM gesture_stats")
    suspend fun clearGestureStats()

    @Query("DELETE FROM sessions")
    suspend fun clearSessions()
}
