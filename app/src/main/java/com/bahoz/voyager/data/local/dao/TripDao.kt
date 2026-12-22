package com.bahoz.voyager.data.local.dao

import androidx.room.*
import com.bahoz.voyager.data.local.entity.TripEntity
import com.bahoz.voyager.data.local.entity.TripWithJourneys
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Transaction
    @Query("SELECT * FROM trips ORDER BY createdAt DESC")
    fun getTripsWithJourneys(): Flow<List<TripWithJourneys>>

    @Transaction
    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTripWithJourneysById(tripId: Long): TripWithJourneys?

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getTripById(tripId: Long): TripEntity?

    @Transaction
    @Query("SELECT * FROM trips WHERE userId IS NULL OR userId = 'guest'")
    suspend fun getUnassignedTrips(): List<TripWithJourneys>

    @Transaction
    @Query("SELECT * FROM trips WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getTripsWithJourneysByUserId(userId: String): List<TripWithJourneys>

    @Query("UPDATE trips SET userId = :userId WHERE id = :tripId")
    suspend fun updateTripUserId(tripId: Long, userId: String)

    @Query("UPDATE trips SET userId = :userId WHERE userId IS NULL OR userId = 'guest'")
    suspend fun claimUnassignedTrips(userId: String)

    @Query("DELETE FROM trips WHERE userId = :userId")
    suspend fun deleteTripsByUserId(userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrip(trip: TripEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrips(trips: List<TripEntity>)

    @Update
    suspend fun updateTrip(trip: TripEntity)

    @Delete
    suspend fun deleteTrip(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTripById(tripId: Long)
}
