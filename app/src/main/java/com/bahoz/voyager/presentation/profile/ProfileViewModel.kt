package com.bahoz.voyager.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.voyager.domain.models.AppTheme
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.domain.models.UserProfile
import com.bahoz.voyager.domain.models.UserSettings
import com.bahoz.voyager.domain.repository.AuthRepository
import com.bahoz.voyager.domain.repository.SettingsRepository
import com.bahoz.voyager.domain.repository.UserProfileRepository
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

sealed interface ProfileUiEvent {
    data class ShowMessage(val message: String) : ProfileUiEvent
    data object SaveSuccess : ProfileUiEvent
    data object AccountDeleted : ProfileUiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val firebaseAuth: FirebaseAuth,
    private val userProfileRepository: UserProfileRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val authState: StateFlow<AuthState> = authRepository.authState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthState.Loading
        )

    val userSettings: StateFlow<UserSettings> = settingsRepository.userSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    val userProfile: StateFlow<UserProfile?> = authState
        .flatMapLatest { state ->
            if (state is AuthState.Authenticated) {
                userProfileRepository.getUserProfile(state.user.uid)
            } else {
                flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val isProviderManagedEmail: Boolean
        get() {
            val user = firebaseAuth.currentUser ?: return false
            return user.providerData.any {
                it.providerId == "google.com" || it.providerId == "facebook.com"
            }
        }

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _uiEvent = MutableSharedFlow<ProfileUiEvent>()
    val uiEvent: SharedFlow<ProfileUiEvent> = _uiEvent.asSharedFlow()

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            settingsRepository.setTheme(theme)
        }
    }

    fun setPureBlackOled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPureBlackOled(enabled)
        }
    }

    fun setSurfaceMode(mode: com.bahoz.voyager.domain.models.SurfaceMode) {
        viewModelScope.launch {
            settingsRepository.setSurfaceMode(mode)
        }
    }

    fun setAccentTheme(accent: com.bahoz.voyager.domain.models.VoyagerAccentTheme) {
        viewModelScope.launch {
            settingsRepository.setAccentTheme(accent)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
        }
    }

    fun setTimeFormat24h(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setTimeFormat24h(enabled)
        }
    }

    fun setAvoidSeatReservations(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAvoidSeatReservations(enabled)
        }
    }

    fun setRelaxedTransfers(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRelaxedTransfers(enabled)
        }
    }

    fun setPushNotifications(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPushNotifications(enabled)
        }
    }

    fun saveUserProfile(
        displayName: String,
        countryOfResidence: String,
        passType: String = "",
        passNumber: String = ""
    ) {
        val user = firebaseAuth.currentUser
        if (user == null || user.isAnonymous) {
            viewModelScope.launch {
                _uiEvent.emit(ProfileUiEvent.ShowMessage("Please sign in to save profile details to the cloud."))
            }
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            val current = userProfile.value
            val resolvedPassType = passType.trim().ifEmpty { current?.passType ?: "" }
            val resolvedPassNumber = passNumber.trim().ifEmpty { current?.passNumber ?: "" }

            val profile = UserProfile(
                uid = user.uid,
                displayName = displayName.trim(),
                email = user.email ?: "",
                countryOfResidence = countryOfResidence.trim(),
                passType = resolvedPassType,
                passNumber = resolvedPassNumber,
                photoUrl = user.photoUrl?.toString(),
                updatedAt = System.currentTimeMillis()
            )

            val result = userProfileRepository.saveUserProfile(profile)
            _isSaving.value = false

            if (result.isSuccess) {
                _uiEvent.emit(ProfileUiEvent.ShowMessage("Profile updated successfully!"))
                _uiEvent.emit(ProfileUiEvent.SaveSuccess)
            } else {
                val errorMsg = result.exceptionOrNull()?.localizedMessage ?: "Failed to update profile."
                _uiEvent.emit(ProfileUiEvent.ShowMessage(errorMsg))
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    fun deleteAccount() {
        val user = firebaseAuth.currentUser ?: return
        viewModelScope.launch {
            _isSaving.value = true
            try {
                user.delete().await()
                authRepository.signOut()
                _isSaving.value = false
                _uiEvent.emit(ProfileUiEvent.AccountDeleted)
            } catch (e: com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException) {
                _isSaving.value = false
                _uiEvent.emit(ProfileUiEvent.ShowMessage("For security, please sign out and sign in again before deleting your account."))
            } catch (e: Exception) {
                _isSaving.value = false
                _uiEvent.emit(ProfileUiEvent.ShowMessage(e.localizedMessage ?: "Failed to delete account."))
            }
        }
    }
}
