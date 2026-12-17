package com.traillog.steps.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.traillog.steps.data.RouteLapAnalyzer
import com.traillog.steps.data.RouteLapSummary
import com.traillog.steps.data.WalkSession
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max

/**
 * Renders a monochrome editorial walk card (1080x1350 PNG) matching Walk Karo Doston
 * aesthetic, with green Start and red End markers, and opens the Android share sheet.
 */
fun renderAndShareWalkCard(
    context: Context,
    walk: WalkSession,
    lapSummary: RouteLapSummary = RouteLapAnalyzer.analyze(walk.points)
) {
    val bmp = renderWalkShareBitmap(walk, lapSummary)
    val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
    val outFile = File(shareDir, "walk_${walk.id}_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
        bmp.compress(Bitmap.CompressFormat.PNG, 95, stream)
    }
    bmp.recycle()

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "${walk.title} · %.2f km · ${NumberFormat.getIntegerInstance().format(walk.steps)} steps".format(
                walk.distanceMeters / 1000.0
            )
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share walk card"))
}

internal fun renderWalkShareBitmap(
    walk: WalkSession,
    lapSummary: RouteLapSummary
): Bitmap {
    val w = 1080
    val h = 1350
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)

    val groundColor = AndroidColor.parseColor("#161513")
    val surfaceColor = AndroidColor.parseColor("#23211E")
    val mapBgColor = AndroidColor.parseColor("#1C1A18")
    val ruleColor = AndroidColor.parseColor("#34312C")
    val inkPrimary = AndroidColor.parseColor("#EDEAE2")
    val inkSecondary = AndroidColor.parseColor("#A8A095")
    val vermilion = AndroidColor.parseColor("#E8643D")
    val greenStart = AndroidColor.parseColor("#22C55E")
    val redEnd = AndroidColor.parseColor("#EF4444")

    canvas.drawColor(groundColor)

    // Subtle outer border card
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = surfaceColor
        style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ruleColor
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    val cardRect = RectF(48f, 48f, w - 48f, h - 48f)
    canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
    canvas.drawRoundRect(cardRect, 48f, 48f, cardBorderPaint)

    // Top brand emblem (minimal monoline W + dot) & date
    val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val emblemPath = AndroidPath().apply {
        moveTo(104f, 118f)
        lineTo(118f, 152f)
        lineTo(132f, 120f)
        lineTo(146f, 152f)
        lineTo(158f, 124f)
    }
    canvas.drawPath(emblemPath, emblemPaint)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = vermilion
        style = Paint.Style.FILL
    }
    canvas.drawCircle(162f, 114f, 6.5f, dotPaint)

    val brandTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 28f
        letterSpacing = 0.08f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText("WALK KARO DOSTON", 190f, 146f, brandTextPaint)

    val prettyDate = runCatching {
        LocalDate.parse(walk.date)
            .format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }.getOrElse { walk.date }
    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 28f
        textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(prettyDate, w - 104f, 146f, datePaint)

    // Walk Title
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 58f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(walk.title, 104f, 248f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 32f
    }
    canvas.drawText(formatTimeRange(walk.startTimeMs, walk.endTimeMs), 104f, 298f, subPaint)

    // Recessed Route Frame
    val mapRect = RectF(104f, 344f, w - 104f, 940f)
    val mapBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = mapBgColor
        style = Paint.Style.FILL
    }
    canvas.drawRoundRect(mapRect, 36f, 36f, mapBgPaint)
    canvas.drawRoundRect(mapRect, 36f, 36f, cardBorderPaint)

    val pts = walk.points
    if (pts.size >= 2) {
        val avgLatRad = Math.toRadians(pts.map { it.lat }.average())
        val lonScale = cos(avgLatRad).coerceAtLeast(0.2)
        val xs = pts.map { it.lng * lonScale }
        val ys = pts.map { it.lat }
        val minX = xs.min()
        val maxX = xs.max()
        val minY = ys.min()
        val maxY = ys.max()
        val spanX = (maxX - minX).coerceAtLeast(1e-5)
        val spanY = (maxY - minY).coerceAtLeast(1e-5)
        val pad = 76f
        val innerW = mapRect.width() - pad * 2f
        val innerH = mapRect.height() - pad * 2f
        val scale = minOf(innerW / spanX, innerH / spanY)
        val ox = mapRect.left + pad + (innerW - spanX * scale) / 2.0
        val oy = mapRect.top + pad + (innerH - spanY * scale) / 2.0

        fun px(lat: Double, lng: Double): Pair<Float, Float> {
            return (ox + (lng * lonScale - minX) * scale).toFloat() to
                (oy + (maxY - lat) * scale).toFloat()
        }

        val routeCasingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mapBgColor
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val routePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = vermilion
            style = Paint.Style.STROKE
            strokeWidth = 12f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val routePath = AndroidPath()
        pts.forEachIndexed { idx, pt ->
            val (cx, cy) = px(pt.lat, pt.lng)
            if (idx == 0) routePath.moveTo(cx, cy) else routePath.lineTo(cx, cy)
        }
        canvas.drawPath(routePath, routeCasingPaint)
        canvas.drawPath(routePath, routePaint)

        // Start (Green) & End (Red) dots
        val (sx, sy) = px(pts.first().lat, pts.first().lng)
        val (ex, ey) = px(pts.last().lat, pts.last().lng)
        val endpointCasing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mapBgColor
            style = Paint.Style.FILL
        }
        val endpointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        canvas.drawCircle(sx, sy, 22f, endpointCasing)
        endpointPaint.color = greenStart
        canvas.drawCircle(sx, sy, 15f, endpointPaint)

        canvas.drawCircle(ex, ey, 22f, endpointCasing)
        endpointPaint.color = redEnd
        canvas.drawCircle(ex, ey, 15f, endpointPaint)

        if (lapSummary.completedRounds >= 2) {
            val badgeRect = RectF(mapRect.right - 220f, mapRect.top + 28f, mapRect.right - 28f, mapRect.top + 86f)
            canvas.drawRoundRect(badgeRect, 999f, 999f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = groundColor })
            val badgeTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = vermilion
                textSize = 28f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(
                "${lapSummary.completedRounds} rounds",
                badgeRect.centerX(),
                badgeRect.centerY() + 10f,
                badgeTxt
            )
        }
    } else {
        val noMapTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Step session", mapRect.centerX(), mapRect.centerY(), noMapTxt)
    }

    // Divider before metrics
    val divPaint = Paint().apply {
        color = ruleColor
        strokeWidth = 2f
    }
    canvas.drawLine(104f, 1004f, w - 104f, 1004f, divPaint)

    // Bottom 4 metrics (2x2 grid)
    val nf = NumberFormat.getIntegerInstance()
    val km = walk.distanceMeters / 1000.0
    val durationText = formatDuration(walk.durationMs, max(1, (walk.durationMs / 60_000L).toInt()))
    val paceText = if (km > 0.05 && walk.durationMs > 0L) {
        val secPerKm = ((walk.durationMs / 1000.0) / km).toInt()
        "%d:%02d /km".format(secPerKm / 60, secPerKm % 60)
    } else {
        "--"
    }

    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 56f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 28f
    }

    val metrics = listOf(
        Triple(104f, 1084f, "%.2f km".format(km) to "Distance"),
        Triple(560f, 1084f, durationText to "Walk time"),
        Triple(104f, 1216f, nf.format(walk.steps) to "Steps"),
        Triple(560f, 1216f, paceText to "Avg pace")
    )
    for ((mx, my, pair) in metrics) {
        canvas.drawText(pair.first, mx, my, valPaint)
        canvas.drawText(pair.second, mx, my + 38f, lblPaint)
    }

    return bmp
}
