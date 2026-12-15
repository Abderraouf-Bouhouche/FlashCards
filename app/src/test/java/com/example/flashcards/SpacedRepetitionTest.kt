package com.example.flashcards

import com.example.flashcards.domain.Rating
import com.example.flashcards.domain.Schedule
import com.example.flashcards.domain.SpacedRepetition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionTest {

    private val now = 1_700_000_000_000L
    private val fresh = Schedule(
        easeFactor = 2.5,
        intervalDays = 0,
        repetitions = 0,
        lapses = 0,
        dueAt = now,
        lastReviewedAt = null,
    )

    @Test
    fun `again resets the card into the ten minute relearn step`() {
        val next = SpacedRepetition.review(
            fresh.copy(intervalDays = 6, repetitions = 2),
            Rating.AGAIN,
            now,
        )

        assertEquals(0, next.intervalDays)
        assertEquals(0, next.repetitions)
        assertEquals(1, next.lapses)
        assertEquals(now + SpacedRepetition.RELEARN_DELAY_MS, next.dueAt)
        assertEquals(2.3, next.easeFactor, 0.0001)
    }

    @Test
    fun `good on a new card schedules it for tomorrow`() {
        val next = SpacedRepetition.review(fresh, Rating.GOOD, now)

        assertEquals(1, next.intervalDays)
        assertEquals(1, next.repetitions)
        assertEquals(2.5, next.easeFactor, 0.0001)
        assertEquals(now + DAY_MS, next.dueAt)
    }

    @Test
    fun `hard is shorter than good which is shorter than easy`() {
        val hard = SpacedRepetition.review(fresh, Rating.HARD, now).intervalDays
        val good = SpacedRepetition.review(fresh, Rating.GOOD, now).intervalDays
        val easy = SpacedRepetition.review(fresh, Rating.EASY, now).intervalDays

        assertTrue(hard <= good)
        assertTrue(good < easy)
    }

    @Test
    fun `a third good review multiplies the interval by the ease factor`() {
        val reviewed = fresh.copy(intervalDays = 6, repetitions = 2, dueAt = now - 1)

        val next = SpacedRepetition.review(reviewed, Rating.GOOD, now)

        assertEquals(15, next.intervalDays)
        assertEquals(3, next.repetitions)
    }

    @Test
    fun `failing a new card does not punish its ease`() {
        val failed = SpacedRepetition.review(fresh, Rating.AGAIN, now)
        val easy = SpacedRepetition.review(fresh, Rating.EASY, now)

        assertEquals(2.5, failed.easeFactor, 0.0001)
        assertEquals(0, failed.lapses)
        assertEquals(0, failed.repetitions)
        assertEquals(now + SpacedRepetition.RELEARN_DELAY_MS, failed.dueAt)
        assertEquals(2.5, easy.easeFactor, 0.0001)
        assertEquals(4, easy.intervalDays)
    }

    @Test
    fun `ease factor never drops below the minimum on a lapse`() {
        val struggling = fresh.copy(easeFactor = 1.4, intervalDays = 6, repetitions = 2)

        val next = SpacedRepetition.review(struggling, Rating.AGAIN, now)

        assertEquals(SpacedRepetition.MIN_EASE_FACTOR, next.easeFactor, 0.0001)
        assertEquals(1, next.lapses)
    }

    @Test
    fun `hard repeats the current interval in review`() {
        val card = fresh.copy(
            intervalDays = 10,
            repetitions = 3,
            lastReviewedAt = now - 10 * DAY_MS,
            dueAt = now,
        )

        val next = SpacedRepetition.review(card, Rating.HARD, now)

        assertEquals(10, next.intervalDays)
        assertEquals(2.5, next.easeFactor, 0.0001)
        assertEquals(4, next.repetitions)
    }

    @Test
    fun `good growth is rounded up`() {
        val card = fresh.copy(
            easeFactor = 1.3,
            intervalDays = 7,
            repetitions = 2,
            lastReviewedAt = now - 7 * DAY_MS,
            dueAt = now,
        )

        val next = SpacedRepetition.review(card, Rating.GOOD, now)

        assertEquals(10, next.intervalDays)
    }

    @Test
    fun `easy adds a bonus and caps the ease factor`() {
        val card = fresh.copy(
            easeFactor = 2.95,
            intervalDays = 10,
            repetitions = 2,
            lastReviewedAt = now - 10 * DAY_MS,
            dueAt = now,
        )

        val next = SpacedRepetition.review(card, Rating.EASY, now)

        assertEquals(SpacedRepetition.MAX_EASE_FACTOR, next.easeFactor, 0.0001)
        assertEquals(39, next.intervalDays)
    }

    @Test
    fun `answering late boosts the next interval`() {
        val card = fresh.copy(
            intervalDays = 6,
            repetitions = 2,
            lastReviewedAt = now - 10 * DAY_MS,
            dueAt = now - 4 * DAY_MS,
        )

        val next = SpacedRepetition.review(card, Rating.GOOD, now)

        assertEquals(25, next.intervalDays)
    }

    @Test
    fun `preview labels are human readable`() {
        assertEquals("10 min", SpacedRepetition.previewLabel(fresh, Rating.AGAIN, now))
        assertEquals("1 day", SpacedRepetition.previewLabel(fresh, Rating.GOOD, now))
        assertEquals("1 day", SpacedRepetition.humanInterval(1))
        assertEquals("12 days", SpacedRepetition.humanInterval(12))
        assertEquals("2 mo", SpacedRepetition.humanInterval(60))
    }

    @Test
    fun `long intervals are broken down exactly instead of rounded`() {
        assertEquals("1 mo 14 days", SpacedRepetition.humanInterval(44))
        assertEquals("1 year 1 mo 10 days", SpacedRepetition.humanInterval(400))
    }

    private companion object {
        const val DAY_MS = 24 * 60 * 60 * 1000L
    }
}
