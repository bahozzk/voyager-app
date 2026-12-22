package com.bahoz.voyager.presentation.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.R
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.TransportType
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import java.time.format.DateTimeFormatter

@Composable
fun JourneyCard(
    journey: Journey,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val formattedDepCity = remember(journey.departureCity) { StationNameFormatter.format(journey.departureCity) }
    val formattedArrCity = remember(journey.arrivalCity) { StationNameFormatter.format(journey.arrivalCity) }
    val depTimeStr = remember(journey.departureTime) { journey.departureTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val arrTimeStr = remember(journey.arrivalTime) { journey.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val dateStr = remember(journey.date) { journey.date.format(DateTimeFormatter.ofPattern("EEE, MMM d")) }

    VoyagerGlassCard(
        onClick = onClick,
        backgroundColor = palette.bg.elevated,
        modifier = modifier.fillMaxWidth()
    ) {
        // Top Row: Transport Badge with Monochrome Vector Icon + Date
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)
            ) {
                VoyagerBadge(
                    tone = BadgeTone.INFO,
                    label = journey.transportType.name.lowercase().replaceFirstChar { it.uppercase() },
                    icon = {
                        Icon(
                            imageVector = getTransportIcon(journey.transportType),
                            contentDescription = null,
                            tint = palette.semantic.infoFg,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                )
                Text(
                    text = dateStr,
                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.text.secondary
                )
            }
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

        // Middle Row: Departure & Arrival
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Departure
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = depTimeStr,
                    style = VoyagerTokens.Type.h1.copy(fontSize = 22.sp, lineHeight = 26.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.text.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDepCity,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Separator with Mode Icon
            Box(
                modifier = Modifier
                    .weight(0.7f)
                    .padding(horizontal = VoyagerTokens.Spacing.xs),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.brand.c500, CircleShape)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = palette.brand.c500.copy(alpha = 0.4f)
                    )
                    Icon(
                        imageVector = getTransportIcon(journey.transportType),
                        contentDescription = null,
                        tint = palette.brand.c500,
                        modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        thickness = 1.dp,
                        color = palette.brand.c500.copy(alpha = 0.4f)
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(palette.brand.c500, CircleShape)
                    )
                }
            }

            // Arrival
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = arrTimeStr,
                    style = VoyagerTokens.Type.h1.copy(fontSize = 22.sp, lineHeight = 26.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.text.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedArrCity,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

        // Bottom Row: Duration, Transfers & View Details indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xxs)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.text.tertiary,
                    modifier = Modifier.size(12.dp)
                )
                val transferInfo = if (journey.transfers == 0) {
                    stringResource(R.string.journey_direct)
                } else if (journey.transfers == 1) {
                    stringResource(R.string.journey_transfer_one)
                } else {
                    stringResource(R.string.journey_transfer_other, journey.transfers)
                }
                Text(
                    text = "${journey.duration} • $transferInfo",
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.secondary
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = palette.text.tertiary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

private fun getTransportIcon(type: TransportType): ImageVector {
    return when (type) {
        TransportType.TRAIN -> Icons.Outlined.Train
        TransportType.BUS -> Icons.Outlined.DirectionsBus
    }
}
