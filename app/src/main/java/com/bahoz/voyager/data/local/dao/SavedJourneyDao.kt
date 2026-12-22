package com.bahoz.voyager.data.local.dao

import androidx.room.*
import com.bahoz.voyager.data.local.entity.SavedJourneyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedJourneyDao {

    @Query("SELECT * FROM saved_journeys WHERE tripId = :tripId ORDER BY savedAt DESC")
    fun getJourneysForTrip(tripId: Long): Flow<List<SavedJourneyEntity>>

    @Query("SELECT * FROM saved_journeys WHERE id = :journeyId")
    suspend fun getJourneyById(journeyId: String): SavedJourneyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJourney(journey: SavedJourneyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJourneys(journeys: List<SavedJourneyEntity>)

    @Delete
    suspend fun deleteJourney(journey: SavedJourneyEntity)

    @Query("DELETE FROM saved_journeys WHERE id = :journeyId")
    suspend fun deleteJourneyById(journeyId: String)

    @Query("DELETE FROM saved_journeys WHERE tripId = :tripId")
    suspend fun deleteJourneysByTripId(tripId: Long)
}
