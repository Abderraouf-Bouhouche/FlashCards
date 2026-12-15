package com.example.flashcards.ui.deck

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.AppContainer
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.domain.Deck
import com.example.flashcards.domain.DeckSummary
import com.example.flashcards.domain.FlashCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeckDetailUiState(
    val loading: Boolean = true,
    val deck: Deck? = null,
    val summary: DeckSummary? = null,
    val cards: List<FlashCard> = emptyList(),
    val deckDeleted: Boolean = false,
    val cardError: String? = null,
)

class DeckDetailViewModel(
    private val deckId: Long,
    private val userId: Long,
    container: AppContainer,
) : ViewModel() {

    private val deckRepository = container.deckRepository

    private val _state = MutableStateFlow(DeckDetailUiState())
    val state: StateFlow<DeckDetailUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    fun saveDeck(title: String, description: String, color: Long) {
        if (title.isBlank()) return
        viewModelScope.launch {
            deckRepository.updateDeck(deckId, title, description, color)
            load()
        }
    }

    fun deleteDeck() {
        viewModelScope.launch {
            deckRepository.deleteDeck(deckId)
            _state.update { it.copy(deckDeleted = true) }
        }
    }

    fun addCard(front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            runCatching { deckRepository.createCard(userId, deckId, front, back) }
                .onSuccess { load() }
                .onFailure { error ->
                    _state.update {
                        it.copy(cardError = error.message ?: "This card could not be saved.")
                    }
                }
        }
    }

    fun updateCard(cardId: Long, front: String, back: String) {
        if (front.isBlank() || back.isBlank()) return
        viewModelScope.launch {
            runCatching { deckRepository.updateCard(userId, deckId, cardId, front, back) }
                .onSuccess { load() }
                .onFailure { error ->
                    _state.update {
                        it.copy(cardError = error.message ?: "This card could not be saved.")
                    }
                }
        }
    }

    fun clearError() {
        _state.update { it.copy(cardError = null) }
    }

    fun deleteCard(cardId: Long) {
        viewModelScope.launch {
            deckRepository.deleteCard(cardId)
            load()
        }
    }

    private suspend fun load() {
        runCatching {
            val now = System.currentTimeMillis()
            val deck = deckRepository.deck(deckId)
            val summary = deckRepository.summary(deckId, now)
            val cards = deckRepository.cards(deckId)
            _state.update {
                it.copy(
                    loading = false,
                    deck = deck,
                    summary = summary,
                    cards = cards,
                )
            }
        }.onFailure {
            _state.update { it.copy(loading = false) }
        }
    }

    companion object {
        fun factory(deckId: Long, userId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                DeckDetailViewModel(deckId, userId, container)
            }
        }
    }
}
