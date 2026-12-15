package com.example.flashcards.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window size buckets from the Material 3 adaptive guidance, computed from the available width.
 * Screens read [LocalWindowClass] to switch between a bottom bar and a navigation rail, to cap the
 * width of long text and to pick how many columns a grid may use.
 */
enum class WindowClass { Compact, Medium, Expanded }

val LocalWindowClass = staticCompositionLocalOf { WindowClass.Compact }

fun windowClassFor(width: Dp): WindowClass = when {
    width >= 840.dp -> WindowClass.Expanded
    width >= 600.dp -> WindowClass.Medium
    else -> WindowClass.Compact
}

/** Horizontal page padding, scaled with the window so content never feels cramped on tablets. */
val WindowClass.pagePadding: Dp
    get() = when (this) {
        WindowClass.Compact -> 20.dp
        WindowClass.Medium -> 28.dp
        WindowClass.Expanded -> 40.dp
    }

/** How wide a column of text/cards should get before it becomes tiring to read. */
val WindowClass.maxContentWidth: Dp
    get() = when (this) {
        WindowClass.Compact -> Dp.Unspecified
        WindowClass.Medium -> 760.dp
        WindowClass.Expanded -> 980.dp
    }
