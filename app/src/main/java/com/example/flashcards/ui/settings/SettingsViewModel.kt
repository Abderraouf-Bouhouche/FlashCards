package com.example.flashcards.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.AppContainer
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val displayName: String = "",
    val email: String = "",
    val dailyGoal: Int = SessionManager.DEFAULT_DAILY_GOAL,
    val reminderHour: Int = SessionManager.DEFAULT_HOUR,
    val reminderMinute: Int = 0,
    val notificationsEnabled: Boolean = true,
    val totalCards: Int = 0,
    val deckCount: Int = 0,
    val signedOut: Boolean = false,
)

class SettingsViewModel(
    private val userId: Long,
    container: AppContainer,
) : ViewModel() {

    private val sessionManager = container.sessionManager
    private val authRepository = container.authRepository
    private val deckRepository = container.deckRepository
    private val statsRepository = container.statsRepository

    private val _state = MutableStateFlow(
        SettingsUiState(
            displayName = sessionManager.displayName.orEmpty(),
            email = sessionManager.email.orEmpty(),
            dailyGoal = sessionManager.dailyGoal(userId),
            reminderHour = sessionManager.reminderHour,
            reminderMinute = sessionManager.reminderMinute,
            notificationsEnabled = sessionManager.notificationsEnabled,
        ),
    )
    val state: StateFlow<SettingsUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching {
                val decks = deckRepository.decks(userId)
                val stats = statsRepository.overview(userId)
                _state.update {
                    it.copy(
                        deckCount = decks.size,
                        totalCards = stats.totalCards,
                        displayName = sessionManager.displayName.orEmpty(),
                        email = sessionManager.email.orEmpty(),
                    )
                }
            }
        }
    }

    fun setDailyGoal(goal: Int) {
        sessionManager.setDailyGoal(userId, goal)
        _state.update { it.copy(dailyGoal = sessionManager.dailyGoal(userId)) }
    }

    fun setReminder(hour: Int, minute: Int) {
        sessionManager.reminderHour = hour
        sessionManager.reminderMinute = minute
        // Allow a reminder on the same day for the new time.
        sessionManager.lastNotifiedDay = null
        _state.update { it.copy(reminderHour = hour, reminderMinute = minute) }
    }

    fun setNotifications(enabled: Boolean) {
        sessionManager.notificationsEnabled = enabled
        _state.update { it.copy(notificationsEnabled = enabled) }
    }

    fun updateDisplayName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            authRepository.updateDisplayName(userId, name)
            sessionManager.updateProfile(name.trim(), sessionManager.email.orEmpty())
            _state.update { it.copy(displayName = name.trim()) }
        }
    }

    fun signOut() {
        sessionManager.signOut()
        _state.update { it.copy(signedOut = true) }
    }

    fun deleteAccount() {
        viewModelScope.launch {
            runCatching { authRepository.deleteAccount(userId) }
            sessionManager.signOut()
            _state.update { it.copy(signedOut = true) }
        }
    }

    companion object {
        fun factory(userId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                SettingsViewModel(userId, container)
            }
        }
    }
}
