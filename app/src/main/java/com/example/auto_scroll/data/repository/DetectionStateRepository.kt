package com.example.auto_scroll.data.repository

import com.example.auto_scroll.domain.model.DetectionState
import com.example.auto_scroll.domain.model.DetectionStatus
import com.example.auto_scroll.domain.model.GestureEvent
import com.example.auto_scroll.domain.model.GestureType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * App-wide single source of truth for the live [DetectionState]. The foreground
 * service writes to it; the UI and overlay observe it. Created once by ServiceLocator so
 * every component shares one instance regardless of process component lifecycle.
 */
class DetectionStateRepository {

    private val _state = MutableStateFlow(DetectionState())
    val state: StateFlow<DetectionState> = _state.asStateFlow()

    fun setStatus(status: DetectionStatus) = _state.update { it.copy(status = status) }

    fun reset() = _state.update { DetectionState() }

    fun updateFrame(
        handPresent: Boolean,
        gesture: GestureType,
        confidence: Float,
        fps: Int,
    ) = _state.update {
        it.copy(
            handPresent = handPresent,
            currentGesture = gesture,
            confidence = confidence,
            fps = fps,
        )
    }

    fun setLastEvent(event: GestureEvent) = _state.update { it.copy(lastEvent = event) }

    fun setCameraError(message: String?) = _state.update { it.copy(cameraError = message) }
}
