package com.example.flashcards.ui.components

import java.time.LocalTime
import java.util.Locale

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
private const val DAY_MS = 24 * HOUR_MS

/**
 * Precise, compact duration without rounding up or truncating away whole units,
 * e.g. "2d 22h 35m", "5h 12m", "45s". Zero units are skipped ("1d 35m", not "1d 0h 35m")
 * and at most the three largest units are shown.
 */
fun formatIntervalPrecise(millis: Long): String {
    if (millis <= 0) return "0s"

    val totalSeconds = millis / 1000
    val days = (totalSeconds / 86_400).toInt()
    val hours = ((totalSeconds % 86_400) / 3_600).toInt()
    val minutes = ((totalSeconds % 3_600) / 60).toInt()
    val seconds = (totalSeconds % 60).toInt()

    val parts = mutableListOf<String>()
    if (days >= 30) {
        // Keep months exact (30d each) instead of rounding 44 days to "1 mo".
        parts += "${days / 30}mo"
        if (days % 30 != 0) parts += "${days % 30}d"
    } else if (days > 0) {
        parts += "${days}d"
    }
    if (hours > 0) parts += "${hours}h"
    if (minutes > 0) parts += "${minutes}m"
    // Seconds are only shown for sub-minute durations; a ticking ":27s" on a
    // "21h 24m" label is noise, not precision.
    if (parts.isEmpty() && seconds > 0) parts += "${seconds}s"
    if (parts.isEmpty()) return "0s"

    return parts.take(3).joinToString(" ")
}

/** Human friendly "when is this due" label, e.g. "Due now", "in 5h 12m" or "in 2d 22h 35m". */
fun formatDue(dueAt: Long, now: Long = System.currentTimeMillis()): String {
    val diff = dueAt - now
    return when {
        diff <= 0 -> "Due now"
        diff < 1_000 -> "< 1s"
        else -> "in ${formatIntervalPrecise(diff)}"
    }
}

/** "2 min 15 s" style duration for the end of a study session. */
fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes >= 60 -> "${minutes / 60} h ${minutes % 60} min"
        minutes > 0 -> "$minutes min ${seconds} s"
        else -> "$seconds s"
    }
}

/** 19:5 -> "7:05 PM" */
fun formatClock(hour: Int, minute: Int): String {
    val normalizedHour = if (hour % 12 == 0) 12 else hour % 12
    val suffix = if (hour < 12) "AM" else "PM"
    return String.format(Locale.getDefault(), "%d:%02d %s", normalizedHour, minute, suffix)
}

fun greeting(now: LocalTime = LocalTime.now()): String = when (now.hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

/** "1 card" / "12 cards" - keeps the copy tidy without a dozen string resources. */
fun cardsLabel(count: Int): String = if (count == 1) "1 card" else "$count cards"

fun reviewsLabel(count: Int): String = if (count == 1) "1 review" else "$count reviews"
