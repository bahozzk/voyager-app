package com.bahoz.voyager.domain.usecase

import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.domain.repository.JourneyRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import javax.inject.Inject

class GetJourneyPlanUseCase @Inject constructor(
    private val repository: JourneyRepository
) {
    operator fun invoke(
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
    ): Flow<Result<List<Journey>>> {
        return repository.getJourneyPlan(
            fromStationId, toStationId, dateTime, transitMode, fromStationName, toStationName, fromLat, fromLon, toLat, toLon
        )
    }
}
