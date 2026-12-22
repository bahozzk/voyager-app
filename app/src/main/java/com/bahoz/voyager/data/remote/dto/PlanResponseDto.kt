package com.bahoz.voyager.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PlanResponseDto(
    @SerializedName("from") val from: PlaceDto,
    @SerializedName("to") val to: PlaceDto,
    @SerializedName("itineraries") val itineraries: List<ItineraryDto>
)

data class PlaceDto(
    @SerializedName("name") val name: String,
    @SerializedName("stopId") val stopId: String? = null,
    @SerializedName("lat") val lat: Double = 0.0,
    @SerializedName("lon") val lon: Double = 0.0,
    @SerializedName("arrival") val arrival: String? = null,
    @SerializedName("departure") val departure: String? = null,
    @SerializedName(value = "pickupType", alternate = ["pickup_type"]) val pickupType: String? = null,
    @SerializedName(value = "dropoffType", alternate = ["dropOffType", "drop_off_type"]) val dropoffType: String? = null
)

data class ItineraryDto(
    @SerializedName("id") val id: String,
    @SerializedName("duration") val duration: Long,
    @SerializedName("startTime") val startTime: String,
    @SerializedName("endTime") val endTime: String,
    @SerializedName("transfers") val transfers: Int,
    @SerializedName("legs") val legs: List<LegDto>
)

data class LegDto(
    @SerializedName("mode") val mode: String,
    @SerializedName("startTime") val startTime: String,
    @SerializedName("endTime") val endTime: String,
    @SerializedName("duration") val duration: Long,
    @SerializedName("from") val from: PlaceDto,
    @SerializedName("to") val to: PlaceDto,
    @SerializedName("headsign") val headsign: String? = null,
    @SerializedName("routeShortName") val routeShortName: String? = null,
    @SerializedName("tripShortName") val tripShortName: String? = null,
    @SerializedName("displayName") val displayName: String? = null,
    @SerializedName("agencyName") val agencyName: String? = null,
    @SerializedName("intermediateStops") val intermediateStops: List<PlaceDto>? = null,
    @SerializedName("legGeometry") val legGeometry: LegGeometryDto? = null
)

data class LegGeometryDto(
    @SerializedName("points") val points: String,
    @SerializedName("precision") val precision: Int? = 6,
    @SerializedName("length") val length: Int? = null
)
