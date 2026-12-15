package com.example.flashcards.ui.deck

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flashcards.domain.FlashCard
import com.example.flashcards.ui.LocalWindowClass
import com.example.flashcards.ui.components.CardEditorDialog
import com.example.flashcards.ui.components.ConfirmDialog
import com.example.flashcards.ui.components.DeckColorDot
import com.example.flashcards.ui.components.DeckEditorDialog
import com.example.flashcards.ui.components.EmptyState
import com.example.flashcards.ui.components.InfoPill
import com.example.flashcards.ui.components.LoadingBox
import com.example.flashcards.ui.components.formatDue
import com.example.flashcards.ui.components.formatIntervalPrecise
import com.example.flashcards.ui.components.normalizeQuestion
import com.example.flashcards.ui.pagePadding

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailScreen(
    viewModel: DeckDetailViewModel,
    onBack: () -> Unit,
    onStudy: () -> Unit,
    onReviewAll: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val windowClass = LocalWindowClass.current

    var showDeckEditor by remember { mutableStateOf(false) }
    var showDeleteDeck by remember { mutableStateOf(false) }
    var showAddCard by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<FlashCard?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(state.deckDeleted) {
        if (state.deckDeleted) onBack()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.cardError) {
        val message = state.cardError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearError()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.deck?.title ?: "Deck",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showDeckEditor = true }, enabled = state.deck != null) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit deck")
                    }
                    IconButton(onClick = { showDeleteDeck = true }, enabled = state.deck != null) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete deck")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            if (state.deck != null) {
                ExtendedFloatingActionButton(
                    onClick = { showAddCard = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add card") },
                )
            }
        },
    ) { innerPadding ->
        val modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when {
            state.loading -> LoadingBox(modifier)

            state.deck == null -> EmptyState(
                icon = Icons.Rounded.Style,
                title = "Deck not found",
                message = "This deck may have been deleted.",
                modifier = modifier,
                action = { Button(onClick = onBack) { Text("Go back") } },
            )

            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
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
                    DeckHeader(
                        title = state.deck?.title.orEmpty(),
                        description = state.deck?.description.orEmpty(),
                        color = state.deck?.color ?: 0xFF6750A4,
                        totalCards = state.summary?.totalCards ?: 0,
                        dueCards = state.summary?.dueCards ?: 0,
                        newCards = state.summary?.newCards ?: 0,
                        onStudy = onStudy,
                        onReviewAll = onReviewAll,
                    )
                }

                if (state.cards.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EmptyState(
                            icon = Icons.Rounded.Style,
                            title = "This deck is empty",
                            message = "Add your first card. The front is the prompt you will see, the back is the answer you need to recall.",
                            action = {
                                Button(onClick = { showAddCard = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(Modifier.size(8.dp))
                                    Text("Add a card")
                                }
                            },
                        )
                    }
                } else {
                    items(items = state.cards, key = { it.id }) { card ->
                        CardSummaryRow(
                            card = card,
                            onClick = { editingCard = card },
                        )
                    }
                }
            }
        }
    }

    if (showDeckEditor && state.deck != null) {
        val deck = state.deck!!
        DeckEditorDialog(
            dialogTitle = "Edit deck",
            confirmLabel = "Save",
            initialTitle = deck.title,
            initialDescription = deck.description,
            initialColor = deck.color,
            onDismiss = { showDeckEditor = false },
            onConfirm = { title, description, color ->
                showDeckEditor = false
                viewModel.saveDeck(title, description, color)
            },
        )
    }

    if (showDeleteDeck && state.deck != null) {
        ConfirmDialog(
            title = "Delete deck?",
            message = "\"${state.deck?.title}\" and all of its cards and review history will be removed. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteDeck = false
                viewModel.deleteDeck()
            },
            onDismiss = { showDeleteDeck = false },
        )
    }

    if (showAddCard) {
        CardEditorDialog(
            dialogTitle = "New card",
            confirmLabel = "Add card",
            existingQuestions = state.cards.map { normalizeQuestion(it.front) }.toSet(),
            onDismiss = { showAddCard = false },
            onSave = { front, back ->
                showAddCard = false
                viewModel.addCard(front, back)
            },
        )
    }

    editingCard?.let { card ->
        CardEditorDialog(
            dialogTitle = "Edit card",
            confirmLabel = "Save",
            initialFront = card.front,
            initialBack = card.back,
            existingQuestions = state.cards
                .filter { it.id != card.id }
                .map { normalizeQuestion(it.front) }
                .toSet(),
            onDismiss = { editingCard = null },
            onSave = { front, back ->
                editingCard = null
                viewModel.updateCard(card.id, front, back)
            },
            onDelete = {
                editingCard = null
                viewModel.deleteCard(card.id)
            },
        )
    }
}

@Composable
private fun DeckHeader(
    title: String,
    description: String,
    color: Long,
    totalCards: Int,
    dueCards: Int,
    newCards: Int,
    onStudy: () -> Unit,
    onReviewAll: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DeckColorDot(color = color, size = 14.dp)
                Spacer(Modifier.size(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (description.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                MiniStat(value = totalCards.toString(), label = "Cards", modifier = Modifier.weight(1f))
                MiniStat(value = dueCards.toString(), label = "Due", modifier = Modifier.weight(1f))
                MiniStat(value = newCards.toString(), label = "New", modifier = Modifier.weight(1f))
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onStudy,
                    enabled = dueCards > 0,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (dueCards > 0) "Study $dueCards due" else "Nothing due")
                }
                OutlinedButton(
                    onClick = onReviewAll,
                    enabled = totalCards > 0,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Review all")
                }
            }
        }
    }
}

@Composable
private fun MiniStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CardSummaryRow(card: FlashCard, onClick: () -> Unit) {
    val now = System.currentTimeMillis()
    val isDue = card.schedule.dueAt <= now

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = card.front,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = card.back,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    card.schedule.repetitions == 0 -> InfoPill(text = "New", emphasized = true)
                    isDue -> InfoPill(text = "Due now", emphasized = true)
                    else -> InfoPill(text = formatDue(card.schedule.dueAt, now))
                }
                Spacer(Modifier.weight(1f))
                card.schedule.lastReviewedAt?.let { lastReviewedAt ->
                    // Derived from the actual timestamps, so it always agrees with the due
                    // countdown on the left: a 2-day interval reviewed an hour ago reads
                    // "Interval 2d" next to "in 1d 23h ...".
                    val intervalMs = card.schedule.dueAt - lastReviewedAt
                    Text(
                        text = "Interval ${formatIntervalPrecise(intervalMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
