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
    val loopProgress by infiniteTransition.animateFloat(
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

                onDrawBehind {
                    val timeSeconds = loopProgress * 15f

                    // 1. Draw Sky Gradient
                    drawRect(brush = skyGradient)

                    // 2. Draw Sun / Horizon Glow
                    drawRect(brush = sunsetGlow)

                    // 3. Draw Stars & Rare Diagonal Shooting Star (Dark & OLED modes)
                    if (!isLight) {
                        for (star in stars) {
                            val phase = star.phase + timeSeconds * star.freq
                            val twinkle = 0.35f + 0.65f * sin(phase)
                            val starAlpha = (star.baseAlpha * twinkle).coerceIn(0.12f, 1.0f)
                            drawCircle(
                                color = Color.White.copy(alpha = starAlpha),
                                radius = star.radiusDp.dp.toPx(),
                                center = Offset(star.xRatio * width, star.yDp.dp.toPx())
                            )
                        }

                        // Diagonal Shooting Star (2.0s to 3.0s every 15s)
                        val shootStart = 2.0f
                        val shootDuration = 1.0f
                        if (timeSeconds in shootStart..(shootStart + shootDuration)) {
                            val shootProg = (timeSeconds - shootStart) / shootDuration
                            val sStartX = width * 0.82f
                            val sStartY = 24.dp.toPx()
                            val sEndX = width * 0.34f
                            val sEndY = 68.dp.toPx()

                            val curX = sStartX + (sEndX - sStartX) * shootProg
                            val curY = sStartY + (sEndY - sStartY) * shootProg

                            val trailLen = 30.dp.toPx()
                            val dx = sEndX - sStartX
                            val dy = sEndY - sStartY
                            val dLen = sqrt(dx * dx + dy * dy)
                            val tX = curX - (dx / dLen) * trailLen
                            val tY = curY - (dy / dLen) * trailLen

                            val sAlpha = when {
                                shootProg < 0.2f -> shootProg / 0.2f
                                shootProg > 0.7f -> (1f - shootProg) / 0.3f
                                else -> 1f
                            }.coerceIn(0f, 1f)

                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0x99FFB366).copy(alpha = sAlpha * 0.5f),
                                        Color.White.copy(alpha = sAlpha)
                                    ),
                                    start = Offset(tX, tY),
                                    end = Offset(curX, curY)
                                ),
                                start = Offset(tX, tY),
                                end = Offset(curX, curY),
                                strokeWidth = 1.4.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = sAlpha),
                                radius = 1.6.dp.toPx(),
                                center = Offset(curX, curY)
                            )
                        }
                    }

                    // 4. Draw Layer 1 — Distant High Alps
                    drawPath(path = mtnPath1, color = mountain1Color)

                    // Snow Ridge Highlights on Alps
                    drawPath(
                        path = snowHighlightPath,
                        color = snowRidgeColor,
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // 5. Draw Valley Mist Layer
                    drawRect(brush = mistGradient)

                    // 6. Draw Layer 2 — Midground Foothills
                    drawPath(path = mtnPath2, color = mountain2Color)

                    // 7. Draw Stone Arch Viaduct Body & Parabolic Cutouts
                    drawPath(path = viaductBodyPath, color = viaductColor)
                    drawPath(path = archCutoutsPath, color = mountain2Color)

                    // Viaduct Deck hairline rail line running between the two tunnel portals
                    drawLine(
                        color = viaductDeckHairline,
                        start = Offset(cliffLeftX, viaductDeckY),
                        end = Offset(cliffRightX, viaductDeckY),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Catenary Masts and Wire across the open bridge span
                    var mastX = viaductSpanStart + 6.dp.toPx()
                    while (mastX <= viaductSpanEnd - 6.dp.toPx()) {
                        drawLine(
                            color = catenaryColor,
                            start = Offset(mastX, viaductDeckY),
                            end = Offset(mastX, viaductDeckY - catenaryHeight),
                            strokeWidth = 0.8.dp.toPx()
                        )
                        drawLine(
                            color = catenaryColor,
                            start = Offset(mastX, viaductDeckY - catenaryHeight),
                            end = Offset(mastX + 3.dp.toPx(), viaductDeckY - catenaryHeight),
                            strokeWidth = 0.8.dp.toPx()
                        )
                        mastX += catenaryMastSpacing
                    }
                    drawLine(
                        color = catenaryColor,
                        start = Offset(cliffLeftX, catenaryWireY),
                        end = Offset(cliffRightX, catenaryWireY),
                        strokeWidth = 0.6.dp.toPx()
                    )

                    // 8. Draw Tunnel Interior Cavities (Dark openings carved into mountain behind the train)
                    drawPath(path = leftTunnelInterior, color = tunnelDarkInterior)
                    drawPath(path = rightTunnelInterior, color = tunnelDarkInterior)

                    // 9. Detailed 2D Train Animation (Emerging from Left Tunnel -> Entering Right Tunnel)
                    clipRect(
                        left = cliffLeftX - 6.dp.toPx(),
                        top = 0f,
                        right = cliffRightX + 6.dp.toPx(),
                        bottom = height
                    ) {
                        val crossingDuration = 10.5f
                        if (timeSeconds < crossingDuration) {
                            val trainProgress = timeSeconds / crossingDuration
                            val coachW = 17.5.dp.toPx()
                            val coachH = 5.2.dp.toPx()
                            val coachCorner = CornerRadius(1.2.dp.toPx())
                            val couplerW = 1.4.dp.toPx()
                            val coachCount = 5
                            val locoW = 19.dp.toPx()
                            val totalTrainW = coachCount * coachW + (coachCount - 1) * couplerW + couplerW + locoW

                            // Train emerges from left tunnel and enters right tunnel
                            val trainStartX = cliffLeftX - totalTrainW - 8.dp.toPx()
                            val trainEndX = cliffRightX + 8.dp.toPx()
                            val trainTailX = trainStartX + (trainEndX - trainStartX) * trainProgress
                        val trainTopY = viaductDeckY - coachH

                        // Warm Viaduct Deck Reflection Glow underneath moving coaches in dark modes
                        if (!isLight) {
                            val glowStartX = trainTailX.coerceAtLeast(viaductSpanStart)
                            val glowEndX = (trainTailX + totalTrainW).coerceAtMost(viaductSpanEnd)
                            if (glowEndX > glowStartX) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0x33FFB366),
                                            Color(0x33FFB366),
                                            Color.Transparent
                                        ),
                                        startX = glowStartX,
                                        endX = glowEndX
                                    ),
                                    topLeft = Offset(glowStartX, viaductDeckY - 0.5.dp.toPx()),
                                    size = Size(glowEndX - glowStartX, 3.5.dp.toPx())
                                )
                            }
                        }

                        // Five Coupled Passenger Coaches
                        for (c in 0 until coachCount) {
                            val cX = trainTailX + c * (coachW + couplerW)
                            // Coach body
                            drawRoundRect(
                                color = trainBodyColor,
                                topLeft = Offset(cX, trainTopY),
                                size = Size(coachW, coachH),
                                cornerRadius = coachCorner
                            )

                            if (isLight) {
                                // Orange speed accent stripe in Light mode
                                drawRect(
                                    color = trainStripeColor,
                                    topLeft = Offset(cX, trainTopY + coachH * 0.70f),
                                    size = Size(coachW, 1.0.dp.toPx())
                                )
                            }

                            // 4 Panoramic Windows per coach
                            val winCount = 4
                            val winW = 2.6.dp.toPx()
                            val winH = 2.0.dp.toPx()
                            val winSpacing = 1.2.dp.toPx()
                            val winCorner = CornerRadius(0.6.dp.toPx())
                            val winStartX = cX + 1.6.dp.toPx()
                            val winY = trainTopY + 1.5.dp.toPx()

                            for (w in 0 until winCount) {
                                val wx = winStartX + w * (winW + winSpacing)

                                if (!isLight) {
                                    // Outer Glow Bloom in dark modes
                                    drawRoundRect(
                                        color = windowGlowBloom,
                                        topLeft = Offset(wx - 0.8.dp.toPx(), winY - 0.6.dp.toPx()),
                                        size = Size(winW + 1.6.dp.toPx(), winH + 1.2.dp.toPx()),
                                        cornerRadius = CornerRadius(1.dp.toPx())
                                    )
                                }

                                // Window Core
                                drawRoundRect(
                                    color = windowGlowCore,
                                    topLeft = Offset(wx, winY),
                                    size = Size(winW, winH),
                                    cornerRadius = winCorner
                                )
                            }

                            // Coupler link between coaches
                            if (c < coachCount - 1) {
                                drawRect(
                                    color = if (isLight) Color(0xFF64748B) else Color(0xFF0A0A0C),
                                    topLeft = Offset(cX + coachW, trainTopY + coachH * 0.60f),
                                    size = Size(couplerW, 1.4.dp.toPx())
                                )
                            }
                        }

                        // Tail Light at rear of first coach
                        drawCircle(
                            color = tailLightColor,
                            radius = 1.2.dp.toPx(),
                            center = Offset(trainTailX, trainTopY + coachH * 0.60f)
                        )

                        // Aerodynamic Locomotive (Leading Car)
                        val locoX = trainTailX + coachCount * (coachW + couplerW)
                        val locoNoseX = locoX + locoW
                        val locoPath = Path().apply {
                            moveTo(locoX, viaductDeckY)
                            lineTo(locoX, trainTopY)
                            lineTo(locoX + locoW * 0.65f, trainTopY)
                            quadraticTo(locoX + locoW * 0.90f, trainTopY + coachH * 0.35f, locoNoseX, viaductDeckY)
                            close()
                        }
                        drawPath(path = locoPath, color = trainBodyColor)

                        if (isLight) {
                            drawLine(
                                color = trainStripeColor,
                                start = Offset(locoX, trainTopY + coachH * 0.70f),
                                end = Offset(locoX + locoW * 0.75f, trainTopY + coachH * 0.70f),
                                strokeWidth = 1.0.dp.toPx()
                            )
                        }

                        // Locomotive Cab Window
                        drawRoundRect(
                            color = windowGlowCore.copy(alpha = 0.90f),
                            topLeft = Offset(locoX + locoW * 0.40f, trainTopY + 1.3.dp.toPx()),
                            size = Size(3.6.dp.toPx(), 2.0.dp.toPx()),
                            cornerRadius = CornerRadius(0.6.dp.toPx())
                        )

                        // Pantograph arm on locomotive roof
                        val pantoBaseX = locoX + locoW * 0.32f
                        val pantoTipX = locoX + locoW * 0.42f
                        drawLine(
                            color = if (isLight) Color(0x66000000) else Color(0x66FFFFFF),
                            start = Offset(pantoBaseX, trainTopY),
                            end = Offset(pantoTipX, catenaryWireY),
                            strokeWidth = 0.7.dp.toPx()
                        )

                        // Locomotive Headlight & Conical Light Beam
                        val headlightY = viaductDeckY - 2.2.dp.toPx()
                        val beamLength = 48.dp.toPx()

                        val beamPath = Path().apply {
                            moveTo(locoNoseX, headlightY)
                            lineTo(locoNoseX + beamLength, headlightY - 5.5.dp.toPx())
                            lineTo(locoNoseX + beamLength, headlightY + 6.5.dp.toPx())
                            close()
                        }
                        drawPath(
                            path = beamPath,
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    headlightWarmColor,
                                    headlightWarmColor.copy(alpha = headlightWarmColor.alpha * 0.4f),
                                    Color.Transparent
                                ),
                                startX = locoNoseX,
                                endX = locoNoseX + beamLength
                            )
                        )

                        // Headlight Bulb
                        drawCircle(
                            color = Color.White,
                            radius = 1.6.dp.toPx(),
                            center = Offset(locoNoseX, headlightY)
                        )
                        drawCircle(
                            color = Color(0xFFFFB366).copy(alpha = 0.5f),
                            radius = 3.2.dp.toPx(),
                            center = Offset(locoNoseX, headlightY)
                        )

                        // Occasional Pantograph Spark Flash
                        val isSpark = (trainProgress in 0.28f..0.294f) || (trainProgress in 0.56f..0.574f)
                        if (isSpark) {
                            drawCircle(
                                color = catenarySparkColor,
                                radius = 2.4.dp.toPx(),
                                center = Offset(pantoTipX, catenaryWireY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 1.2.dp.toPx(),
                                center = Offset(pantoTipX, catenaryWireY)
                            )
                        }
                        }
                    }

                    // 10. Draw Left & Right Mountain Cliffs (Conceals train inside the mountain)
                    drawPath(path = leftCliffFace, color = cliffRockColor)
                    drawPath(path = rightCliffFace, color = cliffRockColor)

                    // Solid Stone Abutment Piers anchoring the bridge into the cliffs
                    drawPath(path = leftAbutmentPath, color = viaductColor)
                    drawPath(path = rightAbutmentPath, color = viaductColor)

                    // Architectural Stone Portal Cornices crowning the tunnel entrances
                    drawPath(path = leftPortalCornice, color = viaductColor)
                    drawPath(path = rightPortalCornice, color = viaductColor)

                    // 11. Draw Layer 3 — Foreground Pine-Crested Slopes
                    drawPath(path = mtnPath3, color = mountain3Color)
                    drawPath(path = pineTreesPath, color = pineColor)

                    // 12. Seamless Bottom Fade Mask to baseBgColor
                    // Feathers seamlessly into baseBgColor from 175dp to 265dp
                    drawRect(
                        brush = bottomFadeMask,
                        topLeft = Offset(0f, fadeStartY),
                        size = Size(width, fadeEndY - fadeStartY)
                    )
                    // 100% solid baseBgColor from 265dp to 360dp (eliminating any seam or cutoff line)
                    drawRect(
                        color = baseBgColor,
                        topLeft = Offset(0f, fadeEndY),
                        size = Size(width, height - fadeEndY)
                    )
                }
            }
    )
}
