package com.bahoz.voyager.data.remote.dto

import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.PriceState
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ItabusStationsResponseDto(
    @SerializedName("data")
    val data: List<ItabusStationDto>? = null
)

data class ItabusStationDto(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("country_code")
    val countryCode: String? = null,
    @SerializedName("synonyms")
    val synonyms: List<String>? = null
) {
    fun toDomain(): Station {
        return Station(
            id = code.orEmpty(),
            name = StationNameFormatter.format(name.orEmpty()),
            countryCode = countryCode ?: "IT",
            latitude = 0.0,
            longitude = 0.0,
            importance = 70.0
        )
    }
}

data class ItabusTravelsResponseDto(
    @SerializedName("data")
    val data: ItabusTravelsDataDto? = null
)

data class ItabusTravelsDataDto(
    @SerializedName("outbound")
    val outbound: ItabusOutboundDto? = null
)

data class ItabusOutboundDto(
    @SerializedName("direction")
    val direction: String? = null,
    @SerializedName("origin")
    val origin: String? = null,
    @SerializedName("destination")
    val destination: String? = null,
    @SerializedName("routes")
    val routes: List<ItabusRouteDto>? = null
)

data class ItabusRouteDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("direction")
    val direction: String? = null,
    @SerializedName("travel_duration")
    val travelDuration: String? = null,
    @SerializedName("origin")
    val origin: ItabusPlaceDto? = null,
    @SerializedName("destination")
    val destination: ItabusPlaceDto? = null,
    @SerializedName("departure_timestamp")
    val departureTimestamp: String? = null,
    @SerializedName("arrival_timestamp")
    val arrivalTimestamp: String? = null,
    @SerializedName("service_name")
    val serviceName: String? = null,
    @SerializedName("transferNumber")
    val transferNumber: Int? = null,
    @SerializedName("available")
    val available: Boolean? = null,
    @SerializedName("rates")
    val rates: JsonElement? = null,
    @SerializedName("legs")
    val legs: List<ItabusLegDto>? = null
) {
    /**
     * Recursively traverse the rates JSON object to find the lowest available price.
     */
    fun extractMinPrice(): Double? {
        val root = rates ?: return null
        var minPrice: Double? = null

        fun traverse(element: JsonElement) {
            if (element.isJsonObject) {
                val obj = element.asJsonObject
                if (obj.has("price") && obj.get("price").isJsonPrimitive) {
                    val prim = obj.get("price").asJsonPrimitive
                    if (prim.isNumber) {
                        val p = prim.asDouble
                        if (p > 0.0) {
                            minPrice = if (minPrice == null) p else kotlin.math.min(minPrice!!, p)
                        }
                    }
                }
                for (entry in obj.entrySet()) {
                    traverse(entry.value)
                }
            } else if (element.isJsonArray) {
                for (item in element.asJsonArray) {
                    traverse(item)
                }
            }
        }

        traverse(root)
        return minPrice
    }

    fun toDomain(
        originCityFallback: String,
        destCityFallback: String
    ): Journey {
        val depDt = parseDateTime(departureTimestamp) ?: LocalDateTime.now()
        val arrDt = parseDateTime(arrivalTimestamp) ?: LocalDateTime.now().plusHours(2)
        val durationSec = java.time.Duration.between(depDt, arrDt).seconds.coerceAtLeast(60)

        val depName = origin?.name?.takeIf { it.isNotBlank() } ?: originCityFallback
        val arrName = destination?.name?.takeIf { it.isNotBlank() } ?: destCityFallback
        val minPrice = extractMinPrice()

        val providerName = "Itabus"

        val mappedLegs = if (!legs.isNullOrEmpty()) {
            legs.map { legDto ->
                val lStart = parseDateTime(legDto.departureTimestamp) ?: depDt
                val lEnd = parseDateTime(legDto.arrivalTimestamp) ?: arrDt
                val lSec = java.time.Duration.between(lStart, lEnd).seconds.coerceAtLeast(60)
                Leg(
                    from = StationNameFormatter.format(legDto.origin ?: depName),
                    to = StationNameFormatter.format(legDto.destination ?: arrName),
                    startTime = lStart,
                    endTime = lEnd,
                    durationSeconds = lSec,
                    mode = "BUS",
                    lineName = providerName,
                    headsign = StationNameFormatter.format(legDto.destination ?: arrName),
                    tripShortName = legDto.serviceName ?: serviceName ?: providerName
                )
            }
        } else {
            listOf(
                Leg(
                    from = StationNameFormatter.format(depName),
                    to = StationNameFormatter.format(arrName),
                    startTime = depDt,
                    endTime = arrDt,
                    durationSeconds = durationSec,
                    mode = "BUS",
                    lineName = providerName,
                    headsign = StationNameFormatter.format(arrName),
                    tripShortName = serviceName ?: providerName
                )
            )
        }

        val formattedDuration = travelDuration ?: formatDuration(durationSec)

        return Journey(
            id = "itabus_${id ?: "${origin?.code}_${destination?.code}_$departureTimestamp"}",
            departureCity = StationNameFormatter.format(originCityFallback),
            arrivalCity = StationNameFormatter.format(destCityFallback),
            departureTime = depDt.toLocalTime(),
            arrivalTime = arrDt.toLocalTime(),
            duration = formattedDuration,
            transportType = TransitMode.BUS,
            date = depDt.toLocalDate(),
            legs = mappedLegs,
            transfers = transferNumber ?: 0,
            price = minPrice,
            priceState = if (minPrice != null) PriceState.Success(minPrice) else PriceState.Idle
        )
    }

    private fun parseDateTime(dateStr: String?): LocalDateTime? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(dateStr).toLocalDateTime() }
            .recoverCatching {
                // ISO with no colon in timezone, e.g. 2026-09-02T04:35:00+0200
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssXX", Locale.ROOT)
                OffsetDateTime.parse(dateStr, formatter).toLocalDateTime()
            }
            .recoverCatching { LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            .getOrNull()
    }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}

data class ItabusPlaceDto(
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("code")
    val code: String? = null
)

data class ItabusLegDto(
    @SerializedName("origin")
    val origin: String? = null,
    @SerializedName("destination")
    val destination: String? = null,
    @SerializedName("departure_timestamp")
    val departureTimestamp: String? = null,
    @SerializedName("arrival_timestamp")
    val arrivalTimestamp: String? = null,
    @SerializedName("origin_station_code")
    val originStationCode: String? = null,
    @SerializedName("destination_station_code")
    val destinationStationCode: String? = null,
    @SerializedName("service_name")
    val serviceName: String? = null
)
