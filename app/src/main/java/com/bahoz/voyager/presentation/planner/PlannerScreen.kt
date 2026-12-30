package com.bahoz.voyager.presentation.planner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalSnackbarHostState
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.presentation.components.SpeedStreakOverlay
import com.bahoz.voyager.presentation.components.StatHero
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.components.VoyagerCardVariant
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar
import com.bahoz.voyager.presentation.planner.components.CreateTripDialog
import com.bahoz.voyager.presentation.planner.components.TripCard
import com.bahoz.voyager.presentation.search.JourneyViewModel
import java.time.LocalDate

@Composable
fun PlannerScreen(
    journeyViewModel: JourneyViewModel,
    plannerViewModel: PlannerViewModel = hiltViewModel(),
    onNavigateToTripDetails: (Long) -> Unit = {},
    onNavigateToDetails: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val trips by plannerViewModel.trips.collectAsState()
    val palette = VoyagerTokens.Palette
    val rootSnackbar = LocalSnackbarHostState.current

    var showCreateDialog by remember { mutableStateOf(false) }
    var tripToDelete by remember { mutableStateOf<Trip?>(null) }

    LaunchedEffect(Unit) {
        plannerViewModel.uiEvent.collect { message ->
            rootSnackbar.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.planner_my_trips),
                onBack = null
            )
        },
        containerColor = Color.Transparent
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = paddingValues.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding() + 16.dp
                )
        ) {
            if (trips.isEmpty()) {
                EmptyTripsView(
                    onCreateTrip = { showCreateDialog = true }
                )
            } else {
                // ──────────────────────────────────────────────────
                // Client-side Grouping (Upcoming vs Past, UI Layer)
                // ──────────────────────────────────────────────────
                val today = remember { LocalDate.now() }
                val (upcomingTrips, pastTrips) = remember(trips) {
                    val upcoming = mutableListOf<Trip>()
                    val past = mutableListOf<Trip>()
                    for (trip in trips) {
                        val maxDate = trip.journeys.maxOfOrNull { it.date }
                        if (maxDate != null && maxDate.isBefore(today)) {
                            past.add(trip)
                        } else {
                            upcoming.add(trip)
                        }
                    }
                    Pair(upcoming, past)
                }

                val earliestDate = remember(upcomingTrips) {
                    upcomingTrips.flatMap { it.journeys }.map { it.date }.filter { !it.isBefore(today) }.minOrNull()
                }
                val nextTrip = remember(upcomingTrips) {
                    upcomingTrips.firstOrNull { trip -> trip.journeys.any { !it.date.isBefore(today) } }
                        ?: upcomingTrips.firstOrNull()
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = VoyagerTokens.Spacing.md,
                        end = VoyagerTokens.Spacing.md,
                        top = VoyagerTokens.Spacing.sm,
                        bottom = VoyagerTokens.Spacing.md
                    ),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
                ) {
                    // Scenic window spacer for Alpine Twilight background & night train animation
                    item {
                        Spacer(modifier = Modifier.height(88.dp))
                    }

                    // StatHero (Countdown to departure or saved trips count)
                    item {
                        if (earliestDate != null) {
                            val daysUntil = java.time.temporal.ChronoUnit.DAYS.between(today, earliestDate).coerceAtLeast(0)
                            StatHero(
                                value = if (daysUntil == 0L) stringResource(R.string.stat_hero_today) else daysUntil.toString(),
                                label = if (daysUntil == 0L) stringResource(R.string.stat_hero_departing) else stringResource(R.string.stat_hero_days_label),
                                secondaryText = nextTrip?.name?.let { stringResource(R.string.stat_hero_next_trip_prefix, it) },
                                badge = if (daysUntil in 1..3) stringResource(R.string.stat_hero_badge_soon) else null,
                                modifier = Modifier.padding(bottom = VoyagerTokens.Spacing.xs)
                            )
                        } else {
                            val totalJourneys = trips.sumOf { it.journeys.size }
                            StatHero(
                                value = trips.size.toString(),
                                label = if (trips.size == 1) stringResource(R.string.stat_hero_saved_trip) else stringResource(R.string.stat_hero_saved_trips),
                                secondaryText = if (totalJourneys == 1) {
                                    stringResource(R.string.stat_hero_journeys_scheduled_one, totalJourneys)
                                } else {
                                    stringResource(R.string.stat_hero_journeys_scheduled_other, totalJourneys)
                                },
                                modifier = Modifier.padding(bottom = VoyagerTokens.Spacing.xs)
                            )
                        }
                    }

                    // UPCOMING SECTION
                    if (upcomingTrips.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.planner_upcoming_section),
                                style = VoyagerTokens.Type.micro,
                                color = palette.text.tertiary,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                        }

                        itemsIndexed(upcomingTrips, key = { _, trip -> trip.id }) { index, trip ->
                            TripCard(
                                trip = trip,
                                onTripClick = { onNavigateToTripDetails(trip.id) },
                                onDeleteTrip = { tripToDelete = trip },
                                variant = if (index == 0) VoyagerCardVariant.FEATURED else VoyagerCardVariant.DEFAULT
                            )
                        }
                    }

                    // PAST SECTION
                    if (pastTrips.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.planner_past_trips_section),
                                style = VoyagerTokens.Type.micro,
                                color = palette.text.tertiary,
                                modifier = Modifier.padding(start = 4.dp, top = VoyagerTokens.Spacing.md)
                            )
                        }

                        items(pastTrips, key = { it.id }) { trip ->
                            TripCard(
                                trip = trip,
                                onTripClick = { onNavigateToTripDetails(trip.id) },
                                onDeleteTrip = { tripToDelete = trip }
                            )
                        }
                    }

                    // QoL Addition: Empty-state adventure prompt beneath short trip lists (kills the void)
                    item {
                        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))
                        VoyagerGlassCard(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = VoyagerTokens.Spacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.planner_adventure_prompt_title),
                                    style = VoyagerTokens.Type.h3,
                                    color = palette.text.primary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xxs))
                                Text(
                                    text = stringResource(R.string.planner_adventure_prompt_subtitle),
                                    style = VoyagerTokens.Type.caption,
                                    color = palette.text.secondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))
                                VoyagerButton(
                                    label = stringResource(R.string.planner_plan_new_journey),
                                    onClick = { showCreateDialog = true },
                                    variant = VoyagerButtonVariant.COMPACT,
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateTripDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, emoji ->
                plannerViewModel.createTrip(name, emoji)
                showCreateDialog = false
            }
        )
    }

    tripToDelete?.let { trip ->
        AlertDialog(
            onDismissRequest = { tripToDelete = null },
            title = {
                Text(
                    text = stringResource(R.string.planner_delete_trip_title),
                    style = VoyagerTokens.Type.h3,
                    color = palette.text.primary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.planner_delete_trip_confirm),
                    style = VoyagerTokens.Type.body,
                    color = palette.text.secondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        plannerViewModel.deleteTrip(trip.id)
                        tripToDelete = null
                    }
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = palette.semantic.dangerFg,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { tripToDelete = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = palette.text.secondary
                    )
                }
            },
            containerColor = palette.bg.elevated
        )
    }
}

@Composable
fun EmptyTripsView(
    onCreateTrip: () -> Unit
) {
    val palette = VoyagerTokens.Palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VoyagerTokens.Spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Grand Vitesse abstract railway motif with speed streak overlay
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(RoundedCornerShape(VoyagerTokens.Radius.xl))
                .background(palette.surface.sunken)
                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.xl)),
            contentAlignment = Alignment.Center
        ) {
            SpeedStreakOverlay(
                angleDeg = -25f,
                streakCount = 4,
                alpha = 0.14f
            )

            // Abstract line-art railway geometry: speed tracks with station dot marker
            Canvas(modifier = Modifier.size(56.dp)) {
                val strokeW = 2.5.dp.toPx()
                val brandColor = palette.brand.c500
                val trackColor = palette.border.default

                // Upper speed track line
                drawLine(
                    color = trackColor,
                    start = Offset(4.dp.toPx(), size.height * 0.35f),
                    end = Offset(size.width - 4.dp.toPx(), size.height * 0.35f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Lower speed track line
                drawLine(
                    color = trackColor,
                    start = Offset(4.dp.toPx(), size.height * 0.65f),
                    end = Offset(size.width - 4.dp.toPx(), size.height * 0.65f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // High-speed train lead / route progress accent
                drawLine(
                    color = brandColor,
                    start = Offset(size.width * 0.3f, size.height * 0.35f),
                    end = Offset(size.width * 0.75f, size.height * 0.35f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )

                // Station / Dot marker
                drawCircle(
                    color = brandColor,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width * 0.75f, size.height * 0.35f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width * 0.75f, size.height * 0.35f)
                )
            }
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xl))

        Text(
            text = stringResource(R.string.planner_empty_trips_title),
            style = VoyagerTokens.Type.h2,
            color = palette.text.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

        Text(
            text = stringResource(R.string.planner_empty_trips_subtitle),
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xl))

        VoyagerButton(
            label = stringResource(R.string.planner_create_trip),
            onClick = onCreateTrip,
            variant = VoyagerButtonVariant.COMPACT,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        )
    }
}
