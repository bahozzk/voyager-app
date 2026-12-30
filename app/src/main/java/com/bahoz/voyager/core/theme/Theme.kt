package com.bahoz.voyager.core.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.bahoz.voyager.domain.models.SurfaceMode
import com.bahoz.voyager.domain.models.VoyagerAccentTheme

val LocalSnackbarHostState = staticCompositionLocalOf { SnackbarHostState() }

// ──────────────────────────────────────────────────────────────
// Shapes — full M3 scale
// ──────────────────────────────────────────────────────────────

val VoyagerShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),   // chips, badges, small indicators
    small = RoundedCornerShape(8.dp),        // text-field containers, tags
    medium = RoundedCornerShape(12.dp),      // standard cards, timeline nodes
    large = RoundedCornerShape(16.dp),       // hero cards, bottom-sheet corners
    extraLarge = RoundedCornerShape(28.dp),  // primary CTA buttons, prominent FABs
)

// CircleShape alias for pill badges, swap FAB, "Direct" badge
// Usage: MaterialTheme.shapes.extraLarge for CTAs, CircleShape for pills

// ──────────────────────────────────────────────────────────────
// Light Color Scheme — all roles, contrast-verified WCAG 2.2 AA
// ──────────────────────────────────────────────────────────────

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,

    secondary = SecondaryLight,
    onSecondary = OnSecondaryLight,
    secondaryContainer = SecondaryContainerLight,
    onSecondaryContainer = OnSecondaryContainerLight,

    tertiary = TertiaryLight,
    onTertiary = OnTertiaryLight,
    tertiaryContainer = TertiaryContainerLight,
    onTertiaryContainer = OnTertiaryContainerLight,

    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,

    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,

    surfaceDim = SurfaceDimLight,
    surfaceBright = SurfaceBrightLight,
    surfaceContainerLowest = SurfaceContainerLowestLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceContainerHighest = SurfaceContainerHighestLight,

    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,

    inverseSurface = InverseSurfaceLight,
    inverseOnSurface = InverseOnSurfaceLight,
    inversePrimary = InversePrimaryLight,

    scrim = Scrim,
)

// ──────────────────────────────────────────────────────────────
// Dark Color Scheme — tonal-elevation ladder replaces shadow
// ──────────────────────────────────────────────────────────────

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,

    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,

    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,

    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,

    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,

    surfaceDim = SurfaceDimDark,
    surfaceBright = SurfaceBrightDark,
    surfaceContainerLowest = SurfaceContainerLowestDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceContainerHighest = SurfaceContainerHighestDark,

    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,

    inverseSurface = InverseSurfaceDark,
    inverseOnSurface = InverseOnSurfaceDark,
    inversePrimary = InversePrimaryDark,

    scrim = Scrim,
)

// ──────────────────────────────────────────────────────────────
// OLED Pure Black Color Scheme — 100% Pitch Black surfaces for AMOLED
// ──────────────────────────────────────────────────────────────

private val OledDarkColorScheme = DarkColorScheme.copy(
    background = androidx.compose.ui.graphics.Color(0xFF000000),
    surface = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceDim = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainerLowest = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainer = androidx.compose.ui.graphics.Color(0xFF000000),
    surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF040405),
    surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF08080A),
    outline = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
    outlineVariant = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.05f),
)

// ──────────────────────────────────────────────────────────────
// Theme Composable
// ──────────────────────────────────────────────────────────────

@Composable
fun VoyagerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    surfaceMode: SurfaceMode? = null,
    accentTheme: VoyagerAccentTheme = VoyagerAccentTheme.AUTUMN_SUNSET,
    dynamicColor: Boolean = false, // Disabled — brand identity > wallpaper
    content: @Composable () -> Unit
) {
    val resolvedSurface = surfaceMode ?: when {
        darkTheme && pureBlack -> SurfaceMode.OLED_BLACK
        darkTheme -> SurfaceMode.DARK_CHARCOAL
        else -> SurfaceMode.LIGHT
    }

    val isDark = resolvedSurface != SurfaceMode.LIGHT
    val isOled = resolvedSurface == SurfaceMode.OLED_BLACK

    val colorScheme = when (resolvedSurface) {
        SurfaceMode.OLED_BLACK -> OledDarkColorScheme
        SurfaceMode.DARK_CHARCOAL -> DarkColorScheme
        SurfaceMode.LIGHT -> LightColorScheme
    }

    val baseVoyagerPalette = when (resolvedSurface) {
        SurfaceMode.OLED_BLACK -> VoyagerTokens.OledPalette
        SurfaceMode.DARK_CHARCOAL -> VoyagerTokens.DarkPalette
        SurfaceMode.LIGHT -> VoyagerTokens.LightPalette
    }

    val context = LocalContext.current
    val targetExtended = remember(accentTheme, isDark, isOled, context) {
        VoyagerExtendedColors.resolveTargetColors(
            theme = accentTheme,
            isDark = isDark,
            isOled = isOled,
            context = context
        )
    }

    // ──────────────────────────────────────────────────────────
    // Smooth Theme Morphing (420ms liquid silk transitions)
    // ──────────────────────────────────────────────────────────
    val animStart by animateColorAsState(targetExtended.gradientStart, tween(200), label = "animGradStart")
    val animMid by animateColorAsState(targetExtended.gradientMid, tween(200), label = "animGradMid")
    val animEnd by animateColorAsState(targetExtended.gradientEnd, tween(200), label = "animGradEnd")
    val animPrimary by animateColorAsState(targetExtended.accentPrimary, tween(200), label = "animPrimary")
    val animText by animateColorAsState(targetExtended.accentText, tween(200), label = "animText")
    val animGlow by animateColorAsState(targetExtended.accentGlow, tween(200), label = "animGlow")
    val animOnAccent by animateColorAsState(targetExtended.onAccent, tween(200), label = "animOnAccent")

    val animatedExtendedColors = remember(animStart, animMid, animEnd, animText, animGlow, animOnAccent) {
        VoyagerExtendedColors.create(
            start = animStart,
            mid = animMid,
            end = animEnd,
            accentText = animText,
            accentGlow = animGlow,
            onAccent = animOnAccent
        )
    }

    // Synchronize palette brand tokens with animated accent colors
    val voyagerPalette = remember(baseVoyagerPalette, animPrimary, animStart, animEnd, animGlow) {
        baseVoyagerPalette.copy(
            brand = baseVoyagerPalette.brand.copy(
                c500 = animPrimary,
                c600 = animStart,
                gradientStart = animStart,
                gradientEnd = animEnd,
                glow = animGlow
            )
        )
    }

    val customTextSelectionColors = remember(animPrimary) {
        TextSelectionColors(
            handleColor = animPrimary,
            backgroundColor = animPrimary.copy(alpha = 0.30f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(view, isDark) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val defaultSpacing = remember { VoyagerSpacing() }
    val defaultMotion = remember { VoyagerMotion() }

    CompositionLocalProvider(
        LocalSpacing provides defaultSpacing,
        LocalMotion provides defaultMotion,
        LocalVoyagerPalette provides voyagerPalette,
        LocalVoyagerColors provides animatedExtendedColors,
        LocalTextSelectionColors provides customTextSelectionColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VoyagerShapes,
            content = content
        )
    }
}

/**
 * Alias for backward compatibility — existing code uses [DiscoverEUTheme].
 */
@Composable
fun DiscoverEUTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    surfaceMode: SurfaceMode? = null,
    accentTheme: VoyagerAccentTheme = VoyagerAccentTheme.AUTUMN_SUNSET,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) = VoyagerTheme(
    darkTheme = darkTheme,
    pureBlack = pureBlack,
    surfaceMode = surfaceMode,
    accentTheme = accentTheme,
    dynamicColor = dynamicColor,
    content = content
)

// ──────────────────────────────────────────────────────────────
// Theme Extensions — convenient accessors
// ──────────────────────────────────────────────────────────────

/** Access spacing tokens: `MaterialTheme.spacing.md` */
val MaterialTheme.spacing: VoyagerSpacing
    @Composable
    @ReadOnlyComposable
    get() = LocalSpacing.current

/** Access motion tokens: `MaterialTheme.motion.standard` */
val MaterialTheme.motion: VoyagerMotion
    @Composable
    @ReadOnlyComposable
    get() = LocalMotion.current

/** Access VoyagerTokens design system palette: `MaterialTheme.voyagerPalette.bg.base` */
val MaterialTheme.voyagerPalette: VoyagerTokens.VoyagerPaletteScheme
    @Composable
    @ReadOnlyComposable
    get() = LocalVoyagerPalette.current
