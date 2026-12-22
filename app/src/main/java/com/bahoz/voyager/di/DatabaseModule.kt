package com.bahoz.voyager.di

import android.content.Context
import androidx.room.Room
import com.bahoz.voyager.data.local.VoyagerDatabase
import com.bahoz.voyager.data.local.dao.SavedJourneyDao
import com.bahoz.voyager.data.local.dao.TripDao
import com.bahoz.voyager.data.repository.TripRepositoryImpl
import com.bahoz.voyager.domain.repository.TripRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseModule {

    @Binds
    @Singleton
    abstract fun bindTripRepository(
        tripRepositoryImpl: TripRepositoryImpl
    ): TripRepository

    companion object {
        @Provides
        @Singleton
        fun provideVoyagerDatabase(
            @ApplicationContext context: Context
        ): VoyagerDatabase {
            return Room.databaseBuilder(
                context,
                VoyagerDatabase::class.java,
                VoyagerDatabase.DATABASE_NAME
            ).fallbackToDestructiveMigration(true).build()
        }

        @Provides
        @Singleton
        fun provideTripDao(database: VoyagerDatabase): TripDao {
            return database.tripDao()
        }

        @Provides
        @Singleton
        fun provideSavedJourneyDao(database: VoyagerDatabase): SavedJourneyDao {
            return database.savedJourneyDao()
        }
    }
}
