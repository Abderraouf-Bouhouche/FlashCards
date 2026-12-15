package com.example.flashcards.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.flashcards.FlashCardsApplication
import com.example.flashcards.data.AuthRepository
import com.example.flashcards.data.AuthResult
import com.example.flashcards.data.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AuthMode(val label: String, val action: String) {
    SIGN_IN("Sign in", "Sign in"),
    SIGN_UP("Create account", "Create account"),
}

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val signedIn: Boolean = false,
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onModeChange(mode: AuthMode) {
        _state.update { it.copy(mode = mode, error = null) }
    }

    fun onDisplayNameChange(value: String) {
        _state.update { it.copy(displayName = value, error = null) }
    }

    fun onEmailChange(value: String) {
        _state.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, error = null) }
    }

    fun togglePasswordVisibility() {
        _state.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submit() {
        val current = _state.value
        if (current.submitting) return

        val email = current.email.trim()
        val validationError = when {
            current.mode == AuthMode.SIGN_UP && current.displayName.isBlank() ->
                "Please tell us your name."
            email.isEmpty() -> "Please enter your email address."
            !email.contains('@') || !email.substringAfter('@').contains('.') ->
                "That email address doesn't look right."
            current.password.length < MIN_PASSWORD_LENGTH ->
                "Use a password with at least $MIN_PASSWORD_LENGTH characters."
            else -> null
        }

        if (validationError != null) {
            _state.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }

            val result = when (current.mode) {
                AuthMode.SIGN_IN -> authRepository.signIn(email, current.password)
                AuthMode.SIGN_UP -> authRepository.signUp(
                    displayName = current.displayName,
                    email = email,
                    password = current.password,
                )
            }

            when (result) {
                is AuthResult.Success -> {
                    sessionManager.signIn(result.user)
                    _state.update { it.copy(submitting = false, signedIn = true, password = "") }
                }

                is AuthResult.Failure -> _state.update {
                    it.copy(submitting = false, error = result.message)
                }
            }
        }
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 6

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as FlashCardsApplication).container
                AuthViewModel(container.authRepository, container.sessionManager)
            }
        }
    }
}
