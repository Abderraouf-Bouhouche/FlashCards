package com.example.flashcards.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.AppContainer
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.data.StudyStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StatsUiState(
    val loading: Boolean = true,
    val stats: StudyStats = StudyStats(),
)

class StatsViewModel(
    private val userId: Long,
    container: AppContainer,
) : ViewModel() {

    private val statsRepository = container.statsRepository

    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { statsRepository.overview(userId) }
                .onSuccess { stats -> _state.update { it.copy(loading = false, stats = stats) } }
                .onFailure { _state.update { it.copy(loading = false) } }
        }
    }

    companion object {
        fun factory(userId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                StatsViewModel(userId, container)
            }
        }
    }
}
