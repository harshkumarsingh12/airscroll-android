package com.example.auto_scroll.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auto_scroll.data.repository.AnalyticsRepository
import com.example.auto_scroll.data.repository.DetectionStateRepository
import com.example.auto_scroll.domain.model.Analytics
import com.example.auto_scroll.domain.model.DetectionState
import com.example.auto_scroll.service.DetectionService
import com.example.auto_scroll.service.OverlayService
import com.example.auto_scroll.util.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class PermissionState(
    val accessibilityEnabled: Boolean = false,
    val overlayGranted: Boolean = false,
    val batteryOptimized: Boolean = false,
)

data class HomeUiState(
    val detection: DetectionState = DetectionState(),
    val analytics: Analytics = Analytics(),
    val permissions: PermissionState = PermissionState(),
    val overlayShown: Boolean = false,
)

class HomeViewModel(
    private val context: Context,
    private val detectionStateRepository: DetectionStateRepository,
    analyticsRepository: AnalyticsRepository,
) : ViewModel() {

    private val permissions = MutableStateFlow(PermissionState())
    private val overlayShown = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        detectionStateRepository.state,
        analyticsRepository.analytics,
        permissions,
        overlayShown,
    ) { detection, analytics, perms, overlay ->
        HomeUiState(detection, analytics, perms, overlay)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    // Re-read special-access permissions; call on screen resume.
    fun refreshPermissions() {
        permissions.value = PermissionState(
            accessibilityEnabled = PermissionUtils.isAccessibilityEnabled(context),
            overlayGranted = PermissionUtils.canDrawOverlays(context),
            batteryOptimized = !PermissionUtils.isIgnoringBatteryOptimizations(context),
        )
    }

    fun startDetection() = DetectionService.start(context)

    fun stopDetection() = DetectionService.stop(context)

    fun toggleOverlay() {
        if (overlayShown.value) {
            OverlayService.stop(context)
            overlayShown.update { false }
        } else if (PermissionUtils.canDrawOverlays(context)) {
            OverlayService.start(context)
            overlayShown.update { true }
        }
    }

    fun clearError() = detectionStateRepository.setCameraError(null)

    // Expose so the screen can also start the overlay flow.
    val overlayShownFlow: StateFlow<Boolean> = overlayShown.asStateFlow()
}
