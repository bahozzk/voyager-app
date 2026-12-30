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
import androidx.hilt.navigation.compose.hiltViewModel
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.domain.models.SurfaceMode
import com.bahoz.voyager.domain.models.VoyagerAccentTheme
import com.bahoz.voyager.presentation.components.EuropeanRailMapCanvas
import com.bahoz.voyager.presentation.components.VoyagerTopBar

/**
 * Theme Studio — Layout Option A: Zero-Scroll Gradient Lab Studio
 *
 * Designed to fit the entire studio—Interactive Live Preview, Surface Appearance Selector,
 * and 3×3 Pure Gradient Palette Grid—on a single screen with zero vertical scrolling
 * and zero text truncation across all supported languages.
 */
@Composable
fun ThemeSettingsScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val settings by viewModel.userSettings.collectAsState()
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val haptic = LocalHapticFeedback.current

    Scaffold(
        topBar = {
            VoyagerTopBar(
                title = stringResource(R.string.theme_studio_title),
                subtitle = stringResource(R.string.theme_studio_subtitle),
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
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ──────────────────────────────────────────────────────────
            // SECTION 1: Expanded Realistic Main Screen Live Preview
            // ──────────────────────────────────────────────────────────
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Section Header Row: "LIVE PREVIEW" + Dynamic Status Label
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.theme_live_preview),
                        style = VoyagerTokens.Type.micro,
                        color = voyagerColors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${settings.surfaceMode.localizedTitle()} · ${settings.accentTheme.localizedTitle()}",
                        style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.text.secondary
                    )
                }

                // Dynamic harmonious border matching surface mode (no glaring white border on dark/OLED)
                val previewBorderColor = when (settings.surfaceMode) {
                    SurfaceMode.OLED_BLACK -> Color(0xFF222228)
                    SurfaceMode.DARK_CHARCOAL -> Color(0xFF2C2C34)
                    SurfaceMode.LIGHT -> palette.border.default
                }

                // Realistic Miniature Voyager Viewport Frame (Spacious, uncompressed proportions)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.bg.base)
                        .border(1.dp, previewBorderColor, RoundedCornerShape(22.dp))
                ) {
                    // 1. Native EuropeanRailMapCanvas in Full Original Art (Zoomed & Elevated Alps & Night Train)
                    EuropeanRailMapCanvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                            .align(Alignment.TopCenter)
                            .graphicsLayer {
                                scaleX = 1.25f
                                scaleY = 1.25f
                                transformOrigin = TransformOrigin(0.5f, 0f)
                                translationY = -100.dp.toPx()
                            },
                        isDarkTheme = settings.surfaceMode != SurfaceMode.LIGHT
                    )

                    // 2. Foreground Miniature Home Screen Stack
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        // App Branding Header (Top)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Voyager",
                                style = VoyagerTokens.Type.h3.copy(
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = palette.text.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.home_subtitle),
                                style = VoyagerTokens.Type.micro.copy(
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp
                                ),
                                color = palette.text.secondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        // Scenic gap spacer allowing zoomed mountains, sunset bloom, viaduct & train to cross prominently in clear sky
                        Spacer(modifier = Modifier.weight(0.55f))

                        // Primary Search Form Card (Faithful, generously proportioned replica of HomeScreen)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    palette.bg.elevated.copy(
                                        alpha = if (settings.surfaceMode == SurfaceMode.OLED_BLACK) 0.98f else 0.94f
                                    )
                                )
                                .border(1.dp, palette.border.subtle, RoundedCornerShape(18.dp))
                                .padding(horizontal = 14.dp, vertical = 18.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                // Mode Toggle: [ Train | Bus ]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                                        .background(palette.surface.sunken)
                                        .padding(2.5.dp),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                                            .background(voyagerColors.accentGradient),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Train,
                                                contentDescription = null,
                                                tint = voyagerColors.onAccent,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.search_mode_train),
                                                style = VoyagerTokens.Type.caption.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = voyagerColors.onAccent
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DirectionsBus,
                                                contentDescription = null,
                                                tint = palette.text.tertiary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.search_mode_bus),
                                                style = VoyagerTokens.Type.caption.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = palette.text.tertiary
                                            )
                                        }
                                    }
                                }

                                // Connected Rail Route Ticket Block
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(palette.surface.sunken.copy(alpha = 0.75f))
                                        .border(0.8.dp, palette.border.subtle, RoundedCornerShape(13.dp))
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            // Vertical timeline connector
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center,
                                                modifier = Modifier.width(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.5.dp)
                                                        .clip(CircleShape)
                                                        .border(1.8.dp, voyagerColors.accentPrimary, CircleShape)
                                                        .background(palette.bg.elevated)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(2.5.dp)
                                                        .height(17.dp)
                                                        .background(voyagerColors.accentGradient)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.5.dp)
                                                        .clip(CircleShape)
                                                        .background(voyagerColors.gradientEnd)
                                                )
                                            }

                                            // Origin and Destination inputs
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = stringResource(R.string.search_from_placeholder),
                                                    style = VoyagerTokens.Type.caption.copy(
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = palette.text.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(0.6.dp)
                                                        .background(palette.border.subtle)
                                                )
                                                Text(
                                                    text = stringResource(R.string.search_to_placeholder),
                                                    style = VoyagerTokens.Type.caption.copy(
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    color = palette.text.secondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }

                                        // Swap button (clean subtle border matching surface)
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(palette.bg.elevated)
                                                .border(1.dp, palette.border.subtle, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.SwapVert,
                                                contentDescription = null,
                                                tint = palette.text.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Date & Time Pod Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(31.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.surface.sunken.copy(alpha = 0.55f))
                                            .border(0.8.dp, palette.border.subtle, RoundedCornerShape(9.dp))
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarMonth,
                                                contentDescription = null,
                                                tint = palette.text.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Fri, 20 Nov",
                                                style = VoyagerTokens.Type.caption.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = palette.text.secondary
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(31.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(palette.surface.sunken.copy(alpha = 0.55f))
                                            .border(0.8.dp, palette.border.subtle, RoundedCornerShape(9.dp))
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Schedule,
                                                contentDescription = null,
                                                tint = palette.text.tertiary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "10:50",
                                                style = VoyagerTokens.Type.caption.copy(
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = palette.text.secondary
                                            )
                                        }
                                    }
                                }

                                // Primary Search CTA Button
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                        .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
                                        .background(voyagerColors.accentGradient),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = null,
                                            tint = voyagerColors.onAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.home_search_journeys),
                                            style = VoyagerTokens.Type.bodyBold.copy(
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = voyagerColors.onAccent
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(0.18f))

                        // Variation C Navigation Dock (Bold, prominent & clearly readable)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Left capsule (Search / Planner)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.bg.elevated.copy(alpha = 0.94f))
                                    .border(1.dp, palette.border.subtle, RoundedCornerShape(999.dp))
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Active Search Tab
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Home,
                                                contentDescription = null,
                                                tint = voyagerColors.accentPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = stringResource(R.string.nav_search),
                                                style = VoyagerTokens.Type.caption.copy(
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = voyagerColors.accentPrimary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        // Sliding laser beam under active tab
                                        Box(
                                            modifier = Modifier
                                                .width(36.dp)
                                                .height(2.dp)
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(voyagerColors.accentHorizontalGradient)
                                        )
                                    }

                                    // Inactive Planner Tab
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.TravelExplore,
                                            contentDescription = null,
                                            tint = palette.text.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.nav_planner),
                                            style = VoyagerTokens.Type.caption.copy(
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            color = palette.text.tertiary
                                        )
                                    }
                                }
                            }

                            // Right Profile circular orb
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.bg.elevated.copy(alpha = 0.94f))
                                    .border(1.dp, palette.border.subtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = palette.text.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ──────────────────────────────────────────────────────────
            // SECTION 2: Slim Single-Row Surface Mode Selector (40dp)
            // ──────────────────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.theme_surface_mode_header),
                    style = VoyagerTokens.Type.micro,
                    color = voyagerColors.accentText,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 4.dp)
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface.sunken)
                        .border(1.dp, palette.border.subtle, RoundedCornerShape(999.dp))
                        .padding(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        SurfaceModeOption(
                            title = stringResource(R.string.theme_surface_light),
                            icon = Icons.Outlined.WbSunny,
                            isSelected = settings.surfaceMode == SurfaceMode.LIGHT,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setSurfaceMode(SurfaceMode.LIGHT)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SurfaceModeOption(
                            title = stringResource(R.string.theme_surface_charcoal),
                            icon = Icons.Outlined.DarkMode,
                            isSelected = settings.surfaceMode == SurfaceMode.DARK_CHARCOAL,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setSurfaceMode(SurfaceMode.DARK_CHARCOAL)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SurfaceModeOption(
                            title = stringResource(R.string.theme_surface_oled_black),
                            icon = Icons.Outlined.Palette,
                            isSelected = settings.surfaceMode == SurfaceMode.OLED_BLACK,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setSurfaceMode(SurfaceMode.OLED_BLACK)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // ──────────────────────────────────────────────────────────
            // SECTION 3: Option A — 3×3 Pure Gradient Tile Grid
            // ──────────────────────────────────────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Section Header Row: "ACCENT GRADIENT" + Active Palette Name
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.theme_accent_gradient_header),
                        style = VoyagerTokens.Type.micro,
                        color = voyagerColors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = settings.accentTheme.localizedTitle(),
                        style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
                        color = palette.text.primary
                    )
                }

                // 3 Rows × 3 Columns Tile Grid (Large, prominent swatches utilizing full available space)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val themes = VoyagerAccentTheme.values()
                    for (rowIndex in 0..2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (colIndex in 0..2) {
                                val themeIndex = rowIndex * 3 + colIndex
                                if (themeIndex < themes.size) {
                                    val theme = themes[themeIndex]
                                    GlossyGradientTile(
                                        theme = theme,
                                        isSelected = settings.accentTheme == theme,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.setAccentTheme(theme)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slim Single-Row Surface Mode Option Pill
 */
@Composable
private fun SurfaceModeOption(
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
private fun GlossyGradientTile(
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
