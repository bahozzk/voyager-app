package com.bahoz.voyager.presentation.planner.components

import com.bahoz.voyager.core.utils.RailOperatorResolver
import com.bahoz.voyager.presentation.components.OperatorLogoChip
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirlineSeatReclineNormal
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Subway
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.Tram
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.ReservationHelper
import com.bahoz.voyager.core.utils.ReservationPricing
import com.bahoz.voyager.core.utils.ReservationStatus
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.core.utils.TransportModeFormatter
import com.bahoz.voyager.domain.models.IntermediateStop
import com.bahoz.voyager.domain.models.Leg
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import java.time.format.DateTimeFormatter

@Composable
fun LegCard(
    leg: Leg,
    isFirstLeg: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette

    val trainIdentity = remember(leg) {
        TransportModeFormatter.formatTrainIdentity(leg.mode, leg.lineName, leg.tripShortName, leg.agencyName)
    }
    val fromStation = remember(leg.from) { StationNameFormatter.format(leg.from) }
    val toStation = remember(leg.to) { StationNameFormatter.format(leg.to) }
    val startTimeStr = remember(leg.startTime) { leg.startTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val endTimeStr = remember(leg.endTime) { leg.endTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val legDurationStr = remember(leg.durationSeconds) { formatSecondsToDuration(leg.durationSeconds) }

    val isBusLeg = leg.mode.equals("BUS", ignoreCase = true) ||
            leg.mode.equals("COACH", ignoreCase = true) ||
            leg.mode.equals("LONG_DISTANCE_BUS", ignoreCase = true)

    val reservationPricing = remember(leg, isBusLeg) {
        if (!isBusLeg) ReservationHelper.getReservationPricing(leg.mode, leg.lineName, leg.tripShortName)
        else null
    }

    val stopItems = remember(leg) {
        if (leg.stops.isNotEmpty()) leg.stops else leg.intermediateStops.map { IntermediateStop(name = it) }
    }
    var expanded by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(VoyagerTokens.Motion.fastMs, easing = FastOutSlowInEasing),
        label = "chevronRotation"
    )

    // Train-Type Accent Color Lookup
    val trainAccentColor = remember(trainIdentity, isBusLeg, palette) {
        when {
            isBusLeg || trainIdentity.contains("BUS", ignoreCase = true) || trainIdentity.contains("ITABUS", ignoreCase = true) -> palette.semantic.infoFg
            trainIdentity.contains("TGV", ignoreCase = true) || trainIdentity.contains("AVE", ignoreCase = true) || trainIdentity.contains("ICE", ignoreCase = true) || trainIdentity.contains("EUROMED", ignoreCase = true) || trainIdentity.contains("REGIOJET", ignoreCase = true) -> palette.brand.c500
            trainIdentity.contains("TER", ignoreCase = true) || trainIdentity.contains("REGIONAL", ignoreCase = true) -> palette.text.tertiary
            else -> palette.text.tertiary
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = VoyagerTokens.Spacing.md)
            .height(IntrinsicSize.Min)
    ) {
        // 1. Timeline Pillar on the Left
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp)
        ) {
            // Origin Dot: Solid brand dot for starting stop, hollow dot for others
            Box(
                modifier = Modifier.size(width = 32.dp, height = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isFirstLeg) {
                    // Solid filled dot for journey start
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(palette.brand.c500)
                            .shadow(4.dp, CircleShape, ambientColor = palette.brand.glow, spotColor = palette.brand.glow)
                    )
                } else {
                    // Intermediate stop hollow node
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .border(2.dp, palette.border.strong, CircleShape)
                            .background(palette.bg.base, CircleShape)
                    )
                }
            }

            // 2dp Connector Line in Border.default
            val connectorColor = palette.border.default
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .width(2.dp)
            ) {
                drawLine(
                    color = connectorColor,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Arrival Dot: Hollow node
            Box(
                modifier = Modifier.size(width = 32.dp, height = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .border(2.dp, palette.border.strong, CircleShape)
                        .background(palette.bg.base, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))

        // 2. Leg Content Area
        Column(modifier = Modifier.weight(1f)) {
            // Departure Station & Time Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = startTimeStr,
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary
                )
                Spacer(Modifier.width(VoyagerTokens.Spacing.sm))
                Text(
                    text = fromStation,
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(VoyagerTokens.Spacing.xs))

            // RIDE SEGMENT CARD: VoyagerGlassCard (Tightened & Subtraction Design)
            VoyagerGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .animateContentSize(),
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 12.dp
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Train Identity & Duration
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            val operatorBrand = remember(leg.agencyName, trainIdentity) {
                                RailOperatorResolver.resolve(leg.agencyName, trainIdentity)
                            }
                            if (operatorBrand != null) {
                                OperatorLogoChip(
                                    brand = operatorBrand,
                                    height = 20.dp
                                )
                            } else {
                                Icon(
                                    imageVector = getTransportIcon(leg.mode),
                                    contentDescription = leg.mode,
                                    tint = trainAccentColor,
                                    modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                                )
                            }
                            Spacer(Modifier.width(VoyagerTokens.Spacing.xs))
                            Text(
                                text = trainIdentity,
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.text.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Leg Duration Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = legDurationStr,
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.secondary
                                )
                            }
                        }
                    }

                        // Direction / Headsign
                        if (!leg.headsign.isNullOrBlank() && !leg.headsign.equals(leg.to, ignoreCase = true) && !TransportModeFormatter.isRerMissionCode(leg.agencyName, leg.lineName, leg.headsign)) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.leg_direction, StationNameFormatter.format(leg.headsign)),
                                style = VoyagerTokens.Type.micro,
                                color = palette.text.tertiary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Reservation Badge (DANGER / SUCCESS tone VoyagerBadge with seat icon)
                        if (!isBusLeg && reservationPricing != null) {
                            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))
                            ReservationBadgeRow(pricing = reservationPricing)
                        }

                        // Intermediate Stops Expandable Section with Animated Chevron
                        if (stopItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(VoyagerTokens.Radius.xs))
                                    .clickable { expanded = !expanded }
                                    .padding(vertical = 4.dp, horizontal = 2.dp)
                                    .testTag("expand_stops"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (expanded) stringResource(R.string.details_hide_stops)
                                    else stringResource(R.string.details_show_stops, stopItems.size),
                                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.brand.c500
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = palette.brand.c500,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(chevronRotation)
                                )
                            }

                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(tween(VoyagerTokens.Motion.baseMs)) + fadeIn(tween(VoyagerTokens.Motion.baseMs)),
                                exit = shrinkVertically(tween(VoyagerTokens.Motion.baseMs)) + fadeOut(tween(VoyagerTokens.Motion.baseMs))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp)
                                ) {
                                    stopItems.forEachIndexed { index, stop ->
                                        IntermediateStopRow(
                                            stop = stop,
                                            isLast = index == stopItems.size - 1
                                        )
                                    }
                                }
                            }
                        }
                }
            }

            Spacer(Modifier.height(VoyagerTokens.Spacing.xs))

            // Arrival Station & Time Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = endTimeStr,
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary
                )
                Spacer(Modifier.width(VoyagerTokens.Spacing.sm))
                Text(
                    text = toStation,
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Reservation Status Subtle Line
// ──────────────────────────────────────────────────────────────

@Composable
fun ReservationBadgeRow(pricing: ReservationPricing) {
    val palette = VoyagerTokens.Palette

    val costSuffix = if (pricing.secondClassCost.isNotBlank()) " · ${pricing.secondClassCost}" else ""
    val (statusDotColor, statusText) = when (pricing.status) {
        ReservationStatus.REQUIRED -> {
            Pair(palette.semantic.dangerFg, stringResource(R.string.reservation_status_required) + costSuffix)
        }
        ReservationStatus.RECOMMENDED -> {
            Pair(palette.semantic.warningFg, stringResource(R.string.reservation_status_recommended) + costSuffix)
        }
        ReservationStatus.OPTIONAL -> {
            Pair(palette.semantic.infoFg, stringResource(R.string.reservation_status_optional) + costSuffix)
        }
        ReservationStatus.NOT_REQUIRED -> {
            Pair(palette.semantic.successFg, stringResource(R.string.reservation_status_none))
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(statusDotColor)
        )
        Text(
            text = statusText,
            style = VoyagerTokens.Type.caption,
            color = palette.text.secondary
        )
    }
}

// ──────────────────────────────────────────────────────────────
// Intermediate Stop Row
// ──────────────────────────────────────────────────────────────

@Composable
fun IntermediateStopRow(
    stop: IntermediateStop,
    isLast: Boolean
) {
    val palette = VoyagerTokens.Palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(palette.border.default, CircleShape)
        )
        Spacer(Modifier.width(VoyagerTokens.Spacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = StationNameFormatter.format(stop.name),
                style = VoyagerTokens.Type.caption,
                color = palette.text.secondary,
                modifier = Modifier.weight(1f, fill = false),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val timeDisplay = when {
                stop.arrivalTime != null && stop.departureTime != null && stop.arrivalTime != stop.departureTime -> "${stop.arrivalTime} · ${stop.departureTime}"
                stop.departureTime != null -> stop.departureTime
                stop.arrivalTime != null -> stop.arrivalTime
                else -> null
            }

            if (timeDisplay != null) {
                Spacer(Modifier.width(VoyagerTokens.Spacing.xs))
                Text(
                    text = timeDisplay,
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.tertiary
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Helper
// ──────────────────────────────────────────────────────────────

private fun formatSecondsToDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

private fun getTransportIcon(mode: String): ImageVector {
    return when (mode.uppercase()) {
        "BUS", "COACH", "LONG_DISTANCE_BUS" -> Icons.Outlined.DirectionsBus
        "TRAM" -> Icons.Outlined.Tram
        "SUBWAY", "METRO" -> Icons.Outlined.Subway
        else -> Icons.Outlined.Train
    }
}
