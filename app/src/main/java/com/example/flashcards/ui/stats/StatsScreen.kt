package com.example.flashcards.ui.stats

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flashcards.data.ActivityDay
import com.example.flashcards.data.RatingCount
import com.example.flashcards.data.StudyStats
import com.example.flashcards.domain.Rating
import com.example.flashcards.ui.LocalWindowClass
import com.example.flashcards.ui.components.AppTabScaffold
import com.example.flashcards.ui.components.DetailRow
import com.example.flashcards.ui.components.EmptyState
import com.example.flashcards.ui.components.LoadingBox
import com.example.flashcards.ui.components.SectionHeader
import com.example.flashcards.ui.components.StatTile
import com.example.flashcards.ui.components.reviewsLabel
import com.example.flashcards.ui.navigation.MainTab
import com.example.flashcards.ui.pagePadding

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    onSelectTab: (MainTab) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val windowClass = LocalWindowClass.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    AppTabScaffold(
        selected = MainTab.Progress,
        onSelectTab = onSelectTab,
        title = "Progress",
    ) { modifier ->
        if (state.loading) {
            LoadingBox(modifier)
        } else {
            StatsContent(
                stats = state.stats,
                modifier = modifier,
                pagePadding = windowClass.pagePadding,
            )
        }
    }
}

@Composable
private fun StatsContent(
    stats: StudyStats,
    modifier: Modifier,
    pagePadding: androidx.compose.ui.unit.Dp,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = pagePadding,
            end = pagePadding,
            top = 8.dp,
            bottom = 32.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (stats.totalCards == 0) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Insights,
                    title = "No data yet",
                    message = "Create a deck and study a few cards. Retention, streak and activity will appear here.",
                )
            }
            return@LazyColumn
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    value = "${stats.streakDays}",
                    label = if (stats.streakDays == 1) "day streak" else "days streak",
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                StatTile(
                    value = if (stats.hasHistory) "${stats.retentionPercent}%" else "–",
                    label = "recalled (30 d)",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    value = "${stats.learnedCards}",
                    label = "cards learned",
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = "${stats.dueNow}",
                    label = "due now",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(
                        title = "Last 14 days",
                        trailing = {
                            Text(
                                text = reviewsLabel(stats.activity.sumOf { it.reviews }),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                    Spacer(Modifier.height(16.dp))
                    ActivityChart(days = stats.activity)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(title = "How you answer")
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Distribution of your grades over the last 30 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    RatingBars(counts = stats.ratingCounts)
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    SectionHeader(title = "Collection")
                    Spacer(Modifier.height(8.dp))
                    DetailRow(label = "Total cards", value = stats.totalCards.toString())
                    DetailRow(label = "Mature (21 d+)", value = stats.matureCards.toString())
                    DetailRow(label = "Reviews logged", value = stats.totalReviews.toString())
                    DetailRow(label = "Reviews today", value = stats.reviewsToday.toString())
                }
            }
        }
    }
}

@Composable
private fun ActivityChart(days: List<ActivityDay>) {
    val max = (days.maxOfOrNull { it.reviews } ?: 0).coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            days.forEach { day ->
                val barHeight = if (day.reviews == 0) {
                    4.dp
                } else {
                    (110f * day.reviews / max).dp.coerceAtLeast(10.dp)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (day.reviews > 0) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                        ),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            days.forEach { day ->
                Text(
                    text = day.date.dayOfWeek.name.take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RatingBars(counts: List<RatingCount>) {
    val max = (counts.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        counts.forEach { entry ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.rating.label,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(56.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { entry.count.toFloat() / max },
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(CircleShape),
                    color = ratingColor(entry.rating),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = entry.count.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@Composable
private fun ratingColor(rating: Rating): Color = when (rating) {
    Rating.AGAIN -> MaterialTheme.colorScheme.error
    Rating.HARD -> MaterialTheme.colorScheme.tertiary
    Rating.GOOD -> MaterialTheme.colorScheme.primary
    Rating.EASY -> MaterialTheme.colorScheme.secondary
}
