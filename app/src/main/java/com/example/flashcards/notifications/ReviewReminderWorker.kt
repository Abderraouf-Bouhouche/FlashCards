package com.example.flashcards.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.flashcards.FlashCardsApplication
import java.time.Instant
import java.time.ZoneId

/**
 * Background check that turns "you have cards due" into an actual notification.
 *
 * The worker runs periodically (once an hour) and only posts a single reminder per day, inside a
 * three hour window around the time the user picked in Settings. Keeping the decision here rather
 * than in an exact-time alarm means the system can batch the work without ever missing the day.
 */
class ReviewReminderWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as? FlashCardsApplication)?.container
            ?: return Result.success()

        val session = container.sessionManager
        if (!session.notificationsEnabled) return Result.success()
        if (!Notifications.canPost(applicationContext)) return Result.success()

        val userId = session.lastUserId ?: return Result.success()
        val now = System.currentTimeMillis()
        val nowZoned = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault())

        if (!insideReminderWindow(nowZoned.hour, session.reminderHour)) return Result.success()

        val todayKey = nowZoned.toLocalDate().toString()
        if (session.lastNotifiedDay == todayKey) return Result.success()

        val dueCards = container.studyRepository.dueCount(userId, now)
        if (dueCards <= 0) return Result.success()

        Notifications.showDueReminder(applicationContext, dueCards)
        session.lastNotifiedDay = todayKey
        return Result.success()
    }

    /** True for the reminder hour and the two hours after it, tolerating WorkManager delays. */
    private fun insideReminderWindow(nowHour: Int, reminderHour: Int): Boolean {
        val hoursSinceReminder = (nowHour - reminderHour + HOURS_PER_DAY) % HOURS_PER_DAY
        return hoursSinceReminder <= WINDOW_HOURS
    }

    private companion object {
        const val HOURS_PER_DAY = 24
        const val WINDOW_HOURS = 2
    }
}
