package com.bahoz.voyager.domain.repository

import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Trip
import kotlinx.coroutines.flow.Flow

interface TripRepository {
    fun getTrips(): Flow<List<Trip>>
    suspend fun createTrip(name: String, emoji: String): Long
    suspend fun deleteTrip(tripId: Long)
    suspend fun saveJourneyToTrip(tripId: Long, journey: Journey)
    suspend fun removeJourneyFromTrip(journeyId: String)
    suspend fun reorderJourneys(tripId: Long, orderedJourneyIds: List<String>)
    suspend fun sync()
}
