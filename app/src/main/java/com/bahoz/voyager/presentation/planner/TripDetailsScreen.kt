package com.bahoz.voyager.presentation.planner
import androidx.compose.runtime.mutableStateMapOf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerSegmentedToggle
import com.bahoz.voyager.presentation.components.VoyagerTopBar
import com.bahoz.voyager.presentation.planner.components.GlobalTripsMapContent
import com.bahoz.voyager.presentation.planner.components.JourneyCard
import com.bahoz.voyager.presentation.planner.components.TripCard
import com.bahoz.voyager.presentation.search.JourneyViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDetailsScreen(
    tripId: Long,
    journeyViewModel: JourneyViewModel,
    plannerViewModel: PlannerViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToJourneyDetails: () -> Unit
) {
    val trips by plannerViewModel.trips.collectAsState()
    val trip = remember(trips, tripId) { trips.firstOrNull { it.id == tripId } }
    val palette = VoyagerTokens.Palette
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    var selectedTabIndex by remember { mutableIntStateOf(0) } // 0 = List, 1 = Map
    var showDeleteTripDialog by remember { mutableStateOf(false) }
    val restoredCounts = remember { mutableStateMapOf<String, Int>() }

    if (trip == null) {
        // Trip was deleted or not found
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bg.base),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.trip_not_found),
                    style = VoyagerTokens.Type.h3,
                    color = palette.text.secondary
                )
                Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                TextButton(onClick = onNavigateBack) {
                    Text(stringResource(R.string.trip_go_back), color = palette.brand.c500, fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bg.elevated)
                    .zIndex(10f)
            ) {
                VoyagerTopBar(
                    title = trip.name,
                    subtitle = "${trip.emoji} ${stringResource(R.string.trip_saved_journey_details_subtitle)}",
                    onBack = onNavigateBack
                )

                // Segmented Toggle for List / Map View - docked in header, always visible (matches JourneyDetailsScreen)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = VoyagerTokens.Spacing.md)
                        .padding(bottom = VoyagerTokens.Spacing.sm)
                ) {
                    VoyagerSegmentedToggle(
                        items = listOf(stringResource(R.string.details_list), stringResource(R.string.details_map)),
                        icons = listOf(Icons.AutoMirrored.Outlined.AltRoute, Icons.Outlined.Map),
                        selectedIndex = selectedTabIndex,
                        onSelect = { selectedTabIndex = it },
                        modifier = Modifier.testTag("trip_details_list_map_toggle")
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.border.subtle
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = palette.bg.base
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (selectedTabIndex == 0) {
                // LIST MODE: Trip Hero Banner + Individual Journey Cards
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = VoyagerTokens.Spacing.md,
                        end = VoyagerTokens.Spacing.md,
                        top = VoyagerTokens.Spacing.md,
                        bottom = 32.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.md)
                ) {
                    // Hero Trip Summary Card (Carries the emoji badge and delete action cleanly)
                    item(key = "trip_hero_header") {
                        TripCard(
                            trip = trip,
                            onTripClick = {},
                            onDeleteTrip = { showDeleteTripDialog = true },
                            isHeroOverview = true
                        )
                    }

                    // Section Title in Voyager micro-label style
                    item(key = "trip_journeys_header") {
                        Text(
                            text = stringResource(R.string.trip_saved_journeys_header, trip.journeys.size),
                            style = VoyagerTokens.Type.micro,
                            color = palette.text.tertiary,
                            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
                        )
                    }

                    if (trip.journeys.isEmpty()) {
                        item(key = "empty_journeys") {
                            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(VoyagerTokens.Spacing.lg),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Train,
                                        contentDescription = null,
                                        tint = palette.brand.c500,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                                    Text(
                                        text = stringResource(R.string.trip_empty_journeys_title),
                                        style = VoyagerTokens.Type.h3,
                                        color = palette.text.primary
                                    )
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.xxs))
                                    Text(
                                        text = stringResource(R.string.trip_empty_journeys_subtitle, trip.name),
                                        style = VoyagerTokens.Type.caption,
                                        color = palette.text.secondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = trip.journeys,
                            key = { _, journey ->
                                val baseKey = "${journey.id}_${journey.savedAt}"
                                "${baseKey}_${restoredCounts[baseKey] ?: 0}"
                            },
                            contentType = { _, _ -> "saved_journey" }
                        ) { index, journey ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Connected vertical timeline track
                                val isLast = index == trip.journeys.lastIndex
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    if (!isLast) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 18.dp)
                                                .width(1.5.dp)
                                                .fillMaxHeight()
                                                .background(palette.border.subtle)
                                        )
                                    }
                                    // Station node dot
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 14.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(palette.brand.c500)
                                            .border(2.dp, palette.bg.base, CircleShape)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Swipe-to-Delete Journey Card with 70% distance threshold
                                val dismissState = rememberSwipeToDismissBoxState(
                                    positionalThreshold = { totalDistance -> totalDistance * 0.70f }
                                )

                                // Trigger delete ONLY when the user finishes the swipe and the card settles off-screen
                                LaunchedEffect(dismissState.currentValue) {
                                    if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val currentJourney = journey
                                        val targetSavedAt = when {
                                            index == 0 -> {
                                                val nextSavedAt = trip.journeys.getOrNull(1)?.savedAt ?: System.currentTimeMillis()
                                                nextSavedAt - 1000L
                                            }
                                            index >= trip.journeys.lastIndex -> {
                                                val prevSavedAt = trip.journeys.getOrNull(index - 1)?.savedAt ?: 0L
                                                prevSavedAt + 1000L
                                            }
                                            else -> {
                                                val prevSavedAt = trip.journeys[index - 1].savedAt
                                                val nextSavedAt = trip.journeys[index + 1].savedAt
                                                if (nextSavedAt > prevSavedAt) (prevSavedAt + nextSavedAt) / 2L else prevSavedAt + 1L
                                            }
                                        }
                                        val journeyToRestore = currentJourney.copy(savedAt = targetSavedAt)

                                        plannerViewModel.removeJourneyFromTrip(currentJourney.id)
                                        coroutineScope.launch {
                                            val result = snackbarHostState.showSnackbar(
                                                message = context.getString(R.string.trip_journey_removed, trip.name),
                                                actionLabel = context.getString(R.string.trip_undo),
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                val restoreKey = "${journeyToRestore.id}_${journeyToRestore.savedAt}"
                                                restoredCounts[restoreKey] = (restoredCounts[restoreKey] ?: 0) + 1
                                                plannerViewModel.saveJourneyToTrip(trip.id, journeyToRestore, trip.name)
                                            }
                                        }
                                    }
                                }

                                SwipeToDismissBox(
                                    state = dismissState,
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(VoyagerTokens.Radius.aerodynamicCut)),
                                    backgroundContent = {
                                        val isSwiping = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ||
                                                dismissState.currentValue == SwipeToDismissBoxValue.EndToStart ||
                                                dismissState.progress > 0.05f

                                        if (isSwiping) {
                                            val progress = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) 1f else dismissState.progress
                                            val bgAlpha = (progress * 1.5f).coerceIn(0f, 1f)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(Color(0xFF7F1D1D).copy(alpha = bgAlpha))
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.graphicsLayer { alpha = bgAlpha }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.DeleteOutline,
                                                        contentDescription = stringResource(R.string.trip_swipe_remove),
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.trip_swipe_remove),
                                                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    JourneyCard(
                                        journey = journey,
                                        onClick = {
                                            journeyViewModel.selectItinerary(journey)
                                            onNavigateToJourneyDetails()
                                        },
                                        onDelete = null
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // MAP MODE: Single European Map for this Trip
                GlobalTripsMapContent(
                    trips = listOf(trip),
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    // Delete Trip Dialog (Aligned with VoyagerTokens styling)
    if (showDeleteTripDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteTripDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.trip_delete_dialog_title),
                    style = VoyagerTokens.Type.h3,
                    color = palette.text.primary
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.trip_delete_dialog_confirm, trip.name),
                    style = VoyagerTokens.Type.body,
                    color = palette.text.secondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        plannerViewModel.deleteTrip(trip.id)
                        showDeleteTripDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text(stringResource(R.string.action_delete), color = palette.semantic.dangerFg, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteTripDialog = false }) {
                    Text(stringResource(R.string.action_cancel), color = palette.text.secondary)
                }
            },
            containerColor = palette.bg.elevated
        )
    }
}
