package com.example.auto_scroll.di

import android.content.Context
import androidx.room.Room
import com.example.auto_scroll.camera.CameraManager
import com.example.auto_scroll.camera.HandDetectionManager
import com.example.auto_scroll.data.local.AppDatabase
import com.example.auto_scroll.data.repository.AnalyticsRepository
import com.example.auto_scroll.data.repository.DetectionStateRepository
import com.example.auto_scroll.data.repository.SettingsRepository
import com.example.auto_scroll.gesture.GestureEngine

/**
 * Lightweight manual dependency container (replaces Hilt).
 *
 * Why manual DI: Hilt's Gradle plugin (2.57.x) is incompatible with AGP 9.x
 * ("Android BaseExtension not found"), and this project is pinned to AGP 9.2.1 /
 * Gradle 9.4.1. A small ServiceLocator gives us the same singletons and testable
 * wiring without the plugin. Initialise once from [com.example.auto_scroll.AirScrollApp].
 *
 * Singletons (DB, repositories, shared detection state) are created lazily and shared
 * across Activities, ViewModels and Services. Per-use components (camera, MediaPipe,
 * gesture engine) are created fresh via factory methods so each consumer owns its own.
 */
object ServiceLocator {

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, AppDatabase.NAME)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val analyticsRepository: AnalyticsRepository by lazy { AnalyticsRepository(database.analyticsDao()) }
    val detectionStateRepository: DetectionStateRepository by lazy { DetectionStateRepository() }

    fun newCameraManager(): CameraManager = CameraManager(appContext)
    fun newHandDetectionManager(): HandDetectionManager = HandDetectionManager(appContext)
    fun newGestureEngine(): GestureEngine = GestureEngine()

    val appContextRef: Context get() = appContext
}
