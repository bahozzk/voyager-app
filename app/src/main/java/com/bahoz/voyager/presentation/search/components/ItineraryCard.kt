package com.bahoz.voyager.presentation.search.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.RailOperatorResolver
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.presentation.components.OperatorLogoChip
import com.bahoz.voyager.core.utils.TransportModeFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.domain.models.TransportType
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun OperatorBrandBadge(
    smartTrainName: String,
    transportType: TransitMode,
    agencyName: String? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isBus = transportType == TransitMode.BUS
    val brand = remember(agencyName, smartTrainName) {
        RailOperatorResolver.resolve(agencyName, smartTrainName)
    }
    val isHighSpeed = remember(smartTrainName) {
        val upper = smartTrainName.uppercase()
        upper.contains("TGV") || upper.contains("ICE") || upper.contains("AVE") ||
        upper.contains("FRECCIA") || upper.contains("EUROSTAR") || upper.contains("THALYS") ||
        upper.contains("RAILJET") || upper.contains("HIGH-SPEED")
    }

    val accentColor = brand?.bgColor ?: when {
        isBus -> Color(0xFF10B981)
        isHighSpeed -> Color(0xFFFF5722)
        else -> Color(0xFF38BDF8)
    }

    val badgeBg = if (isDark) Color(0xFF1C1C20) else Color(0xFFF1F5F9)
    val badgeBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)
    val badgeTextColor = if (isDark) Color(0xFFF3F4F6) else Color(0xFF0F172A)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(badgeBg)
            .border(1.dp, badgeBorder, RoundedCornerShape(6.dp))
            .padding(start = if (brand != null) 2.dp else 0.dp, end = 8.dp)
            .height(24.dp)
    ) {
        if (brand != null) {
            OperatorLogoChip(brand = brand, height = 19.dp)
            Spacer(modifier = Modifier.width(6.dp))
        } else {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (isBus) Icons.Outlined.DirectionsBus else Icons.Outlined.Train,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
        }

        Text(
            text = smartTrainName,
            style = VoyagerTokens.Type.caption.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 0.3.sp
            ),
            color = badgeTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TransferLineIndicator(
    transferCount: Int,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val isDirect = transferCount == 0
    val directColor = Color(0xFF10B981)
    val lineColor = if (isDirect) directColor.copy(alpha = 0.65f) else palette.border.default.copy(alpha = 0.50f)
    val dotAccentColor = palette.brand.c500

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val centerY = size.height / 2f
            val endX = size.width - 4.dp.toPx()
            val strokeW = 1.5.dp.toPx()
            val arrowSize = 4.dp.toPx()

            if (transferCount >= 4) {
                // Split line around centered pill
                val pillWidthPx = 40.dp.toPx()
                val midX = size.width / 2f
                drawLine(
                    color = lineColor,
                    start = Offset(2.dp.toPx(), centerY),
                    end = Offset(midX - pillWidthPx / 2f - 3.dp.toPx(), centerY),
                    strokeWidth = strokeW
                )
                drawLine(
                    color = lineColor,
                    start = Offset(midX + pillWidthPx / 2f + 3.dp.toPx(), centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = strokeW
                )
            } else {
                // Solid line across
                drawLine(
                    color = lineColor,
                    start = Offset(2.dp.toPx(), centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = strokeW
                )
            }

            // Intermediate transfer station node dots for 1..3 transfers
            if (transferCount in 1..3) {
                val step = size.width / (transferCount + 1)
                for (i in 1..transferCount) {
                    val dotX = step * i
                    // Subtle glowing halo
                    drawCircle(
                        color = dotAccentColor.copy(alpha = 0.28f),
                        radius = 4.5.dp.toPx(),
                        center = Offset(dotX, centerY)
                    )
                    // Core dot
                    drawCircle(
                        color = dotAccentColor,
                        radius = 2.5.dp.toPx(),
                        center = Offset(dotX, centerY)
                    )
                    // Crisp center
                    drawCircle(
                        color = Color.White,
                        radius = 1.dp.toPx(),
                        center = Offset(dotX, centerY)
                    )
                }
            }

            // Arrowhead at the right end (›)
            val arrowColor = if (isDirect) directColor else palette.text.secondary
            drawLine(
                color = arrowColor,
                start = Offset(endX - arrowSize, centerY - arrowSize),
                end = Offset(endX, centerY),
                strokeWidth = strokeW
            )
            drawLine(
                color = arrowColor,
                start = Offset(endX - arrowSize, centerY + arrowSize),
                end = Offset(endX, centerY),
                strokeWidth = strokeW
            )
        }

        // Centered compact pill for 4+ transfers
        if (transferCount >= 4) {
            val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
            val pillBg = if (isDark) Color(0xFF1C1C20) else Color(0xFFF1F5F9)
            val pillBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFFE2E8F0)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "×$transferCount",
                    style = VoyagerTokens.Type.micro.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    ),
                    color = palette.text.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItineraryCard(
    journey: Journey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFastest: Boolean = false,
    isFewestTransfers: Boolean = false,
    isBestValue: Boolean = false
) {
    val palette = VoyagerTokens.Palette
    val isOvernight = journey.arrivalTime < journey.departureTime

    val formattedDepCity = StationNameFormatter.format(journey.departureCity)
    val formattedArrCity = StationNameFormatter.format(journey.arrivalCity)
    val depTimeStr = remember(journey.departureTime) { journey.departureTime.format(DateTimeFormatter.ofPattern("HH:mm")) }
    val arrTimeStr = remember(journey.arrivalTime) { journey.arrivalTime.format(DateTimeFormatter.ofPattern("HH:mm")) }

    // Smart train line identifier
    val smartTrainName = remember(journey) {
        TransportModeFormatter.formatJourneyIdentity(journey)
    }

    val contentDesc = stringResource(
        id = R.string.results_journey_description,
        if (journey.transfers == 0) stringResource(R.string.results_direct)
        else if (journey.transfers == 1) stringResource(R.string.results_transfer_count, 1)
        else stringResource(R.string.results_transfers_count, journey.transfers),
        depTimeStr,
        formattedDepCity,
        arrTimeStr,
        formattedArrCity,
        journey.duration
    )

    // Bound and elevated in VoyagerGlassCard
    VoyagerGlassCard(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("itinerary_card")
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDesc
            }
    ) {
        // TOP ROW: Sleek Operator Brand Badge + Inline Badges on Left, Optional Price on Right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                val primaryLeg = remember(journey) {
                    TransportModeFormatter.selectPrimaryTransitLeg(journey.legs, journey.transportType)
                }
                OperatorBrandBadge(
                    smartTrainName = smartTrainName,
                    transportType = journey.transportType,
                    agencyName = primaryLeg?.agencyName
                )

                // Inline Badges right next to operator badge
                if (isFastest) {
                    VoyagerBadge(tone = BadgeTone.BRAND, label = stringResource(R.string.badge_fastest))
                }
                if (isFewestTransfers && journey.transfers > 0) {
                    VoyagerBadge(tone = BadgeTone.BRAND, label = stringResource(R.string.badge_fewest_transfers))
                }
                if (isBestValue) {
                    VoyagerBadge(tone = BadgeTone.SUCCESS, label = stringResource(R.string.badge_best_value))
                }
            }

            if (journey.price != null && journey.price > 0.0) {
                Text(
                    text = String.format(Locale.ROOT, "€%.2f", journey.price),
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.semantic.successFg
                )
            }
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

        // CENTER ROW: Both Departure Time & Arrival Time Prominently Visible
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Origin / Departure Column
            Column(modifier = Modifier.weight(1.1f)) {
                Text(
                    text = depTimeStr,
                    style = VoyagerTokens.Type.statNumber.copy(fontSize = 24.sp, lineHeight = 28.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.text.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDepCity,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Duration and Connector
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .padding(horizontal = VoyagerTokens.Spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = journey.duration,
                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.text.primary
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Smart Transfer Node Visualizer
                TransferLineIndicator(transferCount = journey.transfers)

                Spacer(modifier = Modifier.height(2.dp))

                // Clean Uniform Transfer Count
                if (journey.transfers == 0) {
                    Text(
                        text = stringResource(R.string.results_direct),
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF10B981),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                } else {
                    Text(
                        text = if (journey.transfers == 1) stringResource(R.string.results_transfer_count, 1)
                        else stringResource(R.string.results_transfers_count, journey.transfers),
                        style = VoyagerTokens.Type.caption,
                        color = palette.text.secondary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Destination / Arrival Column
            Column(
                modifier = Modifier.weight(1.1f),
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = arrTimeStr,
                        style = VoyagerTokens.Type.statNumber.copy(fontSize = 24.sp, lineHeight = 28.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.text.primary,
                        textAlign = TextAlign.End
                    )
                    if (isOvernight) {
                        Box(
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.brand.c500.copy(alpha = 0.16f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "+1",
                                style = VoyagerTokens.Type.micro,
                                fontWeight = FontWeight.Bold,
                                color = palette.brand.c500
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedArrCity,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
