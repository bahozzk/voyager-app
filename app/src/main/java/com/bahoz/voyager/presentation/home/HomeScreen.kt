package com.bahoz.voyager.presentation.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import com.bahoz.voyager.core.utils.EuropeanHubCatalog
import com.bahoz.voyager.core.utils.EuropeanHub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.core.alerts.RouteAlert
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.AerodynamicCardShape
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerIconToggle
import com.bahoz.voyager.presentation.components.VoyagerSegmentedToggle
import java.time.LocalDate
import com.bahoz.voyager.presentation.search.JourneyViewModel
import com.bahoz.voyager.presentation.search.ResultsState
import com.bahoz.voyager.presentation.search.SearchState
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


// ──────────────────────────────────────────────────────────────
// HomeScreen Entry
// ──────────────────────────────────────────────────────────────

@Composable
fun HomeScreen(
    viewModel: JourneyViewModel = hiltViewModel(),
    onNavigateToResults: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val fromSuggestions by viewModel.fromSuggestions.collectAsStateWithLifecycle()
    val toSuggestions by viewModel.toSuggestions.collectAsStateWithLifecycle()
    val resultsState by viewModel.resultsState.collectAsStateWithLifecycle()
    val activeAlerts by viewModel.activeAlerts.collectAsStateWithLifecycle()

    HomeScreenContent(
        searchState = searchState,
        fromSuggestions = fromSuggestions,
        toSuggestions = toSuggestions,
        isLoading = resultsState is ResultsState.Loading,
        onTransitModeChanged = viewModel::setTransitMode,
        onFromQueryChanged = viewModel::onFromQueryChanged,
        onToQueryChanged = viewModel::onToQueryChanged,
        onSelectFromStation = viewModel::selectFromStation,
        onSelectToStation = viewModel::selectToStation,
        onSelectPopularRoute = { fromStation, toStation -> viewModel.selectPopularRoute(fromStation, toStation) },
        onDateTimeChanged = viewModel::onDateTimeChanged,
        onPlanJourney = {
            viewModel.planJourney()
            onNavigateToResults()
        },
        onSwapStations = {
            viewModel.swapStations()
        },
        activeAlerts = activeAlerts,
        onOpenAlert = { viewModel.openAlertSearch(it); onNavigateToResults() },
        onRemoveAlert = viewModel::removeAlert,
        contentPadding = contentPadding
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreenContent(
    searchState: SearchState,
    fromSuggestions: List<Station>,
    toSuggestions: List<Station>,
    isLoading: Boolean,
    onTransitModeChanged: (TransitMode) -> Unit,
    onFromQueryChanged: (String) -> Unit,
    onToQueryChanged: (String) -> Unit,
    onSelectFromStation: (Station) -> Unit,
    onSelectToStation: (Station) -> Unit,
    onSelectPopularRoute: (Station, Station) -> Unit = { _, _ -> },
    onDateTimeChanged: (LocalDateTime) -> Unit,
    onPlanJourney: () -> Unit,
    onSwapStations: () -> Unit,
    activeAlerts: List<RouteAlert> = emptyList(),
    onOpenAlert: (RouteAlert) -> Unit = {},
    onRemoveAlert: (String) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val haptic = LocalHapticFeedback.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    var swapRotations by remember { mutableFloatStateOf(0f) }
    val rotationAngle by animateFloatAsState(
        targetValue = swapRotations,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "swapRotation"
    )

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showAlertsSheet by remember { mutableStateOf(false) }
    val savedRoutes = remember { mutableStateListOf<String>() }
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }

    val categories = listOf(
        R.string.home_category_all,
        R.string.home_category_scenic_alps,
        R.string.home_category_high_speed,
        R.string.home_category_coastal_epic
    )

    val filteredPopularRoutes = remember(selectedCategoryIndex) {
        when (selectedCategoryIndex) {
            1 -> popularRoutes.filter { it.tag == "Scenic Alps" }
            2 -> popularRoutes.filter { it.tag == "High-Speed" }
            3 -> popularRoutes.filter { it.tag == "Epic Route" || it.id == "2" }
            else -> popularRoutes
        }
    }

    Box(
        modifier = modifier.fillMaxSize()
    ) {
        val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 4.dp
        val bottomPadding = contentPadding.calculateBottomPadding() + 16.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topPadding, bottom = bottomPadding)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

            // Subtly Shrunk Hero Title (Subtraction Design)
            Text(
                text = stringResource(R.string.home_title),
                style = VoyagerTokens.Type.display.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp
                ),
                color = palette.text.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
            )

            // Screen Subtitle
            Text(
                text = stringResource(R.string.home_subtitle),
                style = VoyagerTokens.Type.body,
                color = palette.text.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md, vertical = 2.dp)
            )

            // Scenic window for Alpine Twilight mountains & night train crossing
            Spacer(modifier = Modifier.height(84.dp))

            // PRIMARY SEARCH FORM CARD: Connected High-Speed Rail Ticket Motif
            VoyagerGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .padding(horizontal = VoyagerTokens.Spacing.md)
            ) {
                // 1. Train vs Bus Segmented Toggle
                val transitIndex = if (searchState.transitMode == TransitMode.BUS) 1 else 0
                VoyagerSegmentedToggle(
                    items = listOf(stringResource(R.string.search_mode_train), stringResource(R.string.search_mode_bus)),
                    icons = listOf(Icons.Outlined.Train, Icons.Outlined.DirectionsBus),
                    selectedIndex = transitIndex,
                    onSelect = { index ->
                        onTransitModeChanged(if (index == 1) TransitMode.BUS else TransitMode.TRAIN)
                    },
                    modifier = Modifier.padding(bottom = VoyagerTokens.Spacing.xs)
                )

                // 2. Connected Rail Route Block (Departure & Arrival linked by vertical track line)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                ) {
                    ConnectedRailRouteBlock(
                        fromQuery = searchState.fromQuery,
                        toQuery = searchState.toQuery,
                        onFromQueryChanged = onFromQueryChanged,
                        onToQueryChanged = onToQueryChanged,
                        onSwapStations = {
                            swapRotations += 180f
                            onSwapStations()
                        },
                        rotationAngle = rotationAngle,
                        onFromClear = { onFromQueryChanged("") },
                        onToClear = { onToQueryChanged("") }
                    )

                    // Autocomplete Suggestions (Expands right below the route block)
                    AnimatedVisibility(
                        visible = (fromSuggestions.isNotEmpty() && searchState.fromStation == null) ||
                                (toSuggestions.isNotEmpty() && searchState.toStation == null),
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut(),
                        modifier = Modifier.zIndex(10f)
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
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = VoyagerTokens.Spacing.sm)
                    ) {
                        TicketVoucherPodRow(
                            departureDateTime = searchState.departureDateTime,
                            onOpenDatePicker = { showDatePicker = true },
                            onOpenTimePicker = { showTimePicker = true }
                        )
                    }
                    if (activeAlerts.isNotEmpty()) {
                        RouteAlertsCornerBadge(
                            alerts = activeAlerts,
                            onClick = { showAlertsSheet = true },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 10.dp, y = 0.dp)
                                .zIndex(2f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

                // 4. Clean 52dp CTA Button
                val canSearch = (searchState.fromStation != null || searchState.fromQuery.isNotBlank()) &&
                        (searchState.toStation != null || searchState.toQuery.isNotBlank()) &&
                        !searchState.isResolvingStations

                VoyagerButton(
                    label = when {
                        searchState.isResolvingStations -> stringResource(R.string.home_locating_stations)
                        !canSearch -> stringResource(R.string.home_search_journeys)
                        searchState.transitMode == TransitMode.BUS -> stringResource(R.string.search_find_buses)
                        else -> stringResource(R.string.search_find_trains)
                    },
                    onClick = onPlanJourney,
                    enabled = canSearch && !isLoading && !searchState.isResolvingStations,
                    loading = isLoading || searchState.isResolvingStations,
                    variant = VoyagerButtonVariant.FULL_WIDTH,
                    icon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = if (canSearch) voyagerColors.onAccent else if (palette.bg.base == VoyagerTokens.LightPalette.bg.base) Color(0xFF8A99AD) else palette.text.secondary,
                            modifier = Modifier.size(VoyagerTokens.IconSpec.sizeMd)
                        )
                    },
                    modifier = Modifier
                        .height(VoyagerDimens.PrimaryButtonHeight)
                        .testTag("search_cta")
                )
            }

            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.lg))

            // ──────────────────────────────────────────────────────────
            // "Where to next?" Inspiration Carousel & Category Tabs
            // ──────────────────────────────────────────────────────────
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VoyagerTokens.Spacing.md)
                ) {
                    Text(
                        text = stringResource(R.string.home_popular_getaways),
                        style = VoyagerTokens.Type.micro,
                        color = voyagerColors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.home_where_to_next),
                        style = VoyagerTokens.Type.h1.copy(fontSize = 24.sp),
                        color = palette.text.primary
                    )
                    Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xxs))
                    Text(
                        text = stringResource(R.string.home_curated_subtitle),
                        style = VoyagerTokens.Type.caption,
                        color = palette.text.secondary
                    )
                }

                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

                // Category Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = VoyagerTokens.Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    itemsIndexed(
                        items = categories,
                        key = { _, categoryRes -> categoryRes },
                        contentType = { _, _ -> "category_chip" }
                    ) { index, categoryRes ->
                        val isSelected = index == selectedCategoryIndex
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                                .then(
                                    if (isSelected) Modifier.background(voyagerColors.accentGradient)
                                    else Modifier.background(palette.surface.sunken)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) Color.Transparent else palette.border.subtle,
                                    shape = RoundedCornerShape(VoyagerTokens.Radius.pill)
                                )
                                .clickable { selectedCategoryIndex = index }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(categoryRes),
                                style = VoyagerTokens.Type.caption.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) voyagerColors.onAccent else palette.text.secondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

                val carouselState = rememberLazyListState()
                LazyRow(
                    state = carouselState,
                    flingBehavior = rememberSnapFlingBehavior(lazyListState = carouselState),
                    contentPadding = PaddingValues(horizontal = VoyagerTokens.Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filteredPopularRoutes, key = { it.id }) { route ->
                        InspirationCard(
                            route = route,
                            isSaved = savedRoutes.contains(route.id),
                            onToggleSave = {
                                if (savedRoutes.contains(route.id)) savedRoutes.remove(route.id)
                                else savedRoutes.add(route.id)
                            },
                            onSelectRoute = {
                                onSelectPopularRoute(route.fromStation, route.toStation)
                                coroutineScope.launch {
                                    scrollState.animateScrollTo(0)
                                }
                            }
                        )
                    }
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
                onDateTimeChanged(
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
                onDateTimeChanged(
                    searchState.departureDateTime
                        .withHour(newTime.hour)
                        .withMinute(newTime.minute)
                )
            },
            onDismissRequest = { showTimePicker = false }
        )
    }
    if (showAlertsSheet && activeAlerts.isNotEmpty()) {
        RouteAlertsBottomSheet(alerts = activeAlerts, onOpenAlert = { showAlertsSheet = false; onOpenAlert(it) }, onRemoveAlert = onRemoveAlert, onDismiss = { showAlertsSheet = false })
    }
}

