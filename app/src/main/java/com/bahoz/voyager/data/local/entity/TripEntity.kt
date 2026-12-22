package com.bahoz.voyager.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val userId: String? = null,
    val name: String,
    val emoji: String,
    val createdAt: Long = System.currentTimeMillis()
)
