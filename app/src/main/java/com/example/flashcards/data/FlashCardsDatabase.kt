package com.example.flashcards.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The app's SQLite database. Plain [SQLiteOpenHelper] on purpose: no code generation, and the
 * schema stays easy to read.
 *
 *  - `users`   one row per account (PBKDF2 password hash + per-user salt)
 *  - `decks`   owns cards, belongs to a user
 *  - `cards`   the flashcards plus their SM-2 scheduling state
 *  - `reviews` an append-only log of every answer, used for the statistics screen
 *
 * Deletes cascade, so removing a user removes all of their data.
 */
class FlashCardsDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    init {
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        listOf(
            CREATE_USERS,
            CREATE_DECKS,
            CREATE_CARDS,
            CREATE_REVIEWS,
            CREATE_DECKS_USER_INDEX,
            CREATE_CARDS_DECK_INDEX,
            CREATE_CARDS_DUE_INDEX,
            CREATE_REVIEWS_USER_INDEX,
        ).forEach(db::execSQL)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the first release; future migrations go here.
    }

    companion object {
        const val DATABASE_NAME = "flashcards.db"
        const val DATABASE_VERSION = 1

        const val TABLE_USERS = "users"
        const val TABLE_DECKS = "decks"
        const val TABLE_CARDS = "cards"
        const val TABLE_REVIEWS = "reviews"

        /** Column list used whenever a [com.example.flashcards.domain.FlashCard] is loaded. */
        const val CARD_COLUMNS =
            "id, deck_id, front, back, ease_factor, interval_days, repetitions, lapses, " +
                "due_at, last_reviewed_at, created_at"

        private const val CREATE_USERS = """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                display_name TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                salt TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """

        private const val CREATE_DECKS = """
            CREATE TABLE decks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                color INTEGER NOT NULL,
                created_at INTEGER NOT NULL
            )
        """

        private const val CREATE_CARDS = """
            CREATE TABLE cards (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                deck_id INTEGER NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
                user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                front TEXT NOT NULL,
                back TEXT NOT NULL,
                ease_factor REAL NOT NULL DEFAULT 2.5,
                interval_days INTEGER NOT NULL DEFAULT 0,
                repetitions INTEGER NOT NULL DEFAULT 0,
                lapses INTEGER NOT NULL DEFAULT 0,
                due_at INTEGER NOT NULL,
                last_reviewed_at INTEGER,
                created_at INTEGER NOT NULL
            )
        """

        private const val CREATE_REVIEWS = """
            CREATE TABLE reviews (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                card_id INTEGER NOT NULL REFERENCES cards(id) ON DELETE CASCADE,
                user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                deck_id INTEGER NOT NULL,
                rating INTEGER NOT NULL,
                reviewed_at INTEGER NOT NULL,
                previous_interval INTEGER NOT NULL DEFAULT 0,
                new_interval INTEGER NOT NULL DEFAULT 0
            )
        """

        private const val CREATE_DECKS_USER_INDEX = "CREATE INDEX idx_decks_user ON decks(user_id)"
        private const val CREATE_CARDS_DECK_INDEX = "CREATE INDEX idx_cards_deck ON cards(deck_id)"
        private const val CREATE_CARDS_DUE_INDEX = "CREATE INDEX idx_cards_due ON cards(user_id, due_at)"
        private const val CREATE_REVIEWS_USER_INDEX =
            "CREATE INDEX idx_reviews_user_time ON reviews(user_id, reviewed_at)"
    }
}
