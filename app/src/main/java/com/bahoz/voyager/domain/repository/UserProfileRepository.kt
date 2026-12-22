package com.bahoz.voyager.domain.repository

import com.bahoz.voyager.domain.models.UserProfile
import kotlinx.coroutines.flow.Flow

interface UserProfileRepository {
    fun getUserProfile(uid: String): Flow<UserProfile?>
    suspend fun fetchUserProfile(uid: String): UserProfile?
    suspend fun saveUserProfile(profile: UserProfile): Result<Unit>
}
