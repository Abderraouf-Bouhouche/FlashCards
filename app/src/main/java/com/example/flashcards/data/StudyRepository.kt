package com.example.flashcards.data

import android.content.ContentValues
import com.example.flashcards.domain.ALL_DECKS_ID
import com.example.flashcards.domain.FlashCard
import com.example.flashcards.domain.Rating
import com.example.flashcards.domain.Schedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Everything a study session needs: fetching the due queue and writing a result back.
 *
 * A result is written in one transaction so the card's new schedule and its row in the review
 * log can never disagree.
 */
class StudyRepository(private val database: FlashCardsDatabase) {

    suspend fun dueCards(
        userId: Long,
        deckId: Long,
        now: Long = System.currentTimeMillis(),
        limit: Int = 200,
    ): List<FlashCard> = withContext(Dispatchers.IO) {
        val (where, args) = if (deckId == ALL_DECKS_ID) {
            "user_id = ? AND due_at <= ?" to listOf(userId.toString(), now.toString())
        } else {
            "user_id = ? AND deck_id = ? AND due_at <= ?" to
                listOf(userId.toString(), deckId.toString(), now.toString())
        }

        database.readableDatabase.rawQuery(
            "SELECT ${FlashCardsDatabase.CARD_COLUMNS} FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                "WHERE $where ORDER BY due_at ASC, id ASC LIMIT ?",
            (args + limit.toString()).toTypedArray(),
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.toFlashCard()) }
        }
    }

    /** All cards of a deck in random order - used for a free "review everything" session. */
    suspend fun allCards(userId: Long, deckId: Long, limit: Int = 200): List<FlashCard> =
        withContext(Dispatchers.IO) {
            val (where, args) = if (deckId == ALL_DECKS_ID) {
                "user_id = ?" to listOf(userId.toString())
            } else {
                "user_id = ? AND deck_id = ?" to listOf(userId.toString(), deckId.toString())
            }

            database.readableDatabase.rawQuery(
                "SELECT ${FlashCardsDatabase.CARD_COLUMNS} FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                    "WHERE $where ORDER BY RANDOM() LIMIT ?",
                (args + limit.toString()).toTypedArray(),
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.toFlashCard()) }
            }
        }

    /**
     * Persists the outcome of one review: the card's new schedule is updated and an immutable
     * entry is appended to the review log (used by the statistics screen and the streak).
     */
    suspend fun recordReview(
        userId: Long,
        card: FlashCard,
        next: Schedule,
        rating: Rating,
        now: Long = System.currentTimeMillis(),
    ) = withContext(Dispatchers.IO) {
        val db = database.writableDatabase
        db.beginTransaction()
        try {
            db.update(
                FlashCardsDatabase.TABLE_CARDS,
                ContentValues().apply {
                    put("ease_factor", next.easeFactor)
                    put("interval_days", next.intervalDays)
                    put("repetitions", next.repetitions)
                    put("lapses", next.lapses)
                    put("due_at", next.dueAt)
                    put("last_reviewed_at", next.lastReviewedAt)
                },
                "id = ?",
                arrayOf(card.id.toString()),
            )
            db.insertOrThrow(
                FlashCardsDatabase.TABLE_REVIEWS,
                null,
                ContentValues().apply {
                    put("card_id", card.id)
                    put("user_id", userId)
                    put("deck_id", card.deckId)
                    put("rating", rating.quality)
                    put("reviewed_at", now)
                    put("previous_interval", card.schedule.intervalDays)
                    put("new_interval", next.intervalDays)
                },
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Unit
    }

    suspend fun dueCount(userId: Long, now: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            database.readableDatabase.rawQuery(
                "SELECT COUNT(*) FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                    "WHERE user_id = ? AND due_at <= ?",
                arrayOf(userId.toString(), now.toString()),
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        }
}
