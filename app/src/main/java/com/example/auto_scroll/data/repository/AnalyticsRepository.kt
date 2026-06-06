package com.example.auto_scroll.data.repository

import com.example.auto_scroll.data.local.AnalyticsDao
import com.example.auto_scroll.data.local.entity.SessionEntity
import com.example.auto_scroll.domain.model.Analytics
import com.example.auto_scroll.domain.model.GestureEvent
import com.example.auto_scroll.domain.model.GestureType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Persists and exposes gesture / session analytics using Room.
 * All writes are suspend; reads are cold [Flow]s the UI collects.
 */
class AnalyticsRepository(
    private val dao: AnalyticsDao,
) {

    val analytics: Flow<Analytics> = combine(
        dao.observeGestureStats(),
        dao.observeTotalSessionDurationMs(),
        dao.observeSessionCount(),
        dao.observeMostUsedGesture(),
    ) { stats, durationMs, sessions, mostUsedList ->
        val mostUsed = mostUsedList.firstOrNull()
        val perGesture: Map<GestureType, Long> = stats.mapNotNull { row ->
            runCatching { GestureType.valueOf(row.gestureType) }.getOrNull()?.let { it to row.count }
        }.toMap()

        val scrolls = (perGesture[GestureType.SWIPE_UP] ?: 0L) +
            (perGesture[GestureType.VICTORY] ?: 0L)
        val likes = perGesture[GestureType.THUMBS_UP] ?: 0L

        Analytics(
            totalGestures = perGesture.values.sum(),
            totalScrolls = scrolls,
            totalLikes = likes,
            totalSessionDurationMs = durationMs,
            sessionCount = sessions,
            mostUsedGesture = mostUsed?.let { runCatching { GestureType.valueOf(it.gestureType) }.getOrNull() },
            perGestureCounts = perGesture,
        )
    }

    // Record that a gesture fired a real action.
    suspend fun recordGesture(type: GestureType) {
        if (type != GestureType.NONE) dao.incrementGesture(type.name)
    }

    suspend fun recordSession(startedAtMs: Long, endedAtMs: Long) {
        dao.insertSession(SessionEntity(startedAtMs = startedAtMs, endedAtMs = endedAtMs))
    }

    suspend fun clearAll() {
        dao.clearGestureStats()
        dao.clearSessions()
    }
}

// Maps an emitted [GestureEvent] back to the [GestureType] that produced it, for analytics.
fun GestureEvent.toAnalyticsGesture(source: GestureType): GestureType = source
