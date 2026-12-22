package com.bahoz.voyager.presentation.planner.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameCleaner
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.domain.models.toSummary
import com.bahoz.voyager.presentation.components.AerodynamicCardShape
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.RouteProgressBar
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerCardVariant

@Composable
fun TripCard(
    trip: Trip,
    onTripClick: (Trip) -> Unit,
    onDeleteTrip: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VoyagerCardVariant = VoyagerCardVariant.DEFAULT,
    isHeroOverview: Boolean = false
) {
    val palette = VoyagerTokens.Palette
    val summary = remember(trip) { trip.toSummary() }
    val imageUrl = CityImageProvider.rememberCityImage(
        rawCityName = summary.destination,
        tripName = trip.name,
        emoji = trip.emoji,
        tripId = trip.id
    )

    val isFeatured = variant == VoyagerCardVariant.FEATURED
    val cardShape = RoundedCornerShape(VoyagerDimens.CardCornerRadius)
    val cardBorder = palette.border.subtle
    val borderWidth = 1.dp

    val journeyText = if (summary.journeyCount == 1) stringResource(R.string.summary_journeys_one, 1) else stringResource(R.string.summary_journeys_other, summary.journeyCount)
    val daysText = if (summary.totalDays == 1L) stringResource(R.string.summary_days_one, 1) else stringResource(R.string.summary_days_other, summary.totalDays)
    val travelStatsText = "$journeyText · $daysText"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .shadow(
                elevation = palette.shadow.cardElevation,
                shape = cardShape,
                ambientColor = palette.shadow.ambientColor,
                spotColor = palette.shadow.spotColor
            )
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        palette.surface.card,
                        palette.bg.elevated,
                        palette.bg.base
                    )
                )
            )
            .border(borderWidth, cardBorder, cardShape)
            .clickable { onTripClick(trip) }
    ) {
        // 1. City Landmark Photograph
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .setHeader("User-Agent", "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36")
                .crossfade(true)
                .allowHardware(true)
                .build(),
            contentDescription = summary.destination,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Full Bottom-to-Top Gradient Scrim for 100% Guaranteed Text Contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.40f),
                            Color.Black.copy(alpha = 0.20f),
                            Color.Black.copy(alpha = 0.70f),
                            Color.Black.copy(alpha = 0.94f)
                        ),
                        startY = 0f
                    )
                )
        )

        // 3. Top Header Row: Frosted Trip Emoji & Name/Stats Badge + Scrimmed Delete Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)
            ) {
                // Frosted pill on scrim: in hero mode, shows travel stats instead of repeating trip name
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color.Black.copy(alpha = 0.60f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = trip.emoji,
                            style = VoyagerTokens.Type.bodyBold
                        )
                        if (summary.hasJourneys) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isHeroOverview) travelStatsText else trip.name,
                                style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                if (isFeatured && !isHeroOverview) {
                    VoyagerBadge(
                        tone = BadgeTone.INFO,
                        label = stringResource(R.string.trip_next_up)
                    )
                }
            }

            // Scrimmed Delete Button with 48dp Touch Target & Accessibility Annotation
            Box(
                modifier = Modifier
                    .size(48.dp) // Material ≥48dp touch target
                    .semantics { contentDescription = "Delete trip" },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.60f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = onDeleteTrip,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete trip",
                            tint = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // 4. Bottom Aggregated Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.md)
        ) {
            if (summary.hasJourneys) {
                if (isHeroOverview) {
                    // Overall Route Summary Header: "Origin → Destination" (e.g. "Grenoble → Amsterdam Bijlmer")
                    Text(
                        text = "${StationNameCleaner.cleanCityName(summary.origin)} → ${StationNameCleaner.cleanCityName(summary.destination)}",
                        style = VoyagerTokens.Type.h1,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (summary.journeyCount == 1) stringResource(R.string.summary_saved_journeys_count_one, 1, summary.dateRange)
                               else stringResource(R.string.summary_saved_journeys_count_other, summary.journeyCount, summary.dateRange),
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White.copy(alpha = 0.90f)
                    )
                } else {
                    // Standard Destination City Name
                    Text(
                        text = StationNameCleaner.cleanCityName(summary.destination),
                        style = VoyagerTokens.Type.h1,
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
                            text = StationNameCleaner.cleanCityName(summary.origin),
                            style = VoyagerTokens.Type.caption,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.70f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = StationNameCleaner.cleanCityName(summary.destination),
                            style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }

                    if (isFeatured) {
                        Spacer(Modifier.height(8.dp))
                        RouteProgressBar(
                            progress = 0.35f,
                            hasTransfers = trip.journeys.any { it.transfers > 0 },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(Modifier.height(6.dp))

                    // Metadata Row: Date Range & Travel Stats ([N] Journeys · [X] Days)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (summary.dateRange.isNotBlank()) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = palette.brand.c300,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = summary.dateRange,
                                style = VoyagerTokens.Type.micro,
                                color = Color.White.copy(alpha = 0.90f)
                            )

                            Text(
                                text = "•",
                                color = Color.White.copy(alpha = 0.40f),
                                style = VoyagerTokens.Type.micro
                            )
                        }

                        Icon(
                            imageVector = Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = travelStatsText,
                            style = VoyagerTokens.Type.micro,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            } else {
                Text(
                    text = summary.destination.ifBlank { trip.name },
                    style = VoyagerTokens.Type.h2,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.summary_no_saved_journeys_tap),
                    style = VoyagerTokens.Type.caption,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }
        }
    }
}
