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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.BadgeTone
import com.bahoz.voyager.presentation.components.VoyagerBadge
import com.bahoz.voyager.presentation.components.VoyagerButton
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar

@Composable
fun PassSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    var passType by remember { mutableStateOf("DiscoverEU Global Pass") }
    var travelDays by remember { mutableStateOf("7 Days in 1 Month") }

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.pass_screen_title),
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.lg)
        ) {
            // 1. Digital Rail Pass Ticket Visualization
            Text(
                text = stringResource(R.string.pass_active_pass_header),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(start = 6.dp)
            )

            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    palette.brand.c500.copy(alpha = 0.12f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(VoyagerTokens.Spacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VoyagerBadge(
                                tone = BadgeTone.INFO,
                                label = stringResource(R.string.pass_pass_type_title)
                            )

                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(palette.surface.sunken)
                                    .border(1.dp, palette.border.subtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Train,
                                    contentDescription = null,
                                    tint = palette.brand.c500,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

                        Text(
                            text = passType,
                            style = VoyagerTokens.Type.h1,
                            color = palette.text.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = travelDays,
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.secondary
                        )

                        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = palette.border.subtle
                        )
                        Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.md))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.pass_status_header),
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.tertiary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.pass_status_active),
                                    style = VoyagerTokens.Type.bodyBold,
                                    color = palette.semantic.successFg
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = stringResource(R.string.pass_inbound_outbound_metric),
                                    style = VoyagerTokens.Type.micro,
                                    color = palette.text.tertiary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.pass_inbound_outbound_available),
                                    style = VoyagerTokens.Type.bodyBold,
                                    color = palette.text.primary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Select Pass Type
            Text(
                text = stringResource(R.string.pass_configuration_header),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(start = 6.dp)
            )

            VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.pass_select_program),
                    style = VoyagerTokens.Type.bodyBold,
                    color = palette.text.primary,
                    modifier = Modifier.padding(bottom = VoyagerTokens.Spacing.sm)
                )

                val types = listOf(
                    "DiscoverEU Global Pass",
                    "Interrail Global Pass",
                    "Eurail Global Pass",
                    "One Country Pass"
                )

                Column(verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xs)) {
                    types.forEach { type ->
                        val isSelected = passType == type
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                                .background(
                                    if (isSelected) palette.brand.c500.copy(alpha = 0.12f)
                                    else palette.surface.sunken
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) palette.brand.c500.copy(alpha = 0.5f)
                                    else palette.border.subtle,
                                    RoundedCornerShape(VoyagerTokens.Radius.md)
                                )
                                .clickable { passType = type }
                                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ConfirmationNumber,
                                        contentDescription = null,
                                        tint = if (isSelected) palette.brand.c500 else palette.text.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = type,
                                        style = if (isSelected) VoyagerTokens.Type.bodyBold else VoyagerTokens.Type.body,
                                        color = if (isSelected) palette.brand.c500 else palette.text.primary
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = palette.brand.c500,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Confirm Changes Button
            VoyagerButton(
                label = stringResource(R.string.pass_confirm_details),
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
