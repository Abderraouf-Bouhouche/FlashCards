package com.example.flashcards.data

import com.example.flashcards.domain.Rating
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ActivityDay(val date: LocalDate, val reviews: Int)

data class RatingCount(val rating: Rating, val count: Int)

data class StudyStats(
    val totalCards: Int = 0,
    val dueNow: Int = 0,
    val learnedCards: Int = 0,
    val matureCards: Int = 0,
    val totalReviews: Int = 0,
    val reviewsToday: Int = 0,
    val retentionPercent: Int = 0,
    val streakDays: Int = 0,
    val activity: List<ActivityDay> = emptyList(),
    val ratingCounts: List<RatingCount> = emptyList(),
) {
    val hasHistory: Boolean get() = totalReviews > 0
}

/**
 * Aggregates the review log into the numbers shown on the statistics screen: retention, streak,
 * a two week activity chart and the distribution of the four answers.
 */
class StatsRepository(private val database: FlashCardsDatabase) {

    suspend fun overview(userId: Long, days: Int = 14): StudyStats = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        var totalCards = 0
        var dueNow = 0
        var learnedCards = 0
        var matureCards = 0
        database.readableDatabase.rawQuery(
            """
            SELECT COUNT(*) AS total,
                   COALESCE(SUM(CASE WHEN repetitions > 0 THEN 1 ELSE 0 END), 0) AS learned,
                   COALESCE(SUM(CASE WHEN interval_days >= 21 THEN 1 ELSE 0 END), 0) AS mature,
                   COALESCE(SUM(CASE WHEN due_at <= ? THEN 1 ELSE 0 END), 0) AS due_now
            FROM ${FlashCardsDatabase.TABLE_CARDS}
            WHERE user_id = ?
            """.trimIndent(),
            arrayOf(now.toString(), userId.toString()),
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                totalCards = cursor.getInt(0)
                learnedCards = cursor.getInt(1)
                matureCards = cursor.getInt(2)
                dueNow = cursor.getInt(3)
            }
        }

        val totalReviews = database.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${FlashCardsDatabase.TABLE_REVIEWS} WHERE user_id = ?",
            arrayOf(userId.toString()),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }

        val reviewsByDay = HashMap<LocalDate, Int>()
        val ratingsByQuality = IntArray(6)
        val thirtyDaysAgo = now - 30L * DAY_MS
        var reviewsToday = 0

        database.readableDatabase.rawQuery(
            "SELECT reviewed_at, rating FROM ${FlashCardsDatabase.TABLE_REVIEWS} " +
                "WHERE user_id = ? AND reviewed_at >= ?",
            arrayOf(userId.toString(), (now - HISTORY_WINDOW_DAYS * DAY_MS).toString()),
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val at = cursor.getLong(0)
                val quality = cursor.getInt(1)
                val date = Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
                reviewsByDay[date] = (reviewsByDay[date] ?: 0) + 1
                if (at >= thirtyDaysAgo) ratingsByQuality[quality.coerceIn(0, 5)] += 1
                if (date == today) reviewsToday += 1
            }
        }

        val activity = (0 until days).map { offset ->
            val date = today.minusDays((days - 1 - offset).toLong())
            ActivityDay(date, reviewsByDay[date] ?: 0)
        }

        val recentReviews = ratingsByQuality.sum()
        val recalled = (3..5).sumOf { ratingsByQuality[it] }
        val retention = if (recentReviews == 0) 0 else
            (recalled * 100.0 / recentReviews).toInt()

        StudyStats(
            totalCards = totalCards,
            dueNow = dueNow,
            learnedCards = learnedCards,
            matureCards = matureCards,
            totalReviews = totalReviews,
            reviewsToday = reviewsToday,
            retentionPercent = retention,
            streakDays = streak(reviewsByDay.keys, today),
            activity = activity,
            ratingCounts = Rating.entries.map { RatingCount(it, ratingsByQuality[it.quality]) },
        )
    }

    /** Consecutive days with at least one review, counting back from today (or yesterday). */
    private fun streak(reviewedDays: Set<LocalDate>, today: LocalDate): Int {
        if (reviewedDays.isEmpty()) return 0
        var cursor = if (today in reviewedDays) today else today.minusDays(1)
        var streak = 0
        while (cursor in reviewedDays) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
        const val HISTORY_WINDOW_DAYS = 400L
    }
}
