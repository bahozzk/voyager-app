package com.bahoz.voyager.presentation.planner.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.PolylineDecoder
import com.bahoz.voyager.core.utils.StationNameFormatter
import com.bahoz.voyager.domain.models.Journey
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

internal const val MIN_ZOOM_INTERMEDIATE_STOPS = 8.5

internal fun updateIntermediateMarkersVisibility(mapView: MapView, markers: List<Marker>) {
    if (markers.isEmpty()) return
    val show = mapView.zoomLevelDouble >= MIN_ZOOM_INTERMEDIATE_STOPS
    if (markers.firstOrNull()?.isEnabled == show) return
    markers.forEach { marker ->
        marker.isEnabled = show
        marker.setVisible(show)
    }
    mapView.postInvalidate()
}

/**
 * Resolves polyline color based on train service type:
 * - High-Speed Rail (TGV, ICE, AVE, Eurostar, etc.) -> RED (#EF4444)
 * - Regional Rail (TER, RE, RB, IC, etc.) -> GREEN (#10B981)
 * - Suburban Rail (S-Bahn, RER, Metro, Tram, Commuter) -> BLUE (#3B82F6)
 * - Bus / Coach -> AMBER (#F59E0B)
 * - Walk -> Slate Gray
 */
internal fun resolveLegColor(
    mode: String,
    lineName: String?,
    defaultColor: Int = android.graphics.Color.rgb(255, 87, 34)
): Int {
    val upperMode = mode.uppercase(Locale.ROOT)
    val upperLine = (lineName ?: "").uppercase(Locale.ROOT)

    val isHighSpeed = upperMode == "HIGHSPEED_RAIL" ||
            upperMode == "HIGH_SPEED" ||
            listOf(
                "TGV", "ICE", "AVE", "EUROSTAR", "THALYS", "FRECCIAROSSA",
                "FRECCIARGENTO", "ITALO", "OUIGO", "ALVIA", "AVANT",
                "EUROMED", "RAILJET", "RJ", "RJX", "FLIXTRAIN", "NIGHTJET"
            ).any { upperLine.startsWith(it) || upperLine.contains(" $it") || upperLine.contains("$it ") }

    val isSuburban = upperMode == "SUBURBAN_RAIL" ||
            upperMode == "SUBURBAN" ||
            upperMode == "METRO" ||
            upperMode == "SUBWAY" ||
            upperMode == "TRAM" ||
            listOf("S-BAHN", "S ", "RER", "TRANSILIEN", "CERCANIAS", "RODALIES", "U-BAHN").any {
                upperLine.startsWith(it) || upperLine.contains(" $it") || upperLine.contains("$it ")
            }

    val isRegional = upperMode == "REGIONAL_RAIL" ||
            upperMode == "REGIONAL" ||
            upperMode == "LONG_DISTANCE" ||
            upperMode == "RAIL" ||
            upperMode == "TRAIN" ||
            listOf("TER", "RE", "RB", "REGIOJET", "IC", "INTERCITY", "EC", "EUROCITY", "IR", "REX").any {
                upperLine.startsWith(it) || upperLine.contains(" $it") || upperLine.contains("$it ")
            }

    return when {
        isHighSpeed -> defaultColor
        isSuburban -> android.graphics.Color.rgb(59, 130, 246) // Electric Blue
        isRegional -> android.graphics.Color.rgb(16, 185, 129) // Emerald Green #10B981
        upperMode == "WALK" -> android.graphics.Color.argb(160, 148, 163, 184)
        upperMode == "BUS" || upperMode == "COACH" -> android.graphics.Color.rgb(16, 185, 129) // Emerald Green #10B981
        else -> defaultColor
    }
}

/**
 * Helper to generate modern chic dot markers for stations.
 */
internal fun createChicDotMarker(
    context: Context,
    coreColor: Int,
    outerGlowColor: Int,
    borderColor: Int = android.graphics.Color.WHITE,
    innerDotColor: Int = android.graphics.Color.WHITE,
    sizeDp: Int = 18,
    hasInnerDot: Boolean = true
): Drawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(8)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val center = sizePx / 2f
    val radius = (sizePx / 2f) - (2f * density)

    // 1. Outer glow halo
    if (outerGlowColor != android.graphics.Color.TRANSPARENT) {
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerGlowColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(center, center, radius + (2f * density), glowPaint)
    }

    // 2. Crisp border ring
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius, borderPaint)

    // 3. Core vibrant/dark color dot
    val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = coreColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius - (2.5f * density), corePaint)

    // 4. Subtle inner center dot
    if (hasInnerDot && innerDotColor != android.graphics.Color.TRANSPARENT) {
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = innerDotColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(center, center, (radius - (2.5f * density)) * 0.35f, innerPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}
