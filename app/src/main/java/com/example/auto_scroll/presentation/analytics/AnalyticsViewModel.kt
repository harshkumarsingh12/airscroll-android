package com.example.auto_scroll.presentation.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auto_scroll.data.repository.AnalyticsRepository
import com.example.auto_scroll.domain.model.Analytics
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AnalyticsViewModel(
    private val repository: AnalyticsRepository,
) : ViewModel() {

    val analytics: StateFlow<Analytics> =
        repository.analytics.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Analytics())

    fun clearAll() = viewModelScope.launch { repository.clearAll() }
}
