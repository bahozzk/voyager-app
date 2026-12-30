package com.bahoz.voyager.presentation.home

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import com.bahoz.voyager.core.utils.EuropeanHubCatalog
import com.bahoz.voyager.core.utils.EuropeanHub
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.CityImageProvider
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.AerodynamicCardShape
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerIconToggle
import com.bahoz.voyager.presentation.components.VoyagerSegmentedToggle
import java.time.LocalDate
import com.bahoz.voyager.presentation.search.JourneyViewModel
import com.bahoz.voyager.presentation.search.ResultsState
import com.bahoz.voyager.presentation.search.SearchState
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


// ──────────────────────────────────────────────────────────────
// Inspiration / Popular Route Card
// ──────────────────────────────────────────────────────────────

@Composable
fun InspirationCard(
    route: PopularRoute,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    onSelectRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val cityPhoto = CityImageProvider.rememberCityImage(route.to)
    val cardShape = AerodynamicCardShape(cutCornerSize = VoyagerTokens.Radius.aerodynamicCut)

    Box(
        modifier = modifier
            .size(width = 208.dp, height = 260.dp)
            .shadow(
                elevation = palette.shadow.cardElevation + 2.dp,
                shape = cardShape,
                ambientColor = palette.shadow.ambientColor,
                spotColor = palette.shadow.spotColor
            )
            .clip(cardShape)
            .background(palette.surface.card)
            .border(1.dp, palette.border.subtle, cardShape)
            .clickable(onClick = onSelectRoute)
    ) {
        // 1. Destination Photo
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(cityPhoto.ifBlank { route.imageUrl })
                .crossfade(true)
                .allowHardware(true)
                .build(),
            contentDescription = "${route.from} to ${route.to}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Multi-Stop Gradient Scrim (Light top for badge, clear center, deep warm bottom for typography)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.45f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.50f),
                            Color(0xFF140D0A).copy(alpha = 0.94f)
                        ),
                        startY = 0f
                    )
                )
        )

        // 3. Top Row: Frosted Glass Tag & Save Heart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(VoyagerTokens.Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!route.tag.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when (route.tag) {
                            "Scenic Alps" -> stringResource(R.string.home_category_scenic_alps)
                            "High-Speed" -> stringResource(R.string.home_category_high_speed)
                            "Epic Route" -> stringResource(R.string.home_tag_epic_route)
                            else -> route.tag
                        },
                        style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                VoyagerIconToggle(
                    checked = isSaved,
                    onCheckedChange = { onToggleSave() },
                    iconOutline = Icons.Outlined.FavoriteBorder,
                    iconFilled = Icons.Outlined.Favorite,
                    contentDescription = "Save ${route.to} route",
                    checkedTint = Color(0xFFEF4444),
                    uncheckedTint = Color.White
                )
            }
        }

        // 4. Bottom Content: Hero Destination, Route Arrow Subtitle, Duration & Price Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.md)
        ) {
            // Prominent Destination Name
            Text(
                text = route.to,
                style = VoyagerTokens.Type.h2.copy(fontSize = 20.sp, lineHeight = 24.sp),
                fontWeight = FontWeight.Bold,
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
                    text = route.from,
                    style = VoyagerTokens.Type.caption,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.70f),
                    modifier = Modifier.size(11.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = route.to,
                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

            // Duration & Price Badges Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Duration with Clock Icon
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = route.duration,
                        style = VoyagerTokens.Type.caption,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                }

                // Frosted Glass Action Pill: "Explore →"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(Color(0xFF0F0F12).copy(alpha = 0.75f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Explore",
                            style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = palette.brand.c500,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
        }
    }
}

