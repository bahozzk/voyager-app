package com.bahoz.voyager.data.repository

import com.bahoz.voyager.core.utils.CityAliasRegistry
import com.bahoz.voyager.core.utils.CityCategorizationEngine
import com.bahoz.voyager.core.utils.CountryCodeHelper
import com.bahoz.voyager.core.utils.StationNameCleaner
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.data.remote.FlixbusApiService
import com.bahoz.voyager.data.remote.RegioJetApiService
import com.bahoz.voyager.data.remote.TransitousApi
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

class JourneyRepositoryImpl @Inject constructor(
    private val api: TransitousApi,
    private val flixbusApi: FlixbusApiService,
    private val regioJetApi: RegioJetApiService,
    private val regioJetLocationRepo: RegioJetLocationRepository,
    private val itabusApi: com.bahoz.voyager.data.remote.ItabusApiService,
    private val itabusLocationRepo: com.bahoz.voyager.data.repository.ItabusLocationRepository,
    private val trainlineStationRepo: TrainlineStationRepository
) : JourneyRepository {

    private val flixbusCityIdCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    private suspend fun resolveFlixbusCityId(
        stationId: String,
        stationName: String?
    ): String? {
        // 1. Check in-memory cache by stationId
        flixbusCityIdCache[stationId]?.let { return it }

        // 2. Check in-memory cache by normalized stationName
        if (!stationName.isNullOrBlank()) {
            val normName = stationName.trim().lowercase()
            flixbusCityIdCache[normName]?.let { return it }
        }

        // 3. Derive candidate search queries for FlixBus autocomplete/cities
        val rawName = stationName ?: stationId
        val cleanName = com.bahoz.voyager.core.utils.FlixbusSanitizer.sanitizeCityNameForFlixbus(rawName)
        val canonicalQuery = CityAliasRegistry.resolveQueryForApi(cleanName)
        val extractedCity = CityCategorizationEngine.extractCityFromStationName(rawName)
        val candidates = listOf(canonicalQuery, cleanName, extractedCity, rawName)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        for (candidate in candidates) {
            val cities = runCatching {
                flixbusApi.autocompleteCities(query = candidate, lang = "en")
            }.getOrNull()

            val foundCityId = cities?.firstOrNull { !it.id.isNullOrBlank() }?.id
            if (foundCityId != null) {
                flixbusCityIdCache[stationId] = foundCityId
                if (!stationName.isNullOrBlank()) {
                    flixbusCityIdCache[stationName.trim().lowercase()] = foundCityId
                }
                return foundCityId
            }
        }

        // 4. Fallback to autocompleteStations to grab its parent city.id
        val stations = runCatching {
            flixbusApi.autocompleteStations(query = cleanName, lang = "en")
        }.getOrNull()
        val stationCityId = stations?.firstOrNull { it.id == stationId }?.city?.id
            ?: stations?.firstOrNull { !it.city?.id.isNullOrBlank() }?.city?.id
        if (stationCityId != null) {
            flixbusCityIdCache[stationId] = stationCityId
            return stationCityId
        }

        return null
    }

    override fun getStations(query: String, transitMode: TransitMode): Flow<Result<List<Station>>> = flow {
        val trimmedQuery = query.trim()
        try {
            if (trimmedQuery.isBlank()) {
                emit(Result.success(emptyList()))
                return@flow
            }

            val apiQuery = CityAliasRegistry.resolveQueryForApi(trimmedQuery)

            if (transitMode == TransitMode.BUS) {
                Log.d("VoyagerGeocode", "Fetching FlixBus cities & stations for apiQuery='$apiQuery' (rawQuery='$trimmedQuery')")
                coroutineScope {
                    val citiesDeferred = async {
                        runCatching {
                            flixbusApi.autocompleteCities(query = apiQuery, lang = "en").map { it.toDomain() }
                        }.onFailure {
                            Log.e("VoyagerGeocode", "FlixBus autocompleteCities failed for '$apiQuery'", it)
                        }.getOrDefault(emptyList())
                    }
                    val stationsDeferred = async {
                        runCatching {
                            flixbusApi.autocompleteStations(query = apiQuery, lang = "en").map { it.toDomain() }
                        }.onFailure {
                            Log.e("VoyagerGeocode", "FlixBus autocompleteStations failed for '$apiQuery'", it)
                        }.getOrDefault(emptyList())
                    }

                    val cities = citiesDeferred.await()
                    val stations = stationsDeferred.await()

                    // Populate FlixBus city ID cache for fast lookup
                    cities.forEach { city ->
                        if (city.id.isNotBlank()) {
                            flixbusCityIdCache[city.id] = city.id
                            city.cityId?.let { flixbusCityIdCache[it] = it }
                            flixbusCityIdCache[city.name.lowercase().trim()] = city.id
                            city.cityName?.let { flixbusCityIdCache[it.lowercase().trim()] = city.id }
                            CityAliasRegistry.getAliases(city.cityName ?: city.name).forEach { alias ->
                                flixbusCityIdCache[alias.lowercase().trim()] = city.id
                            }
                        }
                    }
                    stations.forEach { st ->
                        if (st.id.isNotBlank() && !st.cityId.isNullOrBlank()) {
                            flixbusCityIdCache[st.id] = st.cityId
                        }
                    }

                    val rawStations = cities + stations
                    Log.d("VoyagerGeocode", "FlixBus returned ${cities.size} cities and ${stations.size} stations")
                    val categorized = CityCategorizationEngine.process(
                        rawStations = rawStations,
                        query = trimmedQuery,
                        transitMode = TransitMode.BUS
                    )
                    emit(Result.success(categorized))
                }
            } else {
                Log.d("VoyagerGeocode", "Searching local Trainline stations for query='$trimmedQuery'")
                val stations = trainlineStationRepo.search(query = trimmedQuery, limit = 20)
                Log.d("VoyagerGeocode", "Trainline returned ${stations.size} stations for '$trimmedQuery'")
                emit(Result.success(stations))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("VoyagerGeocode", "Failed to fetch stations for query='$trimmedQuery', mode=$transitMode: ${e.message}", e)
            emit(Result.failure(e))
        }
    }

    override fun getJourneyPlan(
        fromStationId: String,
        toStationId: String,
        dateTime: LocalDateTime,
        transitMode: TransitMode,
        fromStationName: String?,
        toStationName: String?,
        fromLat: Double?,
        fromLon: Double?,
        toLat: Double?,
        toLon: Double?
    ): Flow<Result<List<Journey>>> = flow {
        try {
            if (transitMode == TransitMode.BUS) {
                // Bus Mode: Tri-Engine Parallel Query (FlixBus + RegioJet + Itabus)
                coroutineScope {
                    val flixDeferred = async {
                        runCatching {
                            val formattedDate = dateTime.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

                            // Resolve FlixBus City IDs
                            val flixFromId = resolveFlixbusCityId(fromStationId, fromStationName)
                            val flixToId = resolveFlixbusCityId(toStationId, toStationName)

                            Log.d("VoyagerPlan", "FlixBus resolved IDs: from='$fromStationName' -> $flixFromId, to='$toStationName' -> $flixToId for date=$formattedDate")

                            if (flixFromId.isNullOrBlank() || flixToId.isNullOrBlank()) {
                                Log.w("VoyagerPlan", "Could not resolve FlixBus city IDs for from='$fromStationName' ($fromStationId), to='$toStationName' ($toStationId)")
                                return@runCatching emptyList<Journey>()
                            }

                            val searchResponse = flixbusApi.searchTrips(
                                fromCityId = flixFromId,
                                toCityId = flixToId,
                                departureDate = formattedDate
                            )
                            val citiesMap = searchResponse.cities
                            val stationsMap = searchResponse.stations

                            val trips = searchResponse.trips
                                ?.flatMap { it.results?.entries.orEmpty() }
                                ?.filter { it.value.status.equals("available", ignoreCase = true) }
                                ?.map { entry ->
                                    entry.value.toDomainItinerary(
                                        idFallback = entry.key,
                                        fallbackFromCity = fromStationName ?: flixFromId,
                                        fallbackToCity = toStationName ?: flixToId,
                                        fallbackDate = dateTime.toLocalDate(),
                                        cities = citiesMap,
                                        stations = stationsMap
                                    )
                                } ?: emptyList()

                            Log.d("VoyagerPlan", "FlixBus returned ${trips.size} trips for $fromStationName -> $toStationName")
                            trips
                        }.onFailure {
                            Log.e("VoyagerPlan", "FlixBus searchTrips failed: ${it.message}", it)
                        }.getOrDefault(emptyList())
                    }

                    val regioDeferred = async {
                        runCatching {
                            val formattedDate = dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))

                            val regioFromId = (if (!fromStationName.isNullOrBlank()) regioJetLocationRepo.searchCityIdLocally(fromStationName) else null)
                                ?: regioJetLocationRepo.searchCityIdLocally(fromStationId)

                            val regioToId = (if (!toStationName.isNullOrBlank()) regioJetLocationRepo.searchCityIdLocally(toStationName) else null)
                                ?: regioJetLocationRepo.searchCityIdLocally(toStationId)

                            val regioFromCity = regioFromId?.let { regioJetLocationRepo.getCityById(it) }
                            val regioToCity = regioToId?.let { regioJetLocationRepo.getCityById(it) }

                            val targetOrigin = fromStationName?.let { StationNameCleaner.cleanCityName(it) } ?: fromStationId
                            val targetDest = toStationName?.let { StationNameCleaner.cleanCityName(it) } ?: toStationId

                            val fromMatches = regioFromCity != null && (targetOrigin.isBlank() || matchesCityOrAlias(regioFromCity.name.orEmpty(), regioFromCity.aliases.orEmpty(), targetOrigin))
                            val toMatches = regioToCity != null && (targetDest.isBlank() || matchesCityOrAlias(regioToCity.name.orEmpty(), regioToCity.aliases.orEmpty(), targetDest))

                            if (regioFromId != null && regioToId != null && fromMatches && toMatches) {
                                val searchResponse = regioJetApi.searchRoutes(
                                    fromLocationId = regioFromId,
                                    toLocationId = regioToId,
                                    departureDate = formattedDate
                                )

                                val routes = searchResponse.routes.orEmpty()
                                    .filter { route ->
                                        // BUS mode: strictly keep routes with BUS vehicle types
                                        route.vehicleTypes?.any { it.equals("BUS", ignoreCase = true) } == true
                                    }

                                val fromCityName = regioFromCity?.name ?: fromStationName ?: fromStationId
                                val toCityName = regioToCity?.name ?: toStationName ?: toStationId

                                routes.map { route ->
                                    val depStation = regioJetLocationRepo.getStationById(route.departureStationId)
                                    val arrStation = regioJetLocationRepo.getStationById(route.arrivalStationId)
                                    route.toDomain(
                                        departureCityFallback = fromCityName,
                                        arrivalCityFallback = toCityName,
                                        departureStation = depStation,
                                        arrivalStation = arrStation,
                                        targetTransitMode = TransitMode.BUS
                                    )
                                }
                            } else {
                                emptyList()
                            }
                        }.getOrDefault(emptyList())
                    }

                    val itabusDeferred = async {
                        runCatching {
                            val itabusFromCode = (if (!fromStationName.isNullOrBlank()) itabusLocationRepo.searchItabusCityIdLocally(fromStationName) else null)
                                ?: itabusLocationRepo.searchItabusCityIdLocally(fromStationId)
                            val itabusToCode = (if (!toStationName.isNullOrBlank()) itabusLocationRepo.searchItabusCityIdLocally(toStationName) else null)
                                ?: itabusLocationRepo.searchItabusCityIdLocally(toStationId)

                            if (!itabusFromCode.isNullOrBlank() && !itabusToCode.isNullOrBlank()) {
                                val dateIso = dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                                val response = itabusApi.searchTravels(
                                    origin = itabusFromCode,
                                    destination = itabusToCode,
                                    dateStart = dateIso,
                                    adults = 1,
                                    children = 0
                                )

                                val routes = response.data?.outbound?.routes.orEmpty()
                                    .filter { it.available != false }

                                val fromCityName = itabusLocationRepo.getStationByCode(itabusFromCode)?.name ?: fromStationName ?: fromStationId
                                val toCityName = itabusLocationRepo.getStationByCode(itabusToCode)?.name ?: toStationName ?: toStationId

                                routes.map { route ->
                                    route.toDomain(
                                        originCityFallback = fromCityName,
                                        destCityFallback = toCityName
                                    )
                                }
                            } else {
                                emptyList()
                            }
                        }.getOrDefault(emptyList())
                    }

                    val flixTrips = flixDeferred.await()
                    val regioTrips = regioDeferred.await()
                    val itabusTrips = itabusDeferred.await()

                    val filteredTrips = (flixTrips + regioTrips + itabusTrips).filter { trip ->
                        matchesRequestedRoute(trip, fromStationName, toStationName)
                    }

                    val combined = filteredTrips.sortedWith(
                        compareBy<Journey> { trip ->
                            val depMatches = fromStationName != null && !fromStationName.contains("(All Stations)", ignoreCase = true) &&
                                    trip.departureCity.contains(fromStationName, ignoreCase = true)
                            val arrMatches = toStationName != null && !toStationName.contains("(All Stations)", ignoreCase = true) &&
                                    trip.arrivalCity.contains(toStationName, ignoreCase = true)
                            if (depMatches && arrMatches) 0 else if (depMatches || arrMatches) 1 else 2
                        }.thenBy { it.departureTime }
                    )
                    emit(Result.success(combined))
                }
            } else {
                // Train Mode: Dual-Engine Parallel Query (MOTIS + RegioJet Trains)
                coroutineScope {
                    val motisDeferred = async {
                        runCatching {
                            val fromIsMeta = trainlineStationRepo.isRootMetaStation(fromStationId)
                            val toIsMeta = trainlineStationRepo.isRootMetaStation(toStationId)
                            val requestedInstant = dateTime.atOffset(java.time.ZoneOffset.UTC)
                            val queryDateTime = if (fromIsMeta) dateTime.minusMinutes(25) else dateTime
                            val formattedTime = "${queryDateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
                            var usedMorningFallback = false

                            val planFrom = if ((fromStationId.startsWith("curated", ignoreCase = true) || fromStationId.contains("_")) && fromLat != null && fromLon != null && fromLat != 0.0) {
                                "$fromLat,$fromLon"
                            } else if (fromStationId.contains(",") && fromStationId.matches(Regex("^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$"))) {
                                fromStationId
                            } else if (fromLat != null && fromLon != null && fromLat != 0.0 && (fromStationId.isBlank() || fromStationId.startsWith("curated", ignoreCase = true))) {
                                "$fromLat,$fromLon"
                            } else {
                                fromStationId
                            }

                            val planTo = if ((toStationId.startsWith("curated", ignoreCase = true) || toStationId.contains("_")) && toLat != null && toLon != null && toLat != 0.0) {
                                "$toLat,$toLon"
                            } else if (toStationId.contains(",") && toStationId.matches(Regex("^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$"))) {
                                toStationId
                            } else if (toLat != null && toLon != null && toLat != 0.0 && (toStationId.isBlank() || toStationId.startsWith("curated", ignoreCase = true))) {
                                "$toLat,$toLon"
                            } else {
                                toStationId
                            }

                            var response = runCatching {
                                api.plan(
                                    from = planFrom,
                                    to = planTo,
                                    time = formattedTime,
                                    transitModes = "RAIL,HIGHSPEED_RAIL,LONG_DISTANCE,REGIONAL_RAIL,SUBURBAN"
                                )
                            }.getOrNull()

                            // Fallback to coordinates if station ID fails or returns 0 itineraries
                            val coordFrom = if (fromLat != null && fromLon != null && fromLat != 0.0) "$fromLat,$fromLon" else null
                            val coordTo = if (toLat != null && toLon != null && toLat != 0.0) "$toLat,$toLon" else null

                            if ((response == null || response.itineraries.isEmpty()) && coordFrom != null && coordTo != null && (planFrom != coordFrom || planTo != coordTo)) {
                                Log.d("VoyagerPlan", "Falling back to coordinate-based route planning: $coordFrom -> $coordTo")
                                response = runCatching {
                                    api.plan(
                                        from = coordFrom,
                                        to = coordTo,
                                        time = formattedTime,
                                        transitModes = "RAIL,HIGHSPEED_RAIL,LONG_DISTANCE,REGIONAL_RAIL,SUBURBAN"
                                    )
                                }.getOrNull() ?: response
                            }

                            // Fallback to morning departure (08:00) if search returns 0 results for late-night or early morning
                            if ((response == null || response.itineraries.isEmpty()) && (dateTime.hour >= 20 || dateTime.hour < 6)) {
                                val morningTime = if (dateTime.hour >= 20) {
                                    dateTime.plusDays(1).withHour(8).withMinute(0).withSecond(0)
                                } else {
                                    dateTime.withHour(8).withMinute(0).withSecond(0)
                                }
                                usedMorningFallback = true
                                val morningQuery = if (fromIsMeta) morningTime.minusMinutes(25) else morningTime
                                val formattedMorning = "${morningQuery.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
                                val actualFrom = coordFrom ?: planFrom
                                val actualTo = coordTo ?: planTo
                                Log.d("VoyagerPlan", "Late-night schedule empty, querying morning departure at $formattedMorning: $actualFrom -> $actualTo")
                                response = runCatching {
                                    api.plan(
                                        from = actualFrom,
                                        to = actualTo,
                                        time = formattedMorning,
                                        transitModes = "RAIL,HIGHSPEED_RAIL,LONG_DISTANCE,REGIONAL_RAIL,SUBURBAN"
                                    )
                                }.getOrNull() ?: response
                            }

                            if (response == null) return@runCatching emptyList<Journey>()

                            val rawFromName = response.from.name
                            val rawToName = response.to.name
                            val fromName = if (!fromStationName.isNullOrBlank() && !fromStationName.startsWith("curated", ignoreCase = true) && !fromStationName.contains(",")) {
                                fromStationName
                            } else if (rawFromName.equals("START", ignoreCase = true) && !fromStationName.isNullOrBlank()) {
                                fromStationName
                            } else {
                                StationNameFormatter.format(rawFromName)
                            }

                            val toName = if (!toStationName.isNullOrBlank() && !toStationName.startsWith("curated", ignoreCase = true) && !toStationName.contains(",")) {
                                toStationName
                            } else if (rawToName.equals("END", ignoreCase = true) && !toStationName.isNullOrBlank()) {
                                toStationName
                            } else {
                                StationNameFormatter.format(rawToName)
                            }

                            val mapped = response.itineraries.mapNotNull { itineraryDto ->
                                val trimmed = trimUrbanEdgeLegs(
                                    pairs = itineraryDto.legs.map { it to it.toDomain() },
                                    fromIsMeta = fromIsMeta,
                                    toIsMeta = toIsMeta,
                                    fromLat = fromLat,
                                    fromLon = fromLon,
                                    toLat = toLat,
                                    toLon = toLon
                                )
                                if (trimmed.isEmpty()) return@mapNotNull null
                                val domainLegs = trimmed.map { it.second }
                                val startTimeDt = OffsetDateTime.parse(trimmed.first().first.startTime)
                                val endTimeDt = OffsetDateTime.parse(trimmed.last().first.endTime)
                                val durSec = java.time.Duration.between(startTimeDt, endTimeDt).seconds.coerceAtLeast(60)
                                val nonWalkCount = domainLegs.count { !it.mode.equals("WALK", ignoreCase = true) }
                                startTimeDt to Journey(
                                    id = itineraryDto.id,
                                    departureCity = if (fromIsMeta) domainLegs.first().from else fromName,
                                    arrivalCity = if (toIsMeta) domainLegs.last().to else toName,
                                    departureTime = startTimeDt.toLocalTime(),
                                    arrivalTime = endTimeDt.toLocalTime(),
                                    duration = formatDuration(durSec),
                                    transportType = TransitMode.TRAIN,
                                    date = startTimeDt.toLocalDate(),
                                    legs = domainLegs,
                                    transfers = (nonWalkCount - 1).coerceAtLeast(0),
                                    price = null,
                                    priceState = PriceState.Idle
                                )
                            }
                            val timeFiltered = if (fromIsMeta && !usedMorningFallback) {
                                mapped.filter { it.first >= requestedInstant }.ifEmpty { mapped }
                            } else {
                                mapped
                            }
                            timeFiltered.map { it.second }.distinctBy { j ->
                                Triple(j.legs.firstOrNull()?.from.orEmpty(), j.legs.lastOrNull()?.to.orEmpty(), "${j.departureTime}-${j.arrivalTime}")
                            }
                        }.getOrDefault(emptyList())
                    }

                    val regioDeferred = async {
                        runCatching {
                            val formattedDate = dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                            val regioFromId = (if (!fromStationName.isNullOrBlank()) regioJetLocationRepo.searchCityIdLocally(fromStationName) else null)
                                ?: regioJetLocationRepo.searchCityIdLocally(fromStationId)
                            val regioToId = (if (!toStationName.isNullOrBlank()) regioJetLocationRepo.searchCityIdLocally(toStationName) else null)
                                ?: regioJetLocationRepo.searchCityIdLocally(toStationId)

                            val regioFromCity = regioFromId?.let { regioJetLocationRepo.getCityById(it) }
                            val regioToCity = regioToId?.let { regioJetLocationRepo.getCityById(it) }

                            val targetOrigin = fromStationName?.let { StationNameCleaner.cleanCityName(it) } ?: fromStationId
                            val targetDest = toStationName?.let { StationNameCleaner.cleanCityName(it) } ?: toStationId

                            val fromMatches = regioFromCity != null && (targetOrigin.isBlank() || matchesCityOrAlias(regioFromCity.name.orEmpty(), regioFromCity.aliases.orEmpty(), targetOrigin))
                            val toMatches = regioToCity != null && (targetDest.isBlank() || matchesCityOrAlias(regioToCity.name.orEmpty(), regioToCity.aliases.orEmpty(), targetDest))

                            if (regioFromId != null && regioToId != null && fromMatches && toMatches) {
                                val searchResponse = regioJetApi.searchRoutes(
                                    fromLocationId = regioFromId,
                                    toLocationId = regioToId,
                                    departureDate = formattedDate
                                )

                                val routes = searchResponse.routes.orEmpty()
                                    .filter { route ->
                                        // TRAIN mode: strictly keep routes with TRAIN vehicle types
                                        route.vehicleTypes?.any { it.equals("TRAIN", ignoreCase = true) } == true
                                    }

                                val fromCityName = regioFromCity?.name ?: fromStationName ?: fromStationId
                                val toCityName = regioToCity?.name ?: toStationName ?: toStationId

                                routes.map { route ->
                                    val depStation = regioJetLocationRepo.getStationById(route.departureStationId)
                                    val arrStation = regioJetLocationRepo.getStationById(route.arrivalStationId)
                                    route.toDomain(
                                        departureCityFallback = fromCityName,
                                        arrivalCityFallback = toCityName,
                                        departureStation = depStation,
                                        arrivalStation = arrStation,
                                        targetTransitMode = TransitMode.TRAIN
                                    )
                                }
                            } else {
                                emptyList()
                            }
                        }.getOrDefault(emptyList())
                    }

                    val motisTrips = motisDeferred.await()
                    val regioTrips = regioDeferred.await()

                    val filteredRegioTrips = regioTrips.filter { trip ->
                        matchesRequestedRoute(trip, fromStationName, toStationName)
                    }

                    val combined = (motisTrips + filteredRegioTrips).sortedBy { it.departureTime }
                    emit(Result.success(combined))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }
}
