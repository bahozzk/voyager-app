package com.bahoz.voyager.presentation.planner.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bahoz.voyager.R
import com.bahoz.voyager.core.theme.LocalVoyagerColors
import com.bahoz.voyager.core.theme.VoyagerTokens
import com.bahoz.voyager.core.utils.*
import com.bahoz.voyager.domain.models.*
import com.bahoz.voyager.presentation.components.OperatorLogoChip
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private enum class MapFilterMode { ALL, TRAIN, BUS }
private data class MapStopNode(val id: Int, var majorOrder: Int = 0, val cityName: String, val stationSubtitle: String?, val rawName: String, val point: GeoPoint, var isHome: Boolean = false, var isMajor: Boolean = false, var isBusOnly: Boolean = true, var arrivalDt: LocalDateTime? = null, var departureDt: LocalDateTime? = null, var primaryJourney: Journey? = null, var primaryLeg: Leg? = null)
private data class MapSegment(val index: Int, val journey: Journey, val leg: Leg, val points: List<GeoPoint>, val isBus: Boolean, val fromStopId: Int, val toStopId: Int, val distanceKm: Double)
private data class MapSubStop(val name: String, val point: GeoPoint, val isBus: Boolean, val segIndex: Int)
private data class MapGraph(val stops: List<MapStopNode>, val majorStops: List<MapStopNode>, val segments: List<MapSegment>, val subStops: List<MapSubStop>, val allPoints: List<GeoPoint>)

private val BUS_COLOR_INT = android.graphics.Color.rgb(16, 185, 129)
private val BUS_COMPOSE_COLOR = Color(0xFF10B981)
private val TRANSFER_BORDER_INT = android.graphics.Color.rgb(226, 232, 240)
private val DARK_CORE_INT = android.graphics.Color.rgb(18, 18, 22)

@Composable
fun GlobalTripsMapContent(trips: List<Trip>, modifier: Modifier = Modifier, onOpenJourney: ((Journey) -> Unit)? = null) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = VoyagerTokens.Palette
    val accentPrimary = LocalVoyagerColors.current.accentPrimary
    val accentArgb = android.graphics.Color.rgb((accentPrimary.red * 255).toInt(), (accentPrimary.green * 255).toInt(), (accentPrimary.blue * 255).toInt())
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isOled = isDark && palette.bg.base == Color(0xFF000000)
    val orderedJourneys = remember(trips) { trips.flatMap { it.chronologicalJourneys() } }
    val graph = remember(orderedJourneys) { buildMapGraph(orderedJourneys) }
    var filterMode by remember { mutableStateOf(MapFilterMode.ALL) }
    val selectedStopState = remember { mutableStateOf<Int?>(null) }
    val selectedSegState = remember { mutableStateOf<Int?>(null) }
    var zoomTier by remember { mutableIntStateOf(0) }
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    val iconCache = remember(accentArgb, density) { HashMap<String, Drawable>() }
    val stopCountries = remember { mutableStateMapOf<Int, String>() }

    LaunchedEffect(graph.stops) {
        graph.stops.forEach { resolveCountryIsoOffline(it.rawName)?.let { iso -> stopCountries[it.id] = iso } }
        graph.stops.forEach { if (!stopCountries.containsKey(it.id)) resolveCountryIsoAsync(context, it.rawName, it.point.latitude, it.point.longitude)?.let { iso -> stopCountries[it.id] = iso } }
    }
    val visibleSegments = remember(graph.segments, filterMode) {
        when (filterMode) { MapFilterMode.ALL -> graph.segments; MapFilterMode.TRAIN -> graph.segments.filter { !it.isBus }; MapFilterMode.BUS -> graph.segments.filter { it.isBus } }
    }
    val visibleDistanceKm = remember(visibleSegments) { visibleSegments.sumOf { it.distanceKm }.roundToInt() }
    val visibleStopIds = remember(visibleSegments) { visibleSegments.flatMap { listOf(it.fromStopId, it.toStopId) }.toSet() }
    val visibleMajorStops = remember(graph.majorStops, visibleStopIds) { graph.majorStops.filter { it.id in visibleStopIds } }

    fun applyMapTheme(mv: MapView) {
        if (mv.tileProvider.tileSource != TileSourceFactory.MAPNIK) mv.setTileSource(TileSourceFactory.MAPNIK)
        if (isDark) {
            val m = ColorMatrix(floatArrayOf(-1f,0f,0f,0f,255f, 0f,-1f,0f,0f,255f, 0f,0f,-1f,0f,255f, 0f,0f,0f,1f,0f))
            m.postConcat(ColorMatrix(floatArrayOf(-0.574f,1.430f,0.144f,0f,0f, 0.426f,0.430f,0.144f,0f,0f, 0.426f,1.430f,-0.856f,0f,0f, 0f,0f,0f,1f,0f)))
            m.postConcat(ColorMatrix().apply { setSaturation(if (isOled) 1.15f else 1.25f) })
            val sc = if (isOled) 0.80f else 0.86f
            m.postConcat(ColorMatrix(floatArrayOf(sc,0f,0f,0f,if(isOled)6f else 18f, 0f,sc,0f,0f,if(isOled)10f else 22f, 0f,0f,sc,0f,if(isOled)18f else 30f, 0f,0f,0f,1f,0f)))
            mv.overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(m))
        } else mv.overlayManager.tilesOverlay.setColorFilter(null)
    }

    fun getIcon(key: String, sizeDp: Float, borderColor: Int, glowColor: Int, filled: Boolean, label: String? = null): Drawable =
        iconCache.getOrPut(key) { buildTieredStopDrawable(context, density, sizeDp, borderColor, glowColor, filled, label) }

    fun syncOverlays(mapView: MapView, tier: Int, selStopId: Int?, selSegIdx: Int?, activeFilter: MapFilterMode) {
        val segs = when (activeFilter) {
            MapFilterMode.ALL -> graph.segments
            MapFilterMode.TRAIN -> graph.segments.filter { !it.isBus }
            MapFilterMode.BUS -> graph.segments.filter { it.isBus }
        }
        val activeStopSet = segs.flatMap { listOf(it.fromStopId, it.toStopId) }.toSet()
        val hasSel = selStopId != null || selSegIdx != null
        mapView.overlays.clear()
        mapView.overlays.add(MapEventsOverlay(object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean { selectedStopState.value = null; selectedSegState.value = null; return true }
            override fun longPressHelper(p: GeoPoint?) = false
        }))
        segs.forEach { seg ->
            if (seg.points.size < 2) return@forEach
            val base = if (seg.isBus) BUS_COLOR_INT else accentArgb
            val hi = !hasSel || selSegIdx == seg.index || (selStopId != null && (seg.fromStopId == selStopId || seg.toStopId == selStopId))
            if (hi) mapView.overlays.add(Polyline(mapView).apply {
                setPoints(seg.points)
                outlinePaint.color = android.graphics.Color.argb(95, android.graphics.Color.red(base), android.graphics.Color.green(base), android.graphics.Color.blue(base))
                outlinePaint.strokeWidth = if (hasSel) 24f else 18f; outlinePaint.strokeCap = Paint.Cap.ROUND; outlinePaint.strokeJoin = Paint.Join.ROUND; infoWindow = null
            })
            mapView.overlays.add(Polyline(mapView).apply {
                setPoints(seg.points)
                outlinePaint.color = android.graphics.Color.argb(if (hi) 255 else 68, android.graphics.Color.red(base), android.graphics.Color.green(base), android.graphics.Color.blue(base))
                outlinePaint.strokeWidth = if (hasSel && hi) 11f else 8.5f; outlinePaint.strokeCap = Paint.Cap.ROUND; outlinePaint.strokeJoin = Paint.Join.ROUND; infoWindow = null
                setOnClickListener { _, _, _ -> selectedStopState.value = null; selectedSegState.value = seg.index; true }
            })
        }
        if (tier >= 2) {
            val activeIds = segs.map { it.index }.toSet()
            graph.subStops.filter { it.segIndex in activeIds }.forEach { sub ->
                val c = if (sub.isBus) BUS_COLOR_INT else TRANSFER_BORDER_INT
                mapView.overlays.add(Marker(mapView).apply { position = sub.point; icon = getIcon("sub_$c", 9f, c, android.graphics.Color.TRANSPARENT, false); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER); infoWindow = null; setOnMarkerClickListener { _, _ -> true } })
            }
        }
        graph.stops.filter { !it.isMajor && it.id in activeStopSet }.forEach { node ->
            val isSel = node.id == selStopId
            val sz = when { isSel -> 19f; tier >= 2 -> 14f; tier == 1 -> 12f; else -> 10f }
            val glow = if (isSel) android.graphics.Color.argb(140, 226, 232, 240) else android.graphics.Color.TRANSPARENT
            mapView.overlays.add(Marker(mapView).apply { position = node.point; icon = getIcon("tr_${sz}_$isSel", sz, TRANSFER_BORDER_INT, glow, isSel); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER); infoWindow = null; setOnMarkerClickListener { _, _ -> selectedSegState.value = null; selectedStopState.value = node.id; true } })
        }
        graph.majorStops.filter { it.id in activeStopSet }.forEach { node ->
            val isSel = node.id == selStopId
            val ring = if (node.isBusOnly) BUS_COLOR_INT else accentArgb
            val baseSz = when { node.isHome && tier >= 2 -> 32f; node.isHome && tier == 1 -> 30f; node.isHome -> 28f; tier >= 2 -> 26f; tier == 1 -> 24f; else -> 20f }
            val sz = if (isSel) baseSz + 6f else baseSz
            val glow = android.graphics.Color.argb(if (isSel) 170 else 95, android.graphics.Color.red(ring), android.graphics.Color.green(ring), android.graphics.Color.blue(ring))
            val lbl = if (tier >= 1 && node.majorOrder > 0) node.majorOrder.toString() else null
            mapView.overlays.add(Marker(mapView).apply { position = node.point; icon = getIcon("maj_${ring}_${sz}_${isSel}_${lbl ?: ""}_${node.isHome}", sz, ring, glow, node.isHome || isSel, lbl); setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER); infoWindow = null; setOnMarkerClickListener { _, _ -> selectedSegState.value = null; selectedStopState.value = node.id; true } })
        }
        mapView.invalidate()
    }

    fun animateToBounds(mapView: MapView) {
        val pts = visibleSegments.flatMap { it.points }.ifEmpty { graph.allPoints }; if (pts.isEmpty()) return
        mapView.postDelayed({
            try {
                val minLa = pts.minOf { it.latitude }; val maxLa = pts.maxOf { it.latitude }
                val minLo = pts.minOf { it.longitude }; val maxLo = pts.maxOf { it.longitude }
                val dLa = (maxLa - minLa).let { if (it < 0.005) 0.05 else it * 0.22 }
                val dLo = (maxLo - minLo).let { if (it < 0.005) 0.05 else it * 0.22 }
                mapView.zoomToBoundingBox(BoundingBox(maxLa + dLa, maxLo + dLo, minLa - dLa, minLo - dLo), true, 120)
            } catch (_: Exception) {
                mapView.controller.setCenter(GeoPoint(pts.map { it.latitude }.average(), pts.map { it.longitude }.average()))
                mapView.controller.setZoom(5.5)
            }
        }, 180)
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) mapViewRef?.onResume() else if (e == Lifecycle.Event.ON_PAUSE) mapViewRef?.onPause() }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs); mapViewRef?.onDetach() }
    }

    val selectedStop = selectedStopState.value?.let { id -> graph.stops.firstOrNull { it.id == id } }
    val selectedSegment = selectedSegState.value?.let { idx -> graph.segments.firstOrNull { it.index == idx } }
    val hasSheet = selectedStop != null || selectedSegment != null
    val fabBottomPadding by animateDpAsState(if (hasSheet) 172.dp else 16.dp, label = "map_fab_offset")

    Box(modifier = modifier.fillMaxSize()) {
        if (graph.allPoints.isNotEmpty()) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK); setMultiTouchControls(true); isTilesScaledToDpi = true
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER); applyMapTheme(this)
                        controller.setCenter(GeoPoint(48.8566, 2.3522)); controller.setZoom(5.0)
                        addMapListener(object : MapListener {
                            override fun onScroll(event: ScrollEvent?) = false
                            override fun onZoom(event: ZoomEvent?): Boolean {
                                val z = event?.zoomLevel ?: zoomLevelDouble
                                val nt = when { z >= 8.5 -> 2; z >= 6.0 -> 1; else -> 0 }
                                if (nt != zoomTier) post { zoomTier = nt }
                                return false
                            }
                        })
                        syncOverlays(this, 0, selectedStopState.value, selectedSegState.value, filterMode)
                        addOnFirstLayoutListener { _, _, _, _, _ -> animateToBounds(this) }
                        mapViewRef = this
                    }
                },
                update = { mv -> applyMapTheme(mv); syncOverlays(mv, zoomTier, selectedStopState.value, selectedSegState.value, filterMode) },
                modifier = Modifier.fillMaxSize()
            )

            Surface(shape = RoundedCornerShape(20.dp), color = palette.bg.elevated.copy(0.94f), border = BorderStroke(1.dp, palette.border.subtle), modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp, start = 14.dp, end = 14.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), Arrangement.spacedBy(7.dp), Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Map, null, tint = palette.brand.c500, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (orderedJourneys.size == 1) stringResource(R.string.map_journeys_count_one) else stringResource(R.string.map_journeys_count_other, orderedJourneys.size), style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = palette.text.primary)
                        if (visibleDistanceKm > 0) Text(" · ~${formatDistanceKm(visibleDistanceKm)}", style = MaterialTheme.typography.labelMedium, color = palette.text.secondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MapFilterChip(stringResource(R.string.trip_map_filter_all), filterMode == MapFilterMode.ALL, null, palette.brand.c500) { filterMode = MapFilterMode.ALL; selectedSegState.value = null }
                        MapFilterChip(stringResource(R.string.trip_map_filter_train), filterMode == MapFilterMode.TRAIN, accentPrimary, accentPrimary) { filterMode = MapFilterMode.TRAIN; selectedSegState.value = null }
                        MapFilterChip(stringResource(R.string.trip_map_filter_bus), filterMode == MapFilterMode.BUS, BUS_COMPOSE_COLOR, BUS_COMPOSE_COLOR) { filterMode = MapFilterMode.BUS; selectedSegState.value = null }
                    }
                }
            }

            Column(Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = fabBottomPadding), Arrangement.spacedBy(8.dp), Alignment.End) {
                SmallFloatingActionButton({ mapViewRef?.let { animateToBounds(it) } }, shape = CircleShape, containerColor = palette.bg.elevated, contentColor = palette.brand.c500, elevation = FloatingActionButtonDefaults.elevation(3.dp)) { Icon(Icons.Outlined.MyLocation, null, Modifier.size(18.dp)) }
                SmallFloatingActionButton({ mapViewRef?.controller?.zoomIn() }, shape = CircleShape, containerColor = palette.bg.elevated, contentColor = palette.text.primary, elevation = FloatingActionButtonDefaults.elevation(3.dp)) { Icon(Icons.Outlined.Add, null, Modifier.size(18.dp)) }
                SmallFloatingActionButton({ mapViewRef?.controller?.zoomOut() }, shape = CircleShape, containerColor = palette.bg.elevated, contentColor = palette.text.primary, elevation = FloatingActionButtonDefaults.elevation(3.dp)) { Icon(Icons.Outlined.Remove, null, Modifier.size(18.dp)) }
            }

            AnimatedVisibility(visible = hasSheet, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(), modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 14.dp, vertical = 14.dp)) {
                when {
                    selectedStop != null -> {
                        val mIdx = visibleMajorStops.indexOfFirst { it.id == selectedStop.id }
                        MapStopBottomCard(
                            selectedStop, stopCountries[selectedStop.id], if (mIdx >= 0) "${mIdx + 1} / ${visibleMajorStops.size}" else stringResource(R.string.trip_map_transfer_label), visibleMajorStops.size > 1,
                            onPrev = { if (visibleMajorStops.isNotEmpty()) { val t = visibleMajorStops[if (mIdx <= 0) visibleMajorStops.lastIndex else mIdx - 1]; selectedStopState.value = t.id; mapViewRef?.let { it.controller.animateTo(t.point); if (it.zoomLevelDouble < 6.2) it.controller.setZoom(6.2) } } },
                            onNext = { if (visibleMajorStops.isNotEmpty()) { val t = visibleMajorStops[if (mIdx < 0 || mIdx >= visibleMajorStops.lastIndex) 0 else mIdx + 1]; selectedStopState.value = t.id; mapViewRef?.let { it.controller.animateTo(t.point); if (it.zoomLevelDouble < 6.2) it.controller.setZoom(6.2) } } },
                            onClose = { selectedStopState.value = null },
                            onOpenDetails = selectedStop.primaryJourney?.let { j -> onOpenJourney?.let { cb -> { cb(j) } } }
                        )
                    }
                    selectedSegment != null -> MapSegmentBottomCard(selectedSegment, { selectedSegState.value = null }, onOpenJourney?.let { cb -> { cb(selectedSegment.journey) } })
                }
            }
        } else {
            Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.ErrorOutline, null, Modifier.size(48.dp), MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.map_no_saved_journeys_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.map_no_saved_journeys_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MapFilterChip(label: String, selected: Boolean, dotColor: Color?, accent: Color, onClick: () -> Unit) {
    val palette = VoyagerTokens.Palette
    Row(
        Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(if (selected) accent.copy(0.18f) else palette.surface.sunken)
            .border(1.dp, if (selected) accent.copy(0.55f) else palette.border.subtle, RoundedCornerShape(VoyagerTokens.Radius.pill)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp),
        Arrangement.spacedBy(5.dp), Alignment.CenterVertically
    ) {
        if (dotColor != null) Box(Modifier.size(7.dp).clip(CircleShape).background(dotColor))
        Text(label, style = VoyagerTokens.Type.micro.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 11.sp), color = if (selected) palette.text.primary else palette.text.secondary)
    }
}

@Composable
private fun MapStopBottomCard(
    node: MapStopNode, countryIso: String?, positionText: String, canStep: Boolean,
    onPrev: () -> Unit, onNext: () -> Unit, onClose: () -> Unit, onOpenDetails: (() -> Unit)?
) {
    val palette = VoyagerTokens.Palette
    val df = remember { DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.getDefault()) }
    val brand = remember(node.primaryLeg) { node.primaryLeg?.let { extractOperatorBrand(it) } }
    val stayMins = remember(node.arrivalDt, node.departureDt) {
        val a = node.arrivalDt; val d = node.departureDt
        if (a != null && d != null && d.isAfter(a)) Duration.between(a, d).toMinutes() else null
    }
    Surface(shape = RoundedCornerShape(18.dp), color = palette.bg.elevated.copy(0.97f), border = BorderStroke(1.dp, palette.border.subtle), shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    if (!countryIso.isNullOrBlank()) Text(flagEmoji(countryIso), fontSize = 20.sp)
                    Column(Modifier.weight(1f)) {
                        Text(node.cityName, style = VoyagerTokens.Type.h3, color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        node.stationSubtitle?.let { Text(it, style = VoyagerTokens.Type.micro, color = palette.text.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.surface.sunken).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(positionText, style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp), color = palette.text.secondary)
                    }
                    IconButton(onClose, Modifier.size(32.dp)) { Icon(Icons.Outlined.Close, stringResource(R.string.trip_map_close), tint = palette.text.secondary, modifier = Modifier.size(18.dp)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                brand?.let { OperatorLogoChip(brand = it, height = 17.dp) }
                val line = listOfNotNull(node.arrivalDt?.format(df), node.departureDt?.format(df)).distinct().joinToString("  →  ")
                if (line.isNotBlank()) Text(line, style = VoyagerTokens.Type.micro, color = palette.text.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (stayMins != null && stayMins >= 60) {
                val stayText = if (stayMins >= 1440) { val d = ((stayMins + 720) / 1440).toInt().coerceAtLeast(1); if (d == 1) stringResource(R.string.trip_stay_days_one, d, node.cityName) else stringResource(R.string.trip_stay_days_other, d, node.cityName) } else stringResource(R.string.trip_stay_hours, (stayMins / 60).toInt(), node.cityName)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Outlined.Hotel, null, tint = palette.brand.c300, modifier = Modifier.size(13.dp))
                    Text(stayText, style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.SemiBold), color = palette.brand.c300)
                }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                if (canStep) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StepArrowButton(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.trip_map_prev_stop), onPrev)
                    StepArrowButton(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.trip_map_next_stop), onNext)
                } else Spacer(Modifier.width(1.dp))
                if (onOpenDetails != null) Box(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(palette.brand.c500).clickable(onClick = onOpenDetails).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text(stringResource(R.string.trip_map_view_details), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MapSegmentBottomCard(segment: MapSegment, onClose: () -> Unit, onOpenDetails: (() -> Unit)?) {
    val palette = VoyagerTokens.Palette
    val df = remember { DateTimeFormatter.ofPattern("d MMM · HH:mm", Locale.getDefault()) }
    val brand = remember(segment.leg) { extractOperatorBrand(segment.leg) }
    val fromCity = remember(segment.leg.from) { splitCityAndStation(segment.leg.from).first }
    val toCity = remember(segment.leg.to) { splitCityAndStation(segment.leg.to).first }
    val accent = if (segment.isBus) BUS_COMPOSE_COLOR else palette.brand.c500
    Surface(shape = RoundedCornerShape(18.dp), color = palette.bg.elevated.copy(0.97f), border = BorderStroke(1.dp, accent.copy(0.40f)), shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    if (brand != null) OperatorLogoChip(brand, 19.dp) else Icon(if (segment.isBus) Icons.Outlined.DirectionsBus else Icons.Outlined.Train, null, tint = accent, modifier = Modifier.size(18.dp))
                    Text("$fromCity → $toCity", style = VoyagerTokens.Type.h3, color = palette.text.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClose, Modifier.size(32.dp)) { Icon(Icons.Outlined.Close, stringResource(R.string.trip_map_close), tint = palette.text.secondary, modifier = Modifier.size(18.dp)) }
            }
            val km = if (segment.distanceKm >= 1.0) " · ~${formatDistanceKm(segment.distanceKm.roundToInt())}" else ""
            val ln = segment.leg.lineName?.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
            Text("${segment.leg.startTime.format(df)} → ${segment.leg.endTime.format(DateTimeFormatter.ofPattern("HH:mm"))}$km$ln", style = VoyagerTokens.Type.micro, color = palette.text.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (onOpenDetails != null) Row(Modifier.fillMaxWidth(), Arrangement.End) {
                Box(Modifier.clip(RoundedCornerShape(VoyagerTokens.Radius.pill)).background(accent).clickable(onClick = onOpenDetails).padding(horizontal = 14.dp, vertical = 7.dp)) {
                    Text(stringResource(R.string.trip_map_view_details), style = VoyagerTokens.Type.micro.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun StepArrowButton(icon: ImageVector, desc: String, onClick: () -> Unit) {
    val palette = VoyagerTokens.Palette
    Box(Modifier.size(34.dp).clip(CircleShape).background(palette.surface.sunken).border(1.dp, palette.border.subtle, CircleShape).clickable(onClick = onClick), Alignment.Center) {
        Icon(icon, desc, tint = palette.text.primary, modifier = Modifier.size(16.dp))
    }
}

private fun buildMapGraph(journeys: List<Journey>): MapGraph {
    val stops = mutableListOf<MapStopNode>()
    val segments = mutableListOf<MapSegment>()
    val subStops = mutableListOf<MapSubStop>()
    val allPoints = mutableListOf<GeoPoint>()
    var nextId = 0

    fun getOrCreateStop(rawName: String, lat: Double, lon: Double, isMajor: Boolean, isBus: Boolean, arrDt: LocalDateTime?, depDt: LocalDateTime?, journey: Journey, leg: Leg): Int {
        val ex = stops.firstOrNull { haversineKm(it.point.latitude, it.point.longitude, lat, lon) <= 15.0 }
        if (ex != null) {
            if (isMajor) ex.isMajor = true; if (!isBus) ex.isBusOnly = false
            if (arrDt != null && (ex.arrivalDt == null || arrDt.isBefore(ex.arrivalDt))) ex.arrivalDt = arrDt
            if (depDt != null && (ex.departureDt == null || depDt.isAfter(ex.departureDt))) ex.departureDt = depDt
            if (ex.primaryJourney == null || isMajor) { ex.primaryJourney = journey; ex.primaryLeg = leg }
            return ex.id
        }
        val (city, sub) = splitCityAndStation(rawName)
        return MapStopNode(nextId++, 0, city, sub, rawName, GeoPoint(lat, lon), false, isMajor, isBus, arrDt, depDt, journey, leg).also { stops.add(it) }.id
    }

    journeys.forEachIndexed { jIdx, journey ->
        val validLegs = journey.legs.filter { !it.mode.equals("WALK", true) && !it.mode.equals("FOOT", true) }.ifEmpty { journey.legs }
        val isBusJ = journey.transportType == TransitMode.BUS
        validLegs.forEachIndexed { lIdx, leg ->
            val legBus = isBusJ || leg.mode.contains("BUS", true) || leg.mode.contains("COACH", true)
            val fromOk = isValidCoord(leg.fromLat, leg.fromLon); val toOk = isValidCoord(leg.toLat, leg.toLon)
            val decoded = leg.points?.takeIf { it.isNotBlank() }?.let { runCatching { PolylineDecoder.decode(it, leg.polylinePrecision) }.getOrNull() }.orEmpty().filter { isValidCoord(it.latitude, it.longitude) }
            val pts = mutableListOf<GeoPoint>()
            if (decoded.isNotEmpty()) {
                if (fromOk && GeoPoint(leg.fromLat, leg.fromLon).distanceToAsDouble(decoded.first()) > 80.0) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                pts.addAll(decoded)
                if (toOk && GeoPoint(leg.toLat, leg.toLon).distanceToAsDouble(decoded.last()) > 80.0) pts.add(GeoPoint(leg.toLat, leg.toLon))
            } else {
                if (fromOk) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                leg.stops.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                if (toOk) pts.add(GeoPoint(leg.toLat, leg.toLon))
            }
            if (pts.isEmpty()) return@forEachIndexed
            val fPt = if (fromOk) GeoPoint(leg.fromLat, leg.fromLon) else pts.first()
            val tPt = if (toOk) GeoPoint(leg.toLat, leg.toLon) else pts.last()
            val fMaj = lIdx == 0; val tMaj = lIdx == validLegs.lastIndex
            val fId = getOrCreateStop(leg.from, fPt.latitude, fPt.longitude, fMaj, legBus, null, if (fMaj) journey.startDateTime() else leg.startTime, journey, leg)
            val tId = getOrCreateStop(leg.to, tPt.latitude, tPt.longitude, tMaj, legBus, if (tMaj) LocalDateTime.of(journey.arrivalDate(), journey.arrivalTime) else leg.endTime, null, journey, leg)
            if (jIdx == 0 && lIdx == 0) stops.firstOrNull { it.id == fId }?.isHome = true
            val segIdx = segments.size
            segments.add(MapSegment(segIdx, journey, leg, pts, legBus, fId, tId, legDistanceKm(leg))); allPoints.addAll(pts)
            val seen = HashSet<String>()
            leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
            leg.stops.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
        }
    }
    val majors = stops.filter { it.isMajor }.onEachIndexed { idx, n -> n.majorOrder = idx + 1 }
    return MapGraph(stops, majors, segments, subStops, allPoints)
}

private fun buildTieredStopDrawable(context: android.content.Context, density: Float, sizeDp: Float, borderColor: Int, glowColor: Int, filledCenter: Boolean, label: String?): Drawable {
    val px = (sizeDp * density).roundToInt().coerceAtLeast(16)
    val pad = (4f * density).roundToInt(); val total = px + pad * 2
    val bmp = Bitmap.createBitmap(total, total, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp); val cx = total / 2f; val cy = total / 2f; val r = px / 2f - density
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (glowColor != android.graphics.Color.TRANSPARENT) { p.style = Paint.Style.FILL; p.color = glowColor; c.drawCircle(cx, cy, r + pad * 0.75f, p) }
    p.style = Paint.Style.FILL; p.color = DARK_CORE_INT; c.drawCircle(cx, cy, r, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = (if (sizeDp >= 20f) 3.0f else 2.0f) * density; p.color = borderColor; c.drawCircle(cx, cy, r - p.strokeWidth * 0.35f, p)
    if (!label.isNullOrBlank()) {
        p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = (sizeDp * 0.44f) * density; p.textAlign = Paint.Align.CENTER
        val b = Rect(); p.getTextBounds(label, 0, label.length, b); c.drawText(label, cx, cy + b.height() / 2f - 0.5f * density, p)
    } else if (filledCenter) { p.style = Paint.Style.FILL; p.color = borderColor; c.drawCircle(cx, cy, r * 0.38f, p) }
    return BitmapDrawable(context.resources, bmp)
}

private fun buildMapGraph(journeys: List<Journey>): MapGraph {
    val stops = mutableListOf<MapStopNode>()
    val segments = mutableListOf<MapSegment>()
    val subStops = mutableListOf<MapSubStop>()
    val allPoints = mutableListOf<GeoPoint>()
    var nextId = 0

    fun getOrCreateStop(rawName: String, lat: Double, lon: Double, isMajor: Boolean, isBus: Boolean, arrDt: LocalDateTime?, depDt: LocalDateTime?, journey: Journey, leg: Leg): Int {
        val ex = stops.firstOrNull { haversineKm(it.point.latitude, it.point.longitude, lat, lon) <= 15.0 }
        if (ex != null) {
            if (isMajor) ex.isMajor = true; if (!isBus) ex.isBusOnly = false
            if (arrDt != null && (ex.arrivalDt == null || arrDt.isBefore(ex.arrivalDt))) ex.arrivalDt = arrDt
            if (depDt != null && (ex.departureDt == null || depDt.isAfter(ex.departureDt))) ex.departureDt = depDt
            if (ex.primaryJourney == null || isMajor) { ex.primaryJourney = journey; ex.primaryLeg = leg }
            return ex.id
        }
        val (city, sub) = splitCityAndStation(rawName)
        return MapStopNode(nextId++, 0, city, sub, rawName, GeoPoint(lat, lon), false, isMajor, isBus, arrDt, depDt, journey, leg).also { stops.add(it) }.id
    }

    journeys.forEachIndexed { jIdx, journey ->
        val validLegs = journey.legs.filter { !it.mode.equals("WALK", true) && !it.mode.equals("FOOT", true) }.ifEmpty { journey.legs }
        val isBusJ = journey.transportType == TransitMode.BUS
        validLegs.forEachIndexed { lIdx, leg ->
            val legBus = isBusJ || leg.mode.contains("BUS", true) || leg.mode.contains("COACH", true)
            val fromOk = isValidCoord(leg.fromLat, leg.fromLon); val toOk = isValidCoord(leg.toLat, leg.toLon)
            val decoded = leg.points?.takeIf { it.isNotBlank() }?.let { runCatching { PolylineDecoder.decode(it, leg.polylinePrecision) }.getOrNull() }.orEmpty().filter { isValidCoord(it.latitude, it.longitude) }
            val pts = mutableListOf<GeoPoint>()
            if (decoded.isNotEmpty()) {
                if (fromOk && GeoPoint(leg.fromLat, leg.fromLon).distanceToAsDouble(decoded.first()) > 80.0) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                pts.addAll(decoded)
                if (toOk && GeoPoint(leg.toLat, leg.toLon).distanceToAsDouble(decoded.last()) > 80.0) pts.add(GeoPoint(leg.toLat, leg.toLon))
            } else {
                if (fromOk) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                leg.stops.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                if (toOk) pts.add(GeoPoint(leg.toLat, leg.toLon))
            }
            if (pts.isEmpty()) return@forEachIndexed
            val fPt = if (fromOk) GeoPoint(leg.fromLat, leg.fromLon) else pts.first()
            val tPt = if (toOk) GeoPoint(leg.toLat, leg.toLon) else pts.last()
            val fMaj = lIdx == 0; val tMaj = lIdx == validLegs.lastIndex
            val fId = getOrCreateStop(leg.from, fPt.latitude, fPt.longitude, fMaj, legBus, null, if (fMaj) journey.startDateTime() else leg.startTime, journey, leg)
            val tId = getOrCreateStop(leg.to, tPt.latitude, tPt.longitude, tMaj, legBus, if (tMaj) LocalDateTime.of(journey.arrivalDate(), journey.arrivalTime) else leg.endTime, null, journey, leg)
            if (jIdx == 0 && lIdx == 0) stops.firstOrNull { it.id == fId }?.isHome = true
            val segIdx = segments.size
            segments.add(MapSegment(segIdx, journey, leg, pts, legBus, fId, tId, legDistanceKm(leg))); allPoints.addAll(pts)
            val seen = HashSet<String>()
            leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
            leg.stops.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
        }
    }
    val majors = stops.filter { it.isMajor }.onEachIndexed { idx, n -> n.majorOrder = idx + 1 }
    return MapGraph(stops, majors, segments, subStops, allPoints)
}

private fun buildTieredStopDrawable(context: android.content.Context, density: Float, sizeDp: Float, borderColor: Int, glowColor: Int, filledCenter: Boolean, label: String?): Drawable {
    val px = (sizeDp * density).roundToInt().coerceAtLeast(16)
    val pad = (4f * density).roundToInt(); val total = px + pad * 2
    val bmp = Bitmap.createBitmap(total, total, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp); val cx = total / 2f; val cy = total / 2f; val r = px / 2f - density
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (glowColor != android.graphics.Color.TRANSPARENT) { p.style = Paint.Style.FILL; p.color = glowColor; c.drawCircle(cx, cy, r + pad * 0.75f, p) }
    p.style = Paint.Style.FILL; p.color = DARK_CORE_INT; c.drawCircle(cx, cy, r, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = (if (sizeDp >= 20f) 3.0f else 2.0f) * density; p.color = borderColor; c.drawCircle(cx, cy, r - p.strokeWidth * 0.35f, p)
    if (!label.isNullOrBlank()) {
        p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = (sizeDp * 0.44f) * density; p.textAlign = Paint.Align.CENTER
        val b = Rect(); p.getTextBounds(label, 0, label.length, b); c.drawText(label, cx, cy + b.height() / 2f - 0.5f * density, p)
    } else if (filledCenter) { p.style = Paint.Style.FILL; p.color = borderColor; c.drawCircle(cx, cy, r * 0.38f, p) }
    return BitmapDrawable(context.resources, bmp)
}

private fun buildMapGraph(journeys: List<Journey>): MapGraph {
    val stops = mutableListOf<MapStopNode>()
    val segments = mutableListOf<MapSegment>()
    val subStops = mutableListOf<MapSubStop>()
    val allPoints = mutableListOf<GeoPoint>()
    var nextId = 0

    fun getOrCreateStop(rawName: String, lat: Double, lon: Double, isMajor: Boolean, isBus: Boolean, arrDt: LocalDateTime?, depDt: LocalDateTime?, journey: Journey, leg: Leg): Int {
        val ex = stops.firstOrNull { haversineKm(it.point.latitude, it.point.longitude, lat, lon) <= 15.0 }
        if (ex != null) {
            if (isMajor) ex.isMajor = true; if (!isBus) ex.isBusOnly = false
            if (arrDt != null && (ex.arrivalDt == null || arrDt.isBefore(ex.arrivalDt))) ex.arrivalDt = arrDt
            if (depDt != null && (ex.departureDt == null || depDt.isAfter(ex.departureDt))) ex.departureDt = depDt
            if (ex.primaryJourney == null || isMajor) { ex.primaryJourney = journey; ex.primaryLeg = leg }
            return ex.id
        }
        val (city, sub) = splitCityAndStation(rawName)
        return MapStopNode(nextId++, 0, city, sub, rawName, GeoPoint(lat, lon), false, isMajor, isBus, arrDt, depDt, journey, leg).also { stops.add(it) }.id
    }

    journeys.forEachIndexed { jIdx, journey ->
        val validLegs = journey.legs.filter { !it.mode.equals("WALK", true) && !it.mode.equals("FOOT", true) }.ifEmpty { journey.legs }
        val isBusJ = journey.transportType == TransitMode.BUS
        validLegs.forEachIndexed { lIdx, leg ->
            val legBus = isBusJ || leg.mode.contains("BUS", true) || leg.mode.contains("COACH", true)
            val fromOk = isValidCoord(leg.fromLat, leg.fromLon); val toOk = isValidCoord(leg.toLat, leg.toLon)
            val decoded = leg.points?.takeIf { it.isNotBlank() }?.let { runCatching { PolylineDecoder.decode(it, leg.polylinePrecision) }.getOrNull() }.orEmpty().filter { isValidCoord(it.latitude, it.longitude) }
            val pts = mutableListOf<GeoPoint>()
            if (decoded.isNotEmpty()) {
                if (fromOk && GeoPoint(leg.fromLat, leg.fromLon).distanceToAsDouble(decoded.first()) > 80.0) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                pts.addAll(decoded)
                if (toOk && GeoPoint(leg.toLat, leg.toLon).distanceToAsDouble(decoded.last()) > 80.0) pts.add(GeoPoint(leg.toLat, leg.toLon))
            } else {
                if (fromOk) pts.add(GeoPoint(leg.fromLat, leg.fromLon))
                leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                leg.stops.forEach { if (isValidCoord(it.lat, it.lon)) pts.add(GeoPoint(it.lat, it.lon)) }
                if (toOk) pts.add(GeoPoint(leg.toLat, leg.toLon))
            }
            if (pts.isEmpty()) return@forEachIndexed
            val fPt = if (fromOk) GeoPoint(leg.fromLat, leg.fromLon) else pts.first()
            val tPt = if (toOk) GeoPoint(leg.toLat, leg.toLon) else pts.last()
            val fMaj = lIdx == 0; val tMaj = lIdx == validLegs.lastIndex
            val fId = getOrCreateStop(leg.from, fPt.latitude, fPt.longitude, fMaj, legBus, null, if (fMaj) journey.startDateTime() else leg.startTime, journey, leg)
            val tId = getOrCreateStop(leg.to, tPt.latitude, tPt.longitude, tMaj, legBus, if (tMaj) LocalDateTime.of(journey.arrivalDate(), journey.arrivalTime) else leg.endTime, null, journey, leg)
            if (jIdx == 0 && lIdx == 0) stops.firstOrNull { it.id == fId }?.isHome = true
            val segIdx = segments.size
            segments.add(MapSegment(segIdx, journey, leg, pts, legBus, fId, tId, legDistanceKm(leg))); allPoints.addAll(pts)
            val seen = HashSet<String>()
            leg.intermediateLocations.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
            leg.stops.forEach { if (isValidCoord(it.lat, it.lon) && seen.add("%.3f,%.3f".format(Locale.US, it.lat, it.lon))) subStops.add(MapSubStop(it.name, GeoPoint(it.lat, it.lon), legBus, segIdx)) }
        }
    }
    val majors = stops.filter { it.isMajor }.onEachIndexed { idx, n -> n.majorOrder = idx + 1 }
    return MapGraph(stops, majors, segments, subStops, allPoints)
}

private fun buildTieredStopDrawable(context: android.content.Context, density: Float, sizeDp: Float, borderColor: Int, glowColor: Int, filledCenter: Boolean, label: String?): Drawable {
    val px = (sizeDp * density).roundToInt().coerceAtLeast(16)
    val pad = (4f * density).roundToInt(); val total = px + pad * 2
    val bmp = Bitmap.createBitmap(total, total, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp); val cx = total / 2f; val cy = total / 2f; val r = px / 2f - density
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    if (glowColor != android.graphics.Color.TRANSPARENT) { p.style = Paint.Style.FILL; p.color = glowColor; c.drawCircle(cx, cy, r + pad * 0.75f, p) }
    p.style = Paint.Style.FILL; p.color = DARK_CORE_INT; c.drawCircle(cx, cy, r, p)
    p.style = Paint.Style.STROKE; p.strokeWidth = (if (sizeDp >= 20f) 3.0f else 2.0f) * density; p.color = borderColor; c.drawCircle(cx, cy, r - p.strokeWidth * 0.35f, p)
    if (!label.isNullOrBlank()) {
        p.style = Paint.Style.FILL; p.color = android.graphics.Color.WHITE; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        p.textSize = (sizeDp * 0.44f) * density; p.textAlign = Paint.Align.CENTER
        val b = Rect(); p.getTextBounds(label, 0, label.length, b); c.drawText(label, cx, cy + b.height() / 2f - 0.5f * density, p)
    } else if (filledCenter) { p.style = Paint.Style.FILL; p.color = borderColor; c.drawCircle(cx, cy, r * 0.38f, p) }
    return BitmapDrawable(context.resources, bmp)
}
