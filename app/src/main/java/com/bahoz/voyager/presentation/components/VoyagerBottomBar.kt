package com.bahoz.voyager.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.PlusJakartaSansFamily
import com.bahoz.voyager.core.theme.VoyagerTokens

/**
 * Variation C: Aerodynamic Pill & Circular Orb Dock
 *
 * A split-dock architecture featuring:
 * 1. Left Capsule (Search & Planner): Micro-railway bed, sliding laser carriage with station signal node,
 *    and warm ambient orange bloom.
 * 2. Right Circular Orb (Profile): Independent glowing orb with orange glass highlights, miniature laser
 *    baseline, and amber ambient bloom when active.
 */
@Composable
fun VoyagerBottomBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    items: List<VoyagerNavItem>? = null
) {
    val haptics = LocalHapticFeedback.current

    // Default nav items if none provided
    val defaultSearchTitle = stringResource(R.string.nav_search)
    val defaultPlannerTitle = stringResource(R.string.nav_planner)
    val defaultProfileTitle = stringResource(R.string.nav_profile)
    val resolvedItems = items ?: remember(defaultSearchTitle, defaultPlannerTitle, defaultProfileTitle) {
        listOf(
            VoyagerNavItem(title = defaultSearchTitle, icon = Icons.Outlined.Home),
            VoyagerNavItem(title = defaultPlannerTitle, icon = Icons.Outlined.TravelExplore, hasBadge = true),
            VoyagerNavItem(title = defaultProfileTitle, icon = Icons.Outlined.Person)
        )
    }

    val searchItem = resolvedItems.getOrElse(0) {
        VoyagerNavItem(title = defaultSearchTitle, icon = Icons.Outlined.Home)
    }
    val plannerItem = resolvedItems.getOrElse(1) {
        VoyagerNavItem(title = defaultPlannerTitle, icon = Icons.Outlined.TravelExplore, hasBadge = true)
    }
    val profileItem = resolvedItems.getOrElse(2) {
        VoyagerNavItem(title = defaultProfileTitle, icon = Icons.Outlined.Person)
    }

    // Retain last selected tab index on the left capsule to allow smooth spring transitions
    var lastLeftActiveIndex by remember { mutableIntStateOf(if (selectedIndex <= 1) selectedIndex else 0) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex <= 1) {
            lastLeftActiveIndex = selectedIndex
        }
    }

    val isLeftTabActive = selectedIndex == 0 || selectedIndex == 1
    val isProfileActive = selectedIndex == 2

    // Color definitions adapted to theme
    val palette = VoyagerTokens.Palette
    val isLight = palette.bg.base == VoyagerTokens.LightPalette.bg.base
    val isOled = palette.bg.base == Color(0xFF000000)

    val surfaceColor = when {
        isLight -> Color(0xF2FFFFFF)
        isOled -> Color(0xF5020203) // 96% alpha, authentic obsidian pitch black (#020203)
        else -> Color(0xEB121215)   // Charcoal graphite (#121215 at 92% alpha, zero blue tint)
    }
    val defaultBorderColor = when {
        isLight -> Color(0x1F000000)
        isOled -> Color.White.copy(alpha = 0.10f)
        else -> Color.White.copy(alpha = 0.08f)
    }
    val spotShadowColor = when {
        isLight -> Color.Black.copy(alpha = 0.12f)
        isOled -> Color.Transparent
        else -> Color.Black.copy(alpha = 0.50f)
    }
    val ambientShadowColor = when {
        isLight -> Color.Black.copy(alpha = 0.08f)
        isOled -> Color.Transparent
        else -> Color.Black.copy(alpha = 0.35f)
    }

    val voyagerColors = LocalVoyagerColors.current
    val activeBrandColor = voyagerColors.accentPrimary
    val mutedSilver = if (isLight) Color(0xFF64748B) else Color(0xFF8E8E93)
    val activeTextWhite = if (isLight) Color(0xFF0F172A) else Color(0xFFFFFFFF)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // ──────────────────────────────────────────────────────────────
        // 1. Left Main Railway Capsule (Search & Planner)
        // ──────────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .shadow(
                    elevation = if (isOled) 0.dp else 20.dp,
                    shape = RoundedCornerShape(999.dp),
                    spotColor = spotShadowColor,
                    ambientColor = ambientShadowColor
                )
                .clip(RoundedCornerShape(999.dp))
                .background(surfaceColor)
                .border(
                    width = 1.dp,
                    color = defaultBorderColor,
                    shape = RoundedCornerShape(999.dp)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val capsuleWidth = maxWidth
                val tabWidth = capsuleWidth / 2
                val carriageWidth = 44.dp

                // Carriage target center X
                val activeTabCenter = tabWidth * (lastLeftActiveIndex + 0.5f)
                val targetCarriageLeft = activeTabCenter - (carriageWidth / 2)

                // Spring physics spec
                val springSpec = remember {
                    spring<androidx.compose.ui.unit.Dp>(
                        stiffness = Spring.StiffnessLow,
                        dampingRatio = Spring.DampingRatioMediumBouncy
                    )
                }

                val animatedCarriageX by animateDpAsState(
                    targetValue = targetCarriageLeft,
                    animationSpec = springSpec,
                    label = "carriageX"
                )

                val carriageAlpha by animateFloatAsState(
                    targetValue = if (isLeftTabActive) 1f else 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "carriageAlpha"
                )

                val carriageScaleX by animateFloatAsState(
                    targetValue = if (isLeftTabActive) 1f else 0.4f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "carriageScaleX"
                )

                // Micro-Railway Bed (Two hairline tracks + vertical sleeper ticks + station nodes)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val trackBedY = size.height - 3.5.dp.toPx()
                    val startX = (tabWidth * 0.5f).toPx()
                    val endX = (tabWidth * 1.5f).toPx()

                    if (endX > startX) {
                        // Subtle, ultra-fine tactile micro-railway styling
                        val railColor = Color.White.copy(alpha = 0.06f)
                        val sleeperColor = Color.White.copy(alpha = 0.04f)
                        val railGap = 1.6.dp.toPx()

                        // Parallel hairline rails
                        drawLine(
                            color = railColor,
                            start = Offset(startX, trackBedY - railGap),
                            end = Offset(endX, trackBedY - railGap),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = railColor,
                            start = Offset(startX, trackBedY + railGap),
                            end = Offset(endX, trackBedY + railGap),
                            strokeWidth = 1.dp.toPx()
                        )

                        // Vertical sleeper ticks across the rail line
                        val tickSpacing = 7.dp.toPx()
                        val tickHeight = 4.dp.toPx()
                        var curX = startX
                        while (curX <= endX) {
                            drawLine(
                                color = sleeperColor,
                                start = Offset(curX, trackBedY - tickHeight / 2f),
                                end = Offset(curX, trackBedY + tickHeight / 2f),
                                strokeWidth = 1.dp.toPx()
                            )
                            curX += tickSpacing
                        }

                        // Station micro-nodes at tab centers
                        val stationRadius = 2.dp.toPx()
                        val stationNodeBg = Color.White.copy(alpha = 0.08f)
                        val stationNodeBorder = Color.White.copy(alpha = 0.12f)

                        // Station node under Tab 0
                        drawCircle(
                            color = stationNodeBg,
                            radius = stationRadius,
                            center = Offset(startX, trackBedY)
                        )
                        drawCircle(
                            color = stationNodeBorder,
                            radius = stationRadius,
                            center = Offset(startX, trackBedY),
                            style = Stroke(width = 0.75.dp.toPx())
                        )

                        // Station node under Tab 1
                        drawCircle(
                            color = stationNodeBg,
                            radius = stationRadius,
                            center = Offset(endX, trackBedY)
                        )
                        drawCircle(
                            color = stationNodeBorder,
                            radius = stationRadius,
                            center = Offset(endX, trackBedY),
                            style = Stroke(width = 0.75.dp.toPx())
                        )
                    }
                }

                // Smooth Ambient Radial Glow Bloom (unconstrained, full capsule width without cutoffs)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (carriageAlpha > 0.01f) {
                        val carriageCenterX = (animatedCarriageX + carriageWidth / 2).toPx()
                        val trackBedY = size.height - 3.5.dp.toPx()
                        val glowRadius = 60.dp.toPx()

                        drawCircle(
                            brush = Brush.radialGradient(
                                0.00f to voyagerColors.accentGlow.copy(alpha = 0.50f * carriageAlpha),
                                0.35f to voyagerColors.accentGlow.copy(alpha = 0.25f * carriageAlpha),
                                0.65f to voyagerColors.accentGlow.copy(alpha = 0.08f * carriageAlpha),
                                1.00f to Color.Transparent,
                                center = Offset(carriageCenterX, trackBedY),
                                radius = glowRadius
                            ),
                            radius = glowRadius,
                            center = Offset(carriageCenterX, trackBedY)
                        )
                    }
                }

                // Moving Laser Carriage & Signal Light
                Box(
                    modifier = Modifier
                        .offset(x = animatedCarriageX)
                        .width(carriageWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            alpha = carriageAlpha
                            scaleX = carriageScaleX
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                    contentAlignment = Alignment.BottomCenter
                ) {
                    // Laser Beam
                    Box(
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .width(44.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(voyagerColors.accentHorizontalGradient)
                    )

                    // Crisp Station Signal Node in absolute center
                    Box(
                        modifier = Modifier
                            .padding(bottom = 0.5.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.2.dp, activeBrandColor, CircleShape)
                    )
                }

                // Inline Tab Items (Search & Planner)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 0: Search
                    CapsuleTabItem(
                        title = searchItem.title,
                        icon = searchItem.icon,
                        hasBadge = searchItem.hasBadge,
                        isSelected = selectedIndex == 0,
                        activeBrandColor = activeBrandColor,
                        mutedSilver = mutedSilver,
                        activeTextWhite = activeTextWhite,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = {
                            if (selectedIndex != 0) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(0)
                            }
                        }
                    )

                    // Tab 1: Planner
                    CapsuleTabItem(
                        title = plannerItem.title,
                        icon = plannerItem.icon,
                        hasBadge = plannerItem.hasBadge,
                        isSelected = selectedIndex == 1,
                        activeBrandColor = activeBrandColor,
                        mutedSilver = mutedSilver,
                        activeTextWhite = activeTextWhite,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = {
                            if (selectedIndex != 1) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(1)
                            }
                        }
                    )
                }
            }
        }

        // ──────────────────────────────────────────────────────────────
        // 2. Right Independent Profile Orb
        // ──────────────────────────────────────────────────────────────
        val orbBorderColor by animateColorAsState(
            targetValue = if (isProfileActive) activeBrandColor.copy(alpha = 0.50f) else defaultBorderColor,
            animationSpec = tween(VoyagerTokens.Motion.fastMs),
            label = "orbBorderColor"
        )
        val orbIconColor by animateColorAsState(
            targetValue = if (isProfileActive) activeBrandColor else mutedSilver,
            animationSpec = tween(VoyagerTokens.Motion.fastMs),
            label = "orbIconColor"
        )
        val orbIconScale by animateFloatAsState(
            targetValue = if (isProfileActive) 1.08f else 1.0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "orbIconScale"
        )
        val orbLaserAlpha by animateFloatAsState(
            targetValue = if (isProfileActive) 1f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "orbLaserAlpha"
        )
        val orbLaserScaleX by animateFloatAsState(
            targetValue = if (isProfileActive) 1f else 0.3f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "orbLaserScaleX"
        )

        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(
                    elevation = if (isOled) 0.dp else 20.dp,
                    shape = CircleShape,
                    spotColor = spotShadowColor,
                    ambientColor = ambientShadowColor
                )
                .clip(CircleShape)
                .background(surfaceColor)
                .border(
                    width = 1.dp,
                    color = orbBorderColor,
                    shape = CircleShape
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (selectedIndex != 2) {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelect(2)
                    }
                }
                .semantics {
                    role = Role.Tab
                    selected = isProfileActive
                    contentDescription = profileItem.title
                },
            contentAlignment = Alignment.Center
        ) {
            // Ambient Amber Glow bloom for profile orb
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = orbLaserAlpha }
            ) {
                val glowCenter = Offset(size.width / 2f, size.height - 3.5.dp.toPx())
                val glowRadius = 26.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        0.00f to voyagerColors.accentGlow.copy(alpha = 0.50f),
                        0.45f to voyagerColors.accentGlow.copy(alpha = 0.25f),
                        0.75f to voyagerColors.accentGlow.copy(alpha = 0.06f),
                        1.00f to Color.Transparent,
                        center = glowCenter,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = glowCenter
                )
            }

            // Centered Profile Icon
            Icon(
                imageVector = profileItem.icon,
                contentDescription = profileItem.title,
                tint = orbIconColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = orbIconScale
                        scaleY = orbIconScale
                    }
            )

            // Miniature Laser Bar at base of the orb
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .graphicsLayer {
                        alpha = orbLaserAlpha
                        scaleX = orbLaserScaleX
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(voyagerColors.accentHorizontalGradient)
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, activeBrandColor, CircleShape)
                )
            }
        }
    }
}

/**
 * Aerodynamic Inline Tab Item for the left capsule
 */
@Composable
private fun CapsuleTabItem(
    title: String,
    icon: ImageVector,
    hasBadge: Boolean,
    isSelected: Boolean,
    activeBrandColor: Color,
    mutedSilver: Color,
    activeTextWhite: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) activeBrandColor else mutedSilver,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "tabIconColor"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) activeTextWhite else mutedSilver,
        animationSpec = tween(VoyagerTokens.Motion.fastMs),
        label = "tabTextColor"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tabIconScale"
    )

    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .semantics {
                role = Role.Tab
                selected = isSelected
                contentDescription = title
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                if (hasBadge) {
                    Box(
                        modifier = Modifier
                            .offset(x = 3.dp, y = (-2).dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(activeBrandColor)
                    )
                }
            }

            Text(
                text = title,
                style = TextStyle(
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = textColor,
                maxLines = 1
            )
        }
    }
}
