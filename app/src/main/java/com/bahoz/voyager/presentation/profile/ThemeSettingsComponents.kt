package com.bahoz.voyager.presentation.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.SurfaceMode
import com.bahoz.voyager.domain.models.VoyagerAccentTheme
import com.bahoz.voyager.presentation.components.EuropeanRailMapCanvas
import com.bahoz.voyager.presentation.components.VoyagerTopBar

/**
 * Slim Single-Row Surface Mode Option Pill
 */
@Composable
internal fun SurfaceModeOption(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current

    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(999.dp))
            .then(
                if (isSelected) Modifier.background(voyagerColors.accentGradient)
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) voyagerColors.onAccent else palette.text.secondary,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                style = VoyagerTokens.Type.caption.copy(
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (isSelected) voyagerColors.onAccent else palette.text.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Textless Glossy Gradient Tile with Double-Ring Focus and Checkmark Badge
 */
@Composable
internal fun GlossyGradientTile(
    theme: VoyagerAccentTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val brush = remember(theme) {
        Brush.linearGradient(
            colors = listOf(
                Color(theme.startHex),
                Color(theme.midHex),
                Color(theme.endHex)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    Box(
        modifier = modifier
            .height(46.dp)
            .then(
                if (isSelected) {
                    Modifier
                        .border(2.dp, palette.text.primary, RoundedCornerShape(15.dp))
                        .padding(2.dp)
                } else {
                    Modifier.padding(2.dp)
                }
            )
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        // Subtle glossy glass sheen overlay across top half of the tile
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.48f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            Color.White.copy(alpha = 0.02f)
                        )
                    )
                )
        )

        // Ultra-clean crisp vector checkmark badge (no polygonal shadow distortion)
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 4.dp)
                    .size(18.dp)
                    .background(Color.White, CircleShape)
                    .border(1.dp, Color(0xFF0F172A).copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = Color(0xFF0F172A),
                    modifier = Modifier.size(11.dp)
                )
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Public Localized Title & Description Helpers
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerAccentTheme.localizedTitle(): String = when (this) {
    VoyagerAccentTheme.AUTUMN_SUNSET -> stringResource(R.string.theme_accent_autumn_sunset)
    VoyagerAccentTheme.BERNINA_CRIMSON -> stringResource(R.string.theme_accent_bernina_crimson)
    VoyagerAccentTheme.NIGHTJET_VIOLET -> stringResource(R.string.theme_accent_nightjet_violet)
    VoyagerAccentTheme.ALPINE_EMERALD -> stringResource(R.string.theme_accent_alpine_emerald)
    VoyagerAccentTheme.EUROSTAR_COBALT -> stringResource(R.string.theme_accent_eurostar_cobalt)
    VoyagerAccentTheme.RIVIERA_ROSE -> stringResource(R.string.theme_accent_riviera_rose)
    VoyagerAccentTheme.NORDIC_AURORA -> stringResource(R.string.theme_accent_nordic_aurora)
    VoyagerAccentTheme.GOLDEN_EXPRESS -> stringResource(R.string.theme_accent_golden_express)
    VoyagerAccentTheme.SYSTEM_DYNAMIC -> stringResource(R.string.theme_accent_material_you)
}

@Composable
fun SurfaceMode.localizedTitle(): String = when (this) {
    SurfaceMode.LIGHT -> stringResource(R.string.theme_surface_light)
    SurfaceMode.DARK_CHARCOAL -> stringResource(R.string.theme_surface_charcoal)
    SurfaceMode.OLED_BLACK -> stringResource(R.string.theme_surface_oled_black)
}

@Composable
fun VoyagerAccentTheme.localizedDescription(): String = when (this) {
    VoyagerAccentTheme.AUTUMN_SUNSET -> stringResource(R.string.theme_accent_autumn_sunset_desc)
    VoyagerAccentTheme.BERNINA_CRIMSON -> stringResource(R.string.theme_accent_bernina_crimson_desc)
    VoyagerAccentTheme.NIGHTJET_VIOLET -> stringResource(R.string.theme_accent_nightjet_violet_desc)
    VoyagerAccentTheme.ALPINE_EMERALD -> stringResource(R.string.theme_accent_alpine_emerald_desc)
    VoyagerAccentTheme.EUROSTAR_COBALT -> stringResource(R.string.theme_accent_eurostar_cobalt_desc)
    VoyagerAccentTheme.RIVIERA_ROSE -> stringResource(R.string.theme_accent_riviera_rose_desc)
    VoyagerAccentTheme.NORDIC_AURORA -> stringResource(R.string.theme_accent_nordic_aurora_desc)
    VoyagerAccentTheme.GOLDEN_EXPRESS -> stringResource(R.string.theme_accent_golden_express_desc)
    VoyagerAccentTheme.SYSTEM_DYNAMIC -> stringResource(R.string.theme_accent_material_you_desc)
}
