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

