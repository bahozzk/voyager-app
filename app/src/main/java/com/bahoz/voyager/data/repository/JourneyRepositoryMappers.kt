package com.bahoz.voyager.data.repository

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CityCategorizationEngine
import com.bahoz.voyager.core.utils.CountryCodeHelper
import com.bahoz.voyager.core.utils.StationNameCleaner
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.data.remote.FlixbusApiService
import com.bahoz.voyager.data.remote.RegioJetApiService
import com.bahoz.voyager.data.remote.TransitousApi
import com.bahoz.voyager.data.remote.dto.MatchDto
import com.bahoz.voyager.data.remote.dto.PlanResponseDto
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.PriceState
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.domain.models.TransportType
import com.bahoz.voyager.domain.repository.JourneyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.util.Log
import javax.inject.Inject
import kotlin.math.abs

    internal fun com.bahoz.voyager.data.remote.dto.LegDto.toDomain(): Leg {
        val startDt = OffsetDateTime.parse(startTime)
        val endDt = OffsetDateTime.parse(endTime)
        
        val stopLocations = intermediateStops?.mapNotNull { place ->
            if (place.lat != 0.0 && place.lon != 0.0) {
                com.bahoz.voyager.domain.models.StopLocation(
                    name = StationNameFormatter.format(place.name),
                    lat = place.lat,
                    lon = place.lon
                )
            } else null
        } ?: emptyList()

        val stopsList = intermediateStops?.map { place ->
            com.bahoz.voyager.domain.models.IntermediateStop(
                name = StationNameFormatter.format(place.name),
                arrivalTime = parseTimeToHHmm(place.arrival),
                departureTime = parseTimeToHHmm(place.departure),
                lat = place.lat,
                lon = place.lon,
                pickupType = parseRestrictionType(place.pickupType),
                dropOffType = parseRestrictionType(place.dropoffType)
            )
        } ?: emptyList()

        return Leg(
            mode = mode,
            from = StationNameFormatter.format(from.name),
            to = StationNameFormatter.format(to.name),
            startTime = startDt.toLocalDateTime(),
            endTime = endDt.toLocalDateTime(),
            durationSeconds = duration,
            headsign = headsign,
            lineName = displayName?.trim()?.takeIf { it.isNotBlank() } ?: routeShortName?.trim()?.takeIf { it.isNotBlank() },
            tripShortName = tripShortName?.trim()?.takeIf { it.isNotBlank() },
            intermediateStops = intermediateStops?.map { StationNameFormatter.format(it.name) } ?: emptyList(),
            intermediateLocations = stopLocations,
            stops = stopsList,
            fromLat = from.lat,
            fromLon = from.lon,
            toLat = to.lat,
            toLon = to.lon,
            points = legGeometry?.points,
            polylinePrecision = legGeometry?.precision ?: 6
        )
    }

    internal fun parseTimeToHHmm(timeStr: String?): String? {
        if (timeStr.isNullOrBlank()) return null
        return try {
            if (timeStr.contains("T")) {
                val odt = OffsetDateTime.parse(timeStr)
                odt.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
            } else if (timeStr.contains(":")) {
                timeStr.take(5)
            } else {
                val epoch = timeStr.toLongOrNull()
                if (epoch != null) {
                    val dt = java.time.Instant.ofEpochMilli(if (epoch < 1000000000000L) epoch * 1000 else epoch)
                        .atZone(java.time.ZoneId.systemDefault())
                    dt.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                } else null
            }
        } catch (_: Exception) {
            timeStr.take(5)
        }
    }

    internal fun parseRestrictionType(type: String?): Int {
        if (type == null) return 0
        return when (type.uppercase()) {
            "NOT_ALLOWED", "1", "NONE" -> 1
            "CALL_AGENCY", "2" -> 2
            "COORDINATE_WITH_DRIVER", "3" -> 3
            else -> 0
        }
    }

    internal fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }

    internal fun normalizeCity(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val t = text.replace("İ", "I").replace("ı", "i")
        val nfd = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{M}"), "").trim().lowercase()
    }

    internal fun matchesCityOrAlias(cityName: String, aliases: List<String>, target: String): Boolean {
        val normTarget = normalizeCity(target)
        if (normTarget.isBlank()) return true
        val normCity = normalizeCity(cityName)
        if (normCity.isNotBlank()) {
            if (normCity == normTarget || normTarget.contains(normCity) || normCity.contains(normTarget)) return true
        }
        for (a in aliases) {
            val normA = normalizeCity(a)
            if (normA.isNotBlank()) {
                if (normA == normTarget || normTarget.contains(normA) || normA.contains(normTarget)) return true
            }
        }
        val regAliases = CityAliasRegistry.getAliases(target).map { normalizeCity(it) }
        if (regAliases.any { it == normCity || aliases.any { a -> normalizeCity(a) == it } }) return true

        return false
    }

    internal fun matchesRequestedRoute(
        trip: Journey,
        fromStationName: String?,
        toStationName: String?
    ): Boolean {
        if (fromStationName.isNullOrBlank() && toStationName.isNullOrBlank()) return true

        val cleanReqTo = toStationName?.let { StationNameCleaner.cleanCityName(it) }
            ?.takeIf { it.isNotBlank() && !it.equals("Europe", ignoreCase = true) }

        if (cleanReqTo != null) {
            val normReqTo = normalizeCity(cleanReqTo)
            val tripArrCity = trip.arrivalCity
            val tripArrStation = trip.legs.lastOrNull()?.to ?: tripArrCity
            val cleanTripArrCity = StationNameCleaner.cleanCityName(tripArrCity)
            val normArrCity = normalizeCity(cleanTripArrCity)
            val normArrStation = normalizeCity(tripArrStation)

            val arrMatches = normArrCity.contains(normReqTo) ||
                    normReqTo.contains(normArrCity) ||
                    normArrStation.contains(normReqTo) ||
                    CityAliasRegistry.getAliases(cleanReqTo).any { alias ->
                        val normAlias = normalizeCity(alias)
                        normArrCity.contains(normAlias) || normArrStation.contains(normAlias)
                    }

            if (!arrMatches) {
                Log.w("VoyagerPlan", "Filtered out mismatched trip: expected arrival '$cleanReqTo' but trip arrives at '$tripArrCity' ($tripArrStation)")
                return false
            }
        }

        val cleanReqFrom = fromStationName?.let { StationNameCleaner.cleanCityName(it) }
            ?.takeIf { it.isNotBlank() && !it.equals("Europe", ignoreCase = true) }

        if (cleanReqFrom != null) {
            val normReqFrom = normalizeCity(cleanReqFrom)
            val tripDepCity = trip.departureCity
            val tripDepStation = trip.legs.firstOrNull()?.from ?: tripDepCity
            val cleanTripDepCity = StationNameCleaner.cleanCityName(tripDepCity)
            val normDepCity = normalizeCity(cleanTripDepCity)
            val normDepStation = normalizeCity(tripDepStation)

            val depMatches = normDepCity.contains(normReqFrom) ||
                    normReqFrom.contains(normDepCity) ||
                    normDepStation.contains(normReqFrom) ||
                    CityAliasRegistry.getAliases(cleanReqFrom).any { alias ->
                        val normAlias = normalizeCity(alias)
                        normDepCity.contains(normAlias) || normDepStation.contains(normAlias)
                    }

            if (!depMatches) {
                Log.w("VoyagerPlan", "Filtered out mismatched trip: expected departure '$cleanReqFrom' but trip departs from '$tripDepCity' ($tripDepStation)")
                return false
            }
        }

        return true
    }
