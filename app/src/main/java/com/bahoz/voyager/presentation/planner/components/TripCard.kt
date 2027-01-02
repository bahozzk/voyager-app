package com.bahoz.voyager.presentation.planner.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameCleaner
import com.bahoz.voyager.core.utils.uniqueSlideCities
import com.bahoz.voyager.domain.models.Trip
import com.bahoz.voyager.domain.models.toSummary
import com.bahoz.voyager.presentation.components.*
import kotlinx.coroutines.launch

private const val SLIDE_DURATION_MS = 6500
private const val WIKI_UA = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

@Composable
fun TripCard(
    trip: Trip,
    onTripClick: (Trip) -> Unit,
    onDeleteTrip: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VoyagerCardVariant = VoyagerCardVariant.DEFAULT,
    isHeroOverview: Boolean = false,
    enableSlideshow: Boolean = isHeroOverview
) {
    val palette = VoyagerTokens.Palette
    val context = LocalContext.current
    val summary = remember(trip) { trip.toSummary() }
    val fallbackUrl = remember(trip.id) { CityImageProvider.getRotatingFallback(trip.id) }
    val slideCities = remember(trip, enableSlideshow) { if (enableSlideshow) trip.uniqueSlideCities() else emptyList() }
    val singleImageUrl = CityImageProvider.rememberCityImage(
        rawCityName = if (summary.isRoundTrip) summary.origin else summary.destination,
        tripName = trip.name, emoji = trip.emoji, tripId = trip.id
    )
    val slideUrls = remember(trip.id) { mutableStateMapOf<String, String>() }
    var slideIndex by remember(trip.id, slideCities.size) { mutableIntStateOf(0) }
    val safeIndex = if (slideCities.isNotEmpty()) slideIndex % slideCities.size else 0
    val slideProgress = remember { Animatable(0f) }
    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(slideCities, fallbackUrl) {
        if (slideCities.isEmpty()) return@LaunchedEffect
        slideCities.forEach { (key, _) -> CityImageProvider.getCachedImage(key)?.let { slideUrls[key] = it } }
        slideCities.forEach { (key, _) ->
            if (!slideUrls.containsKey(key)) launch {
                val fetched = CityImageProvider.fetchDynamicCityImage(key)
                slideUrls[key] = if (!fetched.isNullOrBlank()) fetched else fallbackUrl
            }
        }
    }
    LaunchedEffect(enableSlideshow, slideCities.size, safeIndex) {
        slideProgress.snapTo(0f)
        if (enableSlideshow && slideCities.size > 1) {
            slideProgress.animateTo(1f, tween(SLIDE_DURATION_MS, easing = LinearEasing))
            slideIndex = (safeIndex + 1) % slideCities.size
        }
    }

    val activeSlide = slideCities.getOrNull(safeIndex)
    val activeImageUrl = if (activeSlide != null) {
        slideUrls[activeSlide.first] ?: CityImageProvider.getCachedImage(activeSlide.first) ?: fallbackUrl
    } else singleImageUrl
    val isFeatured = variant == VoyagerCardVariant.FEATURED
    val cardShape = RoundedCornerShape(VoyagerDimens.CardCornerRadius)
    val journeyText = if (summary.journeyCount == 1) stringResource(R.string.summary_journeys_one, 1) else stringResource(R.string.summary_journeys_other, summary.journeyCount)
    val daysText = if (summary.totalDays == 1L) stringResource(R.string.summary_days_one, 1) else stringResource(R.string.summary_days_other, summary.totalDays)
    val travelStatsText = "$journeyText · $daysText"
    val swipeMod = if (enableSlideshow && slideCities.size > 1) {
        Modifier.pointerInput(slideCities.size) {
            var totalDrag = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDrag = 0f },
                onHorizontalDrag = { _, d -> totalDrag += d },
                onDragEnd = {
                    if (totalDrag < -70f) slideIndex = (slideIndex + 1) % slideCities.size
                    else if (totalDrag > 70f) slideIndex = (slideIndex - 1 + slideCities.size) % slideCities.size
                }
            )
        }
    } else Modifier

    Box(
        modifier = modifier.fillMaxWidth().height(if (isHeroOverview) 216.dp else 200.dp)
            .shadow(palette.shadow.cardElevation, cardShape, ambientColor = palette.shadow.ambientColor, spotColor = palette.shadow.spotColor)
            .clip(cardShape)
            .background(Brush.linearGradient(listOf(palette.surface.card, palette.bg.elevated, palette.bg.base)))
            .border(1.dp, palette.border.subtle, cardShape)
            .then(swipeMod)
            .then(if (!isHeroOverview) Modifier.clickable { onTripClick(trip) } else Modifier)
    ) {
        AnimatedContent(
            targetState = activeImageUrl,
            transitionSpec = { fadeIn(tween(800)) togetherWith fadeOut(tween(800)) },
            label = "trip_hero_slideshow",
            modifier = Modifier.fillMaxSize()
        ) { url ->
            val model = remember(url) {
                ImageRequest.Builder(context).data(url).setHeader("User-Agent", WIKI_UA).crossfade(true).allowHardware(true).build()
            }
            AsyncImage(
                model = model,
                contentDescription = activeSlide?.second ?: summary.destination,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    if (enableSlideshow && slideCities.size > 1) {
                        val z = 1f + (0.07f * slideProgress.value)
                        scaleX = z; scaleY = z
                    }
                }
            )
        }

        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(0.42f), Color.Black.copy(0.16f), Color.Black.copy(0.68f), Color.Black.copy(0.94f)),
                    startY = 0f
                )
            )
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            Arrangement.SpaceBetween, Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)) {
                Box(
                    Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color.Black.copy(0.60f))
                        .border(1.dp, Color.White.copy(0.20f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(trip.emoji, style = VoyagerTokens.Type.bodyBold)
                        if (summary.hasJourneys) {
                            Spacer(Modifier.width(6.dp))
                            Text(if (isHeroOverview) travelStatsText else trip.name, style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                }
                if (isFeatured && !isHeroOverview) VoyagerBadge(BadgeTone.INFO, stringResource(R.string.trip_next_up))
            }

            val moreDesc = stringResource(R.string.trip_more_options)
            Box(Modifier.size(48.dp).semantics { contentDescription = moreDesc }, Alignment.Center) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(Color.Black.copy(0.60f)).border(1.dp, Color.White.copy(0.20f), CircleShape), Alignment.Center) {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Outlined.MoreVert, moreDesc, tint = Color.White.copy(0.92f), modifier = Modifier.size(18.dp))
                    }
                }
                DropdownMenu(showMenu, { showMenu = false }, Modifier.background(palette.bg.elevated)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.trip_delete_action), color = palette.semantic.dangerFg, fontWeight = FontWeight.SemiBold) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = palette.semantic.dangerFg, modifier = Modifier.size(18.dp)) },
                        onClick = { showMenu = false; onDeleteTrip() }
                    )
                }
            }
        }
        Column(
            Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(
                start = VoyagerTokens.Spacing.md, end = VoyagerTokens.Spacing.md,
                bottom = if (enableSlideshow && slideCities.size > 1) 18.dp else VoyagerTokens.Spacing.md
            )
        ) {
            if (activeSlide != null && enableSlideshow) {
                Box(
                    Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color.Black.copy(0.45f)).border(0.5.dp, Color.White.copy(0.25f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Outlined.LocationOn, null, tint = palette.brand.c300, modifier = Modifier.size(11.dp))
                        Text(activeSlide.second.uppercase(), style = VoyagerTokens.Type.micro.copy(fontSize = 10.sp, letterSpacing = 0.6.sp, fontWeight = FontWeight.Bold), color = Color.White.copy(0.92f), maxLines = 1)
                    }
                }
            }

            if (summary.hasJourneys) {
                if (isHeroOverview) {
                    Text(
                        text = if (summary.isRoundTrip) stringResource(R.string.trip_round_trip_title, StationNameCleaner.cleanCityName(summary.origin))
                        else "${StationNameCleaner.cleanCityName(summary.origin)} → ${StationNameCleaner.cleanCityName(summary.destination)}",
                        style = VoyagerTokens.Type.h1, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (summary.journeyCount == 1) stringResource(R.string.summary_saved_journeys_count_one, 1, summary.dateRange)
                        else stringResource(R.string.summary_saved_journeys_count_other, summary.journeyCount, summary.dateRange),
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White.copy(0.90f)
                    )
                } else {
                    Text(
                        text = if (summary.isRoundTrip) stringResource(R.string.trip_round_trip_title, StationNameCleaner.cleanCityName(summary.origin))
                        else StationNameCleaner.cleanCityName(summary.destination),
                        style = VoyagerTokens.Type.h1, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (summary.isRoundTrip) {
                        Text(stringResource(R.string.trip_round_trip_subtitle, StationNameCleaner.cleanCityName(summary.origin)), style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White.copy(0.90f), modifier = Modifier.padding(top = 2.dp))
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                            Text(StationNameCleaner.cleanCityName(summary.origin), style = VoyagerTokens.Type.caption, color = Color.White.copy(0.85f))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = Color.White.copy(0.70f), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(StationNameCleaner.cleanCityName(summary.destination), style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold), color = Color.White)
                        }
                    }
                    if (isFeatured) {
                        Spacer(Modifier.height(8.dp))
                        RouteProgressBar(progress = 0.35f, hasTransfers = trip.journeys.any { it.transfers > 0 }, modifier = Modifier.fillMaxWidth())
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (summary.dateRange.isNotBlank()) {
                            Icon(Icons.Outlined.CalendarToday, null, tint = palette.brand.c300, modifier = Modifier.size(12.dp))
                            Text(summary.dateRange, style = VoyagerTokens.Type.micro, color = Color.White.copy(0.90f))
                            Text("•", color = Color.White.copy(0.40f), style = VoyagerTokens.Type.micro)
                        }
                        Icon(Icons.Outlined.Schedule, null, tint = Color.White.copy(0.80f), modifier = Modifier.size(12.dp))
                        Text(travelStatsText, style = VoyagerTokens.Type.micro, color = Color.White.copy(0.90f))
                    }
                }
            } else {
                Text(summary.destination.ifBlank { trip.name }, style = VoyagerTokens.Type.h2, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(stringResource(R.string.summary_no_saved_journeys_tap), style = VoyagerTokens.Type.caption, color = Color.White.copy(0.75f))
            }
        }

        if (enableSlideshow && slideCities.size > 1) {
            Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = VoyagerTokens.Spacing.md, vertical = 7.dp), Arrangement.spacedBy(3.dp)) {
                slideCities.forEachIndexed { idx, _ ->
                    val fill = when { idx < safeIndex -> 1f; idx == safeIndex -> slideProgress.value; else -> 0f }
                    Box(Modifier.weight(1f).height(2.5.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(0.25f))) {
                        if (fill > 0f) Box(Modifier.fillMaxHeight().fillMaxWidth(fill.coerceIn(0f, 1f)).background(Color.White.copy(0.92f)))
                    }
                }
            }
        }
    }
}
