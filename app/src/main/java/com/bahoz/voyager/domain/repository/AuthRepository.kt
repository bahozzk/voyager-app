package com.bahoz.voyager.domain.repository

import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.domain.models.AuthUser
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val authState: Flow<AuthState>
    val currentUser: AuthUser?

    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser>
    suspend fun signUpWithEmail(email: String, password: String, displayName: String? = null): Result<AuthUser>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun signInWithGoogle(idToken: String): Result<AuthUser>
    suspend fun signInWithGoogleProvider(activity: android.app.Activity): Result<AuthUser>
    suspend fun signInWithFacebook(accessToken: String): Result<AuthUser>
    suspend fun continueAsGuest(): Result<AuthUser>
    suspend fun signOut()
}
