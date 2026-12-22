package com.bahoz.voyager.data.remote.dto

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CountryCodeHelper
import com.bahoz.voyager.core.utils.FlixbusSanitizer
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

data class FlixCityDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("score")
    val score: Double? = null,
    @SerializedName("slug")
    val slug: String? = null,
    @SerializedName("country_code")
    val countryCode: String? = null,
    @SerializedName("country")
    val country: String? = null,
    @SerializedName("location")
    val location: FlixLocationDto? = null,
    @SerializedName("lat")
    val lat: Double? = null,
    @SerializedName("lon")
    val lon: Double? = null
) {
    fun toDomain(): Station {
        val latitude = location?.latitudeVal ?: lat ?: 0.0
        val longitude = location?.longitudeVal ?: lon ?: 0.0
        val normCountry = CountryCodeHelper.normalize(countryCode ?: country)?.uppercase()
        val cityName = name.orEmpty()
        val subtitle = if (cityName.isNotBlank() && !normCountry.isNullOrBlank()) {
            "$cityName, $normCountry"
        } else {
            cityName.ifBlank { normCountry }
        }
        return Station(
            id = id.orEmpty(),
            name = cityName,
            cityName = cityName,
            cityId = id,
            countryCode = normCountry,
            latitude = latitude,
            longitude = longitude,
            importance = (score ?: 0.0) + 100.0,
            subtitleLocation = subtitle,
            alternativeNames = CityAliasRegistry.getAliases(cityName).toList()
        )
    }
}

data class FlixbusSearchResponse(
    @SerializedName("trips")
    val trips: List<FlixbusTrip>? = null,
    @SerializedName("cities")
    val cities: Map<String, FlixCityDetailDto>? = null,
    @SerializedName("stations")
    val stations: Map<String, FlixStationDetailDto>? = null
)

data class FlixCityDetailDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("country_code")
    val countryCode: String? = null,
    @SerializedName("slug")
    val slug: String? = null
)

data class FlixStationDetailDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("city_id")
    val cityId: String? = null,
    @SerializedName("country_code")
    val countryCode: String? = null,
    @SerializedName("location")
    val location: FlixLocationDto? = null,
    @SerializedName("lat")
    val lat: Double? = null,
    @SerializedName("lon")
    val lon: Double? = null
) {
    val stationLat: Double
        get() = location?.latitudeVal ?: lat ?: 0.0

    val stationLon: Double
        get() = location?.longitudeVal ?: lon ?: 0.0
}

data class FlixLocationDto(
    @SerializedName("lat")
    val lat: Double? = null,
    @SerializedName("lon")
    val lon: Double? = null,
    @SerializedName("latitude")
    val latitude: Double? = null,
    @SerializedName("longitude")
    val longitude: Double? = null
) {
    val latitudeVal: Double
        get() = lat ?: latitude ?: 0.0

    val longitudeVal: Double
        get() = lon ?: longitude ?: 0.0
}

data class FlixbusTrip(
    @SerializedName("results")
    val results: Map<String, FlixbusResultItem>? = null
)

data class FlixbusResultItem(
    @SerializedName("uid")
    val uid: String? = null,
    @SerializedName("status")
    val status: String? = null,
    @SerializedName("departure")
    val departure: FlixDateTimeLocation? = null,
    @SerializedName("arrival")
    val arrival: FlixDateTimeLocation? = null,
    @SerializedName("duration")
    val duration: FlixDuration? = null,
    @SerializedName("price")
    val price: FlixbusPrice? = null,
    @SerializedName("transfer_type")
    val transferType: String? = null,
    @SerializedName("transfer_count")
    val transferCount: Int? = null,
    @SerializedName("line_name")
    val lineName: String? = null,
    @SerializedName("line_code")
    val lineCode: String? = null,
    @SerializedName("line_number")
    val lineNumber: String? = null,
    @SerializedName("transport_number")
    val transportNumber: String? = null,
    @SerializedName("trip_number")
    val tripNumber: String? = null,
    @SerializedName("bus_number")
    val busNumber: String? = null,
    @SerializedName("stops")
    val stops: List<FlixDateTimeLocation>? = null,
    @SerializedName("intermediate_stops")
    val intermediateStops: List<FlixDateTimeLocation>? = null,
    @SerializedName("intermediate_stations")
    val intermediateStations: List<String>? = null,
    @SerializedName("station_ids")
    val stationIds: List<String>? = null,
    @SerializedName("legs")
    val legs: List<FlixLegDto>? = null
) {
    fun toDomainItinerary(
        idFallback: String,
        fallbackFromCity: String,
        fallbackToCity: String,
        fallbackDate: LocalDate,
        cities: Map<String, FlixCityDetailDto>? = null,
        stations: Map<String, FlixStationDetailDto>? = null
    ): Journey {
        fun resolveLocationName(loc: FlixDateTimeLocation?, fallback: String): String {
            if (loc == null) return fallback
            if (!loc.stationId.isNullOrBlank() && stations != null && stations.containsKey(loc.stationId)) {
                val st = stations[loc.stationId]
                val stName = st?.name?.takeIf { it.isNotBlank() }
                if (stName != null) {
                    return StationNameFormatter.format(stName)
                }
            }
            if (!loc.cityId.isNullOrBlank() && cities != null && cities.containsKey(loc.cityId)) {
                val ct = cities[loc.cityId]
                val ctName = ct?.name?.takeIf { it.isNotBlank() }
                if (ctName != null) {
                    return StationNameFormatter.format(ctName)
                }
            }
            val rawName = loc.name?.takeIf { it.isNotBlank() } ?: fallback
            return StationNameFormatter.format(rawName)
        }

        fun resolveCoords(loc: FlixDateTimeLocation?): Pair<Double, Double> {
            if (loc == null) return 0.0 to 0.0
            if (!loc.stationId.isNullOrBlank() && stations != null && stations.containsKey(loc.stationId)) {
                val st = stations[loc.stationId]!!
                return st.stationLat to st.stationLon
            }
            return 0.0 to 0.0
        }

        fun extractBusNumber(legDto: FlixLegDto?): String? {
            val candidate = legDto?.lineCode
                ?: legDto?.lineNumber
                ?: legDto?.busNumber
                ?: legDto?.tripNumber
                ?: legDto?.transportNumber
                ?: legDto?.lineName
                ?: lineCode
                ?: lineNumber
                ?: busNumber
                ?: tripNumber
                ?: transportNumber
                ?: lineName

            if (!candidate.isNullOrBlank()) {
                val clean = candidate.trim()
                val stripped = if (clean.startsWith("FlixBus", ignoreCase = true)) {
                    clean.removePrefix("FlixBus").trim()
                } else clean
                if (stripped.isNotBlank()) return stripped
            }
            return null
        }

        fun buildIntermediateStops(
            rawStopsList: List<FlixDateTimeLocation>?,
            rawStationsList: List<String>?,
            fromName: String,
            toName: String,
            fromCoords: Pair<Double, Double>,
            toCoords: Pair<Double, Double>,
            startTime: LocalDateTime,
            endTime: LocalDateTime
        ): List<IntermediateStop> {
            val result = mutableListOf<IntermediateStop>()

            if (!rawStopsList.isNullOrEmpty()) {
                rawStopsList.forEach { stopLoc ->
                    val sName = resolveLocationName(stopLoc, "")
                    val coords = resolveCoords(stopLoc)
                    val timeStr = parseDateTime(stopLoc.date)?.toLocalTime()?.format(DateTimeFormatter.ofPattern("HH:mm"))
                    if (sName.isNotBlank() && !sName.equals(fromName, ignoreCase = true) && !sName.equals(toName, ignoreCase = true)) {
                        result.add(
                            IntermediateStop(
                                name = sName,
                                arrivalTime = timeStr,
                                departureTime = timeStr,
                                lat = coords.first,
                                lon = coords.second
                            )
                        )
                    }
                }
            } else if (!rawStationsList.isNullOrEmpty()) {
                rawStationsList.forEach { stIdOrName ->
                    val sName = if (stations?.containsKey(stIdOrName) == true) {
                        StationNameFormatter.format(stations[stIdOrName]?.name)
                    } else if (cities?.containsKey(stIdOrName) == true) {
                        StationNameFormatter.format(cities[stIdOrName]?.name)
                    } else {
                        StationNameFormatter.format(stIdOrName)
                    }
                    val coords = if (stations?.containsKey(stIdOrName) == true) {
                        val st = stations[stIdOrName]!!
                        st.stationLat to st.stationLon
                    } else 0.0 to 0.0

                    if (sName.isNotBlank() && !sName.equals(fromName, ignoreCase = true) && !sName.equals(toName, ignoreCase = true)) {
                        result.add(
                            IntermediateStop(
                                name = sName,
                                lat = coords.first,
                                lon = coords.second
                            )
                        )
                    }
                }
            }

            return result
        }

        val depTimeParsed = parseDateTime(departure?.date)
        val arrTimeParsed = parseDateTime(arrival?.date)

        val depTime = depTimeParsed?.toLocalTime() ?: LocalTime.of(8, 0)
        val arrTime = arrTimeParsed?.toLocalTime() ?: LocalTime.of(12, 0)
        val journeyDate = depTimeParsed?.toLocalDate() ?: fallbackDate

        val durationStr = when {
            duration != null && (duration.hours != null || duration.minutes != null) -> {
                val h = duration.hours ?: 0
                val m = duration.minutes ?: 0
                if (h > 0) "${h}h ${m}m" else "${m}m"
            }
            depTimeParsed != null && arrTimeParsed != null -> {
                val diffSeconds = java.time.Duration.between(depTimeParsed, arrTimeParsed).seconds.coerceAtLeast(0)
                val h = diffSeconds / 3600
                val m = (diffSeconds % 3600) / 60
                if (h > 0) "${h}h ${m}m" else "${m}m"
            }
            else -> "Direct"
        }

        val depCoords = resolveCoords(departure)
        val arrCoords = resolveCoords(arrival)
        val depCityResolved = resolveLocationName(departure, fallbackFromCity)
        val arrCityResolved = resolveLocationName(arrival, fallbackToCity)

        val totalTransfers = transferCount ?: (legs?.let { (it.size - 1).coerceAtLeast(0) } ?: 0)

        val mappedLegs = if (!legs.isNullOrEmpty()) {
            legs.mapIndexed { index, legDto ->
                val legDepDt = parseDateTime(legDto.departure?.date) ?: depTimeParsed ?: LocalDateTime.now()
                val legArrDt = parseDateTime(legDto.arrival?.date) ?: arrTimeParsed ?: LocalDateTime.now().plusHours(2)
                val legSecs = java.time.Duration.between(legDepDt, legArrDt).seconds.coerceAtLeast(60)

                val legFromCoords = resolveCoords(legDto.departure)
                val legToCoords = resolveCoords(legDto.arrival)
                val legFromResolved = resolveLocationName(legDto.departure, fallbackFromCity)
                val legToResolved = resolveLocationName(legDto.arrival, fallbackToCity)

                val busNumberStr = extractBusNumber(legDto)
                val stopsForLeg = buildIntermediateStops(
                    rawStopsList = legDto.stops ?: legDto.intermediateStops,
                    rawStationsList = legDto.intermediateStations ?: legDto.stationIds,
                    fromName = legFromResolved,
                    toName = legToResolved,
                    fromCoords = legFromCoords,
                    toCoords = legToCoords,
                    startTime = legDepDt,
                    endTime = legArrDt
                )

                Leg(
                    from = legFromResolved,
                    to = legToResolved,
                    startTime = legDepDt,
                    endTime = legArrDt,
                    durationSeconds = legSecs,
                    mode = "BUS",
                    lineName = "FlixBus",
                    headsign = legToResolved,
                    tripShortName = busNumberStr,
                    intermediateStops = stopsForLeg.map { it.name },
                    intermediateLocations = stopsForLeg.map { StopLocation(name = it.name, lat = it.lat, lon = it.lon) },
                    stops = stopsForLeg,
                    fromLat = legFromCoords.first,
                    fromLon = legFromCoords.second,
                    toLat = legToCoords.first,
                    toLon = legToCoords.second
                )
            }
        } else {
            val depDt = depTimeParsed ?: LocalDateTime.of(journeyDate, depTime)
            val arrDt = arrTimeParsed ?: LocalDateTime.of(journeyDate, arrTime)
            val sec = java.time.Duration.between(depDt, arrDt).seconds.coerceAtLeast(60)

            val busNumberStr = extractBusNumber(null)
            val rootStops = buildIntermediateStops(
                rawStopsList = stops ?: intermediateStops,
                rawStationsList = intermediateStations ?: stationIds,
                fromName = depCityResolved,
                toName = arrCityResolved,
                fromCoords = depCoords,
                toCoords = arrCoords,
                startTime = depDt,
                endTime = arrDt
            )

            listOf(
                Leg(
                    from = depCityResolved,
                    to = arrCityResolved,
                    startTime = depDt,
                    endTime = arrDt,
                    durationSeconds = sec,
                    mode = "BUS",
                    lineName = "FlixBus",
                    headsign = arrCityResolved,
                    tripShortName = busNumberStr,
                    intermediateStops = rootStops.map { it.name },
                    intermediateLocations = rootStops.map { StopLocation(name = it.name, lat = it.lat, lon = it.lon) },
                    stops = rootStops,
                    fromLat = depCoords.first,
                    fromLon = depCoords.second,
                    toLat = arrCoords.first,
                    toLon = arrCoords.second
                )
            )
        }

        val ticketPrice = price?.total

        val fromId = departure?.cityId ?: departure?.stationId
        val toId = arrival?.cityId ?: arrival?.stationId
        val fromParam = if (!fromId.isNullOrBlank()) fromId else FlixbusSanitizer.sanitizeCityNameForFlixbus(depCityResolved)
        val toParam = if (!toId.isNullOrBlank()) toId else FlixbusSanitizer.sanitizeCityNameForFlixbus(arrCityResolved)
        val dateStr = journeyDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        val localeLang = java.util.Locale.getDefault().language.ifBlank { "en" }
        val generatedBookingUrl = "https://shop.flixbus.com/search?departureCity=$fromParam&arrivalCity=$toParam&rideDate=$dateStr&adult=1&currency=EUR&_locale=$localeLang"

        return Journey(
            id = uid ?: idFallback,
            departureCity = depCityResolved,
            arrivalCity = arrCityResolved,
            departureTime = depTime,
            arrivalTime = arrTime,
            duration = durationStr,
            transportType = TransitMode.BUS,
            date = journeyDate,
            legs = mappedLegs,
            transfers = totalTransfers,
            price = ticketPrice,
            priceState = if (ticketPrice != null && ticketPrice > 0.0) PriceState.Success(ticketPrice) else PriceState.Idle,
            bookingUrl = generatedBookingUrl
        )
    }

    private fun parseDateTime(dateStr: String?): LocalDateTime? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(dateStr).toLocalDateTime() }
            .recoverCatching { LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            .recoverCatching { LocalDateTime.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) }
            .getOrNull()
    }
}

data class FlixDateTimeLocation(
    @SerializedName("date")
    val date: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("city_id")
    val cityId: String? = null,
    @SerializedName("station_id")
    val stationId: String? = null
)

data class FlixDuration(
    @SerializedName("hours")
    val hours: Int? = null,
    @SerializedName("minutes")
    val minutes: Int? = null
)

data class FlixLegDto(
    @SerializedName("ride_id")
    val rideId: String? = null,
    @SerializedName("departure")
    val departure: FlixDateTimeLocation? = null,
    @SerializedName("arrival")
    val arrival: FlixDateTimeLocation? = null,
    @SerializedName("line_name")
    val lineName: String? = null,
    @SerializedName("line_code")
    val lineCode: String? = null,
    @SerializedName("line_number")
    val lineNumber: String? = null,
    @SerializedName("transport_number")
    val transportNumber: String? = null,
    @SerializedName("trip_number")
    val tripNumber: String? = null,
    @SerializedName("bus_number")
    val busNumber: String? = null,
    @SerializedName("operator_id")
    val operatorId: String? = null,
    @SerializedName("brand_id")
    val brandId: String? = null,
    @SerializedName("stops")
    val stops: List<FlixDateTimeLocation>? = null,
    @SerializedName("intermediate_stops")
    val intermediateStops: List<FlixDateTimeLocation>? = null,
    @SerializedName("intermediate_stations")
    val intermediateStations: List<String>? = null,
    @SerializedName("station_ids")
    val stationIds: List<String>? = null
)

data class FlixbusPrice(
    @SerializedName("total")
    val total: Double? = null,
    @SerializedName("original")
    val original: Double? = null
)

data class FlixbusTripDetailsResponse(
    @SerializedName("uid")
    val uid: String? = null,
    @SerializedName("itinerary")
    val itinerary: List<FlixItineraryItemDto>? = null
)

data class FlixItineraryItemDto(
    @SerializedName("type")
    val type: String? = null,
    @SerializedName("line")
    val line: FlixLineDetailDto? = null,
    @SerializedName("brand")
    val brand: FlixBrandDto? = null,
    @SerializedName("segments")
    val segments: List<FlixSegmentDto>? = null
)

data class FlixLineDetailDto(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("destination")
    val destination: String? = null,
    @SerializedName("line_id")
    val lineId: Long? = null,
    @SerializedName("line_variation_id")
    val lineVariationId: Long? = null
)

data class FlixBrandDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null
)

data class FlixSegmentDto(
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("date")
    val date: String? = null,
    @SerializedName("arrival_date")
    val arrivalDate: String? = null,
    @SerializedName("departure_date")
    val departureDate: String? = null
)

data class FlixCountryNestedDto(
    @SerializedName("code")
    val code: String? = null,
    @SerializedName("name")
    val name: String? = null
)

data class FlixCityNestedDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("slug")
    val slug: String? = null
)

data class FlixStationAutocompleteDto(
    @SerializedName("id")
    val id: String? = null,
    @SerializedName("name")
    val name: String? = null,
    @SerializedName("address")
    val address: String? = null,
    @SerializedName("city")
    val city: FlixCityNestedDto? = null,
    @SerializedName("country")
    val country: FlixCountryNestedDto? = null,
    @SerializedName("location")
    val location: FlixLocationDto? = null,
    @SerializedName("score")
    val score: Double? = null
) {
    fun toDomain(): Station {
        val latitude = location?.latitudeVal ?: 0.0
        val longitude = location?.longitudeVal ?: 0.0
        val normCountry = CountryCodeHelper.normalize(country?.code)?.uppercase()
        val cityName = city?.name
        val subtitle = if (!cityName.isNullOrBlank() && !normCountry.isNullOrBlank()) {
            "$cityName, $normCountry"
        } else {
            cityName ?: normCountry
        }
        val aliases = (CityAliasRegistry.getAliases(cityName) + CityAliasRegistry.getAliases(name.orEmpty())).distinct().toList()
        return Station(
            id = id.orEmpty(),
            name = name.orEmpty(),
            cityName = cityName,
            cityId = city?.id,
            countryCode = normCountry,
            latitude = latitude,
            longitude = longitude,
            importance = score ?: 50.0,
            subtitleLocation = subtitle,
            alternativeNames = aliases
        )
    }
}
