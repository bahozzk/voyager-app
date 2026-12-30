package com.bahoz.voyager.presentation.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.voyager.R
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.domain.models.AuthUser
import com.bahoz.voyager.domain.repository.AuthRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AuthState.Loading
        )

    val currentUser: AuthUser?
        get() = authRepository.currentUser

    fun toggleAuthMode() {
        _uiState.update { it.copy(isLoginMode = !it.isLoginMode, errorMessage = null, infoMessage = null) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    fun loginWithEmail(email: String, pass: String) {
        if (email.isBlank() || pass.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter both email and password") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = authRepository.signInWithEmail(email, pass)
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Login failed") }
                _events.emit(AuthEvent.Error(error.localizedMessage ?: "Login failed"))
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
            val result = authRepository.signUpWithEmail(email, pass, name)
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Registration failed") }
                _events.emit(AuthEvent.Error(error.localizedMessage ?: "Registration failed"))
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
            val result = authRepository.sendPasswordResetEmail(email)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "Password reset email sent! Please check your inbox."
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Failed to send reset email"
                    )
                }
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        val activityContext = context.findActivity() ?: context
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val credentialManager = CredentialManager.create(activityContext)
                val serverClientId = activityContext.getString(R.string.default_web_client_id)

                val response = try {
                    val googleIdOption = GetGoogleIdOption.Builder()
                        .setFilterByAuthorizedAccounts(false)
                        .setServerClientId(serverClientId)
                        .setAutoSelectEnabled(false)
                        .build()

                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()

                    withTimeout(12_000L) {
                        credentialManager.getCredential(context = activityContext, request = request)
                    }
                } catch (e: Exception) {
                    if (e is GetCredentialCancellationException) throw e
                    // Fallback: Klasik Google ile Giriş ekranını zorla aç
                    val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(serverClientId)
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val response = credentialManager.getCredential(
                    context = activityContext,
                    request = request
                )

                val credential = response.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val idToken = googleIdTokenCredential.idToken

                    val result = authRepository.signInWithGoogle(idToken)
                    result.onSuccess {
                        _uiState.update { it.copy(isLoading = false) }
                        _events.emit(AuthEvent.Success)
                    }.onFailure { error ->
                        _uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Google Sign-In failed") }
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Unexpected credential type") }
                }
            } catch (e: GetCredentialCancellationException) {
                _uiState.update { it.copy(isLoading = false) }
            } catch (e: TimeoutCancellationException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Google Sign-In timed out. Check Google Play Services.") }
            } catch (e: NoCredentialException) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "No Google account found on device or SHA-1 mismatch.") }
            } catch (e: GetCredentialException) {
                Log.e("AuthViewModel", "Credential Manager error: ${e.type} - ${e.message}", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = "${e.type}: ${e.localizedMessage ?: "Google Sign-In error"}") }
            } catch (e: Exception) {
                Log.e("AuthViewModel", "Sign-in exception: ${e.message}", e)
                _uiState.update { it.copy(isLoading = false, errorMessage = e.localizedMessage ?: "Sign-in error") }
            }
        }
    }

    fun signInWithFacebook(accessToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            val result = authRepository.signInWithFacebook(accessToken)
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
                _events.emit(AuthEvent.Success)
}.onFailure { error ->
_uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Facebook Sign-In failed") }
}
}
}
fun continueAsGuest() {
viewModelScope.launch {
_uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
val result = authRepository.continueAsGuest()
result.onSuccess {
_uiState.update { it.copy(isLoading = false) }
_events.emit(AuthEvent.Success)
}.onFailure { error ->
_uiState.update { it.copy(isLoading = false, errorMessage = error.localizedMessage ?: "Guest login failed") }
}
}
}
fun signOut() {
viewModelScope.launch {
authRepository.signOut()
}
}
private tailrec fun Context.findActivity(): Activity? = when (this) {
is Activity -> this
is ContextWrapper -> baseContext.findActivity()
else -> null
}
}
