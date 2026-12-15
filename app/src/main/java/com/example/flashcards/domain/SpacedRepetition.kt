package com.example.flashcards.domain

import kotlin.math.ceil

/**
 * SM-2 spaced repetition in the spirit of Anki's scheduler, adapted to four grades
 * ([Rating.AGAIN], [Rating.HARD], [Rating.GOOD], [Rating.EASY]):
 *
 *  - **Learning** (a card that has never been reviewed successfully) does not move the ease
 *    factor: Again repeats after ten minutes, Hard and Good graduate at 1 day, Easy at 4 days.
 *    Failing in the learning stage is not punished, so new cards cannot fall into ease hell.
 *  - **In review**, Again lapses the card back to the ten-minute relearn step with ease -0.20
 *    (never below [MIN_EASE_FACTOR]); Hard repeats the current interval unchanged; Good follows
 *    the starting sequence 1 day -> 6 days -> interval * ease, rounded up; Easy takes the Good
 *    interval with a [EASY_BONUS] bonus and ease +0.10, capped at [MAX_EASE_FACTOR].
 *  - Answering **late** boosts the next interval: interval growth is based on the actual days
 *    since the last review whenever that exceeds the scheduled interval.
 *
 * All functions are pure and time is passed in, which makes the scheduler easy to unit test.
 */
object SpacedRepetition {

    const val MIN_EASE_FACTOR = 1.3
    const val MAX_EASE_FACTOR = 3.0
    const val RELEARN_DELAY_MS = 10 * 60 * 1000L
    private const val EASY_BONUS = 1.3
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    fun review(current: Schedule, rating: Rating, now: Long): Schedule {
        val inLearning = current.repetitions == 0

        if (rating == Rating.AGAIN) {
            return current.copy(
                easeFactor = if (inLearning) {
                    current.easeFactor
                } else {
                    (current.easeFactor - 0.2).coerceAtLeast(MIN_EASE_FACTOR)
                },
                intervalDays = 0,
                repetitions = 0,
                lapses = if (inLearning) current.lapses else current.lapses + 1,
                dueAt = now + RELEARN_DELAY_MS,
                lastReviewedAt = now,
            )
        }

        val easeFactor = if (rating == Rating.EASY && !inLearning) {
            (current.easeFactor + 0.1).coerceAtMost(MAX_EASE_FACTOR)
        } else {
            current.easeFactor
        }

        val elapsedDays = current.lastReviewedAt?.let { lastReviewedAt ->
            ((now - lastReviewedAt) / DAY_MS).coerceAtLeast(0L).toInt()
        } ?: 0
        val effectiveInterval = maxOf(current.intervalDays, elapsedDays)

        val intervalDays = when (rating) {
            Rating.HARD -> if (inLearning) 1 else maxOf(1, effectiveInterval)
            Rating.GOOD -> when {
                inLearning -> 1
                current.repetitions == 1 -> 6
                else -> ceil(effectiveInterval * easeFactor).toInt()
            }

            Rating.EASY -> when {
                inLearning -> 4
                current.repetitions == 1 -> ceil(6 * EASY_BONUS).toInt()
                else -> ceil(effectiveInterval * easeFactor * EASY_BONUS).toInt()
            }

            Rating.AGAIN -> 0 // Handled above; unreachable.
        }.coerceAtLeast(1)

        return current.copy(
            easeFactor = easeFactor,
            intervalDays = intervalDays,
            repetitions = current.repetitions + 1,
            dueAt = now + intervalDays * DAY_MS,
            lastReviewedAt = now,
        )
    }

    /** Short label such as "10 min", "6 days" or "3 mo" for the interval a grade would set. */
    fun previewLabel(current: Schedule, rating: Rating, now: Long = System.currentTimeMillis()): String {
        val next = review(current, rating, now)
        return if (next.intervalDays <= 0) "10 min" else humanInterval(next.intervalDays)
    }

    fun humanInterval(days: Int): String {
        if (days <= 0) return "10 min"
        if (days == 1) return "1 day"
        if (days < 30) return "$days days"

        // Exact breakdown instead of rounding (44 days is not "1 mo").
        val years = days / 365
        val months = (days % 365) / 30
        val remainingDays = days % 30
        return buildList {
            if (years > 0) add(if (years == 1) "1 year" else "$years years")
            if (months > 0) add("$months mo")
            if (remainingDays > 0) add("$remainingDays days")
        }.joinToString(" ")
    }
}
