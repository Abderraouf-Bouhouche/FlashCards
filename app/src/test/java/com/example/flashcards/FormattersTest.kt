package com.example.flashcards

import com.example.flashcards.ui.components.formatDue
import com.example.flashcards.ui.components.formatIntervalPrecise
import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    private val now = 1_700_000_000_000L
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour

    @Test
    fun `due labels keep days hours and minutes instead of rounding`() {
        assertEquals("in 2d 22h 35m", formatDue(now + 2 * day + 22 * hour + 35 * minute, now))
        assertEquals("in 1d 23h", formatDue(now + 1 * day + 23 * hour, now))
        assertEquals("in 1h 30m", formatDue(now + 90 * minute, now))
        assertEquals("in 45s", formatDue(now + 45_000L, now))
        assertEquals("in 1mo 14d", formatDue(now + 44 * day, now))
    }

    @Test
    fun `due labels handle due and overdue cards`() {
        assertEquals("Due now", formatDue(now, now))
        assertEquals("Due now", formatDue(now - day, now))
    }

    @Test
    fun `interval labels are exact and skip zero units`() {
        assertEquals("10m", formatIntervalPrecise(10 * minute))
        assertEquals("2d", formatIntervalPrecise(2 * day))
        assertEquals("1d 35m", formatIntervalPrecise(day + 35 * minute))
        assertEquals("1mo 14d", formatIntervalPrecise(44 * day))
    }
}
