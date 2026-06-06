package com.example.auto_scroll.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Aggregate counter per gesture type. One row per [GestureType.name].
 * Updated each time the engine fires a real action.
 */
@Entity(tableName = "gesture_stats")
data class GestureStatEntity(
    @PrimaryKey val gestureType: String,
    val count: Long,
)
