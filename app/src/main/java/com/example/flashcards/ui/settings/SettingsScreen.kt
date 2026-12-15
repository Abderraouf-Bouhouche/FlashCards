package com.example.flashcards.ui.settings

import android.Manifest
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.flashcards.data.SessionManager
import com.example.flashcards.notifications.Notifications
import com.example.flashcards.ui.LocalWindowClass
import com.example.flashcards.ui.components.AppTabScaffold
import com.example.flashcards.ui.components.DetailRow
import com.example.flashcards.ui.components.NameEditorDialog
import com.example.flashcards.ui.components.SectionHeader
import com.example.flashcards.ui.components.formatClock
import com.example.flashcards.ui.navigation.MainTab
import com.example.flashcards.ui.pagePadding
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onSignedOut: () -> Unit,
    onSelectTab: (MainTab) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val windowClass = LocalWindowClass.current

    var showNameDialog by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var pendingTestNotification by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.setNotifications(granted)
        if (granted && pendingTestNotification) {
            Notifications.showTest(context)
        }
        pendingTestNotification = false
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(state.signedOut) {
        if (state.signedOut) onSignedOut()
    }

    AppTabScaffold(
        selected = MainTab.Settings,
        onSelectTab = onSelectTab,
        title = "Settings",
    ) { modifier ->
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(
                start = windowClass.pagePadding,
                end = windowClass.pagePadding,
                top = 8.dp,
                bottom = 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                AccountCard(
                    displayName = state.displayName,
                    email = state.email,
                    onEditName = { showNameDialog = true },
                )
            }

            item {
                SettingsCard(title = "Study") {
                    var goal by remember(state.dailyGoal) {
                        mutableFloatStateOf(state.dailyGoal.toFloat())
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily goal",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "${goal.roundToInt()} reviews per day",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Slider(
                        value = goal,
                        onValueChange = { goal = it },
                        valueRange = SessionManager.MIN_DAILY_GOAL.toFloat()..SessionManager.MAX_DAILY_GOAL.toFloat(),
                        steps = 18,
                        onValueChangeFinished = { viewModel.setDailyGoal(goal.roundToInt()) },
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                TimePickerDialog(
                                    context,
                                    { _, hour, minute -> viewModel.setReminder(hour, minute) },
                                    state.reminderHour,
                                    state.reminderMinute,
                                    true,
                                ).show()
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.size(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Daily reminder",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = if (state.notificationsEnabled) {
                                    "Every day at ${formatClock(state.reminderHour, state.reminderMinute)}"
                                } else {
                                    "Notifications are turned off"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Notifications",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = "A nudge when cards are due.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = { enabled ->
                                val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS,
                                    ) != PackageManager.PERMISSION_GRANTED

                                if (enabled && needsPermission) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.setNotifications(enabled)
                                }
                            },
                        )
                    }

                    if (state.notificationsEnabled) {
                        TextButton(
                            onClick = {
                                val needsPermission =
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) != PackageManager.PERMISSION_GRANTED
                                if (needsPermission) {
                                    pendingTestNotification = true
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    Notifications.showTest(context)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(8.dp))
                            Text("Send a test notification")
                        }
                    }
                }
            }

            item {
                SettingsCard(title = "Storage") {
                    DetailRow(label = "Decks", value = state.deckCount.toString())
                    DetailRow(label = "Cards", value = state.totalCards.toString())
                }
            }

            item {
                OutlinedButton(
                    onClick = viewModel::signOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text("Sign out")
                }
            }

            item {
                TextButton(
                    onClick = { showDeleteAccount = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Delete account and data",
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }

    if (showNameDialog) {
        NameEditorDialog(
            initialName = state.displayName,
            onDismiss = { showNameDialog = false },
            onSave = { name ->
                showNameDialog = false
                viewModel.updateDisplayName(name)
            },
        )
    }

    if (showDeleteAccount) {
        AlertDialog(
            onDismissRequest = { showDeleteAccount = false },
            title = { Text("Delete account?") },
            text = {
                Text(
                    "This permanently removes your account, every deck, card and review from this device. It cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccount = false
                        viewModel.deleteAccount()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccount = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AccountCard(
    displayName: String,
    email: String,
    onEditName: () -> Unit,
) {
    val initial = displayName.trim().firstOrNull()?.uppercase() ?: "?"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName.ifBlank { "Your account" },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onEditName) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit name")
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SectionHeader(title = title)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
