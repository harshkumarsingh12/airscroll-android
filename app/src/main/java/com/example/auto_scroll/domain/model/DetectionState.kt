package com.example.auto_scroll.domain.model

/** Whether the detection pipeline is off, actively detecting, or paused. */
enum class DetectionStatus { STOPPED, RUNNING, PAUSED }

/**
 * Live snapshot of the detection pipeline. Produced by the foreground service and
 * observed by the Home screen, Calibration screen and the floating overlay.
 */
data class DetectionState(
    val status: DetectionStatus = DetectionStatus.STOPPED,
    val handPresent: Boolean = false,
    val currentGesture: GestureType = GestureType.NONE,
    val lastEvent: GestureEvent = GestureEvent.NONE,
    val confidence: Float = 0f,
    val fps: Int = 0,
    val cameraError: String? = null,
) {
    val isRunning: Boolean get() = status == DetectionStatus.RUNNING
    val isPaused: Boolean get() = status == DetectionStatus.PAUSED
    val isActive: Boolean get() = status != DetectionStatus.STOPPED
}
