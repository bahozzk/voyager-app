package com.bahoz.voyager.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class TripWithJourneys(
    @Embedded
    val trip: TripEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "tripId"
    )
    val journeys: List<SavedJourneyEntity>
)
