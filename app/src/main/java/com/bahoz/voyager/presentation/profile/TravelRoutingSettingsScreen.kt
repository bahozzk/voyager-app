package com.bahoz.voyager.presentation.profile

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.EventSeat
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerSwitch
import com.bahoz.voyager.presentation.components.VoyagerTopBar

@Composable
fun TravelRoutingSettingsScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val settings by viewModel.userSettings.collectAsState()
    val palette = VoyagerTokens.Palette

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.section_travel_routing),
                onBack = onNavigateBack
            )
        },
        containerColor = palette.bg.base
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(palette.bg.base)
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.lg)
        ) {
            Text(
                text = stringResource(R.string.section_travel_routing).uppercase(),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(start = 6.dp)
            )

            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingToggleRow(
                    icon = Icons.Outlined.EventSeat,
                    title = stringResource(R.string.setting_avoid_reservations),
                    subtitle = stringResource(R.string.setting_avoid_reservations_subtitle),
                    checked = settings.avoidSeatReservations,
                    onCheckedChange = { viewModel.setAvoidSeatReservations(it) }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                )
                SettingToggleRow(
                    icon = Icons.Outlined.Timeline,
                    title = stringResource(R.string.setting_relaxed_transfers),
                    subtitle = stringResource(R.string.setting_relaxed_transfers_subtitle),
                    checked = settings.relaxedTransfers,
                    onCheckedChange = { viewModel.setRelaxedTransfers(it) }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                )
                SettingToggleRow(
                    icon = Icons.Outlined.AccessTime,
                    title = stringResource(R.string.setting_time_format_24h),
                    subtitle = stringResource(R.string.setting_time_format_24h_subtitle),
                    checked = settings.is24HourFormat,
                    onCheckedChange = { viewModel.setTimeFormat24h(it) }
                )
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                )
                SettingToggleRow(
                    icon = Icons.Outlined.Notifications,
                    title = stringResource(R.string.setting_push_notifications),
                    subtitle = stringResource(R.string.setting_push_notifications_subtitle),
                    checked = settings.pushNotifications,
                    onCheckedChange = { viewModel.setPushNotifications(it) }
                )
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = VoyagerTokens.Palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.surface.sunken)
                    .border(1.dp, palette.border.subtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.brand.c500,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))

            Column {
                Text(
                    text = title,
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary
                )
            }
        }

        VoyagerSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
