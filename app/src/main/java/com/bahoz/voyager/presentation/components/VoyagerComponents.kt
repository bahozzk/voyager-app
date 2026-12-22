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
// Geometric Motifs & Card Shapes
// ──────────────────────────────────────────────────────────────

/**
 * Aerodynamic Cut Corner Shape (§3.1)
 * Cuts the top-right corner with a flat ~20dp diagonal; other three corners at [cornerRadius].
 * Treated as a static brand mark (top-right fixed) by default.
 */
class AerodynamicCardShape(
    private val cornerRadius: Dp = VoyagerTokens.Radius.lg,
    private val cutCornerSize: Dp = VoyagerTokens.Radius.aerodynamicCut,
    cutSize: Dp = cutCornerSize,
    private val mirrorInRtl: Boolean = false
) : Shape {
    private val effectiveCut = if (cutCornerSize != VoyagerTokens.Radius.aerodynamicCut) cutCornerSize else cutSize

    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        with(density) {
            val r = cornerRadius.toPx()
            val cut = effectiveCut.toPx()
            val isRtl = mirrorInRtl && layoutDirection == LayoutDirection.Rtl
            val path = Path().apply {
                if (isRtl) {
                    moveTo(cut, 0f)
                    lineTo(size.width - r, 0f)
                    quadraticBezierTo(size.width, 0f, size.width, r)
                    lineTo(size.width, size.height - r)
                    quadraticBezierTo(size.width, size.height, size.width - r, size.height)
                    lineTo(r, size.height)
                    quadraticBezierTo(0f, size.height, 0f, size.height - r)
                    lineTo(0f, cut)
                    close()
                } else {
                    moveTo(0f, r)
                    quadraticBezierTo(0f, 0f, r, 0f)
                    val cutX = size.width - cut
                    lineTo(cutX, 0f)
                    lineTo(size.width, cut)
                    lineTo(size.width, size.height - r)
                    quadraticBezierTo(size.width, size.height, size.width - r, size.height)
                    lineTo(r, size.height)
                    quadraticBezierTo(0f, size.height, 0f, size.height - r)
                    close()
                }
            }
            return Outline.Generic(path)
        }
    }
}

enum class VoyagerCardVariant {
    Standard,
    Featured;

    companion object {
        val DEFAULT = Standard
        val FEATURED = Featured
    }
}

/**
 * Speed Streak Overlay (§3.3, §4.8)
 * 2–4 thin (1.5–2dp) diagonal lines at a 25–35° angle, opacity fading from ~40% to ~10%.
 * Marked invisible to user for accessibility, and respects reduced motion.
 */
@Composable
fun SpeedStreakOverlay(
    modifier: Modifier = Modifier,
    angleDeg: Float = -25f,
    streakCount: Int = 3,
    alpha: Float = 0.35f
) {
    val palette = VoyagerTokens.Palette
    val context = LocalContext.current
    val isReducedMotion = remember(context) { VoyagerTokens.Motion.isReducedMotionEnabled(context) }

    if (isReducedMotion) return

    Canvas(modifier = modifier.semantics { invisibleToUser() }) {
        val strokeW = 1.75.dp.toPx()
        val spacing = 10.dp.toPx()
        val startX = size.width - 24.dp.toPx()
        val startY = -4.dp.toPx()
        val streakLength = 70.dp.toPx()
        val dx = (streakLength * kotlin.math.tan(Math.toRadians(if (angleDeg < 0) -angleDeg.toDouble() else angleDeg.toDouble()))).toFloat()

        for (i in 0 until streakCount) {
            val streakAlpha = (alpha - (i * 0.07f)).coerceAtLeast(0.04f)
            val offsetX = startX - (i * spacing)
            drawLine(
                color = palette.brand.c500,
                start = Offset(offsetX, startY),
                end = Offset(offsetX - dx, startY + streakLength),
                strokeWidth = strokeW,
                alpha = streakAlpha
            )
        }
    }
}

/**
 * Route Progress Bar (§3.2, §4.7)
 * Functional horizontal progress line with dot indicator and accessible screen reader text.
 */
@Composable
fun RouteProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    startLabel: String = "",
    endLabel: String = "",
    hasTransfers: Boolean = false
) {
    val palette = VoyagerTokens.Palette
    val clampedProgress = progress.coerceIn(0f, 1f)

    val desc = if (startLabel.isNotBlank() && endLabel.isNotBlank()) {
        "${(clampedProgress * 100).toInt()}% of the way from $startLabel to $endLabel"
    } else {
        "Route progress ${(clampedProgress * 100).toInt()}%"
    }

    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = desc
        }
    ) {
        if (startLabel.isNotBlank() || endLabel.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = startLabel,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = endLabel,
                    style = VoyagerTokens.Type.caption,
                    color = palette.text.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(palette.border.subtle)
        ) {
            val progressWidth = maxWidth * clampedProgress
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(progressWidth)
                    .background(if (hasTransfers) palette.brand.c500 else palette.brand.gradientStart)
            )
            if (clampedProgress > 0f) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .offset(x = (progressWidth - 4.dp).coerceAtLeast(0.dp), y = (-2).dp)
                        .background(palette.brand.c500, CircleShape)
                )
            }
        }
    }
}

/**
 * StatHero (§4.6, §5.1, §5.3)
 * Prominently displays large personal metric numbers (countdown, countries visited)
 * using [VoyagerTokens.Type.statNumber] (ExtraBold 44sp, tabular figures).
 */
@Composable
fun StatHero(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    secondaryText: String? = null,
    badge: String? = null,
    icon: ImageVector? = null
) {
    val palette = VoyagerTokens.Palette
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (badge != null) {
            VoyagerBadge(
                tone = BadgeTone.BRAND,
                label = badge,
                modifier = Modifier.padding(bottom = VoyagerTokens.Spacing.xxs)
            )
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.brand.c500,
                modifier = Modifier.size(VoyagerTokens.IconSpec.sizeLg)
            )
            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xs))
        }
        Text(
            text = value,
            style = VoyagerTokens.Type.statNumber,
            color = palette.text.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = VoyagerTokens.Type.body,
            color = palette.text.secondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!secondaryText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(VoyagerTokens.Spacing.xxs))
            Text(
                text = secondaryText,
                style = VoyagerTokens.Type.caption,
                color = palette.text.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// 5.1 VoyagerBadge (§4.3)
// ──────────────────────────────────────────────────────────────

enum class BadgeTone { SUCCESS, DANGER, WARNING, INFO, BRAND }

@Composable
fun VoyagerBadge(
    tone: BadgeTone,
    label: String,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val (bg, fg, border) = when (tone) {
        BadgeTone.SUCCESS -> Triple(palette.semantic.successBg, palette.semantic.successFg, palette.semantic.successBorder)
        BadgeTone.DANGER  -> Triple(palette.semantic.dangerBg, palette.semantic.dangerFg, palette.semantic.dangerBorder)
        BadgeTone.WARNING -> Triple(palette.semantic.warningBg, palette.semantic.warningFg, palette.semantic.warningBorder)
        BadgeTone.INFO    -> Triple(palette.semantic.infoBg, palette.semantic.infoFg, palette.semantic.infoBorder)
        BadgeTone.BRAND   -> Triple(voyagerColors.accentPrimary.copy(alpha = 0.16f), voyagerColors.accentText, voyagerColors.accentPrimary.copy(alpha = 0.40f))
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(VoyagerTokens.Radius.pill))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(VoyagerTokens.Radius.pill))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = VoyagerTokens.Type.caption.copy(fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ──────────────────────────────────────────────────────────────
// 5.2 VoyagerButton (§4.1)
// ──────────────────────────────────────────────────────────────

enum class VoyagerButtonVariant { FULL_WIDTH, EXTENDED_FAB, COMPACT }

@Composable
fun VoyagerButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VoyagerButtonVariant = VoyagerButtonVariant.FULL_WIDTH,
    icon: (@Composable () -> Unit)? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val isReducedMotion = remember(context) { VoyagerTokens.Motion.isReducedMotionEnabled(context) }
    val palette = VoyagerTokens.Palette

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading && !isReducedMotion) 0.96f else 1f,
        animationSpec = VoyagerTokens.Motion.pressSpring,
        label = "voyagerBtnScale"
    )

    val cornerRadius = when (variant) {
        VoyagerButtonVariant.EXTENDED_FAB -> VoyagerTokens.Radius.pill
        VoyagerButtonVariant.COMPACT -> VoyagerTokens.Radius.md
        VoyagerButtonVariant.FULL_WIDTH -> VoyagerTokens.Radius.lg
    }

    val minHeight = when (variant) {
        VoyagerButtonVariant.COMPACT -> 44.dp
        else -> 52.dp
    }

    val horizontalPadding = when (variant) {
        VoyagerButtonVariant.COMPACT -> VoyagerTokens.Spacing.md
        else -> VoyagerTokens.Spacing.xl
    }

    val voyagerColors = LocalVoyagerColors.current
    val isLight = palette.bg.base == VoyagerTokens.LightPalette.bg.base
    val isOled = palette.bg.base == Color(0xFF000000)

    val glowModifier = if (enabled && !loading && !isOled) {
        Modifier.shadow(
            elevation = 12.dp,
            shape = RoundedCornerShape(cornerRadius),
            ambientColor = voyagerColors.accentGlow,
            spotColor = voyagerColors.accentGlow
        )
    } else {
        Modifier
    }

    val widthModifier = if (variant == VoyagerButtonVariant.FULL_WIDTH) {
        Modifier.fillMaxWidth()
    } else {
        Modifier
    }

    val disabledBgColor = when {
        isLight -> Color(0xFFE8EEF5) // Soft, refined alabaster light gray in Light mode
        isOled -> Color(0xFF050506)  // Pure black with hairline border in OLED
        else -> Color(0xFF1C1C20)    // Dark graphite in Dark mode
    }

    val btnBackgroundModifier = when {
        !enabled -> Modifier.background(disabledBgColor)
        pressed -> Modifier.background(palette.brand.c600)
        else -> Modifier.background(voyagerColors.accentGradient)
    }

    val textColor = when {
        !enabled -> when {
            isLight -> Color(0xFF8A99AD) // Muted slate in Light mode
            else -> Color(0xFF8E8E93)    // Neutral silver in Dark/OLED
        }
        else -> voyagerColors.onAccent
    }

    val btnBorderColor = when {
        focused -> palette.border.focus
        !enabled && isLight -> Color(0xFFD6E0EC) // Crisp subtle border in Light mode
        !enabled && isOled -> Color.White.copy(alpha = 0.08f)
        !enabled -> Color.White.copy(alpha = 0.05f)
        else -> Color.Transparent
    }
    val btnBorderWidth = if (focused) 2.dp else if (!enabled) 1.dp else 0.dp

    Row(
        modifier = modifier
            .then(widthModifier)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(glowModifier)
            .clip(RoundedCornerShape(cornerRadius))
            .then(btnBackgroundModifier)
            .border(
                width = btnBorderWidth,
                color = btnBorderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = palette.text.inverse.copy(alpha = 0.24f)),
                enabled = enabled && !loading,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick()
            }
            .defaultMinSize(minHeight = minHeight)
            .padding(horizontal = horizontalPadding, vertical = VoyagerTokens.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                color = textColor,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
        } else {
            if (icon != null) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.material3.LocalContentColor provides textColor
                ) {
                    icon()
                }
                Spacer(modifier = Modifier.width(VoyagerTokens.Spacing.xs))
            }
            Text(
                text = label,
                style = if (variant == VoyagerButtonVariant.COMPACT) {
                    VoyagerTokens.Type.bodyBold
                } else {
                    VoyagerTokens.Type.bodyLg.copy(fontWeight = FontWeight.Bold)
                },
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ──────────────────────────────────────────────────────────────
// 5.3 VoyagerGlassCard (§4.2)
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerGlassCard(
    modifier: Modifier = Modifier,
    variant: VoyagerCardVariant = VoyagerCardVariant.Standard,
    contentPadding: PaddingValues = PaddingValues(VoyagerDimens.CardInternalPadding),
    backgroundColor: Color = Color.Unspecified,
    borderColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = VoyagerTokens.Palette
    val isLight = palette.bg.base == VoyagerTokens.LightPalette.bg.base
    val isOled = palette.bg.base == Color(0xFF000000)

    val resolvedBg = when {
        backgroundColor != Color.Unspecified -> backgroundColor
        isLight -> Color.White.copy(alpha = 0.95f)
        isOled -> Color(0xFF000000)
        else -> Color(0xE6121214) // Charcoal graphite (#121214 at 90% alpha)
    }

    val resolvedBorder = when {
        borderColor != Color.Unspecified -> borderColor
        isLight -> Color(0x1A000000)
        isOled -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.08f)
    }

    val interactionSource = remember { MutableInteractionSource() }

    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = ripple(color = palette.brand.c500.copy(alpha = 0.15f)),
            onClick = onClick
        )
    } else {
        Modifier
    }

    val shape: Shape = if (variant == VoyagerCardVariant.Featured) {
        AerodynamicCardShape(cornerRadius = VoyagerDimens.CardCornerRadius)
    } else {
        RoundedCornerShape(VoyagerDimens.CardCornerRadius)
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = palette.shadow.cardElevation,
                shape = shape,
                ambientColor = palette.shadow.ambientColor,
                spotColor = palette.shadow.spotColor
            )
            .clip(shape)
            .background(resolvedBg)
            .border(1.dp, resolvedBorder, shape)
            .then(clickableModifier)
    ) {
        if (variant == VoyagerCardVariant.Featured) {
            SpeedStreakOverlay(modifier = Modifier.matchParentSize())
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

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

// ──────────────────────────────────────────────────────────────
// Component Previews (Light, Dark, OLED) (§4.9)
// ──────────────────────────────────────────────────────────────

@Preview(name = "Components - Dark", showBackground = true, backgroundColor = 0xFF0B0E14)
@Composable
private fun ComponentsDarkPreview() {
    VoyagerTheme(darkTheme = true, pureBlack = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatHero(value = "12", label = "Days Until Departure")
            VoyagerButton(label = "Book Ticket", onClick = {})
            RouteProgressBar(progress = 0.65f, startLabel = "Paris Gare de Lyon", endLabel = "Marseille St-Charles")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoyagerBadge(tone = BadgeTone.BRAND, label = "High-Speed")
                VoyagerBadge(tone = BadgeTone.INFO, label = "Rail Teal")
                VoyagerBadge(tone = BadgeTone.SUCCESS, label = "Direct")
            }
        }
    }
}

@Preview(name = "Components - Light", showBackground = true, backgroundColor = 0xFFF8F9FA)
@Composable
private fun ComponentsLightPreview() {
    VoyagerTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StatHero(value = "4 / 33", label = "Countries Explored")
            VoyagerButton(label = "Find Trains", onClick = {})
            RouteProgressBar(progress = 0.40f, startLabel = "Amsterdam", endLabel = "Berlin Hbf")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VoyagerBadge(tone = BadgeTone.BRAND, label = "Fastest")
                VoyagerBadge(tone = BadgeTone.INFO, label = "Bus Connection")
            }
        }
    }
}

@Preview(name = "Components - OLED", showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ComponentsOledPreview() {
    VoyagerTheme(darkTheme = true, pureBlack = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            VoyagerGlassCard(variant = VoyagerCardVariant.Featured) {
                Text("Featured Trip Card", style = VoyagerTokens.Type.h2, color = VoyagerTokens.Palette.text.primary)
                RouteProgressBar(progress = 0.8f, startLabel = "Zurich HB", endLabel = "Milano Centrale")
            }
            VoyagerButton(label = "Start Adventure", onClick = {})
        }
    }
}
