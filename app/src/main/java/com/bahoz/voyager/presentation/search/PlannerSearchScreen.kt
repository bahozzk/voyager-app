package com.bahoz.voyager.presentation.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.spacing
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import java.time.LocalDate
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerSearchScreen(
    viewModel: JourneyViewModel,
    onNavigateToResults: () -> Unit
) {
    val searchState by viewModel.searchState.collectAsState()
    val fromSuggestions by viewModel.fromSuggestions.collectAsState()
    val toSuggestions by viewModel.toSuggestions.collectAsState()
    val resultsState by viewModel.resultsState.collectAsState()

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val hapticFeedback = LocalHapticFeedback.current
    var swapRotation by remember { mutableStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = swapRotation,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "swapRotation"
    )

    val spacing = MaterialTheme.spacing

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.search_plan_your_journey),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Subtle blue illumination from top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(200f, 0f),
                            radius = 500f
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(spacing.md))

                // Illuminated Search Card
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .border(
                            BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            shape = MaterialTheme.shapes.large
                        ),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = Offset(0f, 0f),
                                    radius = 450f
                                )
                            )
                    ) {
                        // FROM & TO FIELDS WITH CENTERED SWAP BUTTON
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.lg)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(spacing.sm)
                            ) {
                                // From field
                                Column {
                                    OutlinedTextField(
                                        value = searchState.fromQuery,
                                        onValueChange = { viewModel.onFromQueryChanged(it) },
                                        label = { Text(stringResource(R.string.search_from_label)) },
                                        placeholder = {
                                            Text(
                                                stringResource(R.string.search_from_placeholder),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("from_field"),
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.LocationOn,
                                                contentDescription = stringResource(R.string.search_from_label),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            if (searchState.fromQuery.isNotEmpty()) {
                                                IconButton(onClick = { viewModel.clearFromQuery() }) {
                                                    Icon(
                                                        Icons.Outlined.Close,
                                                        contentDescription = "Clear",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            focusedBorderColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = MaterialTheme.shapes.medium,
                                        singleLine = true
                                    )
                                    AnimatedVisibility(
                                        visible = fromSuggestions.isNotEmpty() && searchState.fromStation == null,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                        modifier = Modifier.zIndex(10f)
                                    ) {
                                        StationSuggestionsList(
                                            stations = fromSuggestions,
                                            transitMode = searchState.transitMode,
                                            onSelected = { viewModel.selectFromStation(it) }
                                        )
                                    }
                                }

                                // To field
                                Column {
                                    OutlinedTextField(
                                        value = searchState.toQuery,
                                        onValueChange = { viewModel.onToQueryChanged(it) },
                                        label = { Text(stringResource(R.string.search_to_label)) },
                                        placeholder = {
                                            Text(
                                                stringResource(R.string.search_to_placeholder),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("to_field"),
                                        leadingIcon = {
                                            Icon(
                                                Icons.Outlined.Flag,
                                                contentDescription = stringResource(R.string.search_to_label),
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        },
                                        trailingIcon = {
                                            if (searchState.toQuery.isNotEmpty()) {
                                                IconButton(onClick = { viewModel.clearToQuery() }) {
                                                    Icon(
                                                        Icons.Outlined.Close,
                                                        contentDescription = "Clear",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                            focusedBorderColor = MaterialTheme.colorScheme.primary
                                        ),
                                        shape = MaterialTheme.shapes.medium,
                                        singleLine = true
                                    )
                                    AnimatedVisibility(
                                        visible = toSuggestions.isNotEmpty() && searchState.toStation == null,
                                        enter = expandVertically() + fadeIn(),
                                        exit = shrinkVertically() + fadeOut(),
                                        modifier = Modifier.zIndex(10f)
                                    ) {
                                        StationSuggestionsList(
                                            stations = toSuggestions,
                                            transitMode = searchState.transitMode,
                                            onSelected = { viewModel.selectToStation(it) }
                                        )
                                    }
                                }
                            }

                            // Swap FAB: Perfectly centered between From and To
                            SmallFloatingActionButton(
                                onClick = {
                                    swapRotation += 180f
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val fromQ = searchState.fromQuery
                                    val toQ = searchState.toQuery
                                    val fromS = searchState.fromStation
                                    val toS = searchState.toStation
                                    if (fromS != null) viewModel.selectToStation(fromS)
                                    if (toS != null) viewModel.selectFromStation(toS)
                                    viewModel.onFromQueryChanged(toQ)
                                    viewModel.onToQueryChanged(fromQ)
                                },
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = spacing.sm)
                                    .size(38.dp)
                                    .rotate(animatedRotation)
                                    .border(BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant), CircleShape)
                                    .zIndex(2f)
                                    .testTag("swap_button"),
                                shape = CircleShape,
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 3.dp,
                                    pressedElevation = 1.dp
                                )
                            ) {
                                Icon(
                                    Icons.Outlined.SwapVert,
                                    contentDescription = stringResource(R.string.search_swap_description),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(spacing.md))

                // Date & Time chips
                val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
                val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault())

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { showDatePicker = true },
                        label = {
                            Text(
                                text = searchState.departureDateTime.format(dateFormatter),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.CalendarMonth,
                                contentDescription = stringResource(R.string.search_select_date),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    )

                    FilterChip(
                        selected = false,
                        onClick = { showTimePicker = true },
                        label = {
                            Text(
                                text = searchState.departureDateTime.format(timeFormatter),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = stringResource(R.string.search_select_time),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp),
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    )
                }

                Spacer(modifier = Modifier.height(spacing.lg))

                // CTA Button
                Button(
                    onClick = {
                        viewModel.planJourney()
                        onNavigateToResults()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 580.dp)
                        .height(52.dp)
                        .testTag("search_cta"),
                    shape = MaterialTheme.shapes.extraLarge,
                    enabled = searchState.fromStation != null
                            && searchState.toStation != null
                            && resultsState != ResultsState.Loading,
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (resultsState == ResultsState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(spacing.sm))
                        Text(
                            stringResource(R.string.search_plan_journey),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(spacing.xl))

                // Minimalist motif
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Text(
                    text = stringResource(R.string.search_empty_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.search_empty_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .padding(top = 2.dp, bottom = spacing.xxl)
                )
            }
        }
    }

    // Chic Date picker dialog
    if (showDatePicker) {
        VoyagerDatePickerDialog(
            initialDate = searchState.departureDateTime.toLocalDate(),
            minDate = LocalDate.now(),
            onDateSelected = { date ->
                viewModel.onDateTimeChanged(
                    searchState.departureDateTime
                        .withYear(date.year)
                        .withMonth(date.monthValue)
                        .withDayOfMonth(date.dayOfMonth)
                )
            },
            onDismissRequest = { showDatePicker = false }
        )
    }

    // Chic Time picker dialog
    if (showTimePicker) {
        VoyagerTimePickerDialog(
            initialTime = searchState.departureDateTime.toLocalTime(),
            onTimeSelected = { time ->
                viewModel.onDateTimeChanged(
                    searchState.departureDateTime
                        .withHour(time.hour)
                        .withMinute(time.minute)
                )
            },
            onDismissRequest = { showTimePicker = false }
        )
    }
}

@Composable
private fun StationSuggestionsList(
    stations: List<Station>,
    transitMode: TransitMode = TransitMode.TRAIN,
    onSelected: (Station) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = MaterialTheme.spacing.xs)
            .zIndex(10f)
            .animateContentSize(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            val displayedStations = stations.take(8)
            displayedStations.forEachIndexed { index, station ->
                when {
                    station.isCityGroupHeader -> {
                        // Category Header: Bold title, city icon, and country code badge on the right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                                .clickable { onSelected(station) }
                                .padding(horizontal = MaterialTheme.spacing.md, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationCity,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(MaterialTheme.spacing.sm))

                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (!station.countryCode.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = station.countryCode.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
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
                                .clickable { onSelected(station) }
                                .padding(
                                    start = 36.dp,
                                    end = MaterialTheme.spacing.md,
                                    top = 8.dp,
                                    bottom = 8.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = stopIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(16.dp)
                            )

                            Spacer(modifier = Modifier.width(MaterialTheme.spacing.sm))

                            Text(
                                text = station.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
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
                                .clickable { onSelected(station) }
                                .padding(horizontal = MaterialTheme.spacing.md, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = stopIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(MaterialTheme.spacing.sm))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = station.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val locationSubtitle = station.subtitleLocation ?: station.countryCode ?: station.country
                                if (!locationSubtitle.isNullOrBlank()) {
                                    Text(
                                        text = locationSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (index < displayedStations.size - 1) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        modifier = Modifier.padding(horizontal = MaterialTheme.spacing.sm)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Planner Search - Light")
@Composable
private fun PlannerSearchScreenPreviewLight() {
    VoyagerTheme(darkTheme = false) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
    }
}

@Preview(showBackground = true, name = "Planner Search - Dark")
@Composable
private fun PlannerSearchScreenPreviewDark() {
    VoyagerTheme(darkTheme = true) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
    }
}
