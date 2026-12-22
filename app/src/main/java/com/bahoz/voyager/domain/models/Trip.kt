package com.bahoz.voyager.domain.models

data class Trip(
    val id: Long = 0,
    val name: String,
    val emoji: String,
    val createdAt: Long = System.currentTimeMillis(),
    val journeys: List<Journey> = emptyList()
)
