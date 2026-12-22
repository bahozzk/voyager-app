package com.bahoz.voyager.domain.models

import androidx.annotation.Keep

@Keep
data class UserProfile(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val countryOfResidence: String = "",
    val passType: String = "DiscoverEU Global Pass",
    val passNumber: String = "",
    val photoUrl: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)
