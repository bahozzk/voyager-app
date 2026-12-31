package com.bahoz.voyager.presentation.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.alerts.RouteAlert
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.StationNameFormatter
import kotlinx.coroutines.delay
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun RouteAlertsBellRow(alerts: List<RouteAlert>, onClick: () -> Unit) {
    val palette = VoyagerTokens.Palette
    val hasAvailable = alerts.any { it.isAvailable }
    val shakeAngle = remember { Animatable(0f) }

    LaunchedEffect(hasAvailable) {
        if (!hasAvailable) { shakeAngle.snapTo(0f); return@LaunchedEffect }
        while (true) {
            for (deg in listOf(-14f, 14f, -10f, 10f, -6f, 6f, 0f)) {
                shakeAngle.animateTo(deg, tween(durationMillis = 65))
            }
            delay(17_000L)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (hasAvailable) palette.brand.c500.copy(alpha = 0.16f) else palette.surface.sunken)
                .border(1.dp, if (hasAvailable) palette.brand.c500.copy(alpha = 0.65f) else palette.border.subtle, CircleShape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (hasAvailable) Icons.Outlined.NotificationsActive else Icons.Outlined.Notifications,
                contentDescription = stringResource(R.string.alerts_bell_cd),
                tint = if (hasAvailable) palette.brand.c500 else palette.text.secondary,
                modifier = Modifier.size(18.dp).graphicsLayer {
                    rotationZ = shakeAngle.value
                    transformOrigin = TransformOrigin(0.5f, 0.15f)
                }
            )
            if (hasAvailable) {
                Box(
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(7.dp)
                        .clip(CircleShape).background(palette.brand.c500)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteAlertsBottomSheet(
    alerts: List<RouteAlert>,
    onOpenAlert: (RouteAlert) -> Unit,
    onRemoveAlert: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateFmt = remember { DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()) }
    val sorted = remember(alerts) {
        alerts.sortedWith(compareByDescending<RouteAlert> { it.isAvailable }.thenBy { it.targetDateIso })
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.bg.base,
        contentColor = palette.text.primary
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = VoyagerTokens.Spacing.md).padding(bottom = VoyagerTokens.Spacing.xl)) {
            Text(stringResource(R.string.alerts_sheet_title), style = VoyagerTokens.Type.h2, color = palette.text.primary)
            Spacer(Modifier.height(VoyagerTokens.Spacing.sm))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm), modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(sorted, key = { it.id }) { alert ->
                    val avail = alert.isAvailable
                    val dateLabel = alert.targetDate.format(dateFmt)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(VoyagerTokens.Radius.lg))
                            .background(if (avail) palette.brand.c500.copy(alpha = 0.12f) else palette.surface.sunken)
                            .border(1.dp, if (avail) palette.brand.c500.copy(alpha = 0.45f) else palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.lg))
                            .clickable { onOpenAlert(alert) }
                            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (avail) Icons.Outlined.NotificationsActive else Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = if (avail) palette.brand.c500 else palette.text.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(VoyagerTokens.Spacing.sm))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(StationNameFormatter.format(alert.fromStationName), style = VoyagerTokens.Type.body.copy(fontWeight = FontWeight.SemiBold), color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = palette.text.secondary, modifier = Modifier.padding(horizontal = 4.dp).size(14.dp))
                                Text(StationNameFormatter.format(alert.toStationName), style = VoyagerTokens.Type.body.copy(fontWeight = FontWeight.SemiBold), color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(if (avail) R.string.alerts_status_available else R.string.alerts_status_waiting, dateLabel),
                                style = VoyagerTokens.Type.caption,
                                color = if (avail) palette.brand.c500 else palette.text.secondary
                            )
                        }
                        IconButton(onClick = { onRemoveAlert(alert.id) }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.alert_cancel_button), tint = palette.text.secondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
