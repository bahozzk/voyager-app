package com.bahoz.voyager.presentation.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.voyager.R
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.domain.models.AuthUser
import com.bahoz.voyager.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isLoginMode: Boolean = true
)

sealed interface AuthEvent {
    data object Success : AuthEvent
    data class Error(val message: String) : AuthEvent
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>()
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    val authState: StateFlow<AuthState> = authRepository.authState
        .stateIn(viewModelScope, SharingStarted.Eagerly, AuthState.Loading)

    val currentUser: AuthUser?
        get() = authRepository.currentUser

    fun toggleAuthMode() {
        _uiState.update { it.copy(isLoginMode = !it.isLoginMode, errorMessage = null, infoMessage = null) }
    }

    fun clearError() { _uiState.update { it.copy(errorMessage = null) } }
    fun clearInfoMessage() { _uiState.update { it.copy(infoMessage = null) } }

    fun loginWithEmail(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both email and password") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.signInWithEmail(email, pass).onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Login failed") }
            }
        }
    }

    fun registerWithEmail(email: String, pass: String, name: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please fill in all fields") }
            return
        }
        if (pass.length < 6) {
            _uiState.update { it.copy(errorMessage = "Password must be at least 6 characters") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.signUpWithEmail(email, pass, name).onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Registration failed") }
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter your email to reset password") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.sendPasswordResetEmail(email).onSuccess {
                _uiState.update { it.copy(isLoading = false, infoMessage = "Password reset email sent!") }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Failed to send reset email") }
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        val activity = context.findActivity()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val target = activity ?: context
                val cm = CredentialManager.create(target)
                val option = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(target.getString(R.string.default_web_client_id))
                    .setAutoSelectEnabled(false)
                    .build()
                val req = GetCredentialRequest.Builder().addCredentialOption(option).build()
                val res = withTimeout(6_000L) { cm.getCredential(target, req) }
                val cred = res.credential
                if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    authRepository.signInWithGoogle(token).onSuccess {
                        _uiState.update { it.copy(isLoading = false) }
                        _events.emit(AuthEvent.Success)
                    }.onFailure { e ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Google Sign-In failed") }
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Unexpected credential type") }
                }
            } catch (e: GetCredentialCancellationException) {
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: Exception) {
                if (activity != null) {
                    authRepository.signInWithGoogleProvider(activity).onSuccess {
                        _uiState.update { it.copy(isLoading = false) }
                        _events.emit(AuthEvent.Success)
                    }.onFailure { err ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = err.localizedMessage ?: "Google Sign-In failed") }
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Google Sign-In error") }
                }
            }
        }
    }

    fun signInWithFacebook(accessToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.signInWithFacebook(accessToken).onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Facebook Sign-In failed") }
            }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            authRepository.continueAsGuest().onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Guest login failed") }
            }
        }
    }

    fun signOut() { viewModelScope.launch { authRepository.signOut() } }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
