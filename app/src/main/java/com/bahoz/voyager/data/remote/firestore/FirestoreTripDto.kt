package com.bahoz.voyager.data.remote.firestore

import androidx.annotation.Keep
import com.bahoz.voyager.data.local.entity.SavedJourneyEntity
import com.bahoz.voyager.data.local.entity.TripEntity
import com.bahoz.voyager.data.local.entity.TripWithJourneys

@Keep
data class FirestoreJourneyDto(
    val id: String = "",
    val tripId: Long = 0L,
    val departureCity: String = "",
    val arrivalCity: String = "",
    val departureTime: String = "",
    val arrivalTime: String = "",
    val duration: String = "",
    val transportType: String = "",
    val date: String = "",
    val transfers: Int = 0,
    val emoji: String = "",
    val legsJson: String = "",
    val savedAt: Long = 0L
) {
    fun toEntity(): SavedJourneyEntity {
        return SavedJourneyEntity(
            id = id,
            tripId = tripId,
            departureCity = departureCity,
            arrivalCity = arrivalCity,
            departureTime = departureTime,
            arrivalTime = arrivalTime,
            duration = duration,
            transportType = transportType,
            date = date,
            transfers = transfers,
            emoji = emoji,
            legsJson = legsJson,
            savedAt = savedAt
        )
    }

    companion object {
        fun fromEntity(entity: SavedJourneyEntity): FirestoreJourneyDto {
            return FirestoreJourneyDto(
                id = entity.id,
                tripId = entity.tripId,
                departureCity = entity.departureCity,
                arrivalCity = entity.arrivalCity,
                departureTime = entity.departureTime,
                arrivalTime = entity.arrivalTime,
                duration = entity.duration,
                transportType = entity.transportType,
                date = entity.date,
                transfers = entity.transfers,
                emoji = entity.emoji,
                legsJson = entity.legsJson,
                savedAt = entity.savedAt
            )
        }
    }
}

@Keep
data class FirestoreTripDto(
    val id: Long = 0L,
    val userId: String = "",
    val name: String = "",
    val emoji: String = "",
    val createdAt: Long = 0L,
    val journeys: List<FirestoreJourneyDto> = emptyList()
) {
    fun toTripEntity(uid: String): TripEntity {
        return TripEntity(
            id = id,
            userId = uid,
            name = name,
            emoji = emoji,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromTripWithJourneys(tripWithJourneys: TripWithJourneys, uid: String): FirestoreTripDto {
            return FirestoreTripDto(
                id = tripWithJourneys.trip.id,
                userId = uid,
                name = tripWithJourneys.trip.name,
                emoji = tripWithJourneys.trip.emoji,
                createdAt = tripWithJourneys.trip.createdAt,
                journeys = tripWithJourneys.journeys.map { FirestoreJourneyDto.fromEntity(it) }
            )
        }
    }
}
