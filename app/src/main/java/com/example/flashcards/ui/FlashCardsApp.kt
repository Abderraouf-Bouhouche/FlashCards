package com.example.flashcards.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.flashcards.AppContainer
import com.example.flashcards.domain.ALL_DECKS_ID
import com.example.flashcards.ui.auth.AuthScreen
import com.example.flashcards.ui.auth.AuthViewModel
import com.example.flashcards.ui.deck.DeckDetailScreen
import com.example.flashcards.ui.deck.DeckDetailViewModel
import com.example.flashcards.ui.decks.DecksScreen
import com.example.flashcards.ui.decks.DecksViewModel
import com.example.flashcards.ui.navigation.MainTab
import com.example.flashcards.ui.navigation.Routes
import com.example.flashcards.ui.settings.SettingsScreen
import com.example.flashcards.ui.settings.SettingsViewModel
import com.example.flashcards.ui.stats.StatsScreen
import com.example.flashcards.ui.stats.StatsViewModel
import com.example.flashcards.ui.study.StudyScreen
import com.example.flashcards.ui.study.StudyViewModel

/**
 * Root of the app: computes the window size class once and hands it to every screen through
 * [LocalWindowClass], then hosts all destinations.
 */
@Composable
fun FlashCardsApp(container: AppContainer) {
    val navController = rememberNavController()
    val sessionManager = container.sessionManager

    val startDestination = remember {
        if (sessionManager.isSignedIn) Routes.DECKS else Routes.AUTH
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val signOut: () -> Unit = {
        navController.navigate(Routes.AUTH) {
            popUpTo(Routes.DECKS) { inclusive = true }
            launchSingleTop = true
        }
    }

    val selectTab: (MainTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(Routes.DECKS) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowClass = windowClassFor(maxWidth)
        CompositionLocalProvider(LocalWindowClass provides windowClass) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(Routes.AUTH) {
                    val viewModel: AuthViewModel = viewModel(factory = AuthViewModel.Factory)
                    AuthScreen(
                        viewModel = viewModel,
                        onSignedIn = {
                            navController.navigate(Routes.DECKS) {
                                popUpTo(Routes.AUTH) { inclusive = true }
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable(Routes.DECKS) {
                    val userId = container.sessionManager.userId
                    if (userId == null) {
                        LaunchedEffect(Unit) { signOut() }
                        return@composable
                    }

                    val viewModel: DecksViewModel = viewModel(
                        factory = DecksViewModel.factory(userId),
                    )
                    DecksScreen(
                        viewModel = viewModel,
                        onOpenDeck = { deckId -> navController.navigate(Routes.deck(deckId)) },
                        onStudyAll = { navController.navigate(Routes.study(ALL_DECKS_ID)) },
                        onOpenSettings = { selectTab(MainTab.Settings) },
                        onSelectTab = selectTab,
                    )
                }

                composable(Routes.STATS) {
                    val userId = container.sessionManager.userId ?: return@composable
                    val viewModel: StatsViewModel = viewModel(
                        factory = StatsViewModel.factory(userId),
                    )
                    StatsScreen(viewModel = viewModel, onSelectTab = selectTab)
                }

                composable(Routes.SETTINGS) {
                    val userId = container.sessionManager.userId ?: return@composable
                    val viewModel: SettingsViewModel = viewModel(
                        factory = SettingsViewModel.factory(userId),
                    )
                    SettingsScreen(
                        viewModel = viewModel,
                        onSignedOut = signOut,
                        onSelectTab = selectTab,
                    )
                }

                composable(
                    route = Routes.DECK_PATTERN,
                    arguments = listOf(
                        navArgument(Routes.ARG_DECK_ID) { type = NavType.LongType },
                    ),
                ) { entry ->
                    val userId = container.sessionManager.userId ?: return@composable
                    val deckId = entry.arguments?.getLong(Routes.ARG_DECK_ID) ?: return@composable

                    val viewModel: DeckDetailViewModel = viewModel(
                        factory = DeckDetailViewModel.factory(deckId, userId),
                    )
                    DeckDetailScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onStudy = { navController.navigate(Routes.study(deckId)) },
                        onReviewAll = { navController.navigate(Routes.study(deckId, all = true)) },
                    )
                }

                composable(
                    route = "${Routes.STUDY_PATTERN}?all={all}",
                    arguments = listOf(
                        navArgument(Routes.ARG_DECK_ID) { type = NavType.LongType },
                        navArgument("all") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                    ),
                ) { entry ->
                    val userId = container.sessionManager.userId ?: return@composable
                    val deckId = entry.arguments?.getLong(Routes.ARG_DECK_ID) ?: ALL_DECKS_ID
                    val all = entry.arguments?.getBoolean("all") ?: false

                    val viewModel: StudyViewModel = viewModel(
                        factory = StudyViewModel.factory(userId, deckId, all),
                    )
                    StudyScreen(
                        viewModel = viewModel,
                        onClose = {
                            if (!navController.popBackStack()) {
                                navController.navigate(Routes.DECKS) {
                                    popUpTo(Routes.AUTH) { inclusive = true }
                                }
                            }
                        },
                        onAddCards = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
