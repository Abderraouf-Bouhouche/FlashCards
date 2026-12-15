package com.example.flashcards.ui.study

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.AppContainer
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.domain.ALL_DECKS_ID
import com.example.flashcards.domain.FlashCard
import com.example.flashcards.domain.Rating
import com.example.flashcards.domain.SpacedRepetition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudyEmptyReason { NOTHING_DUE, NO_CARDS }

data class StudyUiState(
    val loading: Boolean = true,
    val deckTitle: String = "",
    val current: FlashCard? = null,
    val revealed: Boolean = false,
    val busy: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val answerCounts: Map<Rating, Int> = emptyMap(),
    val finished: Boolean = false,
    val emptyReason: StudyEmptyReason? = null,
    val elapsedMs: Long = 0,
)

/**
 * Drives one active recall session.
 *
 * Cards are answered one at a time. "Again" re-queues the card at the end of the session (the
 * relearn step is ten minutes, so seeing it again now is the point), every other grade completes
 * it and schedules the next review with [SpacedRepetition].
 */
class StudyViewModel(
    private val userId: Long,
    private val deckId: Long,
    private var startWithAll: Boolean,
    container: AppContainer,
) : ViewModel() {

    private val studyRepository = container.studyRepository
    private val deckRepository = container.deckRepository

    private val _state = MutableStateFlow(StudyUiState())
    val state: StateFlow<StudyUiState> = _state.asStateFlow()

    private val queue = ArrayDeque<FlashCard>()
    private val completedIds = mutableSetOf<Long>()
    private val answers = mutableMapOf<Rating, Int>()
    private var startedAt: Long = 0L

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            queue.clear()
            completedIds.clear()
            answers.clear()
            _state.update { StudyUiState(loading = true, deckTitle = it.deckTitle) }

            runCatching {
                val deckTitle = if (deckId == ALL_DECKS_ID) {
                    "All decks"
                } else {
                    deckRepository.deck(deckId)?.title ?: "Deck"
                }

                val cards = if (startWithAll) {
                    studyRepository.allCards(userId, deckId)
                } else {
                    studyRepository.dueCards(userId, deckId)
                }

                queue.addAll(cards)
                startedAt = System.currentTimeMillis()

                val emptyReason = when {
                    cards.isNotEmpty() -> null
                    deckId == ALL_DECKS_ID -> StudyEmptyReason.NOTHING_DUE
                    deckRepository.cards(deckId).isEmpty() -> StudyEmptyReason.NO_CARDS
                    else -> StudyEmptyReason.NOTHING_DUE
                }

                _state.value = StudyUiState(
                    loading = false,
                    deckTitle = deckTitle,
                    current = queue.firstOrNull(),
                    total = cards.size,
                    emptyReason = emptyReason,
                )
            }.onFailure {
                _state.update { it.copy(loading = false) }
            }
        }
    }

    /** Starts a free review session with every card of the deck, ignoring the due dates. */
    fun reviewAllNow() {
        startWithAll = true
        load()
    }

    fun reveal() {
        _state.update { if (it.revealed) it else it.copy(revealed = true) }
    }

    fun rate(rating: Rating) {
        val state = _state.value
        val current = state.current ?: return
        if (state.busy) return

        val now = System.currentTimeMillis()
        val next = SpacedRepetition.review(current.schedule, rating, now)

        _state.update { it.copy(busy = true) }

        viewModelScope.launch {
            runCatching { studyRepository.recordReview(userId, current, next, rating, now) }

            queue.removeFirstOrNull()
            answers[rating] = (answers[rating] ?: 0) + 1

            if (rating == Rating.AGAIN) {
                queue.addLast(current.copy(schedule = next))
            } else {
                completedIds.add(current.id)
            }

            val finished = queue.isEmpty()
            val elapsed = if (finished) now - startedAt else 0L

            _state.update {
                it.copy(
                    busy = false,
                    revealed = false,
                    current = queue.firstOrNull(),
                    completed = completedIds.size,
                    answerCounts = answers.toMap(),
                    finished = finished,
                    elapsedMs = elapsed.coerceAtLeast(0L),
                )
            }
        }
    }

    companion object {
        fun factory(userId: Long, deckId: Long, all: Boolean): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                    StudyViewModel(userId, deckId, all, container)
                }
            }
    }
}
