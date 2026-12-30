package com.bahoz.voyager.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Storage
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerSwitch
import com.bahoz.voyager.presentation.components.VoyagerTopBar

@Composable
fun OfflineSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette
    var offlineTilesEnabled by remember { mutableStateOf(true) }
    var wifiOnlySync by remember { mutableStateOf(true) }
    var cacheCleared by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.offline_screen_title),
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
            // 1. Storage Overview Card
            Text(
                text = stringResource(R.string.offline_storage_header),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(start = 6.dp)
            )

            VoyagerGlassCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Map,
                                contentDescription = null,
                                tint = palette.brand.c500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))
                        Column {
                            Text(
                                text = stringResource(R.string.offline_cached_tiles),
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.text.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.setting_offline_subtitle),
                                style = VoyagerTokens.Type.caption,
                                color = palette.text.secondary
                            )
                        }
                    }
                    Text(
                        text = if (cacheCleared) "0 MB" else "38.4 MB",
                        maxLines = 1,
                        softWrap = false,
                        maxLines = 1,
                        softWrap = false,
                        style = VoyagerTokens.Type.bodyBold,
                        color = palette.brand.c500
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.xs)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.surface.sunken)
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storage,
                                contentDescription = null,
                                tint = palette.brand.c500,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))
                        Column {
                            Text(
                                text = stringResource(R.string.offline_cached_routes),
                                style = VoyagerTokens.Type.bodyBold,
                                color = palette.text.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "MOTIS geocoding database",
                                style = VoyagerTokens.Type.caption,
                                color = palette.text.secondary
                            )
                        }
                    }
                    Text(
                        text = "12.1 MB",
                        maxLines = 1,
                        softWrap = false,
                        maxLines = 1,
                        softWrap = false,
                        style = VoyagerTokens.Type.bodyBold,
                        color = palette.text.primary
                    )
                }

                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))

                // Clear Tile Cache Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
                        .background(palette.surface.sunken)
                        .border(1.dp, palette.semantic.dangerFg.copy(alpha = 0.4f), RoundedCornerShape(VoyagerTokens.Radius.md))
                    .clickable { cacheCleared = true }
                    .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            tint = palette.semantic.dangerFg,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))
                        Text(
                            text = if (cacheCleared) stringResource(R.string.offline_cache_cleared) else stringResource(R.string.offline_clear_cache),
                            style = VoyagerTokens.Type.bodyBold,
                            color = palette.semantic.dangerFg
                        )
                    }
                }
            }

            // 2. Offline Behavior Settings
            Text(
                text = stringResource(R.string.offline_storage_pref_header),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(start = 6.dp)
            )

            VoyagerGlassCard(contentPadding = PaddingValues(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.offline_auto_cache_maps),
                            style = VoyagerTokens.Type.bodyBold,
                            color = palette.text.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.offline_auto_cache_maps_desc),
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.secondary
                        )
                    }
                    Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))
                    VoyagerSwitch(
                        checked = offlineTilesEnabled,
                        onCheckedChange = { offlineTilesEnabled = it }
                    )
                }

                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = palette.border.subtle,
                    modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.offline_wifi_only),
                            style = VoyagerTokens.Type.bodyBold,
                            color = palette.text.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.offline_wifi_only_desc),
                            style = VoyagerTokens.Type.caption,
                            color = palette.text.secondary
                        )
                    }
                    Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.sm))
                    VoyagerSwitch(
                        checked = wifiOnlySync,
                        onCheckedChange = { wifiOnlySync = it }
                    )
                }
            }
        }
    }
}
