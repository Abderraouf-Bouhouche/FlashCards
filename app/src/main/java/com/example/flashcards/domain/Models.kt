package com.example.flashcards.domain

/** A registered account. Every deck, card and review belongs to exactly one user. */
data class User(
    val id: Long,
    val email: String,
    val displayName: String,
    val createdAt: Long,
)

/** A user owned collection of flashcards. */
data class Deck(
    val id: Long,
    val userId: Long,
    val title: String,
    val description: String,
    val color: Long,
    val createdAt: Long,
)

/** A deck together with the numbers the deck list needs. */
data class DeckSummary(
    val deck: Deck,
    val totalCards: Int,
    val dueCards: Int,
    val newCards: Int,
    val nextDueAt: Long?,
) {
    val learnedCards: Int get() = (totalCards - newCards).coerceAtLeast(0)
}

/** The scheduling state of a single card (everything SM-2 needs). */
data class Schedule(
    val easeFactor: Double,
    val intervalDays: Int,
    val repetitions: Int,
    val lapses: Int,
    val dueAt: Long,
    val lastReviewedAt: Long?,
)

data class FlashCard(
    val id: Long,
    val deckId: Long,
    val front: String,
    val back: String,
    val schedule: Schedule,
    val createdAt: Long,
)

/** How well the user recalled a card. Quality is the classic SM-2 grade (1..5). */
enum class Rating(val quality: Int, val label: String) {
    AGAIN(1, "Again"),
    HARD(3, "Hard"),
    GOOD(4, "Good"),
    EASY(5, "Easy"),
}

/** Deck accent colors offered in the editor (ARGB). */
val DeckColors: List<Long> = listOf(    0xFF6750A4,
    0xFF00696D,
    0xFF9A4521,
    0xFF8B4A5B,
    0xFF3E6837,
    0xFF4A5C92,
    0xFF7D5260,
    0xFF006874,
)

/** Pseudo deck id used by the home screen to study cards that are due across every deck. */
const val ALL_DECKS_ID = -1L
