package com.bahoz.voyager.presentation.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.domain.repository.TripRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val tripRepository: TripRepository
) : ViewModel() {

    val trips: StateFlow<List<Trip>> = tripRepository.getTrips()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiEvent = MutableSharedFlow<String>()
    val uiEvent = _uiEvent.asSharedFlow()

    fun createTrip(name: String, emoji: String, onCreated: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val tripId = tripRepository.createTrip(name.trim(), emoji.trim())
            _uiEvent.emit("Created trip: $name")
            onCreated?.invoke(tripId)
        }
    }

    fun deleteTrip(tripId: Long) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
            _uiEvent.emit("Trip deleted")
        }
    }

    fun saveJourneyToTrip(tripId: Long, journey: Journey, tripName: String = "") {
        viewModelScope.launch {
            tripRepository.saveJourneyToTrip(tripId, journey)
            val msg = if (tripName.isNotBlank()) "Saved journey to $tripName" else "Journey saved to trip"
            _uiEvent.emit(msg)
        }
    }

    fun removeJourneyFromTrip(journeyId: String) {
        viewModelScope.launch {
            tripRepository.removeJourneyFromTrip(journeyId)
            _uiEvent.emit("Removed journey from trip")
        }
    }

    fun reorderJourneys(tripId: Long, orderedJourneyIds: List<String>) {
        viewModelScope.launch { tripRepository.reorderJourneys(tripId, orderedJourneyIds) }
    }

    fun sync() {
        viewModelScope.launch {
            tripRepository.sync()
        }
    }
}
