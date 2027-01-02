package com.bahoz.voyager.presentation.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.extractOperatorBrands
import com.bahoz.voyager.core.utils.splitCityAndStation
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.TransportType
import com.bahoz.voyager.domain.models.arrivalDayOffset
import com.bahoz.voyager.presentation.components.OperatorLogoChip
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import java.time.format.DateTimeFormatter
import java.util.Locale

private val BusEmerald = Color(0xFF10B981)

@Composable
fun JourneyCard(
    journey: Journey,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    showDragHandle: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val isBus = journey.transportType == TransportType.BUS
    val modeAccent = if (isBus) BusEmerald else palette.brand.c500
    val depParts = remember(journey.departureCity) { splitCityAndStation(journey.departureCity) }
    val arrParts = remember(journey.arrivalCity) { splitCityAndStation(journey.arrivalCity) }
    val operators = remember(journey) { extractOperatorBrands(journey) }
    val depTimeStr = remember(journey.departureTime) { journey.departureTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val arrTimeStr = remember(journey.arrivalTime) { journey.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val dateStr = remember(journey.date) { journey.date.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())) }
    val dayOffset = remember(journey) { journey.arrivalDayOffset() }

    VoyagerGlassCard(onClick = onClick, backgroundColor = palette.bg.elevated, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                if (operators.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        operators.take(3).forEach { OperatorLogoChip(brand = it, height = 18.dp) }
                        if (operators.size > 3) {
                            Box(
                                Modifier.height(18.dp).clip(RoundedCornerShape(4.dp)).background(palette.surface.sunken)
                                    .border(0.5.dp, palette.border.subtle, RoundedCornerShape(4.dp)).padding(horizontal = 5.dp),
                                Alignment.Center
                            ) { Text("+${operators.size - 3}", style = VoyagerTokens.Type.micro.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = palette.text.secondary) }
                        }
                    }
                } else {
                    Row(
                        Modifier.clip(RoundedCornerShape(6.dp)).background(modeAccent.copy(0.14f))
                            .border(0.5.dp, modeAccent.copy(0.35f), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp, vertical = 3.dp),
                        Arrangement.spacedBy(4.dp), Alignment.CenterVertically
                    ) {
                        Icon(getTransportIcon(journey.transportType), null, tint = modeAccent, modifier = Modifier.size(12.dp))
                        Text(stringResource(if (isBus) R.string.trip_mode_bus else R.string.trip_mode_train), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp), color = modeAccent)
                    }
                }
                Text(dateStr, style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold), color = palette.text.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showDragHandle) {
                Box(dragHandleModifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp)) {
                    Icon(Icons.Outlined.DragIndicator, null, tint = palette.text.tertiary, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.1f)) {
                Text(depTimeStr, style = VoyagerTokens.Type.h1.copy(fontSize = 22.sp, lineHeight = 25.sp), fontWeight = FontWeight.ExtraBold, color = palette.text.primary)
                Spacer(Modifier.height(2.dp))
                Text(depParts.first, style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold), color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                depParts.second?.let { Text(it, style = VoyagerTokens.Type.micro.copy(fontSize = 10.5.sp), color = palette.text.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            Box(Modifier.weight(0.65f).padding(horizontal = VoyagerTokens.Spacing.xs), Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).background(modeAccent, CircleShape))
                    HorizontalDivider(Modifier.weight(1f), 1.dp, modeAccent.copy(0.45f))
                    Icon(getTransportIcon(journey.transportType), null, tint = modeAccent, modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm))
                    HorizontalDivider(Modifier.weight(1f), 1.dp, modeAccent.copy(0.45f))
                    Box(Modifier.size(6.dp).background(modeAccent, CircleShape))
                }
            }
            Column(Modifier.weight(1.1f), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(arrTimeStr, style = VoyagerTokens.Type.h1.copy(fontSize = 22.sp, lineHeight = 25.sp), fontWeight = FontWeight.ExtraBold, color = palette.text.primary)
                    if (dayOffset > 0) {
                        Box(Modifier.padding(top = 2.dp).background(modeAccent.copy(0.16f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp)) {
                            Text("+$dayOffset", style = VoyagerTokens.Type.micro.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold), color = if (isBus) BusEmerald else palette.brand.c300)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(arrParts.first, style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold), color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                arrParts.second?.let { Text(it, style = VoyagerTokens.Type.micro.copy(fontSize = 10.5.sp), color = palette.text.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
        }
        Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xxs)) {
                Icon(Icons.Outlined.Schedule, null, tint = palette.text.tertiary, modifier = Modifier.size(12.dp))
                val transferInfo = when (journey.transfers) {
                    0 -> stringResource(R.string.journey_direct)
                    1 -> stringResource(R.string.journey_transfer_one)
                    else -> stringResource(R.string.journey_transfer_other, journey.transfers)
                }
                Text("${journey.duration} • $transferInfo", style = VoyagerTokens.Type.micro, color = palette.text.secondary)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = palette.text.tertiary, modifier = Modifier.size(14.dp))
        }
    }
}

private fun getTransportIcon(type: TransportType): ImageVector = when (type) {
    TransportType.TRAIN -> Icons.Outlined.Train
    TransportType.BUS -> Icons.Outlined.DirectionsBus
}
