package com.bahoz.voyager.data.remote.dto

import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.IntermediateStop
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.PriceState
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.StopLocation
import com.bahoz.voyager.domain.models.TransitMode
import com.google.gson.annotations.SerializedName
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

data class RegioJetCountryDto(
    @SerializedName("country")
    val country: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("cities")
    val cities: List<RegioJetCityDto>? = null
)

data class RegioJetCityDto(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("aliases")
    val aliases: List<String>? = null,
    @SerializedName("stations")
    val stations: List<RegioJetStationDto>? = null
)

data class RegioJetStationDto(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("fullname")
    val fullname: String? = null,
    @SerializedName("address")
    val address: String? = null,
    @SerializedName("latitude")
    val latitude: Double? = null,
    @SerializedName("longitude")
    val longitude: Double? = null,
    @SerializedName("stationUrl")
    val stationUrl: String? = null,
    @SerializedName("aliases")
    val aliases: List<String>? = null,
    @SerializedName("iataCode")
    val iataCode: String? = null
) {
    fun toDomain(cityName: String? = null, countryCode: String? = null): Station {
        val displayName = fullname?.takeIf { it.isNotBlank() }
            ?: (if (!cityName.isNullOrBlank() && !name.isNullOrBlank()) "$cityName - $name" else name.orEmpty())
        return Station(
            id = id?.toString().orEmpty(),
            name = StationNameFormatter.format(displayName),
            cityName = cityName,
            countryCode = countryCode,
            latitude = latitude ?: 0.0,
            longitude = longitude ?: 0.0,
            importance = 80.0
        )
    }
}

data class RegioJetSearchResponseDto(
    @SerializedName("routes")
    val routes: List<RegioJetRouteDto>? = null
)

data class RegioJetRouteDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("departureStationId")
    val departureStationId: Long? = null,
    @SerializedName("arrivalStationId")
    val arrivalStationId: Long? = null,
    @SerializedName("departureCityId")
    val departureCityId: Long? = null,
    @SerializedName("arrivalCityId")
    val arrivalCityId: Long? = null,
    @SerializedName("departureTime")
    val departureTime: String? = null,
    @SerializedName("arrivalTime")
    val arrivalTime: String? = null,
    @SerializedName("vehicleTypes")
    val vehicleTypes: List<String>? = null,
    @SerializedName("transfersCount")
    val transfersCount: Int? = null,
    @SerializedName("freeSeatsCount")
    val freeSeatsCount: Int? = null,
    @SerializedName("priceFrom")
    val priceFrom: Double? = null,
    @SerializedName("priceTo")
    val priceTo: Double? = null,
    @SerializedName("travelTime")
    val travelTime: String? = null,
    @SerializedName("bookable")
    val bookable: Boolean? = null
) {
    fun toDomain(
        departureCityFallback: String,
        arrivalCityFallback: String,
        departureStation: RegioJetStationDto?,
        arrivalStation: RegioJetStationDto?,
        targetTransitMode: TransitMode = TransitMode.BUS
    ): Journey {
        val depDt = parseDateTime(departureTime) ?: LocalDateTime.now()
        val arrDt = parseDateTime(arrivalTime) ?: LocalDateTime.now().plusHours(2)
        val durationSec = java.time.Duration.between(depDt, arrDt).seconds.coerceAtLeast(60)

        val depStationName = departureStation?.fullname?.takeIf { it.isNotBlank() }
            ?: departureStation?.name?.takeIf { it.isNotBlank() }
            ?: departureCityFallback
        val arrStationName = arrivalStation?.fullname?.takeIf { it.isNotBlank() }
            ?: arrivalStation?.name?.takeIf { it.isNotBlank() }
            ?: arrivalCityFallback

        val depLat = departureStation?.latitude ?: 0.0
        val depLon = departureStation?.longitude ?: 0.0
        val arrLat = arrivalStation?.latitude ?: 0.0
        val arrLon = arrivalStation?.longitude ?: 0.0

        val hasTrain = vehicleTypes?.any { it.equals("TRAIN", ignoreCase = true) } == true
        val modeStr = if (targetTransitMode == TransitMode.TRAIN || hasTrain) "TRAIN" else "BUS"
        val providerName = "RegioJet"

        val singleLeg = Leg(
            from = StationNameFormatter.format(depStationName),
            to = StationNameFormatter.format(arrStationName),
            startTime = depDt,
            endTime = arrDt,
            durationSeconds = durationSec,
            mode = modeStr,
            lineName = providerName,
            headsign = StationNameFormatter.format(arrStationName),
            tripShortName = providerName,
            fromLat = depLat,
            fromLon = depLon,
            toLat = arrLat,
            toLon = arrLon
        )

        val formattedDuration = formatDuration(durationSec)
        val showPrice = targetTransitMode == TransitMode.BUS
        val resolvedPrice = if (showPrice) priceFrom else null
        val resolvedPriceState = if (showPrice && priceFrom != null) PriceState.Success(priceFrom) else PriceState.Idle

        return Journey(
            id = "regiojet_${id.orEmpty()}",
            departureCity = StationNameFormatter.format(departureCityFallback),
            arrivalCity = StationNameFormatter.format(arrivalCityFallback),
            departureTime = depDt.toLocalTime(),
            arrivalTime = arrDt.toLocalTime(),
            duration = formattedDuration,
            transportType = targetTransitMode,
            date = depDt.toLocalDate(),
            legs = listOf(singleLeg),
            transfers = transfersCount ?: 0,
            price = resolvedPrice,
            priceState = resolvedPriceState
        )
    }

    private fun parseDateTime(dateStr: String?): LocalDateTime? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(dateStr).toLocalDateTime() }
            .recoverCatching { LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            .getOrNull()
    }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}

data class RegioJetRouteDetailDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("departureStationId")
    val departureStationId: Long? = null,
    @SerializedName("arrivalStationId")
    val arrivalStationId: Long? = null,
    @SerializedName("departureCityName")
    val departureCityName: String? = null,
    @SerializedName("arrivalCityName")
    val arrivalCityName: String? = null,
    @SerializedName("departureStationName")
    val departureStationName: String? = null,
    @SerializedName("arrivalStationName")
    val arrivalStationName: String? = null,
    @SerializedName("sections")
    val sections: List<RegioJetSectionDto>? = null
)

data class RegioJetSectionDto(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("vehicleType")
    val vehicleType: String? = null,
    @SerializedName("line")
    val line: RegioJetLineDto? = null,
    @SerializedName("departureStationId")
    val departureStationId: Long? = null,
    @SerializedName("departureStationName")
    val departureStationName: String? = null,
    @SerializedName("departureCityName")
    val departureCityName: String? = null,
    @SerializedName("arrivalStationId")
    val arrivalStationId: Long? = null,
    @SerializedName("arrivalStationName")
    val arrivalStationName: String? = null,
    @SerializedName("arrivalCityName")
    val arrivalCityName: String? = null,
    @SerializedName("departureTime")
    val departureTime: String? = null,
    @SerializedName("arrivalTime")
    val arrivalTime: String? = null,
    @SerializedName("travelTime")
    val travelTime: String? = null
)

data class RegioJetLineDto(
    @SerializedName("id")
    val id: Long? = null,
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("from")
    val from: String? = null,
    @SerializedName("to")
    val to: String? = null,
    @SerializedName("lineNumber")
    val lineNumber: Int? = null
)
