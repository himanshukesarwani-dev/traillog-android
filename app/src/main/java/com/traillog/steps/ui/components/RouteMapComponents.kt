package com.traillog.steps.ui.components

import android.content.Context
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.GradientDrawable
import java.io.File
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.traillog.steps.data.RoutePoint
import com.traillog.steps.data.WalkSession
import com.traillog.steps.ui.theme.TrailPalette
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max

@Composable
fun RoutePathThumbnail(
    points: List<RoutePoint>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(TrailPalette.DayMapCanvas),
        contentAlignment = Alignment.Center
    ) {
        if (points.size < 2) {
            Text(
                text = if (points.size == 1) "Acquiring GPS path..." else "Step walk (no GPS fix)",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
        } else {
            val routeColor = TrailPalette.VermilionRoute
            val startColor = TrailPalette.ForestGreen
            val strokeRingColor = TrailPalette.StoneElevated
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 18.dp.toPx()
                val w = (size.width - pad * 2f).coerceAtLeast(1f)
                val h = (size.height - pad * 2f).coerceAtLeast(1f)

                val avgLatRad = Math.toRadians(points.map { it.lat }.average())
                val lonScale = cos(avgLatRad).coerceAtLeast(0.2)

                val xs = points.map { it.lng * lonScale }
                val ys = points.map { it.lat }
                val minX = xs.min()
                val maxX = xs.max()
                val minY = ys.min()
                val maxY = ys.max()

                val spanX = (maxX - minX).coerceAtLeast(1e-5)
                val spanY = (maxY - minY).coerceAtLeast(1e-5)
                val scale = minOf(w / spanX, h / spanY)

                val drawnW = spanX * scale
                val drawnH = spanY * scale
                val offsetX = pad + (w - drawnW) / 2.0
                val offsetY = pad + (h - drawnH) / 2.0

                val screenPts = points.indices.map { idx ->
                    val px = (offsetX + (xs[idx] - minX) * scale).toFloat()
                    val py = (offsetY + (maxY - ys[idx]) * scale).toFloat()
                    Offset(px, py)
                }

                val path = Path().apply {
                    moveTo(screenPts.first().x, screenPts.first().y)
                    for (i in 1 until screenPts.size) {
                        lineTo(screenPts[i].x, screenPts[i].y)
                    }
                }

                drawPath(
                    path = path,
                    color = routeColor,
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )

                drawCircle(color = strokeRingColor, radius = 6.dp.toPx(), center = screenPts.first())
                drawCircle(color = startColor, radius = 4.dp.toPx(), center = screenPts.first())
                drawCircle(color = strokeRingColor, radius = 6.dp.toPx(), center = screenPts.last())
                drawCircle(color = routeColor, radius = 4.dp.toPx(), center = screenPts.last())
            }
        }
    }
}

@Composable
fun WalkSessionItem(
    walk: WalkSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val km = walk.distanceMeters / 1000.0
    val durationMin = max(1, (walk.durationMs / 60_000L).toInt())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(TrailPalette.StoneSurface)
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(TrailPalette.DayMapCanvas)
        ) {
            if (walk.points.size >= 2) {
                RoutePathThumbnail(
                    points = walk.points,
                    modifier = Modifier.fillMaxSize()
                )
                OsmRouteMapView(
                    points = walk.points,
                    interactive = false,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(onClick = onClick)
                )
            } else {
                RoutePathThumbnail(
                    points = walk.points,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = walk.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TrailPalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "%.2f km · %s · %s".format(
                        km,
                        formatDuration(walk.durationMs, durationMin),
                        formatTimeRange(walk.startTimeMs, walk.endTimeMs)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Map",
                    style = MaterialTheme.typography.labelLarge,
                    color = TrailPalette.Vermilion
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open map",
                    tint = TrailPalette.Vermilion,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun RouteDetailDialog(
    walk: WalkSession,
    onDismiss: () -> Unit,
    onDelete: (Long) -> Unit
) {
    val nf = NumberFormat.getIntegerInstance()
    var confirmDelete by remember { mutableStateOf(false) }
    val prettyDate = remember(walk.date) {
        runCatching {
            LocalDate.parse(walk.date)
                .format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
        }.getOrElse { walk.date }
    }

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = TrailPalette.PuttyGround
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = walk.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "$prettyDate · ${formatTimeRange(walk.startTimeMs, walk.endTimeMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }
                IconButton(onClick = { confirmDelete = !confirmDelete }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete walk",
                        tint = TrailPalette.InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close map",
                        tint = TrailPalette.InkPrimary
                    )
                }
            }

            if (confirmDelete) {
                HorizontalDivider(color = TrailPalette.RuleLine)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Delete this route?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Row {
                        TextButton(onClick = { confirmDelete = false }) {
                            Text("Cancel", color = TrailPalette.InkSecondary)
                        }
                        TextButton(onClick = { onDelete(walk.id) }) {
                            Text("Delete", color = TrailPalette.CrimsonError, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TrailPalette.DayMapCanvas)
            ) {
                if (walk.points.size >= 2) {
                    RoutePathThumbnail(
                        points = walk.points,
                        modifier = Modifier.fillMaxSize()
                    )
                    OsmRouteMapView(
                        points = walk.points,
                        interactive = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    RoutePathThumbnail(
                        points = walk.points,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            val km = walk.distanceMeters / 1000.0
            val hours = walk.durationMs / 3_600_000.0
            val speedKmh = if (hours > 0.01 && km > 0.02) km / hours else 0.0
            val paceText = if (km > 0.05 && walk.durationMs > 0L) {
                val totalSecPerKm = ((walk.durationMs / 1000.0) / km).toInt()
                "%d:%02d /km".format(totalSecPerKm / 60, totalSecPerKm % 60)
            } else {
                "—"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MinimalMetric("%.2f km".format(km), "Distance")
                    MinimalMetric(
                        formatDuration(walk.durationMs, max(1, (walk.durationMs / 60_000L).toInt())),
                        "Walk time"
                    )
                    MinimalMetric(nf.format(walk.steps), "Steps")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MinimalMetric(paceText, "Avg pace")
                    MinimalMetric(if (speedKmh > 0.0) "%.1f km/h".format(speedKmh) else "—", "Avg speed")
                    MinimalMetric("${walk.points.size} pts", "GPS trace")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayWalksSheet(
    dateLabel: String,
    steps: Int,
    walks: List<WalkSession>,
    onDismiss: () -> Unit,
    onOpenWalk: (WalkSession) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nf = NumberFormat.getIntegerInstance()
    val mappedKm = walks.sumOf { it.distanceMeters } / 1000.0
    val km = if (mappedKm > 0.0) mappedKm else steps * 0.00074
    val isDark = TrailPalette.isDark

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TrailPalette.PuttyGround,
        contentColor = TrailPalette.InkPrimary,
        modifier = Modifier.statusBarsPadding()
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "%s steps · %.2f km · %d %s".format(
                            nf.format(steps),
                            km,
                            walks.size,
                            if (walks.size == 1) "walk" else "walks"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = TrailPalette.InkPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)

            if (walks.isEmpty()) {
                Text(
                    text = "No outdoor routes recorded on this day.\nYour step count for the day is still saved above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary,
                    modifier = Modifier.padding(top = 24.dp, bottom = 44.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 18.dp, bottom = 32.dp)
                ) {
                    items(walks, key = { it.id }) { walk ->
                        WalkSessionItem(
                            walk = walk,
                            onClick = { onOpenWalk(walk) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalMetric(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = TrailPalette.InkPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TrailPalette.InkSecondary
        )
    }
}

@Volatile
private var osmConfigured = false

private fun ensureOsmConfigured(context: Context) {
    if (osmConfigured) return
    synchronized(TileSourceFactory.MAPNIK) {
        if (osmConfigured) return
        val appCtx = context.applicationContext
        val cfg = Configuration.getInstance()
        cfg.load(appCtx, appCtx.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE))
        val cacheBase = File(appCtx.cacheDir, "osmdroid").apply { mkdirs() }
        val tileCache = File(cacheBase, "tiles").apply { mkdirs() }
        cfg.osmdroidBasePath = cacheBase
        cfg.osmdroidTileCache = tileCache
        cfg.userAgentValue = "TrailLog/1.2 (com.traillog.steps)"
        cfg.tileDownloadThreads = 8.toShort()
        cfg.tileFileSystemThreads = 4.toShort()
        cfg.tileDownloadMaxQueueSize = 48.toShort()
        cfg.cacheMapTileCount = 256.toShort()
        cfg.tileFileSystemCacheMaxBytes = 150L * 1024L * 1024L
        cfg.expirationOverrideDuration = 7L * 24L * 3600L * 1000L
        osmConfigured = true
    }
}

@Composable
fun OsmRouteMapView(
    points: List<RoutePoint>,
    interactive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = TrailPalette.isDark
    val darkTileFilter = remember {
        // Luminance invert keeping natural green parks, amber roads, and blue water on charcoal ground
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    0.4943f, -1.2301f, -0.1242f, 0f, 239.7f,
                    -0.3657f, -0.3701f, -0.1242f, 0f, 239.7f,
                    -0.3657f, -1.2301f, 0.7358f, 0f, 239.7f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val mapView = remember(context, interactive) {
        ensureOsmConfigured(context)
        object : MapView(context) {
            override fun onInterceptTouchEvent(ev: android.view.MotionEvent?): Boolean {
                return if (interactive) super.onInterceptTouchEvent(ev) else false
            }

            override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
                return if (interactive) super.dispatchTouchEvent(ev) else false
            }
        }.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            isTilesScaledToDpi = true
            maxZoomLevel = 18.0
            minZoomLevel = 4.0
            setMultiTouchControls(interactive)
            isClickable = interactive
            isFocusable = interactive
            zoomController.setVisibility(
                if (interactive) {
                    CustomZoomButtonsController.Visibility.SHOW_AND_FADEOUT
                } else {
                    CustomZoomButtonsController.Visibility.NEVER
                }
            )
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            view.overlayManager.tilesOverlay.setColorFilter(if (isDark) darkTileFilter else null)
            view.overlays.clear()
            val geoPoints = points.map { GeoPoint(it.lat, it.lng) }

            val casingHex = if (isDark) "#161513" else "#FAF8F2"
            val routeHex = if (isDark) "#E8643D" else "#D9441A"
            val startHex = if (isDark) "#42B87D" else "#156B41"

            val casingLine = Polyline().apply {
                setPoints(geoPoints)
                outlinePaint.color = AndroidColor.parseColor(casingHex)
                outlinePaint.strokeWidth = 17f
                outlinePaint.isAntiAlias = true
            }
            val coreLine = Polyline().apply {
                setPoints(geoPoints)
                outlinePaint.color = AndroidColor.parseColor(routeHex)
                outlinePaint.strokeWidth = 10f
                outlinePaint.isAntiAlias = true
            }
            view.overlays.add(casingLine)
            view.overlays.add(coreLine)

            if (geoPoints.isNotEmpty()) {
                val dotSizePx = (14 * view.context.resources.displayMetrics.density).toInt().coerceAtLeast(24)
                val strokePx = (3 * view.context.resources.displayMetrics.density).toInt().coerceAtLeast(4)
                val startIcon = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setSize(dotSizePx, dotSizePx)
                    setColor(AndroidColor.parseColor(startHex))
                    setStroke(strokePx, AndroidColor.parseColor(casingHex))
                }
                val endIcon = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setSize(dotSizePx, dotSizePx)
                    setColor(AndroidColor.parseColor(routeHex))
                    setStroke(strokePx, AndroidColor.parseColor(casingHex))
                }
                val startMarker = Marker(view).apply {
                    position = geoPoints.first()
                    title = "Start"
                    icon = startIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                val endMarker = Marker(view).apply {
                    position = geoPoints.last()
                    title = "Finish"
                    icon = endIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                view.overlays.add(startMarker)
                view.overlays.add(endMarker)

                val minSpan = 0.0028
                val rawBox = BoundingBox.fromGeoPointsSafe(geoPoints)
                val centerLat = (rawBox.latNorth + rawBox.latSouth) / 2.0
                val centerLng = (rawBox.lonEast + rawBox.lonWest) / 2.0
                val halfLat = max(rawBox.latitudeSpan / 2.0, minSpan / 2.0)
                val halfLng = max(rawBox.longitudeSpanWithDateLine / 2.0, minSpan / 2.0)
                val clampedBox = BoundingBox(
                    centerLat + halfLat,
                    centerLng + halfLng,
                    centerLat - halfLat,
                    centerLng - halfLng
                )
                view.post {
                    if (view.width > 0 && view.height > 0) {
                        val pad = if (interactive) 88 else 52
                        view.zoomToBoundingBox(clampedBox, false, pad, 18.0, null)
                    } else {
                        view.controller.setZoom(16.5)
                        view.controller.setCenter(geoPoints.first())
                    }
                }
            }
            view.invalidate()
        }
    )
}

fun formatTimeRange(startMs: Long, endMs: Long): String {
    val fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    val zone = ZoneId.systemDefault()
    val startStr = Instant.ofEpochMilli(startMs).atZone(zone).format(fmt)
    val endStr = Instant.ofEpochMilli(endMs).atZone(zone).format(fmt)
    return "$startStr – $endStr"
}

fun formatDuration(durationMs: Long, fallbackMin: Int = 0): String {
    val totalMin = (durationMs / 60_000L).toInt().coerceAtLeast(fallbackMin)
    val hours = totalMin / 60
    val mins = totalMin % 60
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}
