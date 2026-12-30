package com.bahoz.voyager.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.bahoz.voyager.domain.models.AuthState
import com.bahoz.voyager.domain.models.AuthUser
import com.bahoz.voyager.domain.repository.AuthRepository
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private const val PREFS_AUTH = "voyager_auth_prefs"
private const val KEY_IS_GUEST = "is_local_guest"
private const val KEY_GUEST_ID = "local_guest_id"

@Singleton
class FirebaseAuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    @param:ApplicationContext private val context: Context
) : AuthRepository {

    private val prefs: SharedPreferences by lazy {
        context.getSharedPreferences(PREFS_AUTH, Context.MODE_PRIVATE)
    }

    private val localGuestState = MutableStateFlow(isLocalGuest())

    private fun isLocalGuest(): Boolean = prefs.getBoolean(KEY_IS_GUEST, false)

    private fun getOrCreateGuestId(): String {
        var id = prefs.getString(KEY_GUEST_ID, null)
        if (id == null) {
            id = "guest_${UUID.randomUUID().toString().take(8)}"
            prefs.edit().putString(KEY_GUEST_ID, id).apply()
        }
        return id
    }

    private fun setLocalGuest(isGuest: Boolean) {
        prefs.edit().putBoolean(KEY_IS_GUEST, isGuest).apply()
        localGuestState.value = isGuest
    }

    private val firebaseAuthStateFlow: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override val authState: Flow<AuthState> = combine(firebaseAuthStateFlow, localGuestState) { firebaseUser, isGuest ->
        when {
            firebaseUser != null -> {
                if (firebaseUser.isAnonymous) {
                    AuthState.Guest
                } else {
                    AuthState.Authenticated(firebaseUser.toDomain())
                }
            }
            isGuest -> AuthState.Guest
            else -> AuthState.Unauthenticated
        }
    }

    override val currentUser: AuthUser?
        get() {
            val user = firebaseAuth.currentUser
            return when {
                user != null -> user.toDomain()
                isLocalGuest() -> createLocalGuestUser()
                else -> null
            }
        }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user?.toDomain() ?: return Result.failure(Exception("Failed to retrieve user"))
            setLocalGuest(false)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String?
    ): Result<AuthUser> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user ?: return Result.failure(Exception("User creation failed"))

            if (!displayName.isNullOrBlank()) {
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(displayName.trim())
                    .build()
                firebaseUser.updateProfile(profileUpdates).await()
            }

            setLocalGuest(false)
            Result.success(firebaseUser.toDomain())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signInWithGoogle(idToken: String): Result<AuthUser> {
        return try {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val user = result.user?.toDomain() ?: return Result.failure(Exception("Google Sign-In failed"))
            setLocalGuest(false)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun signInWithFacebook(accessToken: String): Result<AuthUser> {
        return try {
            val credential = FacebookAuthProvider.getCredential(accessToken)
            val result = firebaseAuth.signInWithCredential(credential).await()
            val user = result.user?.toDomain() ?: return Result.failure(Exception("Facebook Sign-In failed"))
            setLocalGuest(false)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun continueAsGuest(): Result<AuthUser> {
        return try {
            val result = firebaseAuth.signInAnonymously().await()
            val user = result.user?.toDomain() ?: createLocalGuestUser()
            setLocalGuest(false)
            Result.success(user)
        } catch (e: Exception) {
            // Seamlessly fall back to local guest session
            setLocalGuest(true)
            val guestUser = createLocalGuestUser()
            Result.success(guestUser)
        }
    }

    override suspend fun signOut() {
        setLocalGuest(false)
        firebaseAuth.signOut()
    }

    private fun createLocalGuestUser(): AuthUser {
        return AuthUser(
            uid = getOrCreateGuestId(),
            email = null,
            displayName = "Guest Traveler",
            photoUrl = null,
            isAnonymous = true
        )
    }

    private fun FirebaseUser.toDomain(): AuthUser {
        return AuthUser(
            uid = uid,
            email = email,
            displayName = displayName,
            photoUrl = photoUrl?.toString(),
            isAnonymous = isAnonymous
        )
    }

    override suspend fun signInWithGoogleProvider(activity: android.app.Activity): Result<AuthUser> {
        return try {
            val provider = com.google.firebase.auth.OAuthProvider.newBuilder("google.com").build()
            val pending = firebaseAuth.pendingAuthResult
            val res = if (pending != null) pending.await() else firebaseAuth.startActivityForSignInWithProvider(activity, provider).await()
            val user = res.user?.toDomain() ?: return Result.failure(Exception("Google Sign-In failed"))
            setLocalGuest(false)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
