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
import androidx.hilt.navigation.compose.hiltViewModel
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
// Popular Route Model & Seed Data
// ──────────────────────────────────────────────────────────────

data class PopularRoute(
    val id: String,
    val from: String,
    val to: String,
    val duration: String,
    val tag: String?,
    val imageUrl: String = "",
    val fromStation: Station,
    val toStation: Station
)

val popularRoutes = listOf(
    PopularRoute(
        id = "1",
        from = "Lyon",
        to = "Turin",
        duration = "3h 45m",
        tag = "Scenic Alps",
        imageUrl = "https://images.unsplash.com/photo-1516483638261-f4dbaf036963?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "45.7606,4.8594",
            name = "Lyon Part-Dieu",
            cityName = "Lyon",
            countryCode = "FR",
            latitude = 45.7606,
            longitude = 4.8594
        ),
        toStation = Station(
            id = "45.0712,7.6644",
            name = "Torino Porta Susa",
            cityName = "Turin",
            countryCode = "IT",
            latitude = 45.0712,
            longitude = 7.6644
        )
    ),
    PopularRoute(
        id = "2",
        from = "Paris",
        to = "Barcelona",
        duration = "6h 45m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1583422409516-2895a77efded?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "48.8448,2.3735",
            name = "Paris Gare de Lyon",
            cityName = "Paris",
            countryCode = "FR",
            latitude = 48.8448,
            longitude = 2.3735
        ),
        toStation = Station(
            id = "41.3791,2.1401",
            name = "Barcelona-Sants",
            cityName = "Barcelona",
            countryCode = "ES",
            latitude = 41.3791,
            longitude = 2.1401
        )
    ),
    PopularRoute(
        id = "3",
        from = "Zürich",
        to = "Milan",
        duration = "3h 17m",
        tag = "Scenic Alps",
        imageUrl = "https://images.unsplash.com/photo-1513581166391-887a96ddeafd?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "47.3779,8.5403",
            name = "Zürich HB",
            cityName = "Zürich",
            countryCode = "CH",
            latitude = 47.3779,
            longitude = 8.5403
        ),
        toStation = Station(
            id = "45.4859,9.2043",
            name = "Milano Centrale",
            cityName = "Milan",
            countryCode = "IT",
            latitude = 45.4859,
            longitude = 9.2043
        )
    ),
    PopularRoute(
        id = "4",
        from = "Munich",
        to = "Vienna",
        duration = "4h 02m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1516550893923-42d28e5677af?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "48.1402,11.5583",
            name = "München Hbf",
            cityName = "München",
            countryCode = "DE",
            latitude = 48.1402,
            longitude = 11.5583
        ),
        toStation = Station(
            id = "48.1851,16.3761",
            name = "Wien Hbf",
            cityName = "Wien",
            countryCode = "AT",
            latitude = 48.1851,
            longitude = 16.3761
        )
    ),
    PopularRoute(
        id = "5",
        from = "Brussels",
        to = "Amsterdam",
        duration = "1h 52m",
        tag = "High-Speed",
        imageUrl = "https://images.unsplash.com/photo-1534351590666-13e3e96b5017?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "50.8357,4.3365",
            name = "Bruxelles-Midi",
            cityName = "Bruxelles",
            countryCode = "BE",
            latitude = 50.8357,
            longitude = 4.3365
        ),
        toStation = Station(
            id = "52.3791,4.9003",
            name = "Amsterdam Centraal",
            cityName = "Amsterdam",
            countryCode = "NL",
            latitude = 52.3791,
            longitude = 4.9003
        )
    ),
    PopularRoute(
        id = "6",
        from = "Sofia",
        to = "Istanbul",
        duration = "10h 30m",
        tag = "Epic Route",
        imageUrl = "https://images.unsplash.com/photo-1524231757912-21f4fe3a7200?w=1440&auto=format&fit=crop&q=85",
        fromStation = Station(
            id = "42.7121,23.3210",
            name = "Sofia Central",
            cityName = "Sofia",
            countryCode = "BG",
            latitude = 42.7121,
            longitude = 23.3210
        ),
        toStation = Station(
            id = "41.0169,28.7686",
            name = "İstanbul (Halkalı)",
            cityName = "Istanbul",
            countryCode = "TR",
            latitude = 41.0169,
            longitude = 28.7686
        )
    )
)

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

                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

                // 3. Compact Date & Time Pod Row (Single 48dp split row)
                TicketVoucherPodRow(
                    departureDateTime = searchState.departureDateTime,
                    onOpenDatePicker = { showDatePicker = true },
                    onOpenTimePicker = { showTimePicker = true }
                )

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
}

// ──────────────────────────────────────────────────────────────
// Sunken Input Field with Animated Focus Glow
// ──────────────────────────────────────────────────────────────

@Composable
fun SunkenInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    onClear: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.border.focus else palette.border.subtle,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "inputBorderColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
            .background(palette.surface.sunken)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, RoundedCornerShape(VoyagerTokens.Radius.md))
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = label,
                tint = if (isFocused) palette.brand.c500 else palette.text.secondary,
                modifier = Modifier.size(VoyagerTokens.IconSpec.sizeMd)
            )

            Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = VoyagerTokens.Type.micro,
                    color = if (isFocused) palette.brand.c500 else palette.text.tertiary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = VoyagerTokens.Type.body,
                            color = palette.text.disabled
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                        cursorBrush = SolidColor(palette.brand.c500),
                        interactionSource = interactionSource,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (value.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear",
                        tint = palette.text.secondary,
                        modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Inspiration / Popular Route Card
// ──────────────────────────────────────────────────────────────

@Composable
fun InspirationCard(
    route: PopularRoute,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onSelectRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val cityPhoto = CityImageProvider.rememberCityImage(route.to)
    val cardShape = AerodynamicCardShape(cutCornerSize = VoyagerTokens.Radius.aerodynamicCut)

    Box(
        modifier = modifier
            .size(width = 208.dp, height = 260.dp)
            .shadow(
                elevation = palette.shadow.cardElevation + 2.dp,
                shape = cardShape,
                ambientColor = palette.shadow.ambientColor,
                spotColor = palette.shadow.spotColor
            )
            .clip(cardShape)
            .background(palette.surface.card)
            .border(1.dp, palette.border.subtle, cardShape)
            .clickable(onClick = onSelectRoute)
    ) {
        // 1. Destination Photo
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(cityPhoto.ifBlank { route.imageUrl })
                .crossfade(true)
                .allowHardware(true)
                .build(),
            contentDescription = "${route.from} to ${route.to}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Multi-Stop Gradient Scrim (Light top for badge, clear center, deep warm bottom for typography)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.50f),
                            Color(0xFF140D0A).copy(alpha = 0.94f)
                        ),
                        startY = 0f
                    )
                )
        )

        // 3. Top Row: Frosted Glass Tag & Save Heart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(VoyagerTokens.Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!route.tag.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when (route.tag) {
                            "Scenic Alps" -> stringResource(R.string.home_category_scenic_alps)
                            "High-Speed" -> stringResource(R.string.home_category_high_speed)
                            "Epic Route" -> stringResource(R.string.home_tag_epic_route)
                            else -> route.tag
                        },
                        style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                VoyagerIconToggle(
                    checked = isSaved,
                    onCheckedChange = { onToggleSave() },
                    iconOutline = Icons.Outlined.FavoriteBorder,
                    iconFilled = Icons.Outlined.Favorite,
                    contentDescription = "Save ${route.to} route",
                    checkedTint = Color(0xFFEF4444),
                    uncheckedTint = Color.White
                )
            }
        }

        // 4. Bottom Content: Hero Destination, Route Arrow Subtitle, Duration & Price Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.md)
        ) {
            // Prominent Destination Name
            Text(
                text = route.to,
                style = VoyagerTokens.Type.h2.copy(fontSize = 20.sp, lineHeight = 24.sp),
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Origin → Destination Subtitle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = route.from,
                    style = VoyagerTokens.Type.caption,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = route.to,
                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

            // Duration & Price Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Duration with Clock Icon
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = route.duration,
                        style = VoyagerTokens.Type.caption,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }

                // Frosted Glass Action Pill: "Explore →"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color(0xFF0F0F12).copy(alpha = 0.75f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Explore",
                            style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = palette.brand.c500,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Suggestions List
// ──────────────────────────────────────────────────────────────

@Composable
fun SuggestionsList(
    suggestions: List<Station>,
    onSelect: (Station) -> Unit,
    modifier: Modifier = Modifier,
    transitMode: TransitMode = TransitMode.TRAIN
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    if (suggestions.isEmpty()) return

    val displayedStations = suggestions.take(16)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(10f)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(VoyagerTokens.Radius.md))
            .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
            .background(palette.bg.elevated)
            .border(1.dp, palette.border.default, RoundedCornerShape(VoyagerTokens.Radius.md))
            .heightIn(max = 300.dp)
            .verticalScroll(rememberScrollState())
    ) {
        displayedStations.forEachIndexed { index, station ->
            when {
                station.isCityGroupHeader -> {
                    // Category Header: Bold title, city icon, and country code badge on the right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.brand.c500.copy(alpha = 0.08f))
                            .clickable { onSelect(station) }
                            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.brand.c500.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationCity,
                                contentDescription = null,
                                tint = palette.brand.c500,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Text(
                            text = station.name,
                            style = VoyagerTokens.Type.bodyBold,
                            color = palette.text.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (!station.countryCode.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.brand.c500.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = station.countryCode.uppercase(),
                                    style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                                    color = palette.brand.c600
                                )
                            }
                        }
                    }
                }

                station.isChildStation -> {
                    // Child Station: Visually indented to the right under its city header,
                    // displaying only the clean native station name
                    val stopIcon = when (transitMode) {
                        TransitMode.BUS -> Icons.Outlined.DirectionsBus
                        TransitMode.TRAIN -> Icons.Outlined.Train
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(station) }
                            .padding(
                                start = 36.dp,
                                end = VoyagerTokens.Spacing.md,
                                top = 8.dp,
                                bottom = 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = stopIcon,
                            contentDescription = null,
                            tint = palette.text.tertiary,
                            modifier = Modifier.size(16.dp)
                        )

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Text(
                            text = station.name,
                            style = VoyagerTokens.Type.body,
                            color = palette.text.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    // Standalone Single Station: Normal left alignment,
                    // displaying native station name with muted gray subtitle "[CityName], [CountryCode]"
                    val stopIcon = when (transitMode) {
                        TransitMode.BUS -> Icons.Outlined.DirectionsBus
                        TransitMode.TRAIN -> Icons.Outlined.Train
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(station) }
                            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = stopIcon,
                            contentDescription = null,
                            tint = palette.brand.c500,
                            modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                        )

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.text.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!station.subtitleLocation.isNullOrBlank()) {
                                Text(
                                    text = station.subtitleLocation,
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!station.countryCode.isNullOrBlank() && station.subtitleLocation.isNullOrBlank()) {
                            Text(
                                text = station.countryCode.uppercase(),
                                style = VoyagerTokens.Type.micro,
                                color = palette.brand.c500,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (index < displayedStations.size - 1) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.sm)
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Connected Rail Route Block (§ Unified Rail Ticket Motif)
// ──────────────────────────────────────────────────────────────

@Composable
fun ConnectedRailRouteBlock(
    fromQuery: String,
    toQuery: String,
    onFromQueryChanged: (String) -> Unit,
    onToQueryChanged: (String) -> Unit,
    onSwapStations: () -> Unit,
    rotationAngle: Float,
    onFromClear: () -> Unit,
    onToClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val haptic = LocalHapticFeedback.current

    val fromInteractionSource = remember { MutableInteractionSource() }
    val toInteractionSource = remember { MutableInteractionSource() }
    val isFromFocused by fromInteractionSource.collectIsFocusedAsState()
    val isToFocused by toInteractionSource.collectIsFocusedAsState()

    val fromFocusRequester = remember { FocusRequester() }
    val toFocusRequester = remember { FocusRequester() }

    val showFromTitle = isFromFocused || fromQuery.isNotEmpty()
    val showToTitle = isToFocused || toQuery.isNotEmpty()

    val containerBorderColor by animateColorAsState(
        targetValue = if (isFromFocused || isToFocused) palette.border.focus else palette.border.subtle,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "routeBlockBorder"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VoyagerTokens.Radius.lg))
            .background(palette.surface.sunken)
            .border(
                width = if (isFromFocused || isToFocused) 1.5.dp else 1.dp,
                color = containerBorderColor,
                shape = RoundedCornerShape(VoyagerTokens.Radius.lg)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Track Line Visual Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            ) {
                // Origin Stop Indicator (Signal Accent Ring)
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(palette.bg.base)
                        .border(2.5.dp, voyagerColors.accentPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(voyagerColors.accentPrimary)
                    )
                }

                // Connecting Track Dashed/Gradient Line
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 2.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    voyagerColors.gradientStart,
                                    voyagerColors.gradientMid,
                                    voyagerColors.gradientEnd
                                )
                            )
                        )
                )

                // Destination Stop Indicator (Signal Accent Diamond/Pin)
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(voyagerColors.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(voyagerColors.onAccent)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Inputs Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize()
            ) {
                // 1. Departure Station Input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            fromFocusRequester.requestFocus()
                        }
                        .padding(vertical = if (showFromTitle) 3.dp else 8.dp)
                ) {
                    AnimatedVisibility(
                        visible = showFromTitle,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = stringResource(R.string.home_from_departure),
                            style = VoyagerTokens.Type.micro,
                            color = if (isFromFocused) palette.brand.c500 else palette.text.tertiary,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (fromQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_from_placeholder),
                                    style = VoyagerTokens.Type.body,
                                    color = palette.text.disabled
                                )
                            }
                            BasicTextField(
                                value = fromQuery,
                                onValueChange = onFromQueryChanged,
                                singleLine = true,
                                textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                                cursorBrush = SolidColor(palette.brand.c500),
                                interactionSource = fromInteractionSource,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(fromFocusRequester)
                            )
                        }

                        if (fromQuery.isNotEmpty()) {
                            IconButton(
                                onClick = onFromClear,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.home_clear_origin),
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Perforated / Subtle divider between Departure and Arrival
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. Destination Station Input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            toFocusRequester.requestFocus()
                        }
                        .padding(vertical = if (showToTitle) 3.dp else 8.dp)
                ) {
                    AnimatedVisibility(
                        visible = showToTitle,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = stringResource(R.string.home_to_destination),
                            style = VoyagerTokens.Type.micro,
                            color = if (isToFocused) palette.brand.c500 else palette.text.tertiary,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (toQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_to_placeholder),
                                    style = VoyagerTokens.Type.body,
                                    color = palette.text.disabled
                                )
                            }
                            BasicTextField(
                                value = toQuery,
                                onValueChange = onToQueryChanged,
                                singleLine = true,
                                textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                                cursorBrush = SolidColor(palette.brand.c500),
                                interactionSource = toInteractionSource,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(toFocusRequester)
                            )
                        }

                        if (toQuery.isNotEmpty()) {
                            IconButton(
                                onClick = onToClear,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.home_clear_destination),
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Swap Button (Embedded right on the card, vertically centered!)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.bg.elevated)
                    .border(1.dp, palette.border.default, CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwapStations()
                    }
                    .rotate(rotationAngle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Swap origin and destination",
                    tint = palette.text.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Quick European Hubs Row (1-Tap Fast Selection)
// ──────────────────────────────────────────────────────────────

@Composable
fun QuickEuropeanHubsRow(
    transitMode: TransitMode,
    onSelectHubStation: (Station) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val hubs = remember { EuropeanHubCatalog.HUBS }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "POPULAR EUROPEAN HUBS",
            style = VoyagerTokens.Type.micro,
            color = palette.text.tertiary,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 2.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(hubs, key = { it.city }) { hub ->
                val targetStation = if (transitMode == TransitMode.BUS) hub.busStation else hub.trainStation
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(palette.surface.sunken)
                        .border(0.5.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .clickable { onSelectHubStation(targetStation) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = hub.flag, fontSize = 14.sp)
                    Text(
                        text = hub.city,
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.text.primary
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Ticket Voucher Pod Row (Chic Date & Time Pods)
// ──────────────────────────────────────────────────────────────

@Composable
fun TicketVoucherPodRow(
    departureDateTime: LocalDateTime,
    onOpenDatePicker: () -> Unit,
    onOpenTimePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(VoyagerDimens.CompactInputHeight)
            .clip(RoundedCornerShape(VoyagerDimens.CardCornerRadius))
            .background(palette.surface.sunken)
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerDimens.CardCornerRadius)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Departure Date Pod
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onOpenDatePicker() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = palette.text.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = departureDateTime.format(dateFormatter),
                style = VoyagerTokens.Type.bodyBold,
                color = palette.text.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Subtle Vertical Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(palette.border.subtle)
        )

        // Departure Time Pod
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onOpenTimePicker() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = palette.text.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = departureDateTime.format(timeFormatter),
                style = VoyagerTokens.Type.bodyBold,
                color = palette.text.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// DiscoverEU & Interrail Perks Ribbon

