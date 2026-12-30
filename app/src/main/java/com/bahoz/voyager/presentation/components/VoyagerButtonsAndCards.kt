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

