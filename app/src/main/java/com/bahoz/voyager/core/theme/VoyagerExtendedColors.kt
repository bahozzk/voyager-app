package com.bahoz.voyager.core.theme

import android.content.Context
import android.os.Build
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.bahoz.voyager.domain.models.VoyagerAccentTheme

/**
 * Extended dynamic gradient and tonal colors decoupling surface modes from brand accents.
 */
data class VoyagerExtendedColors(
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val accentGradient: Brush,
    val accentHorizontalGradient: Brush,
    val accentPrimary: Color,
    val accentText: Color,
    val accentGlow: Color,
    val onAccent: Color
) {
    companion object {
        fun default(): VoyagerExtendedColors {
            val start = Color(0xFFFF4B1F)
            val mid = Color(0xFFFF7A29)
            val end = Color(0xFFFFB347)
            return VoyagerExtendedColors(
                gradientStart = start,
                gradientMid = mid,
                gradientEnd = end,
                accentGradient = Brush.linearGradient(
                    colors = listOf(start, mid, end),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                accentHorizontalGradient = Brush.horizontalGradient(listOf(start, mid, end)),
                accentPrimary = mid,
                accentText = Color(0xFFFF9E66),
                accentGlow = mid.copy(alpha = 0.45f),
                onAccent = Color(0xFFFFFFFF)
            )
        }

        fun create(
            start: Color,
            mid: Color,
            end: Color,
            accentText: Color,
            accentGlow: Color,
            onAccent: Color
        ): VoyagerExtendedColors {
            return VoyagerExtendedColors(
                gradientStart = start,
                gradientMid = mid,
                gradientEnd = end,
                accentGradient = Brush.linearGradient(
                    colors = listOf(start, mid, end),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                ),
                accentHorizontalGradient = Brush.horizontalGradient(listOf(start, mid, end)),
                accentPrimary = mid,
                accentText = accentText,
                accentGlow = accentGlow,
                onAccent = onAccent
            )
        }

        fun resolveTargetColors(
            theme: VoyagerAccentTheme,
            isDark: Boolean,
            isOled: Boolean,
            context: Context?
        ): VoyagerExtendedColors {
            var start = Color(theme.startHex)
            var mid = Color(theme.midHex)
            var end = Color(theme.endHex)
            var darkTextOnGradient = theme.darkTextOnGradient

            // Dynamic Material You on Android 12+ (API 31+)
            if (theme == VoyagerAccentTheme.SYSTEM_DYNAMIC && context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dynamicScheme = if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                start = dynamicScheme.primary
                mid = dynamicScheme.tertiary
                end = dynamicScheme.secondary
                darkTextOnGradient = false
            }

            val onAccent = if (darkTextOnGradient) Color(0xFF0A0A0C) else Color(0xFFFFFFFF)

            val accentPrimary = mid
            val glowAlpha = if (isOled) 0.35f else if (isDark) 0.45f else 0.22f
            val accentGlow = mid.copy(alpha = glowAlpha)

            val accentText = if (isDark) {
                when (theme) {
                    VoyagerAccentTheme.GOLDEN_EXPRESS -> Color(0xFFFDE047)
                    VoyagerAccentTheme.AUTUMN_SUNSET -> Color(0xFFFF9E66)
                    VoyagerAccentTheme.BERNINA_CRIMSON -> Color(0xFFFB7185)
                    VoyagerAccentTheme.NIGHTJET_VIOLET -> Color(0xFFC084FC)
                    VoyagerAccentTheme.ALPINE_EMERALD -> Color(0xFF34D399)
                    VoyagerAccentTheme.EUROSTAR_COBALT -> Color(0xFF38BDF8)
                    VoyagerAccentTheme.RIVIERA_ROSE -> Color(0xFFFDA4AF)
                    VoyagerAccentTheme.NORDIC_AURORA -> Color(0xFF5EEAD4)
                    VoyagerAccentTheme.SYSTEM_DYNAMIC -> mid
                }
            } else {
                when (theme) {
                    VoyagerAccentTheme.GOLDEN_EXPRESS -> Color(0xFFC2410C)
                    VoyagerAccentTheme.AUTUMN_SUNSET -> Color(0xFFC2410C)
                    VoyagerAccentTheme.BERNINA_CRIMSON -> Color(0xFFBE123C)
                    VoyagerAccentTheme.NIGHTJET_VIOLET -> Color(0xFF7E22CE)
                    VoyagerAccentTheme.ALPINE_EMERALD -> Color(0xFF047857)
                    VoyagerAccentTheme.EUROSTAR_COBALT -> Color(0xFF1D4ED8)
                    VoyagerAccentTheme.RIVIERA_ROSE -> Color(0xFFBE123C)
                    VoyagerAccentTheme.NORDIC_AURORA -> Color(0xFF4338CA)
                    VoyagerAccentTheme.SYSTEM_DYNAMIC -> start
                }
            }

            return create(
                start = start,
                mid = mid,
                end = end,
                accentText = accentText,
                accentGlow = accentGlow,
                onAccent = onAccent
            )
        }
    }
}

val LocalVoyagerColors = staticCompositionLocalOf { VoyagerExtendedColors.default() }

val androidx.compose.material3.MaterialTheme.voyagerColors: VoyagerExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalVoyagerColors.current
