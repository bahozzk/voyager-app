package com.bahoz.voyager.data.repository

import android.util.Log
import com.bahoz.voyager.domain.models.UserProfile
import com.bahoz.voyager.domain.repository.UserProfileRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "UserProfileRepo"

@Singleton
class UserProfileRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserProfileRepository {

    override fun getUserProfile(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val docRef = firestore.collection("users").document(uid).collection("profile").document("details")

        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Error listening to user profile changes", error)
                return@addSnapshotListener
            }

            val profile = snapshot?.toObject(UserProfile::class.java)
            trySend(profile)
        }

        awaitClose { listener.remove() }
    }

    override suspend fun fetchUserProfile(uid: String): UserProfile? {
        if (uid.isBlank()) return null
        return try {
            val snapshot = firestore.collection("users")
                .document(uid)
                .collection("profile")
                .document("details")
                .get()
                .await()

            snapshot.toObject(UserProfile::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user profile from Firestore", e)
            null
        }
    }

    override suspend fun saveUserProfile(profile: UserProfile): Result<Unit> {
        if (profile.uid.isBlank()) {
            return Result.failure(IllegalArgumentException("UID cannot be blank"))
        }

        return try {
            val userRef = firestore.collection("users").document(profile.uid)
            val profileDocRef = userRef.collection("profile").document("details")

            // Write to profile subcollection document
            profileDocRef.set(profile, SetOptions.merge()).await()

            // Also keep top-level user doc in sync
            val basicMap = mapOf(
                "displayName" to profile.displayName,
                "email" to profile.email,
                "photoUrl" to profile.photoUrl,
                "updatedAt" to System.currentTimeMillis()
            )
            userRef.set(basicMap, SetOptions.merge()).await()

            Log.d(TAG, "Successfully saved user profile for ${profile.uid}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user profile to Firestore", e)
            Result.failure(e)
        }
    }
}
