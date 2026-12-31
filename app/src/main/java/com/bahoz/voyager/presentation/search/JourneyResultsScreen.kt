package com.bahoz.voyager.presentation.search
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.bahoz.voyager.core.alerts.RouteAlert
import com.bahoz.voyager.core.alerts.RouteAvailabilityCheckState
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.home.SuggestionsList
import com.bahoz.voyager.presentation.home.SunkenInputField
import java.time.LocalDate
import com.bahoz.voyager.presentation.search.components.ItineraryCard
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


enum class ItinerarySortOption {
    EARLIEST, FASTEST, FEWEST_TRANSFERS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyResultsScreen(
    viewModel: JourneyViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetails: () -> Unit
) {
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val availabilityCheckState by viewModel.availabilityCheckState.collectAsStateWithLifecycle()
    val activeAlerts by viewModel.activeAlerts.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var pendingAlertPayload by remember { mutableStateOf<Triple<Station, Station, LocalDateTime>?>(null) }
    val alertDateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val pend = pendingAlertPayload; pendingAlertPayload = null
        if (granted && pend != null) {
            viewModel.enableRouteAlert(pend.first, pend.second, pend.third)
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.alert_enabled_snackbar, pend.third.toLocalDate().format(alertDateFmt))) }
        } else if (!granted) scope.launch {
            if (snackbarHostState.showSnackbar(context.getString(R.string.alert_permission_denied_message), context.getString(R.string.alert_open_settings), duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }
            }
        }
    }
    fun requestOrEnableAlert(f: Station, t: Station, dt: LocalDateTime) {
        if (context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            viewModel.enableRouteAlert(f, t, dt)
            scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.alert_enabled_snackbar, dt.toLocalDate().format(alertDateFmt))) }
        } else { pendingAlertPayload = Triple(f, t, dt); notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }
    val fromSuggestions by viewModel.fromSuggestions.collectAsStateWithLifecycle()
    val toSuggestions by viewModel.toSuggestions.collectAsStateWithLifecycle()
    val palette = VoyagerTokens.Palette

    val originCity = remember(searchState) {
        StationNameFormatter.format(
            searchState.fromStation?.name ?: searchState.fromQuery.ifEmpty { "Origin" }
        )
    }
    val destCity = remember(searchState) {
        StationNameFormatter.format(
            searchState.toStation?.name ?: searchState.toQuery.ifEmpty { "Destination" }
        )
    }

    var activeSort by remember { mutableStateOf(ItinerarySortOption.EARLIEST) }
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    // Auto-expand search modify header when search yields no itineraries
    val routeAlertKey = when (val s = resultsState) {
        is ResultsState.TimetableUnavailable -> RouteAlert.buildRouteId(s.fromStation, s.toStation)
        is ResultsState.Success -> {
            val sF = s.searchedFrom; val sT = s.searchedTo; val sDt = s.searchedDateTime
            if (s.itineraries.isEmpty() && s.searchedMode == TransitMode.TRAIN && sF != null && sT != null && sDt != null && sDt.toLocalDate().isAfter(LocalDate.now())) {
                RouteAlert.buildRouteId(sF, sT)
            } else null
        }
        else -> null
    }
    val matchedAlert = routeAlertKey?.let { key -> activeAlerts.firstOrNull { it.routeKey == key } }
    val alertFeatureReady = routeAlertKey != null && (matchedAlert != null || availabilityCheckState is RouteAvailabilityCheckState.Available)

    LaunchedEffect(resultsState, alertFeatureReady) {
        val s = resultsState
        if (alertFeatureReady) isSearchExpanded = true
        else if (s is ResultsState.Success && s.itineraries.isEmpty() && !(s.searchedMode == TransitMode.TRAIN && s.searchedDateTime?.toLocalDate()?.isAfter(LocalDate.now()) == true)) {
            isSearchExpanded = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            JourneyResultsMergedHeader(
                originCity = originCity,
                destCity = destCity,
                departureDateTime = searchState.departureDateTime,
                transitMode = searchState.transitMode,
                isExpanded = isSearchExpanded,
                onToggleExpand = { isSearchExpanded = !isSearchExpanded },
                onBack = onNavigateBack,
                searchState = searchState,
                fromSuggestions = fromSuggestions,
                toSuggestions = toSuggestions,
                onFromQueryChanged = { viewModel.onFromQueryChanged(it) },
                onToQueryChanged = { viewModel.onToQueryChanged(it) },
                onClearFromQuery = { viewModel.clearFromQuery() },
                onClearToQuery = { viewModel.clearToQuery() },
                onSelectFromStation = { viewModel.selectFromStation(it) },
                onSelectToStation = { viewModel.selectToStation(it) },
                onSwapStations = { viewModel.swapStations() },
                onOpenDatePicker = { showDatePicker = true },
                onOpenTimePicker = { showTimePicker = true },
                onDayChange = { daysDelta ->
                    viewModel.onDateTimeChanged(searchState.departureDateTime.plusDays(daysDelta))
                    viewModel.planJourney()
                },
                onUpdateResults = {
                    isSearchExpanded = false
                    viewModel.planJourney()
                }
            )
        },
        containerColor = palette.bg.base
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(palette.bg.base)
        ) {
            when (val state = resultsState) {
                is ResultsState.Loading -> {
                    val shimmerTransition = rememberInfiniteTransition(label = "results_shimmer")
                    val shimmerProgress = shimmerTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "results_shimmer_progress"
                    )
                    LazyColumn(
                        contentPadding = PaddingValues(
                            horizontal = VoyagerTokens.Spacing.md,
                            vertical = VoyagerTokens.Spacing.md
                        ),
                        verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                    ) {
                        items(
                            count = 4,
                            key = { "shimmer_$it" },
                            contentType = { "shimmer" }
                        ) {
                            ShimmerItineraryCard(progressProvider = shimmerProgress::value)
                        }
                    }
                }

                is ResultsState.Success -> {
                    if (state.itineraries.isEmpty()) {
                        val sF = state.searchedFrom; val sT = state.searchedTo; val sDt = state.searchedDateTime
                        val canAlert = state.searchedMode == TransitMode.TRAIN && sF != null && sT != null && sDt != null && sDt.toLocalDate().isAfter(LocalDate.now())
                        val active = matchedAlert != null
                        EmptyStateView(
                            onModifySearch = { isSearchExpanded = true },
                            showModifyButton = !alertFeatureReady,
                            alertContent = if (canAlert && (active || availabilityCheckState !is RouteAvailabilityCheckState.Idle)) {{
                                RouteAlertSection(
                                    checkState = availabilityCheckState, isAlertActive = active,
                                    isAlertAvailable = matchedAlert?.isAvailable == true,
                                    watchedDateLabel = matchedAlert?.targetDate?.format(alertDateFmt),
                                    showEmptyHint = true,
                                    onEnableAlert = { requestOrEnableAlert(sF!!, sT!!, sDt!!) },
                                    onCancelAlert = { (matchedAlert?.id ?: routeAlertKey)?.let { viewModel.removeAlert(it); scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.alert_cancelled_snackbar)) } } }
                                )
                            }} else null
                        )
                    } else {
                        // ──────────────────────────────────────────────────
                        // Client-side Presentation Derivations (UI Layer only)
                        // ──────────────────────────────────────────────────
                        val durationMinutesById = remember(state.itineraries) {
                            state.itineraries.associate { journey ->
                                val hours = journey.duration.substringBefore("h").trim().toIntOrNull() ?: 0
                                val minutes = journey.duration.substringAfter("h").substringBefore("m").trim().toIntOrNull() ?: 0
                                journey.id to (hours * 60 + minutes)
                            }
                        }

                        val fastestId = remember(state.itineraries, durationMinutesById) {
                            state.itineraries.minByOrNull { durationMinutesById[it.id] ?: Int.MAX_VALUE }?.id
                        }

                        val fewestTransfersId = remember(state.itineraries) {
                            state.itineraries.minByOrNull { it.transfers }?.id
                        }

                        val bestValueId = remember(state.itineraries) {
                            state.itineraries
                                .filter { it.price != null && it.price > 0 }
                                .minByOrNull { it.price ?: Double.MAX_VALUE }?.id
                        }

                        // Sorted list according to active UI sort chip
                        val sortedItineraries = remember(state.itineraries, activeSort, durationMinutesById) {
                            when (activeSort) {
                                ItinerarySortOption.EARLIEST -> state.itineraries.sortedBy { it.departureTime }
                                ItinerarySortOption.FASTEST -> state.itineraries.sortedBy { durationMinutesById[it.id] ?: Int.MAX_VALUE }
                                ItinerarySortOption.FEWEST_TRANSFERS -> state.itineraries.sortedBy { it.transfers }
                            }
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(
                                horizontal = VoyagerTokens.Spacing.md,
                                vertical = VoyagerTokens.Spacing.sm
                            ),
                            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                        ) {
                            // QoL Sort Bar Chips
                            item(key = "sort_bar", contentType = "sort_bar") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(vertical = VoyagerTokens.Spacing.xs),
                                    horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)
                                ) {
                                    SortFilterChip(
                                        label = stringResource(R.string.sort_earliest),
                                        selected = activeSort == ItinerarySortOption.EARLIEST,
                                        onClick = { activeSort = ItinerarySortOption.EARLIEST }
                                    )
                                    SortFilterChip(
                                        label = stringResource(R.string.badge_fastest),
                                        selected = activeSort == ItinerarySortOption.FASTEST,
                                        onClick = { activeSort = ItinerarySortOption.FASTEST }
                                    )
                                    SortFilterChip(
                                        label = stringResource(R.string.badge_fewest_transfers),
                                        selected = activeSort == ItinerarySortOption.FEWEST_TRANSFERS,
                                        onClick = { activeSort = ItinerarySortOption.FEWEST_TRANSFERS }
                                    )
                                }
                            }

                            items(
                                items = sortedItineraries,
                                key = { it.id },
                                contentType = { "itinerary" }
                            ) { journey ->
                                ItineraryCard(
                                    journey = journey,
                                    isFastest = journey.id == fastestId,
                                    isFewestTransfers = journey.id == fewestTransfersId,
                                    isBestValue = journey.id == bestValueId,
                                    onClick = {
                                        viewModel.selectItinerary(journey)
                                        onNavigateToDetails()
                                    }
                                )
                            }

                            item(key = "bottom_spacer", contentType = "spacer") {
                                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xl))
                            }
                        }
                    }
                }

                is ResultsState.TimetableUnavailable -> {
                    val rKey = RouteAlert.buildRouteId(state.fromStation, state.toStation)
                    val active = matchedAlert != null
                    TimetableUnavailableView(state.lastAvailableDate, onModifySearch = { isSearchExpanded = true }, showModifyButton = !alertFeatureReady) {
                        RouteAlertSection(
                            checkState = availabilityCheckState, isAlertActive = active,
                            isAlertAvailable = matchedAlert?.isAvailable == true,
                            watchedDateLabel = matchedAlert?.targetDate?.format(alertDateFmt),
                            onEnableAlert = { requestOrEnableAlert(state.fromStation, state.toStation, state.requestedDateTime) },
                            onCancelAlert = { viewModel.removeAlert(matchedAlert?.id ?: rKey); scope.launch { snackbarHostState.showSnackbar(context.getString(R.string.alert_cancelled_snackbar)) } }
                        )
                    }
                }

                is ResultsState.Error -> {
                    ErrorStateView(
                        message = state.message,
                        onRetry = { viewModel.planJourney() }
                    )
                }

                is ResultsState.Idle -> {
                    // Idle
                }
            }
        }
    }

    // Chic Date Picker Dialog
    if (showDatePicker) {
        VoyagerDatePickerDialog(
            initialDate = searchState.departureDateTime.toLocalDate(),
            minDate = LocalDate.now(),
            onDateSelected = { localDate ->
                viewModel.onDateTimeChanged(
                    searchState.departureDateTime
                        .withYear(localDate.year)
                        .withMonth(localDate.monthValue)
                        .withDayOfMonth(localDate.dayOfMonth)
                )
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    // Chic Time Picker Dialog
    if (showTimePicker) {
        VoyagerTimePickerDialog(
            initialTime = searchState.departureDateTime.toLocalTime(),
            onTimeSelected = { newTime ->
                viewModel.onDateTimeChanged(
                    searchState.departureDateTime
                        .withHour(newTime.hour)
                        .withMinute(newTime.minute)
                )
            },
            onDismissRequest = { showTimePicker = false }
        )
    }
}
