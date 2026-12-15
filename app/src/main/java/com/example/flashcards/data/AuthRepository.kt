package com.example.flashcards.data

import android.content.ContentValues
import android.database.Cursor
import com.example.flashcards.domain.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

sealed interface AuthResult {
    data class Success(val user: User) : AuthResult
    data class Failure(val message: String) : AuthResult
}

/**
 * Account creation and sign in. Passwords are validated in the ViewModel, hashed with
 * [PasswordHasher] here, and every query is scoped by `user_id` so accounts never see
 * each other's flashcards.
 */
class AuthRepository(private val database: FlashCardsDatabase) {

    suspend fun signUp(displayName: String, email: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedEmail = email.trim().lowercase(Locale.ROOT)
            val name = displayName.trim()

            if (emailExists(normalizedEmail)) {
                return@withContext AuthResult.Failure("An account with this email already exists.")
            }

            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(password, salt)
            val now = System.currentTimeMillis()
            val values = ContentValues().apply {
                put("email", normalizedEmail)
                put("display_name", name)
                put("password_hash", hash)
                put("salt", salt)
                put("created_at", now)
            }

            val id = runCatching {
                database.writableDatabase.insertOrThrow(FlashCardsDatabase.TABLE_USERS, null, values)
            }.getOrElse {
                return@withContext AuthResult.Failure("Could not create the account. Please try again.")
            }

            AuthResult.Success(User(id, normalizedEmail, name, now))
        }

    suspend fun signIn(email: String, password: String): AuthResult =
        withContext(Dispatchers.IO) {
            val normalizedEmail = email.trim().lowercase(Locale.ROOT)
            val row = database.readableDatabase.rawQuery(
                "SELECT id, email, display_name, password_hash, salt, created_at " +
                    "FROM ${FlashCardsDatabase.TABLE_USERS} WHERE email = ?",
                arrayOf(normalizedEmail),
            ).use { cursor ->
                if (!cursor.moveToFirst()) null else {
                    AuthRow(
                        user = User(
                            id = cursor.long("id"),
                            email = cursor.text("email"),
                            displayName = cursor.text("display_name"),
                            createdAt = cursor.long("created_at"),
                        ),
                        hash = cursor.text("password_hash"),
                        salt = cursor.text("salt"),
                    )
                }
            }

            when {
                row == null -> AuthResult.Failure("No account found for this email.")
                !PasswordHasher.verify(password, row.salt, row.hash) ->
                    AuthResult.Failure("Incorrect password. Please try again.")
                else -> AuthResult.Success(row.user)
            }
        }

    suspend fun user(userId: Long): User? = withContext(Dispatchers.IO) {
        database.readableDatabase.rawQuery(
            "SELECT id, email, display_name, created_at FROM ${FlashCardsDatabase.TABLE_USERS} WHERE id = ?",
            arrayOf(userId.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) return@use null
            User(
                id = cursor.long("id"),
                email = cursor.text("email"),
                displayName = cursor.text("display_name"),
                createdAt = cursor.long("created_at"),
            )
        }
    }

    suspend fun updateDisplayName(userId: Long, displayName: String) = withContext(Dispatchers.IO) {
        database.writableDatabase.update(
            FlashCardsDatabase.TABLE_USERS,
            ContentValues().apply { put("display_name", displayName.trim()) },
            "id = ?",
            arrayOf(userId.toString()),
        )
        Unit
    }

    /** Removes the account; decks, cards and review history cascade with it. */
    suspend fun deleteAccount(userId: Long) = withContext(Dispatchers.IO) {
        database.writableDatabase.delete(
            FlashCardsDatabase.TABLE_USERS,
            "id = ?",
            arrayOf(userId.toString()),
        )
        Unit
    }

    private fun emailExists(email: String): Boolean =
        database.readableDatabase.rawQuery(
            "SELECT 1 FROM ${FlashCardsDatabase.TABLE_USERS} WHERE email = ? LIMIT 1",
            arrayOf(email),
        ).use(Cursor::moveToFirst)

    private class AuthRow(val user: User, val hash: String, val salt: String)
}
