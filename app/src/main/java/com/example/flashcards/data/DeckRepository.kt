package com.example.flashcards.data

import android.content.ContentValues
import com.example.flashcards.domain.Deck
import com.example.flashcards.domain.DeckSummary
import com.example.flashcards.domain.FlashCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Reads and writes decks and the cards inside them. Every call is scoped to one user id. */
class DeckRepository(private val database: FlashCardsDatabase) {

    suspend fun decks(userId: Long, now: Long = System.currentTimeMillis()): List<DeckSummary> =
        withContext(Dispatchers.IO) {
            database.readableDatabase.rawQuery(
                "$DECK_SUMMARY_SELECT AND d.user_id = ? GROUP BY d.id ORDER BY d.created_at DESC",
                arrayOf(now.toString(), now.toString(), userId.toString()),
            ).use { cursor ->
                buildList { while (cursor.moveToNext()) add(cursor.toDeckSummary()) }
            }
        }

    suspend fun deck(deckId: Long): Deck? = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            "SELECT id, user_id, title, description, color, created_at " +
                "FROM ${FlashCardsDatabase.TABLE_DECKS} WHERE id = ?",
            arrayOf(deckId.toString()),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.toDeck() else null }
    }

    suspend fun summary(deckId: Long, now: Long = System.currentTimeMillis()): DeckSummary? =
        withContext(Dispatchers.IO) {
            database.readableDatabase.rawQuery(
                "$DECK_SUMMARY_SELECT AND d.id = ? GROUP BY d.id",
                arrayOf(now.toString(), now.toString(), deckId.toString()),
            ).use { cursor -> if (cursor.moveToFirst()) cursor.toDeckSummary() else null }
        }

    suspend fun createDeck(userId: Long, title: String, description: String, color: Long): Long =
        withContext(Dispatchers.IO) {
            database.writableDatabase.insertOrThrow(
                FlashCardsDatabase.TABLE_DECKS,
                null,
                ContentValues().apply {
                    put("user_id", userId)
                    put("title", title.trim())
                    put("description", description.trim())
                    put("color", color)
                    put("created_at", System.currentTimeMillis())
                },
            )
        }

    suspend fun updateDeck(deckId: Long, title: String, description: String, color: Long) =
        withContext(Dispatchers.IO) {
            database.writableDatabase.update(
                FlashCardsDatabase.TABLE_DECKS,
                ContentValues().apply {
                    put("title", title.trim())
                    put("description", description.trim())
                    put("color", color)
                },
                "id = ?",
                arrayOf(deckId.toString()),
            )
            Unit
        }

    suspend fun deleteDeck(deckId: Long) = withContext(Dispatchers.IO) {
        database.writableDatabase.delete(
            FlashCardsDatabase.TABLE_DECKS,
            "id = ?",
            arrayOf(deckId.toString()),
        )
        Unit
    }

    suspend fun cards(deckId: Long): List<FlashCard> = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            "SELECT ${FlashCardsDatabase.CARD_COLUMNS} FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                "WHERE deck_id = ? ORDER BY created_at DESC",
            arrayOf(deckId.toString()),
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.toFlashCard()) }
        }
    }

    suspend fun createCard(userId: Long, deckId: Long, front: String, back: String): Long =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val trimmedFront = front.trim()
            val trimmedBack = back.trim()
            // Check for duplicate question (front) in the same deck
            val existing = database.readableDatabase.rawQuery(
                "SELECT id FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                    "WHERE deck_id = ? AND user_id = ? AND LOWER(TRIM(front)) = LOWER(?)",
                arrayOf(deckId.toString(), userId.toString(), trimmedFront),
            ).use { cursor -> cursor.moveToFirst() }
            if (existing) throw IllegalArgumentException("A card with this question already exists in the deck")
            database.writableDatabase.insertOrThrow(
                FlashCardsDatabase.TABLE_CARDS,
                null,
                ContentValues().apply {
                    put("deck_id", deckId)
                    put("user_id", userId)
                    put("front", trimmedFront)
                    put("back", trimmedBack)
                    put("ease_factor", 2.5)
                    put("interval_days", 0)
                    put("repetitions", 0)
                    put("lapses", 0)
                    put("due_at", now)
                    put("created_at", now)
                },
            )
        }

    suspend fun updateCard(
        userId: Long,
        deckId: Long,
        cardId: Long,
        front: String,
        back: String,
    ) = withContext(Dispatchers.IO) {
        val trimmedFront = front.trim()
        // Same guard as createCard: another card in this deck may not use the same question.
        val duplicate = database.readableDatabase.rawQuery(
            "SELECT id FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                "WHERE deck_id = ? AND user_id = ? AND id != ? AND LOWER(TRIM(front)) = LOWER(?)",
            arrayOf(deckId.toString(), userId.toString(), cardId.toString(), trimmedFront),
        ).use { cursor -> cursor.moveToFirst() }
        if (duplicate) throw IllegalArgumentException("A card with this question already exists in the deck")

        database.writableDatabase.update(
            FlashCardsDatabase.TABLE_CARDS,
            ContentValues().apply {
                put("front", trimmedFront)
                put("back", back.trim())
            },
            "id = ?",
            arrayOf(cardId.toString()),
        )
        Unit
    }

    suspend fun deleteCard(cardId: Long) = withContext(Dispatchers.IO) {
        database.writableDatabase.delete(
            FlashCardsDatabase.TABLE_CARDS,
            "id = ?",
            arrayOf(cardId.toString()),
        )
        Unit
    }

    suspend fun totalDue(userId: Long, now: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            database.readableDatabase.rawQuery(
                "SELECT COUNT(*) FROM ${FlashCardsDatabase.TABLE_CARDS} " +
                    "WHERE user_id = ? AND due_at <= ?",
                arrayOf(userId.toString(), now.toString()),
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        }

    private companion object {
        /**
         * One row per deck with the numbers shown on the deck card: total cards, cards due right
         * now, new (never reviewed) cards and the next future due date. Callers append their own
         * `WHERE`/`GROUP BY` clause so the aggregate code is defined exactly once.
         */
        val DECK_SUMMARY_SELECT = """
            SELECT d.id, d.user_id, d.title, d.description, d.color, d.created_at,
                   COUNT(c.id) AS total_cards,
                   COALESCE(SUM(CASE WHEN c.due_at <= ? THEN 1 ELSE 0 END), 0) AS due_cards,
                   COALESCE(SUM(CASE WHEN c.repetitions = 0 THEN 1 ELSE 0 END), 0) AS new_cards,
                   MIN(CASE WHEN c.due_at > ? THEN c.due_at END) AS next_due_at
            FROM decks d
            LEFT JOIN cards c ON c.deck_id = d.id
            WHERE 1 = 1
        """.trimIndent()
    }
}
