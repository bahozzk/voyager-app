package com.bahoz.voyager.domain.usecase

import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.domain.repository.JourneyRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetStationsUseCase @Inject constructor(
    private val repository: JourneyRepository
) {
    operator fun invoke(query: String, transitMode: TransitMode = TransitMode.TRAIN): Flow<Result<List<Station>>> {
        return repository.getStations(query, transitMode)
    }
}
