package com.bahoz.voyager.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.presentation.components.VoyagerGlassCard
import com.bahoz.voyager.presentation.components.VoyagerTopBar

@Composable
fun AboutScreen(
    onNavigateBack: () -> Unit
) {
    val palette = VoyagerTokens.Palette

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.about_screen_title),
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
                .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.xl)
        ) {
            // App Branding Hero
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(VoyagerTokens.Radius.xl))
                    .background(palette.surface.sunken)
                    .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.xl)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Train,
                    contentDescription = "Voyager Logo",
                    tint = palette.brand.c500,
                    modifier = Modifier.size(42.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = VoyagerTokens.Type.h1,
                    color = palette.text.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.about_version_desc),
                    style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                    color = palette.brand.c500
                )
                Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.sm))
                Text(
                    text = stringResource(R.string.about_app_description),
                    style = VoyagerTokens.Type.body,
                    color = palette.text.secondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
            }

            // Open Source & Data Attributions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(VoyagerTokens.Spacing.sm)
            ) {
                Text(
                    text = stringResource(R.string.about_powered_by_open_data),
                    style = VoyagerTokens.Type.micro,
                    color = palette.text.tertiary,
                    modifier = Modifier.padding(start = 6.dp)
                )

                VoyagerGlassCard(modifier = Modifier.fillMaxWidth()) {
                    AttributionItem(
                        icon = Icons.Outlined.Code,
                        title = stringResource(R.string.about_transitous_title),
                        description = stringResource(R.string.about_transitous_desc)
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle,
                        modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                    )
                    AttributionItem(
                        icon = Icons.Outlined.Map,
                        title = stringResource(R.string.about_osm_title),
                        description = stringResource(R.string.about_osm_desc)
                    )
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = palette.border.subtle,
                        modifier = Modifier.padding(horizontal = VoyagerTokens.Spacing.md)
                    )
                    AttributionItem(
                        icon = Icons.Outlined.PhotoCamera,
                        title = stringResource(R.string.about_wikimedia_title),
                        description = stringResource(R.string.about_wikimedia_desc)
                    )
                }
            }

            Text(
                text = stringResource(R.string.about_made_with_love),
                style = VoyagerTokens.Type.micro,
                color = palette.text.tertiary,
                modifier = Modifier.padding(top = VoyagerTokens.Spacing.sm, bottom = VoyagerTokens.Spacing.lg)
            )
        }
    }
}

@Composable
private fun AttributionItem(
    icon: ImageVector,
    title: String,
    description: String
) {
    val palette = VoyagerTokens.Palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = VoyagerTokens.Spacing.md, vertical = VoyagerTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically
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
                text = description,
                style = VoyagerTokens.Type.caption,
                color = palette.text.secondary
            )
        }
    }
}
