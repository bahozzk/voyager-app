package com.bahoz.voyager.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bahoz.voyager.data.local.dao.SavedJourneyDao
import com.bahoz.voyager.data.local.dao.TripDao
import com.bahoz.voyager.data.local.entity.SavedJourneyEntity
import com.bahoz.voyager.data.local.entity.TripEntity

@Database(
    entities = [
        TripEntity::class,
        SavedJourneyEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VoyagerDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun savedJourneyDao(): SavedJourneyDao

    companion object {
        const val DATABASE_NAME = "voyager_db"
    }
}
