package com.bahoz.voyager.presentation.search
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import com.bahoz.voyager.core.alerts.RouteAvailabilityCheckState
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.bahoz.voyager.presentation.components.VoyagerDatePickerDialog
import com.bahoz.voyager.presentation.components.VoyagerTimePickerDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Journey
import com.bahoz.voyager.domain.models.Station
import com.bahoz.voyager.domain.models.TransitMode
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerButtonVariant
import com.bahoz.voyager.presentation.home.SuggestionsList
import com.bahoz.voyager.presentation.home.SunkenInputField
import java.time.LocalDate
import com.bahoz.voyager.presentation.search.components.ItineraryCard
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale


@Composable
fun SortFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
            .background(
                if (selected) palette.brand.c500.copy(alpha = 0.18f)
                else palette.surface.sunken
            )
            .border(
                1.dp,
                if (selected) palette.brand.c500.copy(alpha = 0.55f)
                else palette.border.subtle,
                RoundedCornerShape(VoyagerTokens.Radius.pill)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (selected) VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold) else VoyagerTokens.Type.caption,
            color = if (selected) palette.brand.c500 else palette.text.secondary
        )
    }
}

@Composable
fun ShimmerItineraryCard(
    progressProvider: (() -> Float)? = null
) {
    val palette = VoyagerTokens.Palette
    val resolvedProgress: () -> Float = if (progressProvider != null) {
        progressProvider
    } else {
        val transition = rememberInfiniteTransition(label = "shimmer")
        val anim = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_translate"
        )
        anim::value
    }
    val baseColor = palette.surface.default
    val highlightColor = palette.surface.hover

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .clip(RoundedCornerShape(VoyagerTokens.Radius.lg))
            .drawWithCache {
                val bandWidth = size.width * 0.65f
                val bandBrush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, highlightColor, Color.Transparent),
                    start = Offset.Zero,
                    end = Offset(bandWidth, size.height * 0.35f)
                )
                val bandSize = Size(bandWidth, size.height)
                onDrawBehind {
                    drawRect(color = baseColor)
                    val offsetX = -bandWidth + (size.width + bandWidth) * resolvedProgress()
                    translate(left = offsetX) {
                        drawRect(brush = bandBrush, size = bandSize)
                    }
                }
            }
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.lg))
    )
}

@Composable
fun EmptyStateView(onModifySearch: () -> Unit, alertContent: (@Composable () -> Unit)? = null, showModifyButton: Boolean = true) {
    val palette = VoyagerTokens.Palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VoyagerTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.surface.sunken),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.SearchOff,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = palette.text.tertiary
            )
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

        Text(
            text = stringResource(R.string.results_no_journeys_title),
            style = VoyagerTokens.Type.h2,
            color = palette.text.primary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

        Text(
            text = stringResource(R.string.results_no_journeys_subtitle),
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
        )

        if (alertContent != null) { Spacer(Modifier.height(VoyagerTokens.Spacing.lg)); alertContent() }
        if (showModifyButton) {
            Spacer(Modifier.height(VoyagerTokens.Spacing.md))
            VoyagerButton(label = stringResource(R.string.results_modify_search), onClick = onModifySearch, variant = VoyagerButtonVariant.COMPACT)
        }
    }
}

@Composable
fun TimetableUnavailableView(lastAvailableDate: LocalDate, onModifySearch: () -> Unit, showModifyButton: Boolean = true, alertContent: @Composable () -> Unit) {
    val palette = VoyagerTokens.Palette
    val maxStr = remember(lastAvailableDate) { lastAvailableDate.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(VoyagerTokens.Spacing.xl), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(palette.brand.c500.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.EventBusy, null, Modifier.size(36.dp), tint = palette.brand.c500)
        }
        Spacer(Modifier.height(VoyagerTokens.Spacing.md))
        Text(stringResource(R.string.results_timetable_not_published_title), style = VoyagerTokens.Type.h2, color = palette.text.primary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(VoyagerTokens.Spacing.xs))
        Text(stringResource(R.string.results_timetable_not_published_subtitle, maxStr), style = VoyagerTokens.Type.body, color = palette.text.secondary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md))
        Spacer(Modifier.height(VoyagerTokens.Spacing.lg))
        alertContent()
        if (showModifyButton) {
            Spacer(Modifier.height(VoyagerTokens.Spacing.md))
            VoyagerButton(label = stringResource(R.string.results_modify_search), onClick = onModifySearch, variant = VoyagerButtonVariant.COMPACT)
        }
    }
}

@Composable
fun RouteAlertSection(checkState: RouteAvailabilityCheckState, isAlertActive: Boolean, isAlertAvailable: Boolean = false, watchedDateLabel: String? = null, showEmptyHint: Boolean = false, onEnableAlert: () -> Unit, onCancelAlert: () -> Unit) {
    val palette = VoyagerTokens.Palette
    when {
        isAlertActive -> Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(VoyagerTokens.Radius.lg)).background(palette.brand.c500.copy(alpha = 0.12f)).border(1.dp, palette.brand.c500.copy(alpha = 0.45f), RoundedCornerShape(VoyagerTokens.Radius.lg)).padding(VoyagerTokens.Spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)) {
                Icon(Icons.Outlined.NotificationsActive, null, tint = palette.brand.c500, modifier = Modifier.size(20.dp))
                Text(stringResource(if (isAlertAvailable) R.string.alert_available_card_title else R.string.alert_active_title), style = VoyagerTokens.Type.body.copy(fontWeight = FontWeight.SemiBold), color = palette.text.primary)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    isAlertAvailable && watchedDateLabel != null -> stringResource(R.string.alert_available_card_subtitle, watchedDateLabel)
                    watchedDateLabel != null -> stringResource(R.string.alert_active_route_subtitle, watchedDateLabel)
                    else -> stringResource(R.string.alert_active_subtitle)
                },
                style = VoyagerTokens.Type.caption, color = palette.text.secondary, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
            OutlinedButton(onClick = onCancelAlert, shape = RoundedCornerShape(VoyagerTokens.Radius.pill)) {
                Icon(Icons.Outlined.Close, null, Modifier.size(16.dp), tint = palette.text.secondary)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.alert_cancel_button), color = palette.text.secondary)
            }
        }
        checkState is RouteAvailabilityCheckState.Checking -> Row(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.surface.sunken).padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.brand.c500)
            Text(stringResource(R.string.alert_checking_route), style = VoyagerTokens.Type.caption, color = palette.text.secondary)
        }
        checkState is RouteAvailabilityCheckState.Available -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (showEmptyHint) {
                Text(stringResource(R.string.results_empty_with_alert_hint), style = VoyagerTokens.Type.caption, color = palette.text.secondary, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md))
                Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
            }
            Button(onClick = onEnableAlert, shape = RoundedCornerShape(VoyagerTokens.Radius.pill), colors = ButtonDefaults.buttonColors(containerColor = palette.brand.c500, contentColor = Color.White)) {
                Icon(Icons.Outlined.Notifications, null, Modifier.size(18.dp))
                Spacer(Modifier.width(VoyagerTokens.Spacing.xs))
                Text(stringResource(R.string.alert_notify_button))
            }
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(VoyagerTokens.Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(palette.semantic.dangerBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = palette.semantic.dangerFg
            )
        }

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

        Text(
            text = stringResource(R.string.results_error_title),
            style = VoyagerTokens.Type.h2,
            color = palette.text.primary
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))

        Text(
            text = message,
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
        )

        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.lg))

        VoyagerButton(
            label = stringResource(R.string.results_retry),
            onClick = onRetry,
            variant = VoyagerButtonVariant.COMPACT
        )
    }
}
