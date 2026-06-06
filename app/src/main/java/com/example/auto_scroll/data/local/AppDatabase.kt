package com.example.auto_scroll.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.auto_scroll.data.local.entity.GestureStatEntity
import com.example.auto_scroll.data.local.entity.SessionEntity

@Database(
    entities = [GestureStatEntity::class, SessionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun analyticsDao(): AnalyticsDao

    companion object {
        const val NAME = "airscroll.db"
    }
}
