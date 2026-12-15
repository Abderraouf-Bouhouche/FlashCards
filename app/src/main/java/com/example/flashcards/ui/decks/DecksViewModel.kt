package com.example.flashcards.ui.decks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.AppContainer
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.data.SessionManager
import com.example.flashcards.domain.DeckSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DecksUiState(
    val loading: Boolean = true,
    val displayName: String = "",
    val decks: List<DeckSummary> = emptyList(),
    val dueToday: Int = 0,
    val totalCards: Int = 0,
    val reviewsToday: Int = 0,
    val dailyGoal: Int = SessionManager.DEFAULT_DAILY_GOAL,
    val streakDays: Int = 0,
)

class DecksViewModel(
    private val userId: Long,
    container: AppContainer,
) : ViewModel() {

    private val deckRepository = container.deckRepository
    private val statsRepository = container.statsRepository
    private val sessionManager = container.sessionManager

    private val _state = MutableStateFlow(
        DecksUiState(displayName = sessionManager.displayName.orEmpty()),
    )
    val state: StateFlow<DecksUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun createDeck(title: String, description: String, color: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            runCatching { deckRepository.createDeck(userId, title, description, color) }
            load()
        }
    }

    private suspend fun load() {
        runCatching {
            val now = System.currentTimeMillis()
            val decks = deckRepository.decks(userId, now)
            val stats = statsRepository.overview(userId)
            _state.update {
                it.copy(
                    loading = false,
                    displayName = sessionManager.displayName.orEmpty(),
                    decks = decks,
                    dueToday = decks.sumOf { deck -> deck.dueCards },
                    totalCards = stats.totalCards,
                    reviewsToday = stats.reviewsToday,
                    dailyGoal = sessionManager.dailyGoal(userId),
                    streakDays = stats.streakDays,
                )
            }
        }.onFailure {
            _state.update { it.copy(loading = false) }
        }
    }

    companion object {
        fun factory(userId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                DecksViewModel(userId, container)
            }
        }
    }
}
