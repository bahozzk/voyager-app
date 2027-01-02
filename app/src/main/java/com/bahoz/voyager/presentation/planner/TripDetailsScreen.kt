package com.bahoz.voyager.presentation.planner

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AltRoute
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.*
import com.bahoz.voyager.domain.models.*
import com.bahoz.voyager.presentation.components.*
import com.bahoz.voyager.presentation.planner.components.GlobalTripsMapContent
import com.bahoz.voyager.presentation.planner.components.JourneyCard
import com.bahoz.voyager.presentation.planner.components.TripCard
import com.bahoz.voyager.presentation.search.JourneyViewModel
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime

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
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showDeleteTripDialog by remember { mutableStateOf(false) }
    val restoredCounts = remember { mutableStateMapOf<String, Int>() }
    val prefs = remember(context) { context.getSharedPreferences("voyager_planner_prefs", Context.MODE_PRIVATE) }
    val sortKey = "trip_sort_$tripId"
    var sortMode by remember(tripId) { mutableStateOf(runCatching { TripSortMode.valueOf(prefs.getString(sortKey, "") ?: "") }.getOrDefault(TripSortMode.DATE_ASC)) }
    var showSortMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val customOrder = remember { mutableStateListOf<Journey>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    if (trip == null) {
        Box(Modifier.fillMaxSize().background(palette.bg.base), Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.trip_not_found), style = VoyagerTokens.Type.h3, color = palette.text.secondary)
                Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                TextButton(onClick = onNavigateBack) { Text(stringResource(R.string.trip_go_back), color = palette.brand.c500, fontWeight = FontWeight.Bold) }
            }
        }
        return
    }

    LaunchedEffect(trip.journeys) { if (draggingId == null) { customOrder.clear(); customOrder.addAll(trip.journeys) } }
    val displayedJourneys = remember(trip.journeys, sortMode, customOrder.toList()) {
        when (sortMode) {
            TripSortMode.DATE_ASC -> trip.journeys.sortedWith(compareBy({ it.startDateTime() }, { it.savedAt }, { it.id }))
            TripSortMode.DATE_DESC -> trip.journeys.sortedWith(compareByDescending<Journey> { it.startDateTime() }.thenBy { it.id })
            TripSortMode.ADDED_ASC -> trip.journeys
            TripSortMode.ADDED_DESC -> trip.journeys.reversed()
            TripSortMode.DURATION_DESC -> trip.journeys.sortedWith(compareByDescending<Journey> { it.durationMinutes() }.thenBy { it.startDateTime() })
            TripSortMode.DURATION_ASC -> trip.journeys.sortedWith(compareBy({ it.durationMinutes() }, { it.startDateTime() }))
            TripSortMode.CUSTOM -> if (customOrder.isNotEmpty() || trip.journeys.isEmpty()) customOrder.toList() else trip.journeys
        }
    }
    val hasInsights = trip.journeys.isNotEmpty()
    val headerCount = (if (hasInsights) 3 else 2) + (if (sortMode == TripSortMode.CUSTOM && trip.journeys.size > 1) 1 else 0)

    Scaffold(
        topBar = {
            Column(Modifier.fillMaxWidth().background(palette.bg.elevated).zIndex(10f)) {
                VoyagerTopBar(trip.name, "${trip.emoji} ${stringResource(R.string.trip_saved_journey_details_subtitle)}", onNavigateBack)
                Box(Modifier.fillMaxWidth().padding(horizontal = VoyagerTokens.Spacing.md).padding(bottom = VoyagerTokens.Spacing.sm)) {
                    VoyagerSegmentedToggle(
                        items = listOf(stringResource(R.string.details_list), stringResource(R.string.details_map)),
                        icons = listOf(Icons.AutoMirrored.Outlined.AltRoute, Icons.Outlined.Map),
                        selectedIndex = selectedTabIndex, onSelect = { selectedTabIndex = it },
                        modifier = Modifier.testTag("trip_details_list_map_toggle")
                    )
                }
                HorizontalDivider(thickness = 1.dp, color = palette.border.subtle)
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = palette.bg.base
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues)) {
            if (selectedTabIndex == 0) {
                LazyColumn(
                    state = listState, modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(VoyagerTokens.Spacing.md, VoyagerTokens.Spacing.md, VoyagerTokens.Spacing.md, 32.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item(key = "trip_hero_header") {
                        TripCard(trip = trip, onTripClick = {}, onDeleteTrip = { showDeleteTripDialog = true }, isHeroOverview = true, enableSlideshow = true)
                        Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                    }
                    if (hasInsights) {
                        item(key = "trip_insights_strip") {
                            TripInsightsStrip(trip = trip)
                            Spacer(Modifier.height(VoyagerTokens.Spacing.md))
                        }
                    }
                    item(key = "trip_journeys_header") {
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(stringResource(R.string.trip_saved_journeys_header, trip.journeys.size), style = VoyagerTokens.Type.micro, color = palette.text.tertiary)
                            if (trip.journeys.size > 1) Box {
                                Row(
                                    Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.bg.elevated)
                                        .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                                        .clickable { showSortMenu = true }.padding(horizontal = 10.dp, vertical = 5.dp),
                                    Arrangement.spacedBy(4.dp), Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.SwapVert, null, Modifier.size(14.dp), palette.brand.c500)
                                    Text(stringResource(R.string.trip_sort_button), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold), color = palette.text.primary)
                                }
                                DropdownMenu(showSortMenu, { showSortMenu = false }, Modifier.background(palette.bg.elevated)) {
                                    TripSortMode.entries.forEach { m ->
                                        val sel = m == sortMode
                                        DropdownMenuItem(
                                            text = { Text(stringResource(m.labelRes), color = if (sel) palette.brand.c500 else palette.text.primary, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                                            trailingIcon = if (sel) ({ Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), palette.brand.c500) }) else null,
                                            onClick = {
                                                showSortMenu = false
                                                if (m == TripSortMode.CUSTOM && sortMode != TripSortMode.CUSTOM) {
                                                    val seed = displayedJourneys.toList(); customOrder.clear(); customOrder.addAll(seed)
                                                    plannerViewModel.reorderJourneys(trip.id, seed.map { it.id })
                                                }
                                                sortMode = m; prefs.edit().putString(sortKey, m.name).apply()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (sortMode == TripSortMode.CUSTOM && trip.journeys.size > 1) {
                        item(key = "trip_custom_hint") {
                            Text(stringResource(R.string.trip_sort_custom_hint), style = VoyagerTokens.Type.micro, color = palette.text.tertiary, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                        }
                    }
                    if (trip.journeys.isEmpty()) {
                        item(key = "empty_journeys") {
                            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(VoyagerTokens.Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Train, null, tint = palette.brand.c500, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                                    Text(stringResource(R.string.trip_empty_journeys_title), style = VoyagerTokens.Type.h3, color = palette.text.primary)
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.xxs))
                                    Text(stringResource(R.string.trip_empty_journeys_subtitle, trip.name), style = VoyagerTokens.Type.caption, color = palette.text.secondary, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
            if (selectedTabIndex == 0) {
                LazyColumn(
                    state = listState, modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(VoyagerTokens.Spacing.md, VoyagerTokens.Spacing.md, VoyagerTokens.Spacing.md, 32.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item(key = "trip_hero_header") {
                        TripCard(trip = trip, onTripClick = {}, onDeleteTrip = { showDeleteTripDialog = true }, isHeroOverview = true, enableSlideshow = true)
                        Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                    }
                    if (hasInsights) {
                        item(key = "trip_insights_strip") {
                            TripInsightsStrip(trip = trip)
                            Spacer(Modifier.height(VoyagerTokens.Spacing.md))
                        }
                    }
                    item(key = "trip_journeys_header") {
                        Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Text(stringResource(R.string.trip_saved_journeys_header, trip.journeys.size), style = VoyagerTokens.Type.micro, color = palette.text.tertiary)
                            if (trip.journeys.size > 1) Box {
                                Row(
                                    Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.bg.elevated)
                                        .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                                        .clickable { showSortMenu = true }.padding(horizontal = 10.dp, vertical = 5.dp),
                                    Arrangement.spacedBy(4.dp), Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Outlined.SwapVert, null, Modifier.size(14.dp), palette.brand.c500)
                                    Text(stringResource(R.string.trip_sort_button), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold), color = palette.text.primary)
                                }
                                DropdownMenu(showSortMenu, { showSortMenu = false }, Modifier.background(palette.bg.elevated)) {
                                    TripSortMode.entries.forEach { m ->
                                        val sel = m == sortMode
                                        DropdownMenuItem(
                                            text = { Text(stringResource(m.labelRes), color = if (sel) palette.brand.c500 else palette.text.primary, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal) },
                                            trailingIcon = if (sel) ({ Icon(Icons.Outlined.Check, null, Modifier.size(16.dp), palette.brand.c500) }) else null,
                                            onClick = {
                                                showSortMenu = false
                                                if (m == TripSortMode.CUSTOM && sortMode != TripSortMode.CUSTOM) {
                                                    val seed = displayedJourneys.toList(); customOrder.clear(); customOrder.addAll(seed)
                                                    plannerViewModel.reorderJourneys(trip.id, seed.map { it.id })
                                                }
                                                sortMode = m; prefs.edit().putString(sortKey, m.name).apply()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (sortMode == TripSortMode.CUSTOM && trip.journeys.size > 1) {
                        item(key = "trip_custom_hint") {
                            Text(stringResource(R.string.trip_sort_custom_hint), style = VoyagerTokens.Type.micro, color = palette.text.tertiary, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
                        }
                    }
                    if (trip.journeys.isEmpty()) {
                        item(key = "empty_journeys") {
                            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.fillMaxWidth().padding(VoyagerTokens.Spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Outlined.Train, null, tint = palette.brand.c500, modifier = Modifier.size(36.dp))
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
                                    Text(stringResource(R.string.trip_empty_journeys_title), style = VoyagerTokens.Type.h3, color = palette.text.primary)
                                    Spacer(Modifier.height(VoyagerTokens.Spacing.xxs))
                                    Text(stringResource(R.string.trip_empty_journeys_subtitle, trip.name), style = VoyagerTokens.Type.caption, color = palette.text.secondary, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else {
                        itemsIndexed(displayedJourneys, key = { _, j -> "${j.id}_${restoredCounts[j.id] ?: 0}" }, contentType = { _, _ -> "saved_journey" }) { index, journey ->
                            val isLast = index == displayedJourneys.lastIndex
                            val isDragging = draggingId == journey.id
                            val dotColor = if (journey.transportType == TransitMode.BUS) Color(0xFF10B981) else palette.brand.c500
                            val dragMod = if (sortMode == TripSortMode.CUSTOM && displayedJourneys.size > 1) Modifier.pointerInput(journey.id, headerCount) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); draggingId = journey.id; dragOffsetY = 0f },
                                    onDrag = { ch, amt ->
                                        ch.consume(); dragOffsetY += amt.y
                                        val ci = customOrder.indexOfFirst { it.id == journey.id }; if (ci < 0) return@detectDragGesturesAfterLongPress
                                        val vis = listState.layoutInfo.visibleItemsInfo
                                        val cInfo = vis.firstOrNull { it.index == ci + headerCount } ?: return@detectDragGesturesAfterLongPress
                                        val cy = cInfo.offset + dragOffsetY + cInfo.size / 2f
                                        val tInfo = vis.firstOrNull { val ti = it.index - headerCount; ti in customOrder.indices && ((ti == ci + 1 && cy > it.offset + it.size / 2f) || (ti == ci - 1 && cy < it.offset + it.size / 2f)) }
                                        if (tInfo != null) { val ti = tInfo.index - headerCount; customOrder.add(ti, customOrder.removeAt(ci)); dragOffsetY -= (tInfo.offset - cInfo.offset) }
                                    },
                                    onDragEnd = { draggingId = null; dragOffsetY = 0f; plannerViewModel.reorderJourneys(trip.id, customOrder.map { it.id }) },
                                    onDragCancel = { draggingId = null; dragOffsetY = 0f }
                                )
                            } else Modifier
                            val nextJourney = if (sortMode == TripSortMode.DATE_ASC && !isLast) displayedJourneys[index + 1] else null

                            Column(Modifier.fillMaxWidth().zIndex(if (isDragging) 1f else 0f).graphicsLayer { if (isDragging) { translationY = dragOffsetY; scaleX = 1.02f; scaleY = 1.02f; shadowElevation = 12f } }) {
                                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.Top) {
                                    Box(Modifier.width(24.dp).fillMaxHeight(), Alignment.TopCenter) {
                                        if (index > 0) Box(Modifier.height(18.dp).width(1.5.dp).background(palette.border.subtle))
                                        if (!isLast) Box(Modifier.padding(top = 18.dp).width(1.5.dp).fillMaxHeight().background(palette.border.subtle))
                                        Box(Modifier.padding(top = 14.dp).size(10.dp).clip(CircleShape).background(dotColor).border(2.dp, palette.bg.base, CircleShape))
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    val dismissState = rememberSwipeToDismissBoxState(positionalThreshold = { it * 0.70f })
                                    LaunchedEffect(dismissState.currentValue) {
                                        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            val origIdx = trip.journeys.indexOfFirst { it.id == journey.id }.coerceAtLeast(0)
                                            val targetSavedAt = when {
                                                origIdx == 0 -> (trip.journeys.getOrNull(1)?.savedAt ?: System.currentTimeMillis()) - 1000L
                                                origIdx >= trip.journeys.lastIndex -> (trip.journeys.getOrNull(origIdx - 1)?.savedAt ?: 0L) + 1000L
                                                else -> { val p = trip.journeys[origIdx - 1].savedAt; val n = trip.journeys[origIdx + 1].savedAt; if (n > p) (p + n) / 2L else p + 1L }
                                            }
                                            val restore = journey.copy(savedAt = targetSavedAt)
                                            plannerViewModel.removeJourneyFromTrip(journey.id)
                                            coroutineScope.launch {
                                                if (snackbarHostState.showSnackbar(context.getString(R.string.trip_journey_removed, trip.name), context.getString(R.string.trip_undo), duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                                                    restoredCounts[restore.id] = (restoredCounts[restore.id] ?: 0) + 1
                                                    plannerViewModel.saveJourneyToTrip(trip.id, restore, trip.name)
                                                }
                                            }
                                        }
                                    }
                                    SwipeToDismissBox(
                                        state = dismissState, enableDismissFromStartToEnd = false, enableDismissFromEndToStart = draggingId == null,
                                        modifier = Modifier.weight(1f).padding(bottom = if (nextJourney != null) 0.dp else if (!isLast) 12.dp else 0.dp).clip(RoundedCornerShape(VoyagerTokens.Radius.aerodynamicCut)),
                                        backgroundContent = {
                                            val active = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart || dismissState.currentValue == SwipeToDismissBoxValue.EndToStart || dismissState.progress > 0.05f
                                            if (active) {
                                                val a = ((if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) 1f else dismissState.progress) * 1.5f).coerceIn(0f, 1f)
                                                Box(Modifier.fillMaxSize().background(Color(0xFF7F1D1D).copy(a)).padding(horizontal = 20.dp), Alignment.CenterEnd) {
                                                    Row(Modifier.graphicsLayer { alpha = a }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                                                        Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.trip_swipe_remove), tint = Color.White, modifier = Modifier.size(20.dp))
                                                        Text(stringResource(R.string.trip_swipe_remove), style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold), color = Color.White)
                                                    }
                                                }
                                            }
                                        }
                                    ) {
                                        JourneyCard(journey, { journeyViewModel.selectItinerary(journey); onNavigateToJourneyDetails() }, null, sortMode == TripSortMode.CUSTOM && displayedJourneys.size > 1, dragMod)
                                    }
                                }
                                if (nextJourney != null) TimelineGapConnector(journey, nextJourney)
                            }
                        }
                    }
                }
            } else {
                GlobalTripsMapContent(listOf(trip), Modifier.fillMaxSize(), { j -> journeyViewModel.selectItinerary(j); onNavigateToJourneyDetails() })
            }
        }
    }

    if (showDeleteTripDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteTripDialog = false },
            title = { Text(stringResource(R.string.trip_delete_dialog_title), style = VoyagerTokens.Type.h3, color = palette.text.primary) },
            text = { Text(stringResource(R.string.trip_delete_dialog_confirm, trip.name), style = VoyagerTokens.Type.body, color = palette.text.secondary) },
            confirmButton = { TextButton({ plannerViewModel.deleteTrip(trip.id); showDeleteTripDialog = false; onNavigateBack() }) { Text(stringResource(R.string.action_delete), color = palette.semantic.dangerFg, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton({ showDeleteTripDialog = false }) { Text(stringResource(R.string.action_cancel), color = palette.text.secondary) } },
            containerColor = palette.bg.elevated
        )
    }
}

@Composable
private fun TripInsightsStrip(trip: Trip) {
    val palette = VoyagerTokens.Palette
    val context = LocalContext.current
    val ordered = remember(trip.journeys) { trip.chronologicalJourneys() }
    val summary = remember(trip) { trip.toSummary() }
    val distanceKm = remember(trip.journeys) { tripDistanceKm(trip) }
    val trainCount = remember(ordered) { ordered.count { it.transportType == TransitMode.TRAIN } }
    val busCount = remember(ordered) { ordered.count { it.transportType == TransitMode.BUS } }
    var countryCodes by remember(ordered) {
        mutableStateOf(ordered.flatMap { listOfNotNull(resolveCountryIsoOffline(it.departureCity), resolveCountryIsoOffline(it.arrivalCity)) }.distinct())
    }
    LaunchedEffect(ordered) {
        val res = mutableListOf<String>(); val seen = HashSet<String>()
        for (j in ordered) {
            val fl = j.legs.firstOrNull(); val ll = j.legs.lastOrNull()
            resolveCountryIsoAsync(context, j.departureCity, fl?.fromLat ?: 0.0, fl?.fromLon ?: 0.0)?.let { if (it.isNotBlank() && seen.add(it)) res.add(it) }
            resolveCountryIsoAsync(context, j.arrivalCity, ll?.toLat ?: 0.0, ll?.toLon ?: 0.0)?.let { if (it.isNotBlank() && seen.add(it)) res.add(it) }
        }
        if (res.isNotEmpty()) countryCodes = res
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(VoyagerTokens.Radius.aerodynamicCut)).background(palette.bg.elevated)
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.aerodynamicCut)).padding(horizontal = 14.dp, vertical = 10.dp),
        Arrangement.spacedBy(8.dp)
    ) {
        if (countryCodes.isNotEmpty()) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                    countryCodes.forEach { Text(flagEmoji(it), fontSize = 18.sp) }
                }
                Spacer(Modifier.width(8.dp))
                Row(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.brand.c500.copy(0.14f)).padding(horizontal = 8.dp, vertical = 3.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Public, null, tint = palette.brand.c300, modifier = Modifier.size(12.dp))
                    Text(if (countryCodes.size == 1) stringResource(R.string.trip_stats_countries_one, 1) else stringResource(R.string.trip_stats_countries_other, countryCodes.size), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp), color = palette.brand.c300)
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = palette.border.subtle)
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            if (distanceKm > 0) MiniStat(Icons.Outlined.Route, "~${formatDistanceKm(distanceKm)}", palette.text.primary, palette.brand.c300)
            if (trainCount > 0) MiniStat(Icons.Outlined.Train, if (trainCount == 1) stringResource(R.string.trip_stats_trains_one, 1) else stringResource(R.string.trip_stats_trains_other, trainCount), palette.text.primary, palette.brand.c500)
            if (busCount > 0) MiniStat(Icons.Outlined.DirectionsBus, if (busCount == 1) stringResource(R.string.trip_stats_buses_one, 1) else stringResource(R.string.trip_stats_buses_other, busCount), palette.text.primary, Color(0xFF10B981))
            MiniStat(Icons.Outlined.Schedule, summary.totalDuration, palette.text.secondary, palette.text.tertiary)
        }
    }
}

@Composable
private fun MiniStat(icon: ImageVector, text: String, textColor: Color, iconTint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(13.dp))
        Text(text, style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp), color = textColor, maxLines = 1)
    }
}

@Composable
private fun TimelineGapConnector(prev: Journey, next: Journey) {
    val palette = VoyagerTokens.Palette
    val al = prev.legs.lastOrNull(); val dl = next.legs.firstOrNull()
    val gapMins = Duration.between(LocalDateTime.of(prev.arrivalDate(), prev.arrivalTime), next.startDateTime()).toMinutes()
    val sameCity = isSameStopCity(al?.toLat ?: 0.0, al?.toLon ?: 0.0, prev.arrivalCity, dl?.fromLat ?: 0.0, dl?.fromLon ?: 0.0, next.departureCity)
    val showPill = (sameCity && gapMins >= 30) || !sameCity
    Row(Modifier.fillMaxWidth().height(if (showPill) 34.dp else 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(24.dp).fillMaxHeight(), Alignment.Center) {
            Box(Modifier.width(1.5.dp).fillMaxHeight().background(palette.border.subtle))
            if (showPill) Box(Modifier.size(7.dp).clip(CircleShape).background(palette.bg.base).border(1.5.dp, if (sameCity) palette.text.tertiary else palette.brand.c300, CircleShape))
        }
        Spacer(Modifier.width(8.dp))
        if (sameCity && gapMins >= 30) {
            val city = StationNameCleaner.cleanCityName(prev.arrivalCity)
            val label = when {
                gapMins >= 1440 -> { val d = ((gapMins + 720) / 1440).toInt().coerceAtLeast(1); if (d == 1) stringResource(R.string.trip_stay_days_one, d, city) else stringResource(R.string.trip_stay_days_other, d, city) }
                gapMins >= 60 -> stringResource(R.string.trip_stay_hours, (gapMins / 60).toInt(), city)
                else -> stringResource(R.string.trip_stay_minutes, gapMins.toInt(), city)
            }
            Row(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.surface.sunken).padding(horizontal = 9.dp, vertical = 3.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
                Icon(Icons.Outlined.Hotel, null, tint = palette.text.tertiary, modifier = Modifier.size(11.dp))
                Text(label, style = VoyagerTokens.Type.micro.copy(fontSize = 10.5.sp), color = palette.text.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else if (!sameCity) {
            Row(
                Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.brand.c500.copy(0.12f))
                    .border(0.5.dp, palette.brand.c500.copy(0.30f), RoundedCornerShape(VoyagerTokens.Radius.pill)).padding(horizontal = 9.dp, vertical = 3.dp),
                Arrangement.spacedBy(5.dp), Alignment.CenterVertically
            ) {
                Text("${StationNameCleaner.cleanCityName(prev.arrivalCity)} → ${StationNameCleaner.cleanCityName(next.departureCity)} · ${stringResource(R.string.trip_transfer_gap_label)}", style = VoyagerTokens.Type.micro.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = palette.brand.c300, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private enum class TripSortMode(val labelRes: Int) {
    DATE_ASC(R.string.trip_sort_date_asc), DATE_DESC(R.string.trip_sort_date_desc),
    ADDED_ASC(R.string.trip_sort_added_asc), ADDED_DESC(R.string.trip_sort_added_desc),
    DURATION_DESC(R.string.trip_sort_duration_desc), DURATION_ASC(R.string.trip_sort_duration_asc),
    CUSTOM(R.string.trip_sort_custom)
}
