package com.example.flashcards.ui.decks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flashcards.domain.DeckSummary
import com.example.flashcards.ui.LocalWindowClass
import com.example.flashcards.ui.components.AppTabScaffold
import com.example.flashcards.ui.components.DeckColorDot
import com.example.flashcards.ui.components.DeckEditorDialog
import com.example.flashcards.ui.components.EmptyState
import com.example.flashcards.ui.components.InfoPill
import com.example.flashcards.ui.components.LoadingBox
import com.example.flashcards.ui.components.SectionHeader
import com.example.flashcards.ui.components.cardsLabel
import com.example.flashcards.ui.components.formatDue
import com.example.flashcards.ui.components.greeting
import com.example.flashcards.ui.navigation.MainTab
import com.example.flashcards.ui.pagePadding

@Composable
fun DecksScreen(
    viewModel: DecksViewModel,
    onOpenDeck: (Long) -> Unit,
    onStudyAll: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val windowClass = LocalWindowClass.current
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    AppTabScaffold(
        selected = MainTab.Decks,
        onSelectTab = onSelectTab,
        title = "My decks",
        actions = {
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = "Account settings")
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showCreateDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("New deck") },
            )
        },
    ) { modifier ->
        if (state.loading) {
            LoadingBox(modifier = modifier)
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                modifier = modifier,
                contentPadding = PaddingValues(
                    start = windowClass.pagePadding,
                    end = windowClass.pagePadding,
                    top = 8.dp,
                    bottom = 104.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    TodayCard(
                        displayName = state.displayName,
                        dueToday = state.dueToday,
                        reviewsToday = state.reviewsToday,
                        dailyGoal = state.dailyGoal,
                        streakDays = state.streakDays,
                        totalCards = state.totalCards,
                        onStudy = onStudyAll,
                    )
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(
                        title = "Your decks",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                if (state.decks.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Rounded.Style,
                            title = "No decks yet",
                            message = "A deck groups flashcards around one topic. Create your first one and add a few cards.",
                            action = {
                                Button(onClick = { showCreateDialog = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("Create a deck")
                                }
                            },
                        )
                    }
                } else {
                    items(items = state.decks, key = { it.deck.id }) { summary ->
                        DeckCard(summary = summary, onClick = { onOpenDeck(summary.deck.id) })
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        DeckEditorDialog(
            dialogTitle = "New deck",
            confirmLabel = "Create",
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, description, color ->
                showCreateDialog = false
                viewModel.createDeck(title, description, color)
            },
        )
    }
}

@Composable
private fun TodayCard(
    displayName: String,
    dueToday: Int,
    reviewsToday: Int,
    dailyGoal: Int,
    streakDays: Int,
    totalCards: Int,
    onStudy: () -> Unit,
) {
    val progress = if (dailyGoal <= 0) 0f else (reviewsToday.toFloat() / dailyGoal).coerceIn(0f, 1f)

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${greeting()}, ${displayName.ifBlank { "there" }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (dueToday > 0) {
                            "$dueToday ${if (dueToday == 1) "card" else "cards"} due"
                        } else {
                            "All caught up"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$reviewsToday of $dailyGoal reviews today",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = dueToday.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Text(
                            text = "due",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                drawStopIndicator = {},
            )

            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (dueToday > 0) {
                    Button(
                        onClick = onStudy,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text("Start studying")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = "Nothing due - come back later.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                if (streakDays > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(
                            text = "$streakDays day streak",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            if (totalCards == 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Add cards to a deck to start your first session.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun DeckCard(summary: DeckSummary, onClick: () -> Unit) {
    val due = summary.dueCards

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DeckColorDot(color = summary.deck.color, size = 12.dp)
                Spacer(Modifier.size(12.dp))
                Text(
                    text = summary.deck.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (due > 0) {
                    Spacer(Modifier.size(8.dp))
                    InfoPill(text = "$due due", emphasized = true)
                }
            }

            if (summary.deck.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = summary.deck.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                InfoPill(text = cardsLabel(summary.totalCards))
                if (summary.newCards > 0) {
                    Spacer(Modifier.size(8.dp))
                    InfoPill(text = "${summary.newCards} new")
                }
                Spacer(Modifier.weight(1f))
                if (due == 0 && summary.nextDueAt != null) {
                    Text(
                        text = formatDue(summary.nextDueAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
