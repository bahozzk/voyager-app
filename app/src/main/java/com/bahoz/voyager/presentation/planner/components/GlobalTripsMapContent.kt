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
import androidx.compose.material.icons.outlined.Map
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
import com.bahoz.voyager.domain.models.Trip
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

@Composable
fun GlobalTripsMapContent(
    trips: List<Trip>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val allJourneys = remember(trips) { trips.flatMap { it.journeys } }

    // Build all railway points for all journeys across Europe
    val allLegsWithPoints = remember(allJourneys) {
        allJourneys.flatMap { journey ->
            journey.legs.mapIndexed { index, leg ->
                val startPoint = if (leg.fromLat != 0.0 && leg.fromLon != 0.0) GeoPoint(leg.fromLat, leg.fromLon) else null
                val endPoint = if (leg.toLat != 0.0 && leg.toLon != 0.0) GeoPoint(leg.toLat, leg.toLon) else null

                val decoded = leg.points?.let { PolylineDecoder.decode(it, leg.polylinePrecision) } ?: emptyList()

                val points = mutableListOf<GeoPoint>()
                if (decoded.isNotEmpty()) {
                    if (startPoint != null && (points.isEmpty() || points.first().distanceToAsDouble(startPoint) > 50.0)) {
                        points.add(startPoint)
                    }
                    points.addAll(decoded)
                    if (endPoint != null && (points.isEmpty() || points.last().distanceToAsDouble(endPoint) > 50.0)) {
                        points.add(endPoint)
                    }
                } else {
                    if (startPoint != null) points.add(startPoint)
                    leg.intermediateLocations.forEach { stop ->
                        if (stop.lat != 0.0 && stop.lon != 0.0) {
                            points.add(GeoPoint(stop.lat, stop.lon))
                        }
                    }
                    leg.stops.forEach { stop ->
                        if (stop.lat != 0.0 && stop.lon != 0.0 && !points.any { it.latitude == stop.lat && it.longitude == stop.lon }) {
                            points.add(GeoPoint(stop.lat, stop.lon))
                        }
                    }
                    if (endPoint != null && (points.isEmpty() || points.last() != endPoint)) {
                        points.add(endPoint)
                    }
                }
                Triple(leg, points, index == journey.legs.size - 1)
            }
        }
    }

    val allPoints = remember(allLegsWithPoints) {
        allLegsWithPoints.flatMap { it.second }
    }
    val hasCoordinates = remember(allPoints) { allPoints.isNotEmpty() }

    val palette = VoyagerTokens.Palette
    val voyagerColors = LocalVoyagerColors.current
    val accentPrimary = voyagerColors.accentPrimary
    val accentArgb = android.graphics.Color.rgb(
        (accentPrimary.red * 255).toInt(),
        (accentPrimary.green * 255).toInt(),
        (accentPrimary.blue * 255).toInt()
    )
    val accentGlowArgb = android.graphics.Color.argb(
        120,
        (accentPrimary.red * 255).toInt(),
        (accentPrimary.green * 255).toInt(),
        (accentPrimary.blue * 255).toInt()
    )
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOled = isDark && palette.bg.base == androidx.compose.ui.graphics.Color(0xFF000000)
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    val intermediateMarkers = remember { mutableListOf<Marker>() }

    fun applyMapTheme(mapView: MapView) {
        if (mapView.tileProvider.tileSource != TileSourceFactory.MAPNIK) {
            mapView.setTileSource(TileSourceFactory.MAPNIK)
        }
        if (isDark) {
            // Hue-preserving dark filter: invert + 180° hue rotation keeps blue seas and green forests
            // instead of turning them brown/purple or washing them out to flat grayscale.
            val matrix = ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val hueRotate180 = ColorMatrix(
                floatArrayOf(
                    -0.574f, 1.430f, 0.144f, 0f, 0f,
                    0.426f, 0.430f, 0.144f, 0f, 0f,
                    0.426f, 1.430f, -0.856f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            matrix.postConcat(hueRotate180)
            matrix.postConcat(ColorMatrix().apply { setSaturation(if (isOled) 1.15f else 1.25f) })

            val scale = if (isOled) 0.80f else 0.86f
            val shiftR = if (isOled) 6f else 18f
            val shiftG = if (isOled) 10f else 22f
            val shiftB = if (isOled) 18f else 30f
            matrix.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, shiftR,
                        0f, scale, 0f, 0f, shiftG,
                        0f, 0f, scale, 0f, shiftB,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            mapView.overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(matrix))
        } else {
            // Standard daylight OpenStreetMap with no color filter
            mapView.overlayManager.tilesOverlay.setColorFilter(null)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapViewRef?.onDetach()
        }
    }

    fun animateToBounds(mapView: MapView) {
        if (allPoints.isEmpty()) return
        mapView.postDelayed({
            try {
                val minLat = allPoints.minOf { it.latitude }
                val maxLat = allPoints.maxOf { it.latitude }
                val minLon = allPoints.minOf { it.longitude }
                val maxLon = allPoints.maxOf { it.longitude }

                val latDiff = maxLat - minLat
                val lonDiff = maxLon - minLon

                val latMargin = if (latDiff < 0.005) 0.05 else latDiff * 0.25
                val lonMargin = if (lonDiff < 0.005) 0.05 else lonDiff * 0.25

                val boundingBox = BoundingBox(
                    maxLat + latMargin,
                    maxLon + lonMargin,
                    minLat - latMargin,
                    minLon - lonMargin
                )
                mapView.zoomToBoundingBox(boundingBox, true, 140)
            } catch (_: Exception) {
                val centerLat = allPoints.map { it.latitude }.average()
                val centerLon = allPoints.map { it.longitude }.average()
                mapView.controller.setCenter(GeoPoint(centerLat, centerLon))
                mapView.controller.setZoom(6.0)
            }
            mapView.postDelayed({
                updateIntermediateMarkersVisibility(mapView, intermediateMarkers)
            }, 300)
        }, 200)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCoordinates) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        isTilesScaledToDpi = true
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        applyMapTheme(this)

                        // Center Europe initially
                        controller.setCenter(GeoPoint(48.8566, 2.3522)) // Paris / Central Europe
                        controller.setZoom(5.0)

                        intermediateMarkers.clear()

                        val departureDot = createChicDotMarker(
                            context = ctx,
                            coreColor = android.graphics.Color.rgb(18, 18, 20),
                            outerGlowColor = accentGlowArgb,
                            borderColor = accentArgb,
                            innerDotColor = accentArgb,
                            sizeDp = 22,
                            hasInnerDot = true
                        )
                        val transferDot = createChicDotMarker(
                            context = ctx,
                            coreColor = android.graphics.Color.rgb(18, 18, 20),
                            outerGlowColor = android.graphics.Color.argb(80, 148, 163, 184),
                            borderColor = android.graphics.Color.rgb(226, 232, 240),
                            innerDotColor = android.graphics.Color.rgb(226, 232, 240),
                            sizeDp = 18,
                            hasInnerDot = false
                        )
                        val arrivalDot = createChicDotMarker(
                            context = ctx,
                            coreColor = android.graphics.Color.rgb(18, 18, 20),
                            outerGlowColor = android.graphics.Color.argb(120, 16, 185, 129),
                            borderColor = android.graphics.Color.rgb(16, 185, 129),
                            innerDotColor = android.graphics.Color.rgb(16, 185, 129),
                            sizeDp = 22,
                            hasInnerDot = true
                        )
                        val intermediateDot = createChicDotMarker(
                            context = ctx,
                            coreColor = android.graphics.Color.rgb(24, 24, 27),
                            outerGlowColor = android.graphics.Color.TRANSPARENT,
                            borderColor = android.graphics.Color.rgb(148, 163, 184),
                            innerDotColor = android.graphics.Color.TRANSPARENT,
                            sizeDp = 11,
                            hasInnerDot = false
                        )

                        // Render each saved leg
                        allLegsWithPoints.forEach { (leg, points, isEnd) ->
                            if (points.isNotEmpty()) {
                                val legColor = resolveLegColor(leg.mode, leg.lineName ?: leg.headsign, accentArgb)

                                // 1. Outer Glow Polyline
                                val glowPolyline = Polyline(this).apply {
                                    setPoints(points)
                                    outlinePaint.color = android.graphics.Color.argb(
                                        85,
                                        android.graphics.Color.red(legColor),
                                        android.graphics.Color.green(legColor),
                                        android.graphics.Color.blue(legColor)
                                    )
                                    outlinePaint.strokeWidth = 18f
                                    outlinePaint.strokeCap = Paint.Cap.ROUND
                                    outlinePaint.strokeJoin = Paint.Join.ROUND
                                }
                                overlays.add(glowPolyline)

                                // 2. Crisp Core Polyline
                                val corePolyline = Polyline(this).apply {
                                    setPoints(points)
                                    outlinePaint.color = legColor
                                    outlinePaint.strokeWidth = 8.5f
                                    outlinePaint.strokeCap = Paint.Cap.ROUND
                                    outlinePaint.strokeJoin = Paint.Join.ROUND
                                }
                                overlays.add(corePolyline)
                            }

                            // Departure marker
                            if (leg.fromLat != 0.0 && leg.fromLon != 0.0) {
                                val startMarker = Marker(this).apply {
                                    position = GeoPoint(leg.fromLat, leg.fromLon)
                                    title = context.getString(R.string.map_marker_departure, StationNameFormatter.format(leg.from))
                                    icon = departureDot
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                }
                                overlays.add(startMarker)
                            }

                            // Intermediate sub-stop markers
                            val subStopsToDraw = mutableListOf<Pair<String, GeoPoint>>()
                            leg.intermediateLocations.forEach { stop ->
                                if (stop.lat != 0.0 && stop.lon != 0.0) {
                                    subStopsToDraw.add(stop.name to GeoPoint(stop.lat, stop.lon))
                                }
                            }
                            leg.stops.forEach { stop ->
                                if (stop.lat != 0.0 && stop.lon != 0.0 && subStopsToDraw.none { it.second.latitude == stop.lat && it.second.longitude == stop.lon }) {
                                    subStopsToDraw.add(stop.name to GeoPoint(stop.lat, stop.lon))
                                }
                            }

                            subStopsToDraw.forEach { (name, point) ->
                                val stopMarker = Marker(this).apply {
                                    position = point
                                    title = context.getString(R.string.map_marker_stop, StationNameFormatter.format(name))
                                    icon = intermediateDot
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                }
                                intermediateMarkers.add(stopMarker)
                                overlays.add(stopMarker)
                            }

                            // Arrival or transfer marker
                            if (leg.toLat != 0.0 && leg.toLon != 0.0) {
                                val endMarker = Marker(this).apply {
                                    position = GeoPoint(leg.toLat, leg.toLon)
                                    title = if (isEnd) {
                                        context.getString(R.string.map_marker_destination, StationNameFormatter.format(leg.to))
                                    } else {
                                        context.getString(R.string.map_marker_transfer, StationNameFormatter.format(leg.to))
                                    }
                                    icon = if (isEnd) arrivalDot else transferDot
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                }
                                overlays.add(endMarker)
                            }
                        }

                        addMapListener(object : MapListener {
                            override fun onScroll(event: ScrollEvent?): Boolean {
                                updateIntermediateMarkersVisibility(this@apply, intermediateMarkers)
                                return false
                            }

                            override fun onZoom(event: ZoomEvent?): Boolean {
                                updateIntermediateMarkersVisibility(this@apply, intermediateMarkers)
                                return false
                            }
                        })

                        updateIntermediateMarkersVisibility(this, intermediateMarkers)

                        addOnFirstLayoutListener { _, _, _, _, _ ->
                            animateToBounds(this)
                        }

                        mapViewRef = this
                    }
                },
                update = { mapView -> 
                    applyMapTheme(mapView)
                },
                modifier = Modifier.fillMaxSize()
            )

            // Minimalist Floating Controls Overlay
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                // Fit All Routes
                SmallFloatingActionButton(
                    onClick = { mapViewRef?.let { animateToBounds(it) } },
                    containerColor = palette.bg.elevated,
                    contentColor = palette.brand.c500,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                ) {
                    Icon(Icons.Outlined.MyLocation, contentDescription = "Fit All Trips", modifier = Modifier.size(18.dp))
                }

                // Zoom In
                SmallFloatingActionButton(
                    onClick = { mapViewRef?.controller?.zoomIn() },
                    containerColor = palette.bg.elevated,
                    contentColor = palette.text.primary,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Zoom In", modifier = Modifier.size(18.dp))
                }

                // Zoom Out
                SmallFloatingActionButton(
                    onClick = { mapViewRef?.controller?.zoomOut() },
                    containerColor = palette.bg.elevated,
                    contentColor = palette.text.primary,
                    shape = CircleShape,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp)
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(18.dp))
                }
            }

            // Top Summary Badge
            Surface(
                shape = CircleShape,
                color = palette.bg.elevated.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.border.subtle),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = null,
                        tint = palette.brand.c500,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.map_my_travel_map),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.text.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (allJourneys.size == 1) stringResource(R.string.map_journeys_count_one)
                               else stringResource(R.string.map_journeys_count_other, allJourneys.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.text.secondary
                    )
                }
            }
        } else {
            // Empty Map State
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.map_no_saved_journeys_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.map_no_saved_journeys_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

