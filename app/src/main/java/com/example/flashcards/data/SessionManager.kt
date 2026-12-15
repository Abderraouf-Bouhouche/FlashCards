package com.example.flashcards.data

import android.content.Context
import com.example.flashcards.domain.User

/**
 * Tiny persistent store for the signed in user and the reminder preferences.
 *
 * The session (id + display name + email) is what keeps the user signed in across launches.
 * `lastUserId` survives a sign out so the reminder worker still knows whose due cards to count.
 */
class SessionManager(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("flashcards_session", Context.MODE_PRIVATE)

    val userId: Long? get() = prefs.getLong(KEY_USER_ID, NO_USER).takeIf { it != NO_USER }
    val displayName: String? get() = prefs.getString(KEY_DISPLAY_NAME, null)
    val email: String? get() = prefs.getString(KEY_EMAIL, null)
    val isSignedIn: Boolean get() = userId != null

    /** Id of the most recently signed in account, used by the reminder worker. */
    val lastUserId: Long?
        get() = prefs.getLong(KEY_LAST_USER_ID, NO_USER).takeIf { it != NO_USER }

    fun signIn(user: User) {
        prefs.edit()
            .putLong(KEY_USER_ID, user.id)
            .putLong(KEY_LAST_USER_ID, user.id)
            .putString(KEY_DISPLAY_NAME, user.displayName)
            .putString(KEY_EMAIL, user.email)
            .apply()
    }

    fun updateProfile(displayName: String, email: String) {
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_EMAIL, email)
            .apply()
    }

    fun signOut() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_DISPLAY_NAME)
            .remove(KEY_EMAIL)
            .apply()
    }

    var notificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_NOTIFICATIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_NOTIFICATIONS, value).apply()

    /** Hour of day (0..23) at which the daily "cards are due" reminder is allowed to fire. */
    var reminderHour: Int
        get() = prefs.getInt(KEY_REMINDER_HOUR, DEFAULT_HOUR)
        set(value) = prefs.edit().putInt(KEY_REMINDER_HOUR, value).apply()

    var reminderMinute: Int
        get() = prefs.getInt(KEY_REMINDER_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_REMINDER_MINUTE, value).apply()

    /** ISO date (yyyy-MM-dd) of the last reminder, so we notify at most once a day. */
    var lastNotifiedDay: String?
        get() = prefs.getString(KEY_LAST_NOTIFIED, null)
        set(value) = prefs.edit().putString(KEY_LAST_NOTIFIED, value).apply()

    fun dailyGoal(userId: Long): Int = prefs.getInt(goalKey(userId), DEFAULT_DAILY_GOAL)

    fun setDailyGoal(userId: Long, goal: Int) {
        prefs.edit().putInt(goalKey(userId), goal.coerceIn(MIN_DAILY_GOAL, MAX_DAILY_GOAL)).apply()
    }

    private fun goalKey(userId: Long) = "daily_goal_$userId"

    companion object {
        private const val NO_USER = -1L
        private const val KEY_USER_ID = "user_id"
        private const val KEY_LAST_USER_ID = "last_user_id"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_NOTIFICATIONS = "notifications_enabled"
        private const val KEY_REMINDER_HOUR = "reminder_hour"
        private const val KEY_REMINDER_MINUTE = "reminder_minute"
        private const val KEY_LAST_NOTIFIED = "last_notified_day"

        const val DEFAULT_HOUR = 19
        const val DEFAULT_DAILY_GOAL = 20
        const val MIN_DAILY_GOAL = 5
        const val MAX_DAILY_GOAL = 100
    }
}
