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
import androidx.compose.material3.Scaffold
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
    LaunchedEffect(resultsState) {
        if (resultsState is ResultsState.Success && (resultsState as ResultsState.Success).itineraries.isEmpty()) {
            isSearchExpanded = true
        }
    }

    Scaffold(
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
                        EmptyStateView(onModifySearch = { isSearchExpanded = true })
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

@Composable
fun SortFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
            .background(
                if (selected) palette.brand.c500.copy(alpha = 0.18f)
                else palette.surface.sunken
            )
            .border(
                1.dp,
                if (selected) palette.brand.c500.copy(alpha = 0.55f)
                else palette.border.subtle,
                RoundedCornerShape(VoyagerTokens.Radius.pill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (selected) VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold) else VoyagerTokens.Type.caption,
            color = if (selected) palette.brand.c500 else palette.text.secondary
        )
    }
}

@Composable
fun ShimmerItineraryCard(
    progressProvider: (() -> Float)? = null
) {
    val palette = VoyagerTokens.Palette
    val resolvedProgress: () -> Float = if (progressProvider != null) {
        progressProvider
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val anim = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_translate"
        )
        anim::value
    }
    val baseColor = palette.surface.default
    val highlightColor = palette.surface.hover

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(VoyagerTokens.Radius.lg))
            .drawWithCache {
                val bandWidth = size.width * 0.65f
                val bandBrush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, highlightColor, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(bandWidth, size.height * 0.35f)
                )
                val bandSize = Size(bandWidth, size.height)
                onDrawBehind {
                    drawRect(color = baseColor)
                    val offsetX = -bandWidth + (size.width + bandWidth) * resolvedProgress()
                    translate(left = offsetX) {
                        drawRect(brush = bandBrush, size = bandSize)
                    }
                }
            }
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.lg))
    )
}

@Composable
fun EmptyStateView(onModifySearch: () -> Unit) {
    val palette = VoyagerTokens.Palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VoyagerTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.surface.sunken),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = palette.text.tertiary
            )
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

        Text(
            text = stringResource(R.string.results_no_journeys_title),
            style = VoyagerTokens.Type.h2,
            color = palette.text.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

        Text(
            text = stringResource(R.string.results_no_journeys_subtitle),
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.lg))

        VoyagerButton(
            label = stringResource(R.string.results_modify_search),
            onClick = onModifySearch,
            variant = VoyagerButtonVariant.COMPACT
        )
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VoyagerTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.semantic.dangerBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = palette.semantic.dangerFg
            )
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

        Text(
            text = stringResource(R.string.results_error_title),
            style = VoyagerTokens.Type.h2,
            color = palette.text.primary
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

        Text(
            text = message,
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.lg))

        VoyagerButton(
            label = stringResource(R.string.results_retry),
            onClick = onRetry,
            variant = VoyagerButtonVariant.COMPACT
        )
    }
}

// ──────────────────────────────────────────────────────────────
// Unified Merged Header with Integrated Search Editor
// ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyResultsMergedHeader(
    originCity: String,
    destCity: String,
    departureDateTime: LocalDateTime,
    transitMode: TransitMode,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onBack: () -> Unit,
    searchState: SearchState,
    fromSuggestions: List<Station>,
    toSuggestions: List<Station>,
    onFromQueryChanged: (String) -> Unit,
    onToQueryChanged: (String) -> Unit,
    onClearFromQuery: () -> Unit,
    onClearToQuery: () -> Unit,
    onSelectFromStation: (Station) -> Unit,
    onSelectToStation: (Station) -> Unit,
    onSwapStations: () -> Unit,
    onOpenDatePicker: () -> Unit,
    onOpenTimePicker: () -> Unit,
    onDayChange: (Long) -> Unit,
    onUpdateResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val shortDateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM · HH:mm", Locale.getDefault()) }
    val dateChipFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()) }
    val timeChipFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bg.elevated)
            .animateContentSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Header Top Bar Row: Back Button + Route/Date Title + Edit Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = VoyagerTokens.Spacing.sm, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.text.primary,
                        modifier = Modifier.size(VoyagerTokens.IconSpec.sizeLg)
                    )
                }

                // Center Title & Subtitle: Clickable to expand/collapse
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.sm))
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = VoyagerTokens.Spacing.xs, vertical = 4.dp)
                ) {
                    Text(
                        text = "$originCity → $destCity",
                        style = VoyagerTokens.Type.h3.copy(fontWeight = FontWeight.Bold),
                        color = palette.text.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)
                    ) {
                        Text(
                            text = departureDateTime.format(shortDateFormatter),
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.secondary,
                            maxLines = 1
                        )
                        Text(
                            text = "·",
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.tertiary
                        )
                        Text(
                            text = if (transitMode == TransitMode.BUS) stringResource(R.string.search_mode_bus) else stringResource(R.string.search_mode_train),
                            style = VoyagerTokens.Type.caption,
                            color = palette.brand.c500,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))

                // Edit / Done Action Chip
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isExpanded) palette.brand.c500.copy(alpha = 0.15f) else palette.surface.sunken)
                        .border(
                            1.dp,
                            if (isExpanded) palette.brand.c500.copy(alpha = 0.5f) else palette.border.subtle,
                            CircleShape
                        )
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.Edit,
                            contentDescription = if (isExpanded) "Close Search Editor" else "Edit Search",
                            tint = palette.brand.c500,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isExpanded) stringResource(R.string.action_done) else stringResource(R.string.action_edit),
                            style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                            color = palette.brand.c500
                        )
                    }
                }
            }

            // Expandable Search Editor Section
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(tween(VoyagerTokens.Motion.baseMs)) + fadeIn(tween(VoyagerTokens.Motion.baseMs)),
                exit = shrinkVertically(tween(VoyagerTokens.Motion.baseMs)) + fadeOut(tween(VoyagerTokens.Motion.baseMs))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = VoyagerTokens.Spacing.md)
                        .padding(bottom = VoyagerTokens.Spacing.md),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                ) {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = palette.border.subtle
                    )

                    // 1. Station Inputs with Centered Swap Button
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                        ) {
                            SunkenInputField(
                                value = searchState.fromQuery,
                                onValueChange = onFromQueryChanged,
                                label = stringResource(R.string.search_from_label),
                                placeholder = stringResource(R.string.search_from_placeholder),
                                leadingIcon = Icons.Outlined.Place,
                                onClear = onClearFromQuery,
                                testTag = "results_from_field"
                            )

                            SunkenInputField(
                                value = searchState.toQuery,
                                onValueChange = onToQueryChanged,
                                label = stringResource(R.string.search_to_label),
                                placeholder = stringResource(R.string.search_to_placeholder),
                                leadingIcon = Icons.Outlined.Place,
                                onClear = onClearToQuery,
                                testTag = "results_to_field"
                            )
                        }

                        // Swap Button centered between From and To
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = VoyagerTokens.Spacing.sm)
                                .size(48.dp)
                                .zIndex(5f),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(palette.bg.elevated)
                                    .border(1.dp, palette.border.default, CircleShape)
                                    .clickable(onClick = onSwapStations),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SwapVert,
                                    contentDescription = stringResource(R.string.search_swap_description),
                                    tint = palette.brand.c500,
                                    modifier = Modifier.size(VoyagerTokens.IconSpec.sizeMd)
                                )
                            }
                        }
                    }

                    // Autocomplete Suggestions
                    AnimatedVisibility(
                        visible = (fromSuggestions.isNotEmpty() && searchState.fromStation == null) ||
                                (toSuggestions.isNotEmpty() && searchState.toStation == null),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        val isShowingTo = searchState.toStation == null && toSuggestions.isNotEmpty()
                        val currentSuggestions = if (isShowingTo) toSuggestions else fromSuggestions
                        val onSelectCurrent = if (isShowingTo) onSelectToStation else onSelectFromStation

                        SuggestionsList(
                            suggestions = currentSuggestions,
                            transitMode = searchState.transitMode,
                            onSelect = onSelectCurrent
                        )
                    }

                    // 2. Date & Hour Menu Row (with day stepping)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Previous Day Stepper
                        IconButton(
                            onClick = { onDayChange(-1) },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Previous Day",
                                tint = palette.text.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Date Chip (Modal DatePickerDialog)
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
                                .clickable(onClick = onOpenDatePicker)
                                .padding(horizontal = VoyagerTokens.Spacing.sm),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = stringResource(R.string.search_select_date),
                                    tint = palette.brand.c500,
                                    modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                                )
                                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))
                                Text(
                                    text = departureDateTime.format(dateChipFormatter),
                                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.text.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Hour/Time Chip (Modal TimePickerDialog)
                        Box(
                            modifier = Modifier
                                .weight(0.9f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
                                .clickable(onClick = onOpenTimePicker)
                                .padding(horizontal = VoyagerTokens.Spacing.sm),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = stringResource(R.string.search_select_time),
                                    tint = palette.brand.c500,
                                    modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                                )
                                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))
                                Text(
                                    text = departureDateTime.format(timeChipFormatter),
                                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.text.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Next Day Stepper
                        IconButton(
                            onClick = { onDayChange(1) },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Next Day",
                                tint = palette.text.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // 3. Update Results CTA Button (Bus/Train toggle omitted to avoid geocode corruption)
                    val canSearch = searchState.fromStation != null && searchState.toStation != null && !searchState.isResolvingStations
                    VoyagerButton(
                        label = if (searchState.isResolvingStations) stringResource(R.string.home_locating_stations) else stringResource(R.string.results_update_results),
                        onClick = onUpdateResults,
                        enabled = canSearch,
                        loading = searchState.isResolvingStations,
                        variant = VoyagerButtonVariant.FULL_WIDTH
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = palette.border.subtle
            )
        }
    }
}
