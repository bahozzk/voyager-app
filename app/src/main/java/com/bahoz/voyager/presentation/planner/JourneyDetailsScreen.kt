package com.bahoz.voyager.presentation.planner

import androidx.compose.ui.text.style.TextOverflow
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.TightTransferThresholdMinutes
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.DurationFormatter
import com.bahoz.voyager.core.utils.FlixbusSanitizer
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.core.utils.TransportModeFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.RouteProgressBar
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerIconToggle
import com.bahoz.voyager.presentation.components.VoyagerSegmentedToggle
import com.bahoz.voyager.presentation.components.VoyagerTopBar
import com.bahoz.voyager.presentation.planner.components.CreateTripDialog
import com.bahoz.voyager.presentation.planner.components.JourneyMapContent
import com.bahoz.voyager.presentation.planner.components.LegCard
import com.bahoz.voyager.presentation.planner.components.SaveToTripDialog
import com.bahoz.voyager.presentation.search.JourneyViewModel
import java.time.Duration
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JourneyDetailsScreen(
    viewModel: JourneyViewModel,
    plannerViewModel: PlannerViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val journey by viewModel.selectedItinerary.collectAsStateWithLifecycle()
    val trips by plannerViewModel.trips.collectAsStateWithLifecycle()
    val palette = VoyagerTokens.Palette

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showCreateTripDialog by remember { mutableStateOf(false) }
    var isBookmarked by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.bg.elevated)
                    .zIndex(10f)
            ) {
                VoyagerTopBar(
                    title = stringResource(R.string.details_title),
                    onBack = onNavigateBack,
                    actions = {
                        VoyagerIconToggle(
                            checked = isBookmarked,
                            onCheckedChange = { isSaved ->
                                isBookmarked = isSaved
                                if (isSaved) showSaveDialog = true
                            },
                            iconOutline = Icons.Outlined.BookmarkBorder,
                            iconFilled = Icons.Outlined.Bookmark,
                            contentDescription = stringResource(R.string.details_save_to_trip),
                            checkedTint = palette.brand.c500,
                            uncheckedTint = palette.text.secondary
                        )
                    }
                )

                // Segmented Toggle for List / Map View - docked in header, always visible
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
                        modifier = Modifier.testTag("list_map_toggle")
                    )
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = palette.border.subtle
                )
            }
        },
        containerColor = palette.bg.base
    ) { paddingValues ->
        val j = journey ?: return@Scaffold

        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .background(palette.bg.base)
        ) {
            if (selectedTabIndex == 0) {
                val transitLegs = remember(j.legs) {
                    val filtered = TransportModeFormatter.filterTransitLegs(j.legs)
                    if (filtered.isNotEmpty()) filtered else j.legs
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = VoyagerTokens.Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)
                ) {
                    item {
                        JourneySummaryHeader(journey = j)
                    }

                    itemsIndexed(
                        items = transitLegs,
                        key = { index, leg -> "${index}_${leg.startTime}_${leg.endTime}" },
                        contentType = { _, _ -> "leg" }
                    ) { index, leg ->
                        LegCard(
                            leg = leg,
                            isFirstLeg = index == 0
                        )

                        if (index < transitLegs.size - 1) {
                            val nextLeg = transitLegs[index + 1]
                            val transferDuration = Duration.between(leg.endTime, nextLeg.startTime)
                            TransferGap(
                                duration = transferDuration,
                                isStationChange = !isSameStation(leg, nextLeg)
                            )
                        }
                    }

                    item {
                        Spacer(Modifier.height(VoyagerTokens.Spacing.xxl))
                    }
                }
            } else {
                JourneyMapContent(
                    journey = j,
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                )
            }
        }

        if (showSaveDialog) {
            SaveToTripDialog(
                trips = trips,
                onDismiss = { showSaveDialog = false },
                onCreateNewTrip = {
                    showSaveDialog = false
                    showCreateTripDialog = true
                },
                onSelectTrip = { trip ->
                    plannerViewModel.saveJourneyToTrip(trip.id, j)
                    showSaveDialog = false
                    isBookmarked = true
                }
            )
        }

        if (showCreateTripDialog) {
            CreateTripDialog(
                onDismiss = { showCreateTripDialog = false },
                onCreate = { name, destination ->
                    plannerViewModel.createTrip(name, destination)
                    showCreateTripDialog = false
                    isBookmarked = true
                }
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Journey Summary Header (Fixes Truncation Bug with maxLines = 2)
// ──────────────────────────────────────────────────────────────

@Composable
fun JourneySummaryHeader(journey: Journey) {
    val palette = VoyagerTokens.Palette
    val context = LocalContext.current

    val fromFormatted = remember(journey.departureCity) { StationNameFormatter.format(journey.departureCity) }
    val toFormatted = remember(journey.arrivalCity) { StationNameFormatter.format(journey.arrivalCity) }
    val depTime = remember(journey.departureTime) { journey.departureTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val arrTime = remember(journey.arrivalTime) { journey.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm")) }

    VoyagerGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.xs)
    ) {
        // Grand Vitesse top-line route progress bar
        RouteProgressBar(
            progress = 0f,
            hasTransfers = journey.transfers > 0,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = VoyagerTokens.Spacing.xs)
        )

        // MUST-FIX BUG RESOLUTION: Route title wraps cleanly onto up to 2 lines without truncation
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$fromFormatted → $toFormatted",
                style = VoyagerTokens.Type.h2,
                color = palette.text.primary,
                maxLines = 2, // Wraps cleanly, eliminating the "Grenoble → Alicante-te..." truncation bug
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

        // Time, Duration, and Transfer count meta row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$depTime – $arrTime",
                style = VoyagerTokens.Type.h3,
                color = palette.brand.c500,
                maxLines = 1
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Duration chip
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(palette.surface.sunken)
                        .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = palette.text.secondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = journey.duration,
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.primary
                        )
                    }
                }

                // Transfer count badge
                if (journey.transfers == 0) {
                    VoyagerBadge(tone = BadgeTone.SUCCESS, label = stringResource(R.string.results_direct))
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                            .background(palette.surface.sunken)
                            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (journey.transfers == 1) stringResource(R.string.results_transfer_count, 1)
                            else stringResource(R.string.results_transfers_count, journey.transfers),
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.secondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Fare & In-App Booking Row
        if (journey.price != null && journey.price > 0.0) {
            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

            val isItabus = remember(journey) {
                journey.legs.any { it.lineName?.contains("Itabus", ignoreCase = true) == true } ||
                        journey.id.startsWith("itabus_")
            }
            val isRegioJet = remember(journey) {
                journey.legs.any { it.lineName?.contains("RegioJet", ignoreCase = true) == true } ||
                        journey.id.startsWith("regiojet_")
            }
            val providerName = if (isItabus) "Itabus" else if (isRegioJet) "RegioJet" else if (journey.transportType == TransitMode.BUS) "FlixBus" else "Billet"

            val fromCitySanitized = remember(journey.departureCity) { FlixbusSanitizer.sanitizeCityNameForFlixbus(journey.departureCity) }
            val toCitySanitized = remember(journey.arrivalCity) { FlixbusSanitizer.sanitizeCityNameForFlixbus(journey.arrivalCity) }
            val bookingUrl = remember(journey, isRegioJet, isItabus) {
                if (!journey.bookingUrl.isNullOrBlank()) {
                    journey.bookingUrl
                } else if (isItabus) {
                    "https://www.itabus.it/"
                } else if (isRegioJet) {
                    val dateIso = journey.date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"))
                    "https://regiojet.com/?departureCity=${Uri.encode(fromCitySanitized)}&arrivalCity=${Uri.encode(toCitySanitized)}&departureDate=$dateIso"
                } else {
                    val dateFormatted = journey.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                    val localeLang = Locale.getDefault().language.ifBlank { "en" }
                    "https://shop.flixbus.com/search?departureCity=${Uri.encode(fromCitySanitized)}&arrivalCity=${Uri.encode(toCitySanitized)}&rideDate=$dateFormatted&adult=1&currency=EUR&_locale=$localeLang"
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                    .background(palette.surface.sunken)
                    .border(1.dp, palette.border.default, RoundedCornerShape(VoyagerTokens.Radius.md))
                    .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Provider & Price
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.ConfirmationNumber,
                            contentDescription = null,
                            tint = palette.brand.c500,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = providerName,
                                style = VoyagerTokens.Type.micro,
                                color = palette.text.secondary
                            )
                            Text(
                                text = String.format(Locale.ROOT, "€%.2f", journey.price),
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.semantic.successFg
                            )
                        }
                    }

                    // Right: In-App Browser Action Button
                    Button(
                        onClick = {
                            try {
                                val customTabsIntent = CustomTabsIntent.Builder()
                                    .setShowTitle(true)
                                    .setDefaultColorSchemeParams(
                                        CustomTabColorSchemeParams.Builder()
                                            .setToolbarColor(palette.bg.base.toArgb())
                                            .build()
                                    )
                                    .build()
                                customTabsIntent.launchUrl(context, Uri.parse(bookingUrl))
                            } catch (e: Exception) {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(bookingUrl))
                                context.startActivity(intent)
                            }
                        },
                        shape = RoundedCornerShape(VoyagerTokens.Radius.sm),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.brand.c500,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = if (isItabus) stringResource(R.string.details_book_on_itabus)
                                   else if (isRegioJet) stringResource(R.string.details_book_on_regiojet)
                                   else if (journey.transportType == TransitMode.BUS) stringResource(R.string.details_book_on_flixbus)
                                   else stringResource(R.string.details_book_now),
                            style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Transfer Gap Row with Walking Icon and Tight Transfer Flag
// ──────────────────────────────────────────────────────────────

@Composable
fun TransferGap(duration: Duration, isStationChange: Boolean = false) {
    val palette = VoyagerTokens.Palette
    val isTight = duration.toMinutes() < TightTransferThresholdMinutes
    val formattedDuration = DurationFormatter.formatTransfer(duration)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VoyagerTokens.Spacing.md)
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Vertical dashed transfer connector
        Box(
            modifier = Modifier
                .width(32.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            val lineColor = palette.border.default
            androidx.compose.foundation.Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
            ) {
                drawLine(
                    color = lineColor,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                )
            }
        }

        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))

        // Transfer badge
        if (isTight) {
            VoyagerBadge(
                tone = BadgeTone.WARNING,
                label = stringResource(R.string.details_tight_transfer, formattedDuration),
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = palette.semantic.warningFg,
                        modifier = Modifier.size(12.dp)
                    )
                },
                modifier = Modifier.testTag("transfer_badge")
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                    .background(palette.surface.sunken)
                    .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("transfer_badge")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isStationChange) Icons.AutoMirrored.Outlined.DirectionsWalk else Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = palette.text.secondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.details_transfer, formattedDuration),
                        style = VoyagerTokens.Type.caption,
                        color = palette.text.secondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}


private fun isSameStation(leg: Leg, nextLeg: Leg): Boolean {
    val a = StationNameFormatter.format(leg.to).trim().lowercase(java.util.Locale.ROOT)
    val b = StationNameFormatter.format(nextLeg.from).trim().lowercase(java.util.Locale.ROOT)
    if (a.isNotEmpty() && a == b) return true
    val hasCoords = leg.toLat != 0.0 && leg.toLon != 0.0 && nextLeg.fromLat != 0.0 && nextLeg.fromLon != 0.0
    if (hasCoords) {
        val dist = FloatArray(1)
        android.location.Location.distanceBetween(
            leg.toLat, leg.toLon, nextLeg.fromLat, nextLeg.fromLon, dist
        )
        return dist[0] <= 400f
    }
    return a.length >= 5 && b.length >= 5 && (a.contains(b) || b.contains(a))
}
