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
import com.bahoz.voyager.core.alerts.TimetableWindowExceededException
import retrofit2.HttpException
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
                val shouldQueryMotisFallback = trimmedQuery.length >= 3 &&
                    (stations.isEmpty() || (stations.size <= 2 && stations.none { it.isCityGroupHeader }))
                val finalStations = if (shouldQueryMotisFallback) {
                    val motisExtras = fetchStrictMotisRailFallback(
                        query = trimmedQuery,
                        existingStations = stations,
                        limit = 20 - stations.size
                    )
                    if (motisExtras.isNotEmpty()) {
                        Log.d("VoyagerGeocode", "MOTIS fallback appended ${motisExtras.size} rail stops for '$trimmedQuery'")
                    }
                    stations + motisExtras
                } else {
                    stations
                }
                emit(Result.success(finalStations))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("VoyagerGeocode", "Failed to fetch stations for query='$trimmedQuery', mode=$transitMode: ${e.message}", e)
            emit(Result.failure(e))
        }
    }

    private val motisEuropeanCountries = setOf(
        "AT", "BE", "BA", "BG", "HR", "CZ", "DK", "EE", "FI", "FR", "DE", "GB", "GR", "HU", "IE",
        "IT", "LV", "LT", "LU", "ME", "NL", "MK", "NO", "PL", "PT", "RO", "RS", "SK", "SI", "ES",
        "SE", "CH", "TR", "AD", "AL", "LI", "MC", "SM", "VA", "XK"
    )
    private val motisBlockedIdTokens = setOf(
        "flixbus", "showmebus", "blablacar", "itabus", "iett", "eshot",
        "mardin", "kocaeli", "tr-ankara_", "parnumaa"
    )
    private val motisBlockedNameTokens = setOf(
        "bus station", "bus stop", "otogar", "coach station", "hotell", "hotel"
    )
    private val motisRailModes = setOf(
        "RAIL", "HIGHSPEED_RAIL", "LONG_DISTANCE",
        "INTERREGIONAL_RAIL", "REGIONAL_RAIL", "SUBURBAN", "NIGHT_RAIL"
    )
    private val motisEmptyModeRailFeeds = setOf(
        "-tcdd_", "-digitraffic_", "-elron_", "-ltg-link_", "lv-pieturas_pv-",
        "-railway_", "-railway-", "-zfbih_", "-zpcg_", "-bdz_", "-mav_",
        "-sncf_", "-horaires-sncf_", "-delfi_", "-national-rail_", "-sncb_",
        "-hellenic-train_", "-polish-trains_", "-transport-for-ireland_",
        "-zr-north-macedonia_", "-entur_", "-trafiklab_", "comboios", "-iryo_",
        "-trenitalia_", "-db_", "-obb_", "-oebb_", "-sbb_", "-renfe_", "-cp_",
        "-vr_", "-sj_", "-vy_", "-dsb_", "-zssk_", "-cd_", "-cfr_", "-cfl_",
        "-pkp_", "-hz_", "-sz_"
    )

    private suspend fun fetchStrictMotisRailFallback(
        query: String,
        existingStations: List<Station>,
        limit: Int
    ): List<Station> {
        if (limit <= 0) return emptyList()
        val rawMatches = try {
            api.geocode(query = query, type = "STOP")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("VoyagerGeocode", "MOTIS fallback geocode failed for '$query': ${e.message}")
            return emptyList()
        }
        if (rawMatches.isEmpty()) return emptyList()

        val acceptedKeys = existingStations.mapTo(HashSet()) { st ->
            "${st.countryCode.orEmpty().uppercase(java.util.Locale.ROOT)}|${normalizeStationKey(st.name)}"
        }
        val out = ArrayList<Station>(minOf(limit, rawMatches.size))

        for (match in rawMatches) {
            if (out.size >= limit) break
            if (!isStrictMotisRailStop(match)) continue

            val domain = match.toDomain()
            val cc = domain.countryCode.orEmpty().uppercase(java.util.Locale.ROOT)
            val normKey = normalizeStationKey(domain.name)
            if (normKey.isEmpty()) continue
            val dedupKey = "$cc|$normKey"

            if (dedupKey in acceptedKeys) continue
            val isNearExisting = existingStations.any { st ->
                val sameCountry = cc.isBlank() || st.countryCode.isNullOrBlank() || st.countryCode.equals(cc, ignoreCase = true)
                val stNorm = normalizeStationKey(st.name)
                sameCountry && stNorm.length >= 3 && normKey.length >= 3 &&
                    isWithinKm(st.latitude, st.longitude, domain.latitude, domain.longitude, 0.5) &&
                    (normKey == stNorm || normKey.contains(stNorm) || stNorm.contains(normKey))
            }
            if (isNearExisting) continue
            val isNearAccepted = out.any { st ->
                st.countryCode.equals(cc, ignoreCase = true) &&
                    normalizeStationKey(st.name) == normKey &&
                    isWithinKm(st.latitude, st.longitude, domain.latitude, domain.longitude, 1.5)
            }
            if (isNearAccepted) continue

            acceptedKeys.add(dedupKey)
            out.add(domain)
        }
        return out
    }

    private fun isStrictMotisRailStop(match: com.bahoz.voyager.data.remote.dto.MatchDto): Boolean {
        if (match.type != null && !match.type.equals("STOP", ignoreCase = true)) return false
        if (match.lat !in 34.0..72.0 || match.lon !in -12.0..45.5) return false

        val cc = match.country?.uppercase(java.util.Locale.ROOT)
        if (!cc.isNullOrBlank() && cc !in motisEuropeanCountries) return false

        val lowerId = match.id.lowercase(java.util.Locale.ROOT)
        if (motisBlockedIdTokens.any { it in lowerId }) return false

        val lowerName = match.name.lowercase(java.util.Locale.ROOT)
        if (motisBlockedNameTokens.any { it in lowerName }) return false

        val upperModes = match.modes.orEmpty().map { it.uppercase(java.util.Locale.ROOT) }
        return if (upperModes.isNotEmpty()) {
            upperModes.any { it in motisRailModes }
        } else {
            motisEmptyModeRailFeeds.any { it in lowerId }
        }
    }

    private fun isWithinKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double, maxKm: Double): Boolean {
        val dLat = (lat2 - lat1) * 111.0
        val avgLatRad = Math.toRadians((lat1 + lat2) * 0.5)
        val dLon = (lon2 - lon1) * 111.0 * kotlin.math.cos(avgLatRad)
        return (dLat * dLat + dLon * dLon) <= (maxKm * maxKm)
    }

    private fun normalizeStationKey(text: String): String {
        if (text.isEmpty()) return ""
        val folded = text
            .replace("İ", "I").replace("ı", "i")
            .replace("ß", "ss")
            .replace("ø", "o").replace("Ø", "O")
            .replace("œ", "oe").replace("Œ", "OE")
            .replace("æ", "ae").replace("Æ", "AE")
            .replace("ł", "l").replace("Ł", "L")
        val nfd = java.text.Normalizer.normalize(folded, java.text.Normalizer.Form.NFD)
        val out = StringBuilder(nfd.length)
        var lastWasSpace = true
        for (i in 0 until nfd.length) {
            val ch = nfd[i]
            val type = Character.getType(ch)
            if (
                type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt()
            ) continue
            val lc = ch.lowercaseChar()
            if ((lc in 'a'..'z') || (lc in '0'..'9')) {
                out.append(lc)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                out.append(' ')
                lastWasSpace = true
            }
        }
        if (out.isNotEmpty() && out[out.length - 1] == ' ') out.setLength(out.length - 1)
        return out.toString()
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
                            val cleanDateTime = dateTime.withSecond(0).withNano(0)
                            val requestedInstant = cleanDateTime.atOffset(java.time.ZoneOffset.UTC)
                            val queryDateTime = if (fromIsMeta) cleanDateTime.minusMinutes(25) else cleanDateTime
                            val formattedTime = "${queryDateTime.withSecond(0).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
                            var usedMorningFallback = false
                            var windowExceeded: TimetableWindowExceededException? = null

                            val planFrom = if ((fromStationId.startsWith("curated", ignoreCase = true) || fromStationId.contains("_") || fromStationId.all { it.isDigit() }) && fromLat != null && fromLon != null && fromLat != 0.0) {
                                "$fromLat,$fromLon"
                            } else if (fromStationId.contains(",") && fromStationId.matches(Regex("^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$"))) {
                                fromStationId
                            } else if (fromLat != null && fromLon != null && fromLat != 0.0 && (fromStationId.isBlank() || fromStationId.startsWith("curated", ignoreCase = true))) {
                                "$fromLat,$fromLon"
                            } else {
                                fromStationId
                            }

                            val planTo = if ((toStationId.startsWith("curated", ignoreCase = true) || toStationId.contains("_") || toStationId.all { it.isDigit() }) && toLat != null && toLon != null && toLat != 0.0) {
                                "$toLat,$toLon"
                            } else if (toStationId.contains(",") && toStationId.matches(Regex("^-?\\d+(\\.\\d+)?,-?\\d+(\\.\\d+)?$"))) {
                                toStationId
                            } else if (toLat != null && toLon != null && toLat != 0.0 && (toStationId.isBlank() || toStationId.startsWith("curated", ignoreCase = true))) {
                                "$toLat,$toLon"
                            } else {
                                toStationId
                            }

                            Log.d("VoyagerPlan", "REQ fromId=$fromStationId ($fromStationName) toId=$toStationId ($toStationName) plan=$planFrom->$planTo meta=$fromIsMeta/$toIsMeta dt=$dateTime qTime=$formattedTime")
                            val (firstResp, firstErr) = planMotisSafe(planFrom, planTo, formattedTime, dateTime.toLocalDate())
                            var response = firstResp
                            if (firstErr != null) windowExceeded = firstErr
                            val coordFrom = if (fromLat != null && fromLon != null && fromLat != 0.0) "$fromLat,$fromLon" else null
                            val coordTo = if (toLat != null && toLon != null && toLat != 0.0) "$toLat,$toLon" else null
                            if (windowExceeded == null && (response == null || response.itineraries.isEmpty()) && coordFrom != null && coordTo != null && (planFrom != coordFrom || planTo != coordTo)) {
                                Log.d("VoyagerPlan", "Falling back to coordinate-based route planning: $coordFrom -> $coordTo")
                                val (cResp, cErr) = planMotisSafe(coordFrom, coordTo, formattedTime, dateTime.toLocalDate())
                                if (cErr != null) windowExceeded = cErr
                                response = cResp ?: response
                            }
                            if (windowExceeded == null && (response == null || response.itineraries.isEmpty()) && (dateTime.hour >= 20 || dateTime.hour < 6)) {
                                val morningTime = if (cleanDateTime.hour >= 20) cleanDateTime.plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0) else cleanDateTime.withHour(8).withMinute(0).withSecond(0).withNano(0)
                                usedMorningFallback = true
                                val morningQuery = if (fromIsMeta) morningTime.minusMinutes(25) else morningTime
                                val formattedMorning = "${morningQuery.withSecond(0).withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)}Z"
                                val actualFrom = coordFrom ?: planFrom
                                val actualTo = coordTo ?: planTo
                                Log.d("VoyagerPlan", "Late-night schedule empty, querying morning departure at $formattedMorning: $actualFrom -> $actualTo")
                                val (mResp, mErr) = planMotisSafe(actualFrom, actualTo, formattedMorning, morningTime.toLocalDate())
                                if (mErr != null && mResp == null) windowExceeded = mErr
                                response = mResp ?: response
                            }
                            if (response == null) { Log.w("VoyagerPlan", "RESP NULL windowExceeded=$windowExceeded"); return@runCatching Pair(emptyList<Journey>(), windowExceeded) }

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

                            Log.d("VoyagerPlan", "RAW count=${response.itineraries.size} first=${response.itineraries.firstOrNull()?.startTime} last=${response.itineraries.lastOrNull()?.startTime} morning=$usedMorningFallback")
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
                            val timeFiltered = if (!usedMorningFallback) {
                                mapped.filter { it.first >= requestedInstant }
                            } else {
                                mapped
                            }
                            val items = timeFiltered.map { it.second }.distinctBy { j ->
                                Triple(j.legs.firstOrNull()?.from.orEmpty(), j.legs.lastOrNull()?.to.orEmpty(), "${j.departureTime}-${j.arrivalTime}")
                            }
                            Log.d("VoyagerPlan", "FILTER mapped=${mapped.size} timeFiltered=${timeFiltered.size} items=${items.size} reqInst=$requestedInstant")
                            Pair(items, windowExceeded)
                        }.getOrElse { e -> if (e is CancellationException) throw e; Log.e("VoyagerPlan", "motisDeferred exception", e); Pair(emptyList(), null) }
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

                    val (motisTrips, windowExceeded) = motisDeferred.await()
                    val regioTrips = regioDeferred.await()
                    val filteredRegioTrips = regioTrips.filter { matchesRequestedRoute(it, fromStationName, toStationName) }
                    val combined = (motisTrips + filteredRegioTrips).sortedBy { it.departureTime }
                    if (combined.isEmpty() && windowExceeded != null) emit(Result.failure(windowExceeded))
                    else emit(Result.success(combined))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emit(Result.failure(e))
        }
    }

    private suspend fun planMotisSafe(from: String, to: String, time: String, reqDate: java.time.LocalDate): Pair<PlanResponseDto?, TimetableWindowExceededException?> = try {
        Pair(api.plan(from = from, to = to, time = time, transitModes = "RAIL,HIGHSPEED_RAIL,LONG_DISTANCE,REGIONAL_RAIL,SUBURBAN"), null)
    } catch (ce: CancellationException) {
        throw ce
    } catch (he: HttpException) {
        val body = runCatching { he.response()?.errorBody()?.string().orEmpty() }.getOrDefault("")
        Log.e("VoyagerPlan", "HTTP ${he.code()} from=$from to=$to time=$time body=${body.take(200)}")
        Pair(null, TimetableWindowExceededException.fromErrorBody(body, reqDate))
    } catch (e: Exception) {
        Log.e("VoyagerPlan", "planMotisSafe error from=$from to=$to time=$time", e)
        Pair(null, null)
    }
}
