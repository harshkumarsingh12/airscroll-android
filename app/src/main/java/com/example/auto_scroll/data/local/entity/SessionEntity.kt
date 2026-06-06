package com.example.auto_scroll.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One detection session (from Start to Stop). Used to compute total session
 * duration in the Analytics screen.
 */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMs: Long,
    val endedAtMs: Long,
) {
    val durationMs: Long get() = (endedAtMs - startedAtMs).coerceAtLeast(0)
}
