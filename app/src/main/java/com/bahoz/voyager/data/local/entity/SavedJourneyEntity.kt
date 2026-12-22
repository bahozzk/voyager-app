package com.bahoz.voyager.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "saved_journeys",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["tripId"])
    ]
)
data class SavedJourneyEntity(
    @PrimaryKey
    val id: String,
    val tripId: Long,
    val departureCity: String,
    val arrivalCity: String,
    val departureTime: String,
    val arrivalTime: String,
    val duration: String,
    val transportType: String,
    val date: String,
    val transfers: Int,
    val emoji: String,
    val legsJson: String,
    val savedAt: Long = System.currentTimeMillis()
)
