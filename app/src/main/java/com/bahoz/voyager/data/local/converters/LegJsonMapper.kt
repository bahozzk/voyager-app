package com.bahoz.voyager.data.local.converters

import com.bahoz.voyager.domain.models.IntermediateStop
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.StopLocation
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.time.LocalDateTime

data class StopLocationJsonModel(
    val name: String,
    val lat: Double,
    val lon: Double
)

data class IntermediateStopJsonModel(
    val name: String,
    val arrivalTime: String? = null,
    val departureTime: String? = null,
    val lat: Double = 0.0,
    val lon: Double = 0.0,
    val pickupType: Int = 0,
    val dropOffType: Int = 0
)

data class LegJsonModel(
    val mode: String,
    val from: String,
    val to: String,
    val startTime: String,
    val endTime: String,
    val durationSeconds: Long,
    val headsign: String? = null,
    val lineName: String? = null,
    val tripShortName: String? = null,
    val intermediateStops: List<String> = emptyList(),
    val intermediateLocations: List<StopLocationJsonModel> = emptyList(),
    val stops: List<IntermediateStopJsonModel> = emptyList(),
    val fromLat: Double,
    val fromLon: Double,
    val toLat: Double,
    val toLon: Double,
    val points: String? = null,
    val polylinePrecision: Int = 6
)

object LegJsonMapper {
    private val gson = Gson()

    fun toJson(legs: List<Leg>): String {
        val dtos = legs.map {
            LegJsonModel(
                mode = it.mode,
                from = it.from,
                to = it.to,
                startTime = it.startTime.toString(),
                endTime = it.endTime.toString(),
                durationSeconds = it.durationSeconds,
                headsign = it.headsign,
                lineName = it.lineName,
                tripShortName = it.tripShortName,
                intermediateStops = it.intermediateStops,
                intermediateLocations = it.intermediateLocations.map { loc ->
                    StopLocationJsonModel(loc.name, loc.lat, loc.lon)
                },
                stops = it.stops.map { stop ->
                    IntermediateStopJsonModel(
                        name = stop.name,
                        arrivalTime = stop.arrivalTime,
                        departureTime = stop.departureTime,
                        lat = stop.lat,
                        lon = stop.lon,
                        pickupType = stop.pickupType,
                        dropOffType = stop.dropOffType
                    )
                },
                fromLat = it.fromLat,
                fromLon = it.fromLon,
                toLat = it.toLat,
                toLon = it.toLon,
                points = it.points,
                polylinePrecision = it.polylinePrecision
            )
        }
        return gson.toJson(dtos)
    }

    fun fromJson(json: String?): List<Leg> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val type = object : TypeToken<List<LegJsonModel>>() {}.type
            val dtos: List<LegJsonModel> = gson.fromJson(json, type) ?: emptyList()
            dtos.map {
                Leg(
                    mode = it.mode,
                    from = it.from,
                    to = it.to,
                    startTime = runCatching { LocalDateTime.parse(it.startTime) }.getOrDefault(LocalDateTime.now()),
                    endTime = runCatching { LocalDateTime.parse(it.endTime) }.getOrDefault(LocalDateTime.now()),
                    durationSeconds = it.durationSeconds,
                    headsign = it.headsign,
                    lineName = it.lineName,
                    tripShortName = it.tripShortName,
                    intermediateStops = it.intermediateStops,
                    intermediateLocations = it.intermediateLocations.map { loc ->
                        StopLocation(loc.name, loc.lat, loc.lon)
                    },
                    stops = it.stops.map { s ->
                        IntermediateStop(
                            name = s.name,
                            arrivalTime = s.arrivalTime,
                            departureTime = s.departureTime,
                            lat = s.lat,
                            lon = s.lon,
                            pickupType = s.pickupType,
                            dropOffType = s.dropOffType
                        )
                    },
                    fromLat = it.fromLat,
                    fromLon = it.fromLon,
                    toLat = it.toLat,
                    toLon = it.toLon,
                    points = it.points,
                    polylinePrecision = it.polylinePrecision
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
