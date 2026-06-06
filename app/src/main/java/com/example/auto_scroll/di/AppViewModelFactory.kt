package com.example.auto_scroll.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.auto_scroll.presentation.analytics.AnalyticsViewModel
import com.example.auto_scroll.presentation.calibration.CalibrationViewModel
import com.example.auto_scroll.presentation.home.HomeViewModel
import com.example.auto_scroll.presentation.settings.SettingsViewModel

/**
 * Builds ViewModels from [ServiceLocator]. Used in place of Hilt's hiltViewModel().
 * Screens obtain it via [airScrollViewModelFactory] and pass it to `viewModel(factory = ...)`.
 */
class AppViewModelFactory : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(HomeViewModel::class.java) -> HomeViewModel(
                context = ServiceLocator.appContextRef,
                detectionStateRepository = ServiceLocator.detectionStateRepository,
                analyticsRepository = ServiceLocator.analyticsRepository,
            )

            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(
                repository = ServiceLocator.settingsRepository,
            )

            modelClass.isAssignableFrom(CalibrationViewModel::class.java) -> CalibrationViewModel(
                cameraManager = ServiceLocator.newCameraManager(),
                handDetectionManager = ServiceLocator.newHandDetectionManager(),
                gestureEngine = ServiceLocator.newGestureEngine(),
                settingsRepository = ServiceLocator.settingsRepository,
            )

            modelClass.isAssignableFrom(AnalyticsViewModel::class.java) -> AnalyticsViewModel(
                repository = ServiceLocator.analyticsRepository,
            )

            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        } as T
    }
}

// Singleton factory instance shared by all screens.
val airScrollViewModelFactory: ViewModelProvider.Factory by lazy { AppViewModelFactory() }
