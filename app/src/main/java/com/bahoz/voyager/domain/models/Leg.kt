package com.bahoz.voyager.domain.models

import java.time.LocalDateTime

data class StopLocation(
    val name: String,
    val lat: Double,
    val lon: Double
)

data class IntermediateStop(
    val name: String,
    val arrivalTime: String? = null,
    val departureTime: String? = null,
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val pickupType: Int = 0, // 0 = Regular, 1 = No pickup (Exit only)
    val dropOffType: Int = 0 // 0 = Regular, 1 = No drop off (Entry only)
)

data class Leg(
    val mode: String,
    val from: String,
    val to: String,
    val startTime: LocalDateTime,
    val endTime: LocalDateTime,
    val durationSeconds: Long,
    val headsign: String? = null,
    val lineName: String? = null,
    val tripShortName: String? = null,
    val agencyName: String? = null,
    val intermediateStops: List<String> = emptyList(),
    val intermediateLocations: List<StopLocation> = emptyList(),
    val stops: List<IntermediateStop> = emptyList(),
    val fromLat: Double = 0.0,
    val fromLon: Double = 0.0,
    val toLat: Double = 0.0,
    val toLon: Double = 0.0,
    val points: String? = null,
    val polylinePrecision: Int = 6
)
