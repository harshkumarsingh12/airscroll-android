package com.example.auto_scroll.presentation.calibration

import android.os.SystemClock
import androidx.camera.core.Preview
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auto_scroll.camera.CameraManager
import com.example.auto_scroll.camera.HandDetectionManager
import com.example.auto_scroll.data.repository.SettingsRepository
import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.HandResult
import com.example.auto_scroll.gesture.GestureEngine
import com.example.auto_scroll.util.Constants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class CalibrationUiState(
    val hands: List<HandResult> = emptyList(),
    val gesture: GestureType = GestureType.NONE,
    val confidence: Float = 0f,
    val fps: Int = 0,
    // Upright analysis-frame size, so the overlay can map landmarks onto the cropped preview.
    val srcWidth: Int = 0,
    val srcHeight: Int = 0,
    val error: String? = null,
)

class CalibrationViewModel(
    private val cameraManager: CameraManager,
    private val handDetectionManager: HandDetectionManager,
    private val gestureEngine: GestureEngine,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CalibrationUiState())
    val state: StateFlow<CalibrationUiState> = _state.asStateFlow()

    @Volatile private var settings = AppSettings()
    @Volatile private var running = false
    @Volatile private var srcWidth = 0
    @Volatile private var srcHeight = 0

    private var frameCount = 0
    private var fpsWindowStart = 0L
    private var fps = 0

    init {
        settingsRepository.settings.onEach { settings = it }.launchIn(viewModelScope)
    }

    fun start(lifecycleOwner: LifecycleOwner, surfaceProvider: Preview.SurfaceProvider) {
        if (running) return
        running = true
        gestureEngine.reset()
        handDetectionManager.onError = { msg -> _state.value = _state.value.copy(error = msg) }
        handDetectionManager.onResults = ::onResults
        handDetectionManager.setup(minDetectionConfidence = Constants.MIN_CONFIDENCE)
        cameraManager.start(
            lifecycleOwner = lifecycleOwner,
            surfaceProvider = surfaceProvider,
            onFrame = { bitmap, ts ->
                srcWidth = bitmap.width
                srcHeight = bitmap.height
                handDetectionManager.detectAsync(bitmap, ts)
            },
            onError = { msg -> _state.value = _state.value.copy(error = msg) },
        )
    }

    private fun onResults(hands: List<HandResult>, inferenceMs: Long) {
        updateFps()
        val hand = hands.maxByOrNull { it.confidence }
        // Run the engine purely to show what WOULD be recognised.
        val out = gestureEngine.process(hand, settings, SystemClock.uptimeMillis())
        _state.value = CalibrationUiState(
            hands = hands,
            gesture = out.gesture,
            confidence = out.confidence,
            fps = fps,
            srcWidth = srcWidth,
            srcHeight = srcHeight,
            error = _state.value.error,
        )
    }

    private fun updateFps() {
        val now = SystemClock.uptimeMillis()
        if (fpsWindowStart == 0L) fpsWindowStart = now
        frameCount++
        val elapsed = now - fpsWindowStart
        if (elapsed >= 1000L) {
            fps = (frameCount * 1000L / elapsed).toInt()
            frameCount = 0
            fpsWindowStart = now
        }
    }

    fun stop() {
        if (!running) return
        running = false
        cameraManager.stop()
        handDetectionManager.onResults = null
        handDetectionManager.close()
        _state.value = CalibrationUiState()
    }

    override fun onCleared() {
        stop()
        cameraManager.shutdown()
        super.onCleared()
    }
}
