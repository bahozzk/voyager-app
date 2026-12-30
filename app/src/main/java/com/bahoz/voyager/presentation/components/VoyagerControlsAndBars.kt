package com.bahoz.voyager.presentation.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerDimens
import com.bahoz.voyager.core.theme.VoyagerTheme
import com.bahoz.voyager.core.theme.VoyagerTokens

// ──────────────────────────────────────────────────────────────
// 5.4 VoyagerSegmentedToggle
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerSegmentedToggle(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?>? = null,
) {
    val palette = VoyagerTokens.Palette
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val isReducedMotion = remember(context) { VoyagerTokens.Motion.isReducedMotionEnabled(context) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(VoyagerTokens.Radius.md))
            .background(palette.surface.sunken)
            .border(1.dp, palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.md))
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val targetOffset = segmentWidth * selectedIndex

        val animatedOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (isReducedMotion) tween(0) else VoyagerTokens.Motion.smoothSlideSpring,
            label = "segmentedToggleOffset"
        )

        // Sliding active pill
        val voyagerColors = LocalVoyagerColors.current
        Box(
            modifier = Modifier
                .offset(x = animatedOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = palette.shadow.subtleElevation,
                    shape = RoundedCornerShape(VoyagerTokens.Radius.sm),
                    ambientColor = voyagerColors.accentGlow.copy(alpha = 0.25f),
                    spotColor = voyagerColors.accentGlow.copy(alpha = 0.25f)
                )
                .clip(RoundedCornerShape(VoyagerTokens.Radius.sm))
                .background(voyagerColors.accentGradient)
        )

        // Labels
        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, item ->
                val isSelected = selectedIndex == index
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) voyagerColors.onAccent else palette.text.secondary,
                    animationSpec = tween(durationMillis = VoyagerTokens.Motion.fastMs),
                    label = "segmentedToggleTextColor"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(VoyagerTokens.Radius.sm))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (selectedIndex != index) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelect(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val icon = icons?.getOrNull(index)
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = textColor,
                                modifier = Modifier.size(VoyagerTokens.IconSpec.sizeSm)
                            )
                            Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xxs))
                        }
                        Text(
                            text = item,
                            style = if (isSelected) VoyagerTokens.Type.bodyBold else VoyagerTokens.Type.body,
                            color = textColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// 5.5 VoyagerTopBar
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    maxTitleLines: Int = 1,
    backgroundColor: Color = Color.Transparent,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = VoyagerTokens.Palette

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .heightIn(min = 56.dp)
                .padding(horizontal = VoyagerTokens.Spacing.sm, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Navigate back" }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.text.primary,
                        modifier = Modifier.size(VoyagerTokens.IconSpec.sizeLg)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = VoyagerTokens.Spacing.xs)
            ) {
                Text(
                    text = title,
                    style = VoyagerTokens.Type.h2,
                    color = palette.text.primary,
                    maxLines = maxTitleLines,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = VoyagerTokens.Type.caption,
                        color = palette.text.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
                content = actions
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// 5.6 VoyagerBottomNav (§4.4)
// ──────────────────────────────────────────────────────────────

data class VoyagerNavItem(
    val title: String,
    val icon: ImageVector,
    val hasBadge: Boolean = false
)

@Composable
fun VoyagerBottomNav(
    items: List<VoyagerNavItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    VoyagerBottomBar(
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        items = items
    )
}

// ──────────────────────────────────────────────────────────────
// 5.7 VoyagerIconToggle
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerIconToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    iconOutline: ImageVector,
    iconFilled: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    checkedTint: Color = VoyagerTokens.Palette.brand.c500,
    uncheckedTint: Color = VoyagerTokens.Palette.text.secondary
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isReducedMotion = remember(context) { VoyagerTokens.Motion.isReducedMotionEnabled(context) }

    val scale by animateFloatAsState(
        targetValue = if (checked && !isReducedMotion) 1.20f else 1.0f,
        animationSpec = VoyagerTokens.Motion.bounceFloatSpring,
        label = "iconToggleScale"
    )

    Box(
        modifier = modifier
            .size(48.dp) // Material ≥48dp touch target
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = checkedTint.copy(alpha = 0.20f), bounded = false)
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onCheckedChange(!checked)
            }
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Checkbox
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (checked) iconFilled else iconOutline,
            contentDescription = null,
            tint = if (checked) checkedTint else uncheckedTint,
            modifier = Modifier
                .size(VoyagerTokens.IconSpec.sizeLg)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )
    }
}

// ──────────────────────────────────────────────────────────────
// 5.8 VoyagerSwitch
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = VoyagerTokens.Palette

    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.text.inverse,
            checkedTrackColor = palette.brand.c500,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = palette.text.secondary,
            uncheckedTrackColor = palette.surface.sunken,
            uncheckedBorderColor = palette.border.subtle,
            disabledCheckedTrackColor = palette.brand.c500.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = palette.surface.sunken.copy(alpha = 0.5f),
        )
    )
}

