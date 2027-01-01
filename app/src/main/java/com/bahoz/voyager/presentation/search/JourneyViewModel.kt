package com.bahoz.voyager.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.usecase.GetJourneyPlanUseCase
import com.bahoz.voyager.domain.usecase.GetStationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.data.remote.FlixbusApiService
import com.bahoz.voyager.data.remote.OsrmApiService
import com.bahoz.voyager.data.remote.dto.FlixItineraryItemDto
import com.bahoz.voyager.domain.models.IntermediateStop
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.core.alerts.*
import kotlinx.coroutines.Job
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class JourneyViewModel @Inject constructor(
    private val getStationsUseCase: GetStationsUseCase,
    private val getJourneyPlanUseCase: GetJourneyPlanUseCase,
    private val flixbusApi: FlixbusApiService,
    private val osrmApi: OsrmApiService,
    private val routeAlertChecker: RouteAlertChecker,
    private val routeAlertRepository: RouteAlertRepository,
    private val routeAlertScheduler: RouteAlertScheduler
) : ViewModel() {

    private val _searchState = MutableStateFlow(SearchState())
    val searchState = _searchState.asStateFlow()

    private val _resultsState = MutableStateFlow<ResultsState>(ResultsState.Idle)
    val resultsState = _resultsState.asStateFlow()
    private val _availabilityCheckState = MutableStateFlow<RouteAvailabilityCheckState>(RouteAvailabilityCheckState.Idle)
    val availabilityCheckState = _availabilityCheckState.asStateFlow()
    val activeAlerts: StateFlow<List<RouteAlert>> = routeAlertRepository.alerts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val pendingOpenAlert: StateFlow<RouteAlert?> = routeAlertRepository.pendingOpenAlert
    private var searchJob: Job? = null
    private var availabilityCheckJob: Job? = null

    private val _selectedItinerary = MutableStateFlow<Journey?>(null)
    val selectedItinerary = _selectedItinerary.asStateFlow()

    private val _fromSuggestions = MutableStateFlow<List<Station>>(emptyList())
    val fromSuggestions = _fromSuggestions.asStateFlow()

    private val _toSuggestions = MutableStateFlow<List<Station>>(emptyList())
    val toSuggestions = _toSuggestions.asStateFlow()

    private val _fromQuery = MutableStateFlow("")
    private val _toQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            combine(
                _fromQuery.debounce(250).distinctUntilChanged(),
                _searchState.map { it.transitMode }.distinctUntilChanged()
            ) { query, mode -> query to mode }
                .flatMapLatest { (query, mode) ->
                    val trimmed = query.trim()
                    val selectedStation = _searchState.value.fromStation
                    if (trimmed.length >= 2 && selectedStation == null) {
                        getStationsUseCase(trimmed, mode)
                    } else {
                        flowOf(Result.success(emptyList()))
                    }
                }
                .collect { result ->
                    _fromSuggestions.value = result.getOrDefault(emptyList())
                }
        }

        viewModelScope.launch {
            combine(
                _toQuery.debounce(250).distinctUntilChanged(),
                _searchState.map { it.transitMode }.distinctUntilChanged()
            ) { query, mode -> query to mode }
                .flatMapLatest { (query, mode) ->
                    val trimmed = query.trim()
                    val selectedStation = _searchState.value.toStation
                    if (trimmed.length >= 2 && selectedStation == null) {
                        getStationsUseCase(trimmed, mode)
                    } else {
                        flowOf(Result.success(emptyList()))
                    }
                }
                .collect { result ->
                    _toSuggestions.value = result.getOrDefault(emptyList())
                }
        }
    }

    fun setTransitMode(mode: TransitMode) {
        if (_searchState.value.transitMode != mode) {
            _searchState.update {
                it.copy(
                    transitMode = mode,
                    fromQuery = "",
                    toQuery = "",
                    fromStation = null,
                    toStation = null
                )
            }
            _fromQuery.value = ""
            _toQuery.value = ""
            _fromSuggestions.value = emptyList()
            _toSuggestions.value = emptyList()
        }
    }

    fun onFromQueryChanged(query: String) {
        _fromQuery.value = query
        val currentStation = _searchState.value.fromStation
        val currentFromQuery = _searchState.value.fromQuery
        val newStation = if (currentStation != null && (currentStation.name.equals(query, ignoreCase = true) || currentFromQuery.equals(query, ignoreCase = true))) {
            currentStation
        } else {
            null
        }
        _searchState.update { it.copy(fromQuery = query, fromStation = newStation) }
    }

    fun onToQueryChanged(query: String) {
        _toQuery.value = query
        val currentStation = _searchState.value.toStation
        val currentToQuery = _searchState.value.toQuery
        val newStation = if (currentStation != null && (currentStation.name.equals(query, ignoreCase = true) || currentToQuery.equals(query, ignoreCase = true))) {
            currentStation
        } else {
            null
        }
        _searchState.update { it.copy(toQuery = query, toStation = newStation) }
    }

    fun clearFromQuery() {
        _fromQuery.value = ""
        _searchState.update { it.copy(fromQuery = "", fromStation = null) }
        _fromSuggestions.value = emptyList()
    }

    fun clearToQuery() {
        _toQuery.value = ""
        _searchState.update { it.copy(toQuery = "", toStation = null) }
        _toSuggestions.value = emptyList()
    }

    fun selectFromStation(station: Station) {
        val cleanName = StationNameFormatter.format(station.name)
        val cCode = (station.countryCode ?: station.country)?.uppercase()
        val displayName = if (cCode != null && cCode.isNotBlank() && !cleanName.endsWith("($cCode)")) {
            "$cleanName ($cCode)"
        } else {
            cleanName
        }
        _fromQuery.value = displayName
        _searchState.update { it.copy(fromStation = station, fromQuery = displayName) }
        _fromSuggestions.value = emptyList()
    }

    fun selectToStation(station: Station) {
        val cleanName = StationNameFormatter.format(station.name)
        val cCode = (station.countryCode ?: station.country)?.uppercase()
        val displayName = if (cCode != null && cCode.isNotBlank() && !cleanName.endsWith("($cCode)")) {
            "$cleanName ($cCode)"
        } else {
            cleanName
        }
        _toQuery.value = displayName
        _searchState.update { it.copy(toStation = station, toQuery = displayName) }
        _toSuggestions.value = emptyList()
    }

    fun swapStations() {
        val current = _searchState.value
        val newFromStation = current.toStation
        val newToStation = current.fromStation
        val newFromQuery = current.toQuery
        val newToQuery = current.fromQuery

        _fromQuery.value = newFromQuery
        _toQuery.value = newToQuery
        _fromSuggestions.value = emptyList()
        _toSuggestions.value = emptyList()

        _searchState.update {
            it.copy(
                fromStation = newFromStation,
                toStation = newToStation,
                fromQuery = newFromQuery,
                toQuery = newToQuery
            )
        }
    }

    fun selectPopularRoute(fromStation: Station, toStation: Station) {
        _fromSuggestions.value = emptyList()
        _toSuggestions.value = emptyList()

        val fromClean = StationNameFormatter.format(fromStation.name)
        val fromCCode = (fromStation.countryCode ?: fromStation.country)?.uppercase()
        val fromDisplayName = if (!fromCCode.isNullOrBlank() && !fromClean.endsWith("($fromCCode)")) {
            "$fromClean ($fromCCode)"
        } else fromClean

        val toClean = StationNameFormatter.format(toStation.name)
        val toCCode = (toStation.countryCode ?: toStation.country)?.uppercase()
        val toDisplayName = if (!toCCode.isNullOrBlank() && !toClean.endsWith("($toCCode)")) {
            "$toClean ($toCCode)"
        } else toClean

        _fromQuery.value = fromDisplayName
        _toQuery.value = toDisplayName

        val now = LocalDateTime.now().withSecond(0).withNano(0)
        val sensibleDateTime = if (now.hour >= 21) {
            now.plusDays(1).withHour(8).withMinute(0).withSecond(0)
        } else if (now.hour < 6) {
            now.withHour(8).withMinute(0).withSecond(0)
        } else {
            now
        }

        _searchState.update {
            it.copy(
                fromQuery = fromDisplayName,
                toQuery = toDisplayName,
                fromStation = fromStation,
                toStation = toStation,
                transitMode = TransitMode.TRAIN,
                departureDateTime = sensibleDateTime,
                isResolvingStations = false
            )
        }
    }

    fun selectPopularRoute(
        fromCity: String,
        toCity: String,
        fromQueryTerm: String = fromCity,
        toQueryTerm: String = toCity
    ) {
        _fromSuggestions.value = emptyList()
        _toSuggestions.value = emptyList()
        _fromQuery.value = fromCity
        _toQuery.value = toCity

        viewModelScope.launch {
            val mode = TransitMode.TRAIN
            _searchState.update {
                it.copy(
                    fromQuery = fromCity,
                    toQuery = toCity,
                    fromStation = null,
                    toStation = null,
                    transitMode = mode,
                    isResolvingStations = true
                )
            }

            try {
                val fromDeferred = async {
                    runCatching {
                        getStationsUseCase(fromQueryTerm, mode)
                            .firstOrNull { it.isSuccess }
                            ?.getOrNull()
                            ?.firstOrNull()
                    }.getOrNull()
                }
                val toDeferred = async {
                    runCatching {
                        getStationsUseCase(toQueryTerm, mode)
                            .firstOrNull { it.isSuccess }
                            ?.getOrNull()
                            ?.firstOrNull()
                    }.getOrNull()
                }

                val resolvedFrom = fromDeferred.await()
                val resolvedTo = toDeferred.await()

                if (resolvedFrom != null) {
                    val cleanName = StationNameFormatter.format(resolvedFrom.name)
                    val cCode = (resolvedFrom.countryCode ?: resolvedFrom.country)?.uppercase()
                    val displayName = if (cCode != null && cCode.isNotBlank() && !cleanName.endsWith("($cCode)")) {
                        "$cleanName ($cCode)"
                    } else {
                        cleanName
                    }
                    _fromQuery.value = displayName
                    _searchState.update { it.copy(fromStation = resolvedFrom, fromQuery = displayName) }
                }

                if (resolvedTo != null) {
                    val cleanName = StationNameFormatter.format(resolvedTo.name)
                    val cCode = (resolvedTo.countryCode ?: resolvedTo.country)?.uppercase()
                    val displayName = if (cCode != null && cCode.isNotBlank() && !cleanName.endsWith("($cCode)")) {
                        "$cleanName ($cCode)"
                    } else {
                        cleanName
                    }
                    _toQuery.value = displayName
                    _searchState.update { it.copy(toStation = resolvedTo, toQuery = displayName) }
                }
            } finally {
                _searchState.update { it.copy(isResolvingStations = false) }
                _fromSuggestions.value = emptyList()
                _toSuggestions.value = emptyList()
            }
        }
    }

    fun onDateTimeChanged(dateTime: LocalDateTime) {
        _searchState.update { it.copy(departureDateTime = dateTime.withSecond(0).withNano(0)) }
    }

    fun planJourney() {
        val state = _searchState.value
        val fromStation = state.fromStation ?: return
        val toStation = state.toStation ?: return
        searchJob?.cancel(); availabilityCheckJob?.cancel()
        _availabilityCheckState.value = RouteAvailabilityCheckState.Idle
        searchJob = viewModelScope.launch {
            _resultsState.value = ResultsState.Loading
            getJourneyPlanUseCase(
                fromStationId = fromStation.id, toStationId = toStation.id, dateTime = state.departureDateTime,
                transitMode = state.transitMode, fromStationName = fromStation.name, toStationName = toStation.name,
                fromLat = fromStation.latitude, fromLon = fromStation.longitude, toLat = toStation.latitude, toLon = toStation.longitude
            ).collect { res ->
                res.onSuccess { j ->
                    _resultsState.value = ResultsState.Success(j, fromStation, toStation, state.departureDateTime, state.transitMode)
                    if (j.isEmpty() && state.transitMode == TransitMode.TRAIN && state.departureDateTime.toLocalDate().isAfter(LocalDate.now())) {
                        startNearbyCheck(fromStation, toStation, state.departureDateTime, null)
                    } else _availabilityCheckState.value = RouteAvailabilityCheckState.Idle
                }.onFailure { e ->
                    if (e is TimetableWindowExceededException) {
                        _resultsState.value = ResultsState.TimetableUnavailable(fromStation, toStation, state.departureDateTime, e.lastAvailableDate)
                        startNearbyCheck(fromStation, toStation, state.departureDateTime, e.lastAvailableDate)
                    } else _resultsState.value = ResultsState.Error(e.message ?: "Unknown error")
                }
            }
        }
    }

    private fun startNearbyCheck(from: Station, to: Station, dt: LocalDateTime, maxDate: LocalDate?) {
        availabilityCheckJob?.cancel()
        _availabilityCheckState.value = RouteAvailabilityCheckState.Checking
        availabilityCheckJob = viewModelScope.launch {
            val ok = routeAlertChecker.hasTrainOnNearbyDates(from.id, from.latitude, from.longitude, to.id, to.latitude, to.longitude, dt.toLocalDate(), maxDate)
            _availabilityCheckState.value = if (ok) RouteAvailabilityCheckState.Available else RouteAvailabilityCheckState.Unconfirmed
        }
    }

    fun enableRouteAlert(from: Station, to: Station, dt: LocalDateTime) {
        viewModelScope.launch { routeAlertRepository.addAlert(RouteAlert.create(from, to, dt)); routeAlertScheduler.schedulePeriodicCheck() }
    }

    fun removeAlert(alertId: String) {
        viewModelScope.launch { if (routeAlertRepository.removeAlert(alertId).isEmpty()) routeAlertScheduler.cancelPeriodicCheck() }
    }

    fun openAlertSearch(alert: RouteAlert) {
        val fromSt = Station(id = alert.fromStationId, name = alert.fromStationName, latitude = alert.fromLat, longitude = alert.fromLon)
        val toSt = Station(id = alert.toStationId, name = alert.toStationName, latitude = alert.toLat, longitude = alert.toLon)
        val fDisp = StationNameFormatter.format(fromSt.name)
        val tDisp = StationNameFormatter.format(toSt.name)
        _fromSuggestions.value = emptyList(); _toSuggestions.value = emptyList()
        _fromQuery.value = fDisp; _toQuery.value = tDisp
        _searchState.update { it.copy(fromQuery = fDisp, toQuery = tDisp, fromStation = fromSt, toStation = toSt, transitMode = TransitMode.TRAIN, departureDateTime = alert.openDateTime(), isResolvingStations = false) }
        planJourney()
    }

    fun consumePendingOpenAlert() = routeAlertRepository.consumePendingOpenAlert()

    private val cityCoordsCache = mutableMapOf<String, Pair<Double, Double>>()

    fun selectItinerary(itinerary: Journey) {
        _selectedItinerary.value = itinerary
        if (itinerary.id.startsWith("regiojet_") || itinerary.id.startsWith("itabus_")) {
            viewModelScope.launch {
                try {
                    val updatedLegs = itinerary.legs.map { leg ->
                        val (fromLat, fromLon) = if (leg.fromLat != 0.0) leg.fromLat to leg.fromLon else resolveStationCoords(leg.from)
                        val (toLat, toLon) = if (leg.toLat != 0.0) leg.toLat to leg.toLon else resolveStationCoords(leg.to)

                        if (leg.points == null && fromLat != 0.0 && toLat != 0.0) {
                            val roadPoints = mutableListOf<Pair<Double, Double>>()
                            roadPoints.add(fromLat to fromLon)
                            leg.stops.forEach { s ->
                                if (s.lat != 0.0 && s.lon != 0.0) roadPoints.add(s.lat to s.lon)
                            }
                            roadPoints.add(toLat to toLon)
                            val roadPolyline = fetchRoadHighwayPolyline(roadPoints)
                            leg.copy(
                                fromLat = fromLat,
                                fromLon = fromLon,
                                toLat = toLat,
                                toLon = toLon,
                                points = roadPolyline ?: leg.points,
                                polylinePrecision = if (roadPolyline != null) 6 else leg.polylinePrecision
                            )
                        } else {
                            leg.copy(fromLat = fromLat, fromLon = fromLon, toLat = toLat, toLon = toLon)
                        }
                    }
                    _selectedItinerary.value = itinerary.copy(legs = updatedLegs)
                } catch (_: Exception) {}
            }
        } else if (itinerary.transportType == TransitMode.BUS && itinerary.id.isNotBlank()) {
            viewModelScope.launch {
                try {
                    val locale = Locale.getDefault().language.ifBlank { "fr" }
                    val details = flixbusApi.getTripDetails(tripUid = itinerary.id, locale = locale)
                    val rideItems = details.itinerary?.filter { it.type.equals("ride", ignoreCase = true) }
                    if (!rideItems.isNullOrEmpty()) {
                        val currentLegs = itinerary.legs
                        val updatedLegs = if (currentLegs.size == rideItems.size) {
                            currentLegs.mapIndexed { index, currentLeg ->
                                enrichLegWithRide(currentLeg, rideItems[index], itinerary)
                            }
                        } else {
                            rideItems.mapIndexed { index, rideItem ->
                                val fallbackLeg = currentLegs.getOrNull(index)
                                enrichRideToLeg(rideItem, fallbackLeg, itinerary)
                            }
                        }
                        _selectedItinerary.value = itinerary.copy(legs = updatedLegs)
                    }
                } catch (e: Exception) {
                    // Graceful fallback: maintain existing journey legs
                }
            }
        }
    }

    private suspend fun resolveStationCoords(name: String): Pair<Double, Double> {
        val rawClean = name.replace(Regex("\\(.*?\\)"), "").trim()
        if (rawClean.isBlank()) return 0.0 to 0.0
        val key = rawClean.lowercase(Locale.ROOT)
        cityCoordsCache[key]?.let { return it }

        // 1. Try station autocomplete first for exact station terminal address & coordinates
        try {
            val stations = flixbusApi.autocompleteStations(query = rawClean, lang = "fr")
            val firstSt = stations.firstOrNull { it.location != null }
            if (firstSt?.location != null) {
                val coords = firstSt.location.latitudeVal to firstSt.location.longitudeVal
                if (coords.first != 0.0 && coords.second != 0.0) {
                    cityCoordsCache[key] = coords
                    return coords
                }
            }
        } catch (_: Exception) {}

        // 2. Try city autocomplete with sanitized city name
        var cleanCity = rawClean
        if (cleanCity.contains(",")) {
            cleanCity = cleanCity.substringBefore(",").trim()
        }
        cleanCity = cleanCity.replace(Regex("(?i)gare routi[èe]re"), "")
            .replace(Regex("(?i)gare centrale"), "")
            .replace(Regex("(?i)central bus station"), "")
            .replace(Regex("(?i)bus station"), "")
            .replace(Regex("(?i)zob"), "")
            .trim()

        if (cleanCity.isNotBlank()) {
            try {
                val cities = flixbusApi.autocompleteCities(query = cleanCity, lang = "fr")
                val firstCt = cities.firstOrNull { it.location != null || it.lat != null }
                if (firstCt != null) {
                    val coords = (firstCt.location?.latitudeVal ?: firstCt.lat ?: 0.0) to (firstCt.location?.longitudeVal ?: firstCt.lon ?: 0.0)
                    if (coords.first != 0.0 && coords.second != 0.0) {
                        cityCoordsCache[key] = coords
                        return coords
                    }
                }
            } catch (_: Exception) {}
        }

        return 0.0 to 0.0
    }

    private suspend fun fetchRoadHighwayPolyline(points: List<Pair<Double, Double>>): String? {
        val validPoints = points.filter { it.first != 0.0 && it.second != 0.0 }
        if (validPoints.size < 2) return null
        val coordStr = validPoints.joinToString(";") { "${it.second},${it.first}" } // lon,lat for OSRM
        return try {
            val response = osrmApi.getDrivingRoute(coordinates = coordStr, overview = "full", geometries = "polyline6")
            response.routes?.firstOrNull()?.geometry
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun enrichLegWithRide(currentLeg: Leg, ride: FlixItineraryItemDto, journey: Journey): Leg {
        val lineCode = ride.line?.code?.takeIf { it.isNotBlank() }
        val headsign = ride.line?.destination?.takeIf { it.isNotBlank() } ?: currentLeg.headsign
        val segments = ride.segments.orEmpty()

        var fromLat = currentLeg.fromLat
        var fromLon = currentLeg.fromLon
        var toLat = currentLeg.toLat
        var toLon = currentLeg.toLon

        if (fromLat == 0.0 || fromLon == 0.0) {
            val resolvedFrom = resolveStationCoords(currentLeg.from.ifBlank { journey.departureCity })
            if (resolvedFrom.first != 0.0) {
                fromLat = resolvedFrom.first
                fromLon = resolvedFrom.second
            }
        }
        if (toLat == 0.0 || toLon == 0.0) {
            val resolvedTo = resolveStationCoords(currentLeg.to.ifBlank { journey.arrivalCity })
            if (resolvedTo.first != 0.0) {
                toLat = resolvedTo.first
                toLon = resolvedTo.second
            }
        }

        val subStopsCount = if (segments.size > 2) segments.size - 2 else 0
        val latStep = if (fromLat != 0.0 && toLat != 0.0 && subStopsCount > 0) (toLat - fromLat) / (subStopsCount + 1) else 0.0
        val lonStep = if (fromLon != 0.0 && toLon != 0.0 && subStopsCount > 0) (toLon - fromLon) / (subStopsCount + 1) else 0.0

        val subStops = if (segments.size > 2) {
            segments.subList(1, segments.size - 1).mapIndexed { i, seg ->
                val arrTimeStr = parseTime(seg.arrivalDate ?: seg.date)
                val depTimeStr = parseTime(seg.departureDate ?: seg.date)
                val resolvedStopCoords = resolveStationCoords(seg.name.orEmpty())
                val stopLat = if (resolvedStopCoords.first != 0.0) resolvedStopCoords.first else if (fromLat != 0.0 && toLat != 0.0) fromLat + (i + 1) * latStep else 0.0
                val stopLon = if (resolvedStopCoords.second != 0.0) resolvedStopCoords.second else if (fromLon != 0.0 && toLon != 0.0) fromLon + (i + 1) * lonStep else 0.0
                IntermediateStop(
                    name = StationNameFormatter.format(seg.name.orEmpty()),
                    arrivalTime = arrTimeStr,
                    departureTime = depTimeStr,
                    lat = stopLat,
                    lon = stopLon
                )
            }
        } else emptyList()

        val intermediateLocs = subStops.map { stop ->
            com.bahoz.voyager.domain.models.StopLocation(
                name = stop.name,
                lat = stop.lat,
                lon = stop.lon
            )
        }

        // Build sequential highway points: Origin -> Intermediate Stops -> Destination
        val roadPoints = mutableListOf<Pair<Double, Double>>()
        if (fromLat != 0.0 && fromLon != 0.0) roadPoints.add(fromLat to fromLon)
        subStops.forEach { s ->
            if (s.lat != 0.0 && s.lon != 0.0) roadPoints.add(s.lat to s.lon)
        }
        if (toLat != 0.0 && toLon != 0.0) roadPoints.add(toLat to toLon)

        val roadPolyline = fetchRoadHighwayPolyline(roadPoints)

        return currentLeg.copy(
            tripShortName = lineCode ?: currentLeg.tripShortName,
            headsign = headsign,
            stops = subStops,
            intermediateStops = subStops.map { it.name },
            intermediateLocations = intermediateLocs,
            points = roadPolyline ?: currentLeg.points,
            polylinePrecision = if (roadPolyline != null) 6 else currentLeg.polylinePrecision,
            fromLat = fromLat,
            fromLon = fromLon,
            toLat = toLat,
            toLon = toLon
        )
    }

    private suspend fun enrichRideToLeg(ride: FlixItineraryItemDto, fallbackLeg: Leg?, journey: Journey): Leg {
        val segments = ride.segments.orEmpty()
        val firstSeg = segments.firstOrNull()
        val lastSeg = segments.lastOrNull()

        val fromName = firstSeg?.name?.takeIf { it.isNotBlank() } ?: fallbackLeg?.from ?: journey.departureCity
        val toName = lastSeg?.name?.takeIf { it.isNotBlank() } ?: fallbackLeg?.to ?: journey.arrivalCity

        val startDt = parseDateTime(firstSeg?.departureDate ?: firstSeg?.date) ?: fallbackLeg?.startTime ?: LocalDateTime.now()
        val endDt = parseDateTime(lastSeg?.arrivalDate ?: lastSeg?.date) ?: fallbackLeg?.endTime ?: LocalDateTime.now().plusHours(2)
        val sec = java.time.Duration.between(startDt, endDt).seconds.coerceAtLeast(60)

        var fromLat = fallbackLeg?.fromLat ?: 0.0
        var fromLon = fallbackLeg?.fromLon ?: 0.0
        var toLat = fallbackLeg?.toLat ?: 0.0
        var toLon = fallbackLeg?.toLon ?: 0.0

        if (fromLat == 0.0 || fromLon == 0.0) {
            val resolvedFrom = resolveStationCoords(fromName)
            if (resolvedFrom.first != 0.0) {
                fromLat = resolvedFrom.first
                fromLon = resolvedFrom.second
            }
        }
        if (toLat == 0.0 || toLon == 0.0) {
            val resolvedTo = resolveStationCoords(toName)
            if (resolvedTo.first != 0.0) {
                toLat = resolvedTo.first
                toLon = resolvedTo.second
            }
        }

        val subStopsCount = if (segments.size > 2) segments.size - 2 else 0
        val latStep = if (fromLat != 0.0 && toLat != 0.0 && subStopsCount > 0) (toLat - fromLat) / (subStopsCount + 1) else 0.0
        val lonStep = if (fromLon != 0.0 && toLon != 0.0 && subStopsCount > 0) (toLon - fromLon) / (subStopsCount + 1) else 0.0

        val lineCode = ride.line?.code?.takeIf { it.isNotBlank() }
        val headsign = ride.line?.destination?.takeIf { it.isNotBlank() } ?: toName

        val subStops = if (segments.size > 2) {
            segments.subList(1, segments.size - 1).mapIndexed { i, seg ->
                val arrTimeStr = parseTime(seg.arrivalDate ?: seg.date)
                val depTimeStr = parseTime(seg.departureDate ?: seg.date)
                val resolvedStopCoords = resolveStationCoords(seg.name.orEmpty())
                val stopLat = if (resolvedStopCoords.first != 0.0) resolvedStopCoords.first else if (fromLat != 0.0 && toLat != 0.0) fromLat + (i + 1) * latStep else 0.0
                val stopLon = if (resolvedStopCoords.second != 0.0) resolvedStopCoords.second else if (fromLon != 0.0 && toLon != 0.0) fromLon + (i + 1) * lonStep else 0.0
                IntermediateStop(
                    name = StationNameFormatter.format(seg.name.orEmpty()),
                    arrivalTime = arrTimeStr,
                    departureTime = depTimeStr,
                    lat = stopLat,
                    lon = stopLon
                )
            }
        } else emptyList()

        val intermediateLocs = subStops.map { stop ->
            com.bahoz.voyager.domain.models.StopLocation(
                name = stop.name,
                lat = stop.lat,
                lon = stop.lon
            )
        }

        // Build sequential highway points: Origin -> Intermediate Stops -> Destination
        val roadPoints = mutableListOf<Pair<Double, Double>>()
        if (fromLat != 0.0 && fromLon != 0.0) roadPoints.add(fromLat to fromLon)
        subStops.forEach { s ->
            if (s.lat != 0.0 && s.lon != 0.0) roadPoints.add(s.lat to s.lon)
        }
        if (toLat != 0.0 && toLon != 0.0) roadPoints.add(toLat to toLon)

        val roadPolyline = fetchRoadHighwayPolyline(roadPoints)

        return Leg(
            from = StationNameFormatter.format(fromName),
            to = StationNameFormatter.format(toName),
            startTime = startDt,
            endTime = endDt,
            durationSeconds = sec,
            mode = "BUS",
            lineName = "FlixBus",
            headsign = headsign,
            tripShortName = lineCode,
            stops = subStops,
            intermediateStops = subStops.map { it.name },
            intermediateLocations = intermediateLocs,
            points = roadPolyline ?: fallbackLeg?.points,
            polylinePrecision = if (roadPolyline != null) 6 else (fallbackLeg?.polylinePrecision ?: 6),
            fromLat = fromLat,
            fromLon = fromLon,
            toLat = toLat,
            toLon = toLon
        )
    }

    private fun parseTime(dateStr: String?): String? {
        if (dateStr.isNullOrBlank()) return null
        return parseDateTime(dateStr)?.toLocalTime()?.format(DateTimeFormatter.ofPattern("HH:mm"))
    }

    private fun parseDateTime(dateStr: String?): LocalDateTime? {
        if (dateStr.isNullOrBlank()) return null
        return runCatching { OffsetDateTime.parse(dateStr).toLocalDateTime() }
            .recoverCatching { LocalDateTime.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME) }
            .getOrNull()
    }

    fun clearResults() {
        searchJob?.cancel(); availabilityCheckJob?.cancel()
        _availabilityCheckState.value = RouteAvailabilityCheckState.Idle
        _resultsState.value = ResultsState.Idle
        _selectedItinerary.value = null
    }
}

data class SearchState(
    val fromQuery: String = "",
    val toQuery: String = "",
    val fromStation: Station? = null,
    val toStation: Station? = null,
    val departureDateTime: LocalDateTime = LocalDateTime.now().withSecond(0).withNano(0),
    val transitMode: TransitMode = TransitMode.TRAIN,
    val isResolvingStations: Boolean = false
)

sealed interface ResultsState {
    object Idle : ResultsState
    object Loading : ResultsState
    data class Success(val itineraries: List<Journey>, val searchedFrom: Station? = null, val searchedTo: Station? = null, val searchedDateTime: LocalDateTime? = null, val searchedMode: TransitMode = TransitMode.TRAIN) : ResultsState
    data class TimetableUnavailable(val fromStation: Station, val toStation: Station, val requestedDateTime: LocalDateTime, val lastAvailableDate: LocalDate) : ResultsState
    data class Error(val message: String) : ResultsState
}
