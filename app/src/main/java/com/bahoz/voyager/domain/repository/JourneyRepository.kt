package com.bahoz.voyager.domain.repository

import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

interface JourneyRepository {
    fun getStations(query: String, transitMode: TransitMode = TransitMode.TRAIN): Flow<Result<List<Station>>>
    fun getJourneyPlan(
        fromStationId: String,
        toStationId: String,
        dateTime: LocalDateTime,
        transitMode: TransitMode = TransitMode.TRAIN,
        fromStationName: String? = null,
        toStationName: String? = null,
        fromLat: Double? = null,
        fromLon: Double? = null,
        toLat: Double? = null,
        toLon: Double? = null
    ): Flow<Result<List<Journey>>>
}
