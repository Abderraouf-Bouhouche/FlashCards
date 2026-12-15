package com.example.flashcards.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.ui.graphics.vector.ImageVector

/** The three top level destinations of the app (bottom bar on phones, rail on tablets). */
enum class MainTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    Decks(Routes.DECKS, "Decks", Icons.Outlined.Style, Icons.Rounded.Style),
    Progress(Routes.STATS, "Progress", Icons.Outlined.Insights, Icons.Rounded.Insights),
    Settings(Routes.SETTINGS, "Settings", Icons.Outlined.Settings, Icons.Rounded.Settings),
}

object Routes {
    const val AUTH = "auth"
    const val DECKS = "decks"
    const val STATS = "stats"
    const val SETTINGS = "settings"

    const val DECK_PATTERN = "deck/{deckId}"
    const val STUDY_PATTERN = "study/{deckId}"

    const val ARG_DECK_ID = "deckId"

    fun deck(deckId: Long): String = "deck/$deckId"

    fun study(deckId: Long, all: Boolean = false): String = "study/$deckId?all=$all"
}
