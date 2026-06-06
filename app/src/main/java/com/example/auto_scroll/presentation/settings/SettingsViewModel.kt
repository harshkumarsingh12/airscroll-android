package com.example.auto_scroll.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auto_scroll.data.repository.SettingsRepository
import com.example.auto_scroll.domain.model.AppSettings
import com.example.auto_scroll.domain.model.GestureType
import com.example.auto_scroll.domain.model.Sensitivity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: SettingsRepository,
) : ViewModel() {

    val settings: StateFlow<AppSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setGestureEnabled(type: GestureType, enabled: Boolean) = viewModelScope.launch {
        repository.setGestureEnabled(type, enabled)
    }

    fun setSensitivity(sensitivity: Sensitivity) = viewModelScope.launch {
        repository.setSensitivity(sensitivity)
    }

    fun setCooldown(cooldownMs: Long) = viewModelScope.launch {
        repository.setCooldownMs(cooldownMs)
    }

    fun setCustomSensitivity(stabilityFrames: Int, swipeDistance: Float, swipeVelocity: Float) =
        viewModelScope.launch {
            repository.setCustomSensitivity(stabilityFrames, swipeDistance, swipeVelocity)
        }
}
