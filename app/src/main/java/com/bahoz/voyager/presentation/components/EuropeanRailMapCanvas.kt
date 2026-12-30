package com.bahoz.voyager.presentation.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerTokens
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic star configuration in the alpine night sky.
 */
private data class AlpineStar(
    val xRatio: Float,
    val yDp: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phase: Float,
    val freq: Float
)

/**
 * Alpine Twilight & Mountain Tunnel Viaduct Canvas
 *
 * A high-end atmospheric 2D vector landscape background featuring:
 * 1. Multi-stop sky gradient seamlessly adapting to Dark, OLED, and Light themes
 * 2. Horizon sun / afterglow bloom on the right-center horizon
 * 3. Twinkling starfield (~35 stars) & rare diagonal shooting star in dark modes
 * 4. Multi-layered organic mountain ridges with windward snow highlights & valley mist
 * 5. Classical stone arch railway viaduct anchored on both sides into natural rocky mountain cliffs
 * 6. Dual mountain tunnel portals where the train emerges realistically from the left tunnel
 *    and disappears into the right mountain tunnel (no floating / flying train in mid-air!)
 * 7. Detailed 2D Train animation with panoramic windows, conical headlight beam, and electric sparks
 * 8. Seamless bottom fade scrim feathering directly into [palette.bg.base] with zero cutoffs
 */
@Composable
fun EuropeanRailMapCanvas(
    modifier: Modifier = Modifier,
    fromCoords: Pair<Double, Double>? = null,
    toCoords: Pair<Double, Double>? = null,
    fromStationName: String? = null,
    toStationName: String? = null,
    isDarkTheme: Boolean = isSystemInDarkTheme()
) {
    AlpineNightTrainCanvas(modifier = modifier)
}

@Composable
fun AlpineNightTrainCanvas(
    modifier: Modifier = Modifier
) {
    val palette = VoyagerTokens.Palette
    val baseBgColor = palette.bg.base
    val isLight = baseBgColor == VoyagerTokens.LightPalette.bg.base || palette.text.primary == Color(0xFF111827)
    val isOled = baseBgColor == Color(0xFF000000)

    val infiniteTransition = rememberInfiniteTransition(label = "alpineNightLoop")
    val loopProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "timeProgress"
    )

    // Pre-seeded 35 deterministic stars (rendered in dark/OLED modes)
    val stars = remember {
        listOf(
            AlpineStar(0.06f, 18f, 1.2f, 0.75f, 0.2f, 2.3f),
            AlpineStar(0.12f, 42f, 0.8f, 0.60f, 1.1f, 1.8f),
            AlpineStar(0.18f, 24f, 1.4f, 0.85f, 2.5f, 3.1f),
            AlpineStar(0.24f, 65f, 0.9f, 0.50f, 0.7f, 1.5f),
            AlpineStar(0.28f, 32f, 1.6f, 0.90f, 3.4f, 2.7f),
            AlpineStar(0.33f, 85f, 0.7f, 0.45f, 1.9f, 1.9f),
            AlpineStar(0.39f, 20f, 1.1f, 0.70f, 4.2f, 3.4f),
            AlpineStar(0.43f, 54f, 1.5f, 0.80f, 0.5f, 2.1f),
            AlpineStar(0.48f, 38f, 0.8f, 0.55f, 2.8f, 1.7f),
            AlpineStar(0.53f, 72f, 1.3f, 0.75f, 5.1f, 2.9f),
            AlpineStar(0.58f, 28f, 1.0f, 0.65f, 1.4f, 2.4f),
            AlpineStar(0.62f, 92f, 0.7f, 0.40f, 3.7f, 1.6f),
            AlpineStar(0.67f, 45f, 1.7f, 0.95f, 0.9f, 3.0f),
            AlpineStar(0.71f, 16f, 0.9f, 0.60f, 4.6f, 2.2f),
            AlpineStar(0.76f, 60f, 1.2f, 0.70f, 2.1f, 2.6f),
            AlpineStar(0.81f, 34f, 1.5f, 0.85f, 5.8f, 1.8f),
            AlpineStar(0.85f, 78f, 0.8f, 0.50f, 1.7f, 2.5f),
            AlpineStar(0.89f, 22f, 1.3f, 0.75f, 3.3f, 3.2f),
            AlpineStar(0.94f, 50f, 1.0f, 0.65f, 0.3f, 2.0f),
            AlpineStar(0.09f, 75f, 0.7f, 0.45f, 4.0f, 1.7f),
            AlpineStar(0.15f, 98f, 1.1f, 0.60f, 2.2f, 2.8f),
            AlpineStar(0.22f, 12f, 0.9f, 0.55f, 5.4f, 2.1f),
            AlpineStar(0.36f, 48f, 1.3f, 0.80f, 1.6f, 3.3f),
            AlpineStar(0.46f, 15f, 1.8f, 0.95f, 3.9f, 2.5f),
            AlpineStar(0.51f, 88f, 0.8f, 0.50f, 0.8f, 1.9f),
            AlpineStar(0.64f, 22f, 1.2f, 0.70f, 4.7f, 2.7f),
            AlpineStar(0.74f, 82f, 0.7f, 0.45f, 2.9f, 1.5f),
            AlpineStar(0.79f, 105f, 1.0f, 0.60f, 5.2f, 2.3f),
            AlpineStar(0.87f, 62f, 1.4f, 0.85f, 1.2f, 3.1f),
            AlpineStar(0.92f, 95f, 0.9f, 0.55f, 3.6f, 2.0f),
            AlpineStar(0.04f, 55f, 1.1f, 0.65f, 0.6f, 2.4f),
            AlpineStar(0.26f, 108f, 0.7f, 0.40f, 4.4f, 1.6f),
            AlpineStar(0.55f, 58f, 1.2f, 0.75f, 2.6f, 2.9f),
            AlpineStar(0.70f, 38f, 1.5f, 0.85f, 5.0f, 2.2f),
            AlpineStar(0.96f, 19f, 0.8f, 0.50f, 1.8f, 1.8f)
        )
    }

    val voyagerColors = LocalVoyagerColors.current
    val accentStart = voyagerColors.gradientStart
    val accentMid = voyagerColors.gradientMid
    val accentGlow = voyagerColors.accentGlow

    // Color definitions with full theme fidelity (Charcoal & Graphite for Dark, Pure Pitch Black for OLED, Alpine Dawn for Light)
    val skyColorTop = when {
        isLight -> Color(0xFFF1F5F9)
        isOled -> Color(0xFF000000)
        else -> Color(0xFF060608)
    }
    val skyColorMid1 = when {
        isLight -> Color(0xFFE8EEF5)
        isOled -> Color(0xFF030305)
        else -> Color(0xFF0C0C10)
    }
    val skyColorMid2 = when {
        isLight -> accentMid.copy(alpha = 0.10f) // Subtle pastel dawn wash at horizon
        isOled -> accentStart.copy(alpha = 0.16f)
        else -> accentStart.copy(alpha = 0.22f) // Twilight sky wash matching active palette
    }

    val horizonGlowColor = when {
        isLight -> accentMid.copy(alpha = 0.14f)
        isOled -> accentMid
        else -> accentMid
    }
    val horizonGlowAlpha = if (isLight) 0.14f else if (isOled) 0.26f else 0.32f

    val mountain1Color = when {
        isLight -> Color(0xFFCBD5E1)
        isOled -> Color(0xFF050507)
        else -> Color(0xFF0D0D10)
    }
    val snowRidgeColor = when {
        isLight -> Color.White.copy(alpha = 0.70f)
        isOled -> Color.White.copy(alpha = 0.05f)
        else -> Color.White.copy(alpha = 0.07f)
    }
    val mountain2Color = when {
        isLight -> Color(0xFFE2E8F0)
        isOled -> Color(0xFF030304)
        else -> Color(0xFF08080A)
    }
    val mountain3Color = baseBgColor // Dynamically matches base background color (#0A0A0C in Dark, #000000 in OLED, #F8FAFC in Light)
    val pineColor = when {
        isLight -> Color(0xFFBAC5D4)
        isOled -> Color(0xFF020203)
        else -> Color(0xFF060608)
    }

    // Viaduct, Cliff & Tunnel Portal Colors (Neutral stone slate, zero blue)
    val viaductColor = when {
        isLight -> Color(0xFF94A3B8)
        isOled -> Color(0xFF040405)
        else -> Color(0xFF09090C)
    }
    val viaductDeckHairline = if (isLight) Color(0x33475569) else Color(0x24FFFFFF)
    val catenaryColor = if (isLight) Color(0x2E475569) else Color(0x1AFFFFFF)

    val cliffRockColor = when {
        isLight -> Color(0xFFA0B0C4)
        isOled -> Color(0xFF050507)
        else -> Color(0xFF0D0D10)
    }
    val tunnelDarkInterior = when {
        isLight -> Color(0xFF1E293B)
        isOled -> Color(0xFF000000)
        else -> Color(0xFF040405)
    }

    val trainBodyColor = when {
        isLight -> Color(0xFFFFFFFF)
        isOled -> Color(0xFF141416)
        else -> Color(0xFF18181C)
    }
    val trainStripeColor = voyagerColors.accentPrimary
    // Passenger windows keep warm golden-amber (#FFB366) in all themes for striking natural contrast!
    val windowGlowCore = if (isLight) Color(0xFF333338) else Color(0xFFFFB366)
    val windowGlowBloom = if (isLight) Color.Transparent else accentGlow.copy(alpha = 0.35f)
    val headlightWarmColor = if (isLight) Color(0x40FFA726) else Color(0x66FFD2A0)
    val tailLightColor = Color(0xFFEF4444)
    val catenarySparkColor = if (isLight) Color(0xFF0284C7) else Color(0xFF7DD3FC)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .drawWithCache {
                val width = size.width
                val height = size.height

                // 1. Sky Gradient transitioning into baseBgColor
                val skyGradient = Brush.verticalGradient(
                    0.00f to skyColorTop,
                    0.28f to skyColorMid1,
                    0.58f to skyColorMid2,
                    0.85f to baseBgColor,
                    1.00f to baseBgColor
                )

                // 2. Horizon Radial Glow Bloom
                val sunsetGlow = Brush.radialGradient(
                    colors = listOf(
                        horizonGlowColor.copy(alpha = horizonGlowAlpha),
                        horizonGlowColor.copy(alpha = horizonGlowAlpha * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(width * 0.74f, 146.dp.toPx()),
                    radius = 160.dp.toPx()
                )

                // 3. Valley Mist Gradient between Mountain 1 & 2
                val mistColor = if (isLight) Color(0xFFFFFFFF) else Color(0xFF8E8E93)
                val mistGradient = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        mistColor.copy(alpha = if (isLight) 0.35f else 0.07f),
                        mistColor.copy(alpha = if (isLight) 0.15f else 0.03f),
                        Color.Transparent
                    ),
                    startY = 130.dp.toPx(),
                    endY = 195.dp.toPx()
                )

                // 4. Layer 1 — Distant High Alps (Jagged majestic peaks)
                val mtnPath1 = Path().apply {
                    moveTo(0f, 136.dp.toPx())
                    lineTo(width * 0.08f, 126.dp.toPx())
                    lineTo(width * 0.14f, 114.dp.toPx()) // Peak 1
                    lineTo(width * 0.20f, 128.dp.toPx())
                    lineTo(width * 0.27f, 138.dp.toPx()) // Saddle
                    lineTo(width * 0.34f, 118.dp.toPx())
                    lineTo(width * 0.39f, 104.dp.toPx()) // Peak 2 (Sharp Horn)
                    lineTo(width * 0.45f, 126.dp.toPx())
                    lineTo(width * 0.52f, 144.dp.toPx()) // Central Valley Dip
                    lineTo(width * 0.62f, 122.dp.toPx())
                    lineTo(width * 0.70f, 108.dp.toPx())
                    lineTo(width * 0.75f, 96.dp.toPx())  // Peak 3 (Grand Massif)
                    lineTo(width * 0.82f, 115.dp.toPx())
                    lineTo(width * 0.90f, 124.dp.toPx())
                    lineTo(width, 134.dp.toPx())
                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                // Snow Ridge Highlights along Layer 1 peaks
                val snowHighlightPath = Path().apply {
                    moveTo(width * 0.14f, 114.dp.toPx())
                    lineTo(width * 0.17f, 126.dp.toPx())
                    moveTo(width * 0.39f, 104.dp.toPx())
                    cubicTo(
                        width * 0.41f, 114.dp.toPx(),
                        width * 0.43f, 120.dp.toPx(),
                        width * 0.45f, 128.dp.toPx()
                    )
                    moveTo(width * 0.75f, 96.dp.toPx())
                    cubicTo(
                        width * 0.77f, 106.dp.toPx(),
                        width * 0.80f, 114.dp.toPx(),
                        width * 0.82f, 122.dp.toPx()
                    )
                }

                // 5. Layer 2 — Midground Foothills
                val mtnPath2 = Path().apply {
                    moveTo(0f, 150.dp.toPx())
                    cubicTo(
                        width * 0.08f, 144.dp.toPx(),
                        width * 0.16f, 142.dp.toPx(),
                        width * 0.24f, 156.dp.toPx()
                    )
                    cubicTo(
                        width * 0.32f, 172.dp.toPx(),
                        width * 0.40f, 186.dp.toPx(),
                        width * 0.50f, 194.dp.toPx()
                    )
                    cubicTo(
                        width * 0.60f, 188.dp.toPx(),
                        width * 0.70f, 170.dp.toPx(),
                        width * 0.80f, 160.dp.toPx()
                    )
                    cubicTo(
                        width * 0.88f, 154.dp.toPx(),
                        width * 0.94f, 162.dp.toPx(),
                        width, 168.dp.toPx()
                    )
                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                // 6. Mountain Anchors, Tunnel Portals & Viaduct Architecture
                val viaductDeckY = 162.dp.toPx()
                val viaductDeckThick = 2.5.dp.toPx()
                val viaductDeckBottom = viaductDeckY + viaductDeckThick

                // Cliffs firmly anchor the bridge on the left and right
                val cliffLeftX = width * 0.12f
                val cliffRightX = width * 0.88f
                val viaductSpanStart = cliffLeftX
                val viaductSpanEnd = cliffRightX
                val viaductTotalSpan = viaductSpanEnd - viaductSpanStart
                val archCount = 6
                val archWidth = viaductTotalSpan / archCount
                val pierWidth = 5.5.dp.toPx()

                // Solid Viaduct Bridge Body spanning across the valley gorge
                val viaductBodyPath = Path().apply {
                    moveTo(viaductSpanStart, viaductDeckY)
                    lineTo(viaductSpanEnd, viaductDeckY)
                    lineTo(viaductSpanEnd, 198.dp.toPx())
                    lineTo(viaductSpanStart, 198.dp.toPx())
                    close()
                }

                // Parabolic Arch Cutouts underneath the deck
                val archCutoutsPath = Path().apply {
                    for (i in 0 until archCount) {
                        val archLeft = viaductSpanStart + i * archWidth + pierWidth / 2f
                        val archRight = viaductSpanStart + (i + 1) * archWidth - pierWidth / 2f
                        val archCenter = (archLeft + archRight) / 2f
                        val archBase = 196.dp.toPx()
                        val archPeak = viaductDeckBottom + 4.dp.toPx()

                        moveTo(archLeft, archBase)
                        lineTo(archLeft, viaductDeckBottom + 12.dp.toPx())
                        quadraticTo(archCenter, archPeak, archRight, viaductDeckBottom + 12.dp.toPx())
                        lineTo(archRight, archBase)
                        close()
                    }
                }

                // Dark Tunnel Cavern Interiors (Drawn behind the train inside the mountain)
                val leftTunnelInterior = Path().apply {
                    moveTo(cliffLeftX - 20.dp.toPx(), viaductDeckY)
                    lineTo(cliffLeftX - 20.dp.toPx(), viaductDeckY - 10.5.dp.toPx())
                    lineTo(cliffLeftX - 3.dp.toPx(), viaductDeckY - 10.5.dp.toPx())
                    quadraticTo(cliffLeftX, viaductDeckY - 10.5.dp.toPx(), cliffLeftX, viaductDeckY - 6.dp.toPx())
                    lineTo(cliffLeftX, viaductDeckY)
                    close()
                }
                val rightTunnelInterior = Path().apply {
                    moveTo(cliffRightX, viaductDeckY)
                    lineTo(cliffRightX, viaductDeckY - 6.dp.toPx())
                    quadraticTo(cliffRightX, viaductDeckY - 10.5.dp.toPx(), cliffRightX + 3.dp.toPx(), viaductDeckY - 10.5.dp.toPx())
                    lineTo(cliffRightX + 20.dp.toPx(), viaductDeckY - 10.5.dp.toPx())
                    lineTo(cliffRightX + 20.dp.toPx(), viaductDeckY)
                    close()
                }

                // Left Mountain Cliff face firmly anchoring the bridge into the mountainside (x <= cliffLeftX)
                val leftCliffFace = Path().apply {
                    moveTo(0f, 116.dp.toPx())
                    lineTo(width * 0.04f, 120.dp.toPx())
                    lineTo(width * 0.07f, 124.dp.toPx())
                    lineTo(cliffLeftX - 7.dp.toPx(), 128.dp.toPx())
                    lineTo(cliffLeftX, 131.dp.toPx()) // Portal headwall crown above tracks
                    lineTo(cliffLeftX, viaductDeckY - 9.8.dp.toPx()) // Overhang over tunnel entrance
                    lineTo(cliffLeftX - 6.dp.toPx(), viaductDeckY - 9.8.dp.toPx()) // Step back into mountain
                    lineTo(cliffLeftX - 6.dp.toPx(), viaductDeckY) // Inner rock face meets deck
                    lineTo(cliffLeftX, viaductDeckY) // Bridge deck anchor
                    lineTo(cliffLeftX, 210.dp.toPx()) // Vertical cliff plunge into gorge
                    lineTo(0f, 210.dp.toPx())
                    close()
                }

                // Right Mountain Cliff face firmly anchoring the bridge into the mountainside (x >= cliffRightX)
                val rightCliffFace = Path().apply {
                    moveTo(cliffRightX, 210.dp.toPx())
                    lineTo(cliffRightX, viaductDeckY) // Bridge deck anchor
                    lineTo(cliffRightX + 6.dp.toPx(), viaductDeckY) // Inner rock face meets deck
                    lineTo(cliffRightX + 6.dp.toPx(), viaductDeckY - 9.8.dp.toPx()) // Step back into mountain
                    lineTo(cliffRightX, viaductDeckY - 9.8.dp.toPx()) // Overhang over tunnel entrance
                    lineTo(cliffRightX, 131.dp.toPx()) // Portal headwall crown above tracks
                    lineTo(cliffRightX + 7.dp.toPx(), 128.dp.toPx())
                    lineTo(width * 0.93f, 124.dp.toPx())
                    lineTo(width * 0.96f, 120.dp.toPx())
                    lineTo(width, 116.dp.toPx())
                    lineTo(width, 210.dp.toPx())
                    close()
                }

                // Massive Stone Abutment Piers under the bridge anchor points
                val leftAbutmentPath = Path().apply {
                    moveTo(cliffLeftX - 5.dp.toPx(), viaductDeckY)
                    lineTo(cliffLeftX, viaductDeckY)
                    lineTo(cliffLeftX, 198.dp.toPx())
                    lineTo(cliffLeftX - 5.dp.toPx(), 198.dp.toPx())
                    close()
                }
                val rightAbutmentPath = Path().apply {
                    moveTo(cliffRightX, viaductDeckY)
                    lineTo(cliffRightX + 5.dp.toPx(), viaductDeckY)
                    lineTo(cliffRightX + 5.dp.toPx(), 198.dp.toPx())
                    lineTo(cliffRightX, 198.dp.toPx())
                    close()
                }

                // Architectural Stone Portal Cornices crowning the tunnel entrances
                val leftPortalCornice = Path().apply {
                    moveTo(cliffLeftX - 7.dp.toPx(), viaductDeckY - 11.2.dp.toPx())
                    lineTo(cliffLeftX + 0.5.dp.toPx(), viaductDeckY - 11.2.dp.toPx())
                    lineTo(cliffLeftX + 0.5.dp.toPx(), viaductDeckY - 9.8.dp.toPx())
                    lineTo(cliffLeftX - 7.dp.toPx(), viaductDeckY - 9.8.dp.toPx())
                    close()
                }
                val rightPortalCornice = Path().apply {
                    moveTo(cliffRightX - 0.5.dp.toPx(), viaductDeckY - 11.2.dp.toPx())
                    lineTo(cliffRightX + 7.dp.toPx(), viaductDeckY - 11.2.dp.toPx())
                    lineTo(cliffRightX + 7.dp.toPx(), viaductDeckY - 9.8.dp.toPx())
                    lineTo(cliffRightX - 0.5.dp.toPx(), viaductDeckY - 9.8.dp.toPx())
                    close()
                }

                // Catenary Masts along the Viaduct
                val catenaryMastSpacing = 36.dp.toPx()
                val catenaryHeight = 8.dp.toPx()
                val catenaryWireY = viaductDeckY - 7.dp.toPx()

                // 7. Layer 3 — Foreground Pine-Crested Slopes
                val mtnPath3 = Path().apply {
                    moveTo(0f, 192.dp.toPx())
                    cubicTo(
                        width * 0.10f, 198.dp.toPx(),
                        width * 0.22f, 218.dp.toPx(),
                        width * 0.36f, 246.dp.toPx()
                    )
                    cubicTo(
                        width * 0.44f, 258.dp.toPx(),
                        width * 0.56f, 260.dp.toPx(),
                        width * 0.66f, 248.dp.toPx()
                    )
                    cubicTo(
                        width * 0.76f, 230.dp.toPx(),
                        width * 0.88f, 210.dp.toPx(),
                        width, 198.dp.toPx()
                    )
                    lineTo(width, height)
                    lineTo(0f, height)
                    close()
                }

                // Foreground Pine Tree Silhouettes
                val pineTreesPath = Path().apply {
                    val leftPines = listOf(
                        Pair(0.02f, 193f) to Pair(4f, 6.5f),
                        Pair(0.05f, 195f) to Pair(3.5f, 5.5f),
                        Pair(0.08f, 198f) to Pair(4.5f, 7f),
                        Pair(0.12f, 203f) to Pair(3.5f, 6f),
                        Pair(0.16f, 210f) to Pair(4f, 6.5f),
                        Pair(0.20f, 218f) to Pair(3.5f, 5.5f),
                        Pair(0.24f, 227f) to Pair(4f, 6f)
                    )
                    for ((pos, sz) in leftPines) {
                        val px = width * pos.first
                        val py = pos.second.dp.toPx()
                        val tw = sz.first.dp.toPx()
                        val th = sz.second.dp.toPx()
                        moveTo(px, py - th)
                        lineTo(px + tw / 2f, py)
                        lineTo(px - tw / 2f, py)
                        close()
                    }
                    val rightPines = listOf(
                        Pair(0.76f, 230f) to Pair(3.5f, 5.5f),
                        Pair(0.80f, 222f) to Pair(4f, 6.5f),
                        Pair(0.84f, 215f) to Pair(3.5f, 6f),
                        Pair(0.88f, 208f) to Pair(4.5f, 7f),
                        Pair(0.92f, 203f) to Pair(3.5f, 5.5f),
                        Pair(0.96f, 199f) to Pair(4f, 6f)
                    )
                    for ((pos, sz) in rightPines) {
                        val px = width * pos.first
                        val py = pos.second.dp.toPx()
                        val tw = sz.first.dp.toPx()
                        val th = sz.second.dp.toPx()
                        moveTo(px, py - th)
                        lineTo(px + tw / 2f, py)
                        lineTo(px - tw / 2f, py)
                        close()
                    }
                }

                // 8. Seamless Bottom Fade Mask to baseBgColor
                val fadeStartY = 175.dp.toPx()
                val fadeEndY = 265.dp.toPx()
                val bottomFadeMask = Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.25f to baseBgColor.copy(alpha = 0.30f),
                    0.50f to baseBgColor.copy(alpha = 0.65f),
                    0.75f to baseBgColor.copy(alpha = 0.92f),
                    1.00f to baseBgColor,
                    startY = fadeStartY,
                    endY = fadeEndY
                )

                // 9. Precomputed Draw-Phase Data (Zero per-frame Path, Brush, or dp-to-px allocations)
                val starCount = stars.size
                val starX = FloatArray(starCount) { stars[it].xRatio * width }
                val starY = FloatArray(starCount) { stars[it].yDp.dp.toPx() }
                val starRadius = FloatArray(starCount) { stars[it].radiusDp.dp.toPx() }
                val starBaseAlpha = FloatArray(starCount) { stars[it].baseAlpha }
                val starPhase = FloatArray(starCount) { stars[it].phase }
                val starFreq = FloatArray(starCount) { stars[it].freq }

                val sStartX = width * 0.82f
                val sStartY = 24.dp.toPx()
                val sDx = width * 0.34f - sStartX
                val sDy = 68.dp.toPx() - sStartY
                val sLen = sqrt(sDx * sDx + sDy * sDy)
                val trailLen = 30.dp.toPx()
                val shootStartOffset = Offset(-(sDx / sLen) * trailLen, -(sDy / sLen) * trailLen)
                val shootStrokePx = 1.4.dp.toPx()
                val shootRadiusPx = 1.6.dp.toPx()
                val shootBrush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color(0x80FFB366), Color.White),
                    start = shootStartOffset,
                    end = Offset.Zero
                )

                val snowStroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                val deckHairlineStroke = 1.dp.toPx()
                val catenaryMastStroke = 0.8.dp.toPx()
                val catenaryWireStroke = 0.6.dp.toPx()
                val mastStartX = viaductSpanStart + 6.dp.toPx()
                val mastEndX = viaductSpanEnd - 6.dp.toPx()
                val mastTopY = viaductDeckY - catenaryHeight
                val mastArmLen = 3.dp.toPx()
                val clipLeft = cliffLeftX - 6.dp.toPx()
                val clipRight = cliffRightX + 6.dp.toPx()

                val coachCount = 5
                val coachW = 17.5.dp.toPx()
                val coachH = 5.2.dp.toPx()
                val coachSize = Size(coachW, coachH)
                val coachCorner = CornerRadius(1.2.dp.toPx())
                val couplerW = 1.4.dp.toPx()
                val couplerSize = Size(couplerW, 1.4.dp.toPx())
                val couplerColor = if (isLight) Color(0xFF64748B) else Color(0xFF0A0A0C)
                val coachStep = coachW + couplerW
                val locoW = 19.dp.toPx()
                val totalTrainW = coachCount * coachW + (coachCount - 1) * couplerW + couplerW + locoW
                val trainStartX = cliffLeftX - totalTrainW - 8.dp.toPx()
                val trainTravelDist = (cliffRightX + 8.dp.toPx()) - trainStartX
                val trainTopY = viaductDeckY - coachH
                val stripeY = trainTopY + coachH * 0.70f
                val stripeSize = Size(coachW, 1.0.dp.toPx())
                val couplerY = trainTopY + coachH * 0.60f
                val tailLightRadius = 1.2.dp.toPx()

                val glowTopY = viaductDeckY - 0.5.dp.toPx()
                val glowSize = Size(totalTrainW, 3.5.dp.toPx())
                val viaductGlowBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color(0x33FFB366), Color(0x33FFB366), Color.Transparent),
                    startX = 0f,
                    endX = totalTrainW
                )

                val winW = 2.6.dp.toPx()
                val winH = 2.0.dp.toPx()
                val winSize = Size(winW, winH)
                val winStep = winW + 1.2.dp.toPx()
                val winCorner = CornerRadius(0.6.dp.toPx())
                val winStartOffset = 1.6.dp.toPx()
                val winY = trainTopY + 1.5.dp.toPx()
                val winBloomPadX = 0.8.dp.toPx()
                val winBloomPadY = 0.6.dp.toPx()
                val winBloomSize = Size(winW + 1.6.dp.toPx(), winH + 1.2.dp.toPx())
                val winBloomCorner = CornerRadius(1.dp.toPx())

                val locoPath = Path().apply {
                    moveTo(0f, viaductDeckY)
                    lineTo(0f, trainTopY)
                    lineTo(locoW * 0.65f, trainTopY)
                    quadraticTo(locoW * 0.90f, trainTopY + coachH * 0.35f, locoW, viaductDeckY)
                    close()
                }
                val locoStripeStart = Offset(0f, stripeY)
                val locoStripeEnd = Offset(locoW * 0.75f, stripeY)
                val locoStrokePx = 1.0.dp.toPx()
                val locoCabOffset = Offset(locoW * 0.40f, trainTopY + 1.3.dp.toPx())
                val locoCabSize = Size(3.6.dp.toPx(), 2.0.dp.toPx())
                val locoCabColor = windowGlowCore.copy(alpha = 0.90f)
                val pantoBaseOffset = Offset(locoW * 0.32f, trainTopY)
                val pantoTipOffset = Offset(locoW * 0.42f, catenaryWireY)
                val pantoColor = if (isLight) Color(0x66000000) else Color(0x66FFFFFF)
                val pantoStrokePx = 0.7.dp.toPx()

                val headlightY = viaductDeckY - 2.2.dp.toPx()
                val beamLength = 48.dp.toPx()
                val beamPath = Path().apply {
                    moveTo(0f, headlightY)
                    lineTo(beamLength, headlightY - 5.5.dp.toPx())
                    lineTo(beamLength, headlightY + 6.5.dp.toPx())
                    close()
                }
                val beamBrush = Brush.horizontalGradient(
                    colors = listOf(headlightWarmColor, headlightWarmColor.copy(alpha = headlightWarmColor.alpha * 0.4f), Color.Transparent),
                    startX = 0f,
                    endX = beamLength
                )
                val headlightCenter = Offset(0f, headlightY)
                val headlightRadius = 1.6.dp.toPx()
                val headlightGlowRadius = 3.2.dp.toPx()
                val headlightGlowColor = Color(0xFFFFB366).copy(alpha = 0.5f)
                val sparkOuterRadius = 2.4.dp.toPx()
                val sparkInnerRadius = 1.2.dp.toPx()
                val fadeRectSize = Size(width, fadeEndY - fadeStartY)
                val solidBottomSize = Size(width, height - fadeEndY)

                onDrawBehind {
                    val timeSeconds = loopProgressState.value * 15f
                    drawRect(brush = skyGradient)
                    drawRect(brush = sunsetGlow)

                    if (!isLight) {
                        for (i in 0 until starCount) {
                            val twinkle = 0.35f + 0.65f * sin(starPhase[i] + timeSeconds * starFreq[i])
                            drawCircle(Color.White, starRadius[i], Offset(starX[i], starY[i]), (starBaseAlpha[i] * twinkle).coerceIn(0.12f, 1.0f))
                        }
                        if (timeSeconds in 2.0f..3.0f) {
                            val shootProg = timeSeconds - 2.0f
                            val sAlpha = when {
                                shootProg < 0.2f -> shootProg / 0.2f
                                shootProg > 0.7f -> (1f - shootProg) / 0.3f
                                else -> 1f
                            }.coerceIn(0f, 1f)
                            translate(left = sStartX + sDx * shootProg, top = sStartY + sDy * shootProg) {
                                drawLine(shootBrush, shootStartOffset, Offset.Zero, shootStrokePx, StrokeCap.Round, alpha = sAlpha)
                                drawCircle(Color.White, shootRadiusPx, Offset.Zero, alpha = sAlpha)
                            }
                        }
                    }

                    drawPath(mtnPath1, mountain1Color)
                    drawPath(snowHighlightPath, snowRidgeColor, style = snowStroke)
                    drawRect(brush = mistGradient)
                    drawPath(mtnPath2, mountain2Color)
                    drawPath(viaductBodyPath, viaductColor)
                    drawPath(archCutoutsPath, mountain2Color)
                    drawLine(viaductDeckHairline, Offset(cliffLeftX, viaductDeckY), Offset(cliffRightX, viaductDeckY), deckHairlineStroke)

                    var mastX = mastStartX
                    while (mastX <= mastEndX) {
                        drawLine(catenaryColor, Offset(mastX, viaductDeckY), Offset(mastX, mastTopY), catenaryMastStroke)
                        drawLine(catenaryColor, Offset(mastX, mastTopY), Offset(mastX + mastArmLen, mastTopY), catenaryMastStroke)
                        mastX += catenaryMastSpacing
                    }
                    drawLine(catenaryColor, Offset(cliffLeftX, catenaryWireY), Offset(cliffRightX, catenaryWireY), catenaryWireStroke)
                    drawPath(leftTunnelInterior, tunnelDarkInterior)
                    drawPath(rightTunnelInterior, tunnelDarkInterior)

                    clipRect(left = clipLeft, top = 0f, right = clipRight, bottom = height) {
                        val crossingDuration = 10.5f
                        if (timeSeconds < crossingDuration) {
                            val trainProgress = timeSeconds / crossingDuration
                            val trainTailX = trainStartX + trainTravelDist * trainProgress

                            if (!isLight) {
                                translate(left = trainTailX) {
                                    drawRect(viaductGlowBrush, Offset(0f, glowTopY), glowSize)
                                }
                            }
                            for (c in 0 until coachCount) {
                                val cX = trainTailX + c * coachStep
                                drawRoundRect(trainBodyColor, Offset(cX, trainTopY), coachSize, coachCorner)
                                if (isLight) drawRect(trainStripeColor, Offset(cX, stripeY), stripeSize)
                                val winStartX = cX + winStartOffset
                                for (w in 0 until 4) {
                                    val wx = winStartX + w * winStep
                                    if (!isLight) drawRoundRect(windowGlowBloom, Offset(wx - winBloomPadX, winY - winBloomPadY), winBloomSize, winBloomCorner)
                                    drawRoundRect(windowGlowCore, Offset(wx, winY), winSize, winCorner)
                                }
                                if (c < coachCount - 1) drawRect(couplerColor, Offset(cX + coachW, couplerY), couplerSize)
                            }
                            drawCircle(tailLightColor, tailLightRadius, Offset(trainTailX, couplerY))

                            val locoX = trainTailX + coachCount * coachStep
                            translate(left = locoX) {
                                drawPath(locoPath, trainBodyColor)
                                if (isLight) drawLine(trainStripeColor, locoStripeStart, locoStripeEnd, locoStrokePx)
                                drawRoundRect(locoCabColor, locoCabOffset, locoCabSize, winCorner)
                                drawLine(pantoColor, pantoBaseOffset, pantoTipOffset, pantoStrokePx)
                                translate(left = locoW) {
                                    drawPath(beamPath, beamBrush)
                                    drawCircle(Color.White, headlightRadius, headlightCenter)
                                    drawCircle(headlightGlowColor, headlightGlowRadius, headlightCenter)
                                }
                                if ((trainProgress in 0.28f..0.294f) || (trainProgress in 0.56f..0.574f)) {
                                    drawCircle(catenarySparkColor, sparkOuterRadius, pantoTipOffset)
                                    drawCircle(Color.White, sparkInnerRadius, pantoTipOffset)
                                }
                            }
                        }
                    }

                    drawPath(leftCliffFace, cliffRockColor)
                    drawPath(rightCliffFace, cliffRockColor)
                    drawPath(leftAbutmentPath, viaductColor)
                    drawPath(rightAbutmentPath, viaductColor)
                    drawPath(leftPortalCornice, viaductColor)
                    drawPath(rightPortalCornice, viaductColor)
                    drawPath(mtnPath3, mountain3Color)
                    drawPath(pineTreesPath, pineColor)
                    drawRect(bottomFadeMask, Offset(0f, fadeStartY), fadeRectSize)
                    drawRect(baseBgColor, Offset(0f, fadeEndY), solidBottomSize)
                }
            }
    )
}
