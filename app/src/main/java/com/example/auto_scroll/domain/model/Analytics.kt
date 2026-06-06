package com.example.auto_scroll.domain.model

// Aggregated analytics shown on the Analytics screen.
data class Analytics(
    val totalGestures: Long = 0,
    val totalScrolls: Long = 0,
    val totalLikes: Long = 0,
    val totalSessionDurationMs: Long = 0,
    val sessionCount: Int = 0,
    val mostUsedGesture: GestureType? = null,
    val perGestureCounts: Map<GestureType, Long> = emptyMap(),
)
