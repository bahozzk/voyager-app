package com.bahoz.voyager.domain.models

import java.time.LocalDate
import java.time.LocalTime

enum class TransitMode {
    TRAIN, BUS
}

typealias TransportType = TransitMode

sealed interface PriceState {
    object Idle : PriceState
    object Loading : PriceState
    data class Success(val price: Double) : PriceState
    object Error : PriceState
}

data class Journey(
    val id: String,
    val departureCity: String,
    val arrivalCity: String,
    val departureTime: LocalTime,
    val arrivalTime: LocalTime,
    val duration: String,
    val transportType: TransitMode,
    val date: LocalDate,
    val emoji: String = if (transportType == TransitMode.BUS) "🚌" else "🚆",
    val legs: List<Leg> = emptyList(),
    val transfers: Int = 0,
    val price: Double? = null,
    val priceState: PriceState = PriceState.Idle,
    val bookingUrl: String? = null,
    val savedAt: Long = 0L
)
