package com.example.flashcards.data

import com.example.flashcards.domain.Deck
import com.example.flashcards.domain.DeckSummary
import com.example.flashcards.domain.FlashCard
import com.example.flashcards.domain.Schedule
import android.database.Cursor

internal fun Cursor.toDeck(): Deck = Deck(
    id = long("id"),
    userId = long("user_id"),
    title = text("title"),
    description = text("description"),
    color = long("color"),
    createdAt = long("created_at"),
)

internal fun Cursor.toDeckSummary(): DeckSummary = DeckSummary(
    deck = toDeck(),
    totalCards = int("total_cards"),
    dueCards = int("due_cards"),
    newCards = int("new_cards"),
    nextDueAt = longOrNull("next_due_at"),
)

internal fun Cursor.toFlashCard(): FlashCard = FlashCard(
    id = long("id"),
    deckId = long("deck_id"),
    front = text("front"),
    back = text("back"),
    schedule = Schedule(
        easeFactor = double("ease_factor"),
        intervalDays = int("interval_days"),
        repetitions = int("repetitions"),
        lapses = int("lapses"),
        dueAt = long("due_at"),
        lastReviewedAt = longOrNull("last_reviewed_at"),
    ),
    createdAt = long("created_at"),
)
