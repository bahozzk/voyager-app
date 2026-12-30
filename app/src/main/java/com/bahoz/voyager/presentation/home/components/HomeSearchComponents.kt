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
// Sunken Input Field with Animated Focus Glow
// ──────────────────────────────────────────────────────────────

@Composable
fun SunkenInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    onClear: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) palette.border.focus else palette.border.subtle,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "inputBorderColor"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
            .background(palette.surface.sunken)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, RoundedCornerShape(VoyagerTokens.Radius.md))
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = label,
                tint = if (isFocused) palette.brand.c500 else palette.text.secondary,
                modifier = Modifier.size(VoyagerTokens.IconSpec.sizeMd)
            )

            Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(),
                    style = VoyagerTokens.Type.micro,
                    color = if (isFocused) palette.brand.c500 else palette.text.tertiary
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = VoyagerTokens.Type.body,
                            color = palette.text.disabled
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        singleLine = true,
                        textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                        cursorBrush = SolidColor(palette.brand.c500),
                        interactionSource = interactionSource,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (value.isNotEmpty()) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Clear",
                        tint = palette.text.secondary,
                        modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                    )
                }
            }
        }
    }
}


// ──────────────────────────────────────────────────────────────
// Suggestions List
// ──────────────────────────────────────────────────────────────

@Composable
fun SuggestionsList(
    suggestions: List<Station>,
    onSelect: (Station) -> Unit,
    modifier: Modifier = Modifier,
    transitMode: TransitMode = TransitMode.TRAIN
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    if (suggestions.isEmpty()) return

    val displayedStations = suggestions.take(16)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(10f)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(VoyagerTokens.Radius.md))
            .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
            .background(palette.bg.elevated)
            .border(1.dp, palette.border.default, RoundedCornerShape(VoyagerTokens.Radius.md))
            .heightIn(max = 300.dp)
            .verticalScroll(rememberScrollState())
    ) {
        displayedStations.forEachIndexed { index, station ->
            when {
                station.isCityGroupHeader -> {
                    // Category Header: Bold title, city icon, and country code badge on the right
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.brand.c500.copy(alpha = 0.08f))
                            .clickable { onSelect(station) }
                            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(palette.brand.c500.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationCity,
                                contentDescription = null,
                                tint = palette.brand.c500,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Text(
                            text = station.name,
                            style = VoyagerTokens.Type.bodyBold,
                            color = palette.text.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (!station.countryCode.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(palette.brand.c500.copy(alpha = 0.18f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = station.countryCode.uppercase(),
                                    style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold),
                                    color = palette.brand.c600
                                )
                            }
                        }
                    }
                }

                station.isChildStation -> {
                    // Child Station: Visually indented to the right under its city header,
                    // displaying only the clean native station name
                    val stopIcon = when {
                        station.isAirport -> Icons.Outlined.Flight
                        transitMode == TransitMode.BUS -> Icons.Outlined.DirectionsBus
                        else -> Icons.Outlined.Train
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(station) }
                            .padding(
                                start = 36.dp,
                                end = VoyagerTokens.Spacing.md,
                                top = 8.dp,
                                bottom = 8.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = stopIcon,
                            contentDescription = null,
                            tint = palette.text.tertiary,
                            modifier = Modifier.size(16.dp)
                        )

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Text(
                            text = station.name,
                            style = VoyagerTokens.Type.body,
                            color = palette.text.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    // Standalone Single Station: Normal left alignment,
                    // displaying native station name with muted gray subtitle "[CityName], [CountryCode]"
                    val stopIcon = when {
                        station.isAirport -> Icons.Outlined.Flight
                        transitMode == TransitMode.BUS -> Icons.Outlined.DirectionsBus
                        else -> Icons.Outlined.Train
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(station) }
                            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = stopIcon,
                            contentDescription = null,
                            tint = palette.brand.c500,
                            modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                        )

                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = station.name,
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.text.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!station.subtitleLocation.isNullOrBlank()) {
                                Text(
                                    text = station.subtitleLocation,
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!station.countryCode.isNullOrBlank() && station.subtitleLocation.isNullOrBlank()) {
                            Text(
                                text = station.countryCode.uppercase(),
                                style = VoyagerTokens.Type.micro,
                                color = palette.brand.c500,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (index < displayedStations.size - 1) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.sm)
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Connected Rail Route Block (§ Unified Rail Ticket Motif)
// ──────────────────────────────────────────────────────────────

@Composable
fun ConnectedRailRouteBlock(
    fromQuery: String,
    toQuery: String,
    onFromQueryChanged: (String) -> Unit,
    onToQueryChanged: (String) -> Unit,
    onSwapStations: () -> Unit,
    rotationAngle: Float,
    onFromClear: () -> Unit,
    onToClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val haptic = LocalHapticFeedback.current

    val fromInteractionSource = remember { MutableInteractionSource() }
    val toInteractionSource = remember { MutableInteractionSource() }
    val isFromFocused by fromInteractionSource.collectIsFocusedAsState()
    val isToFocused by toInteractionSource.collectIsFocusedAsState()

    val fromFocusRequester = remember { FocusRequester() }
    val toFocusRequester = remember { FocusRequester() }

    val showFromTitle = isFromFocused || fromQuery.isNotEmpty()
    val showToTitle = isToFocused || toQuery.isNotEmpty()

    val containerBorderColor by animateColorAsState(
        targetValue = if (isFromFocused || isToFocused) palette.border.focus else palette.border.subtle,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "routeBlockBorder"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VoyagerTokens.Radius.lg))
            .background(palette.surface.sunken)
            .border(
                width = if (isFromFocused || isToFocused) 1.5.dp else 1.dp,
                color = containerBorderColor,
                shape = RoundedCornerShape(VoyagerTokens.Radius.lg)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Track Line Visual Column
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(28.dp)
                    .fillMaxHeight()
                    .padding(vertical = 4.dp)
            ) {
                // Origin Stop Indicator (Signal Accent Ring)
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(palette.bg.base)
                        .border(2.5.dp, voyagerColors.accentPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(voyagerColors.accentPrimary)
                    )
                }

                // Connecting Track Dashed/Gradient Line
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .padding(vertical = 2.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    voyagerColors.gradientStart,
                                    voyagerColors.gradientMid,
                                    voyagerColors.gradientEnd
                                )
                            )
                        )
                )

                // Destination Stop Indicator (Signal Accent Diamond/Pin)
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(voyagerColors.accentGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(voyagerColors.onAccent)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Inputs Column
            Column(
                modifier = Modifier
                    .weight(1f)
                    .animateContentSize()
            ) {
                // 1. Departure Station Input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            fromFocusRequester.requestFocus()
                        }
                        .padding(vertical = if (showFromTitle) 3.dp else 8.dp)
                ) {
                    AnimatedVisibility(
                        visible = showFromTitle,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = stringResource(R.string.home_from_departure),
                            style = VoyagerTokens.Type.micro,
                            color = if (isFromFocused) palette.brand.c500 else palette.text.tertiary,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (fromQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_from_placeholder),
                                    style = VoyagerTokens.Type.body,
                                    color = palette.text.disabled
                                )
                            }
                            BasicTextField(
                                value = fromQuery,
                                onValueChange = onFromQueryChanged,
                                singleLine = true,
                                textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                                cursorBrush = SolidColor(palette.brand.c500),
                                interactionSource = fromInteractionSource,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(fromFocusRequester)
                            )
                        }

                        if (fromQuery.isNotEmpty()) {
                            IconButton(
                                onClick = onFromClear,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.home_clear_origin),
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Perforated / Subtle divider between Departure and Arrival
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.fillMaxWidth()
                )

                // 2. Destination Station Input
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            toFocusRequester.requestFocus()
                        }
                        .padding(vertical = if (showToTitle) 3.dp else 8.dp)
                ) {
                    AnimatedVisibility(
                        visible = showToTitle,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Text(
                            text = stringResource(R.string.home_to_destination),
                            style = VoyagerTokens.Type.micro,
                            color = if (isToFocused) palette.brand.c500 else palette.text.tertiary,
                            letterSpacing = 0.8.sp,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (toQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_to_placeholder),
                                    style = VoyagerTokens.Type.body,
                                    color = palette.text.disabled
                                )
                            }
                            BasicTextField(
                                value = toQuery,
                                onValueChange = onToQueryChanged,
                                singleLine = true,
                                textStyle = VoyagerTokens.Type.bodyBold.copy(color = palette.text.primary),
                                cursorBrush = SolidColor(palette.brand.c500),
                                interactionSource = toInteractionSource,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(toFocusRequester)
                            )
                        }

                        if (toQuery.isNotEmpty()) {
                            IconButton(
                                onClick = onToClear,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.home_clear_destination),
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Swap Button (Embedded right on the card, vertically centered!)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.bg.elevated)
                    .border(1.dp, palette.border.default, CircleShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSwapStations()
                    }
                    .rotate(rotationAngle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = "Swap origin and destination",
                    tint = palette.text.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Quick European Hubs Row (1-Tap Fast Selection)
// ──────────────────────────────────────────────────────────────

@Composable
fun QuickEuropeanHubsRow(
    transitMode: TransitMode,
    onSelectHubStation: (Station) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val hubs = remember { EuropeanHubCatalog.HUBS }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "POPULAR EUROPEAN HUBS",
            style = VoyagerTokens.Type.micro,
            color = palette.text.tertiary,
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(start = 2.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(hubs, key = { it.city }) { hub ->
                val targetStation = if (transitMode == TransitMode.BUS) hub.busStation else hub.trainStation
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .background(palette.surface.sunken)
                        .border(0.5.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill))
                        .clickable { onSelectHubStation(targetStation) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(text = hub.flag, fontSize = 14.sp)
                    Text(
                        text = hub.city,
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.text.primary
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Ticket Voucher Pod Row (Chic Date & Time Pods)
// ──────────────────────────────────────────────────────────────

@Composable
fun TicketVoucherPodRow(
    departureDateTime: LocalDateTime,
    onOpenDatePicker: () -> Unit,
    onOpenTimePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(VoyagerDimens.CompactInputHeight)
            .clip(RoundedCornerShape(VoyagerDimens.CardCornerRadius))
            .background(palette.surface.sunken)
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerDimens.CardCornerRadius)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Departure Date Pod
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onOpenDatePicker() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = palette.text.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = departureDateTime.format(dateFormatter),
                style = VoyagerTokens.Type.bodyBold,
                color = palette.text.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Subtle Vertical Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(24.dp)
                .background(palette.border.subtle)
        )

        // Departure Time Pod
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onOpenTimePicker() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = palette.text.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = departureDateTime.format(timeFormatter),
                style = VoyagerTokens.Type.bodyBold,
                color = palette.text.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
