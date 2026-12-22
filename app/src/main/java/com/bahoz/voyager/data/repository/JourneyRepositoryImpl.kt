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

class JourneyRepositoryImpl @Inject constructor(
    private val api: TransitousApi,
    private val flixbusApi: FlixbusApiService,
    private val regioJetApi: RegioJetApiService,
    private val regioJetLocationRepo: RegioJetLocationRepository,
    private val itabusApi: com.bahoz.voyager.data.remote.ItabusApiService,
    private val itabusLocationRepo: com.bahoz.voyager.data.repository.ItabusLocationRepository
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
                Log.d("VoyagerGeocode", "Fetching MOTIS stations for apiQuery='$apiQuery' (rawQuery='$trimmedQuery')")
                coroutineScope {
                    val railDeferred = async {
                        runCatching {
                            api.geocode(query = apiQuery, type = "STOP", modes = "RAIL")
                        }.onFailure {
                            Log.e("VoyagerGeocode", "Transitous geocode with mode=RAIL failed for '$apiQuery'", it)
                        }.getOrDefault(emptyList())
                    }
                    val allDeferred = async {
                        runCatching {
                            api.geocode(query = apiQuery, type = "STOP")
                        }.onFailure {
                            Log.e("VoyagerGeocode", "Transitous geocode failed for '$apiQuery'", it)
                        }.getOrDefault(emptyList())
                    }

                    val initialMatches = (railDeferred.await() + allDeferred.await()).distinctBy { it.id }

                    // If a match has a parent administrative area (adminLevel 7 or 8) different from query,
                    // fetch parent rail stations so suburban/regional terminals (e.g. Gières -> Grenoble) are discovered
                    val parentCity = initialMatches
                        .flatMap { it.areas.orEmpty() }
                        .firstOrNull { it.adminLevel == 7.0 && !it.name.equals(apiQuery, ignoreCase = true) }
                        ?.name

                    val parentMatches = if (!parentCity.isNullOrBlank() && parentCity.length >= 3) {
                        runCatching {
                            api.geocode(query = parentCity, type = "STOP", modes = "RAIL")
                        }.getOrDefault(emptyList())
                    } else emptyList()

                    val allMatches = (initialMatches + parentMatches).distinctBy { it.id }
                    Log.d("VoyagerGeocode", "Transitous returned ${allMatches.size} combined matches for '$apiQuery'")

                    val rawStations = allMatches
                        .filter { it.type.equals("STOP", ignoreCase = true) }
                        .filter { it.isPermissiveRailStop() }
                        .filter { match ->
                            val cCode = match.country?.uppercase()
                            cCode == null || cCode in CityCategorizationEngine.EUROPEAN_COUNTRY_CODES
                        }
                        .map { it.toDomain() }

                    Log.d("VoyagerGeocode", "Filtered to ${rawStations.size} permissive rail European stations")
                    val categorized = CityCategorizationEngine.process(
                        rawStations = rawStations,
                        query = trimmedQuery,
                        transitMode = TransitMode.TRAIN
                    )
                    Log.d("VoyagerGeocode", "Categorized into ${categorized.size} stations for UI")
                    emit(Result.success(categorized))
                }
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
                            val formattedTime = "${dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"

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
                                val formattedMorning = "${morningTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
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

                            response.itineraries.map { itineraryDto ->
                                val domainLegs = itineraryDto.legs.map { it.toDomain() }
                                val startTimeDt = OffsetDateTime.parse(itineraryDto.startTime)
                                val endTimeDt = OffsetDateTime.parse(itineraryDto.endTime)

                                Journey(
                                    id = itineraryDto.id,
                                    departureCity = fromName,
                                    arrivalCity = toName,
                                    departureTime = startTimeDt.toLocalTime(),
                                    arrivalTime = endTimeDt.toLocalTime(),
                                    duration = formatDuration(itineraryDto.duration),
                                    transportType = TransitMode.TRAIN,
                                    date = startTimeDt.toLocalDate(),
                                    legs = domainLegs,
                                    transfers = itineraryDto.transfers,
                                    price = null,
                                    priceState = PriceState.Idle
                                )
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

                    val filteredTrips = (motisTrips + regioTrips).filter { trip ->
                        matchesRequestedRoute(trip, fromStationName, toStationName)
                    }

                    val combined = filteredTrips.sortedBy { it.departureTime }
                    emit(Result.success(combined))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    private fun com.bahoz.voyager.data.remote.dto.LegDto.toDomain(): Leg {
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

    private fun parseTimeToHHmm(timeStr: String?): String? {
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

    private fun parseRestrictionType(type: String?): Int {
        if (type == null) return 0
        return when (type.uppercase()) {
            "NOT_ALLOWED", "1", "NONE" -> 1
            "CALL_AGENCY", "2" -> 2
            "COORDINATE_WITH_DRIVER", "3" -> 3
            else -> 0
        }
    }

    private fun formatDuration(seconds: Long): String {
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }

    private fun normalizeCity(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val t = text.replace("İ", "I").replace("ı", "i")
        val nfd = java.text.Normalizer.normalize(t, java.text.Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{M}"), "").trim().lowercase()
    }

    private fun matchesCityOrAlias(cityName: String, aliases: List<String>, target: String): Boolean {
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

    private fun matchesRequestedRoute(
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
}
