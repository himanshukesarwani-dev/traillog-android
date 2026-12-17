package com.traillog.steps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private data class AxisChartPoint(
    val xLabel: String,
    val value: Int,
    val isFuture: Boolean = false
)

@Composable
fun TrendsScreen(
    entries: List<DailyStepEntry>,
    weeks: List<WeeklySummary>,
    analytics: OverallAnalytics,
    dailyGoal: Int,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    val entryMap = remember(entries) { entries.associateBy { it.date } }
    val nf = NumberFormat.getIntegerInstance()
    val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val shortMonthFmt = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())

    val sevenDayPoints = remember(entryMap, today) {
        (6L downTo 0L).map { offset ->
            val d = today.minusDays(offset)
            AxisChartPoint(
                xLabel = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                value = entryMap[d.toString()]?.steps ?: 0
            )
        }
    }
    val sevenDayTotal = remember(sevenDayPoints) { sevenDayPoints.sumOf { it.value } }
    val priorSevenDayTotal = weeks.getOrNull(1)?.totalSteps ?: 0

    val monthDayPoints = remember(currentMonth, entryMap, today) {
        (1..currentMonth.lengthOfMonth()).map { day ->
            val d = currentMonth.atDay(day)
            val future = d.isAfter(today)
            AxisChartPoint(
                xLabel = day.toString(),
                value = if (future) 0 else (entryMap[d.toString()]?.steps ?: 0),
                isFuture = future
            )
        }
    }
    val currentMonthTotal = remember(monthDayPoints) { monthDayPoints.sumOf { it.value } }
    val elapsedDays = remember(monthDayPoints) {
        monthDayPoints.count { !it.isFuture }.coerceAtLeast(1)
    }
    val prevMonth = currentMonth.minusMonths(1)
    val prevMonthTotal = remember(prevMonth, entryMap) {
        (1..prevMonth.lengthOfMonth()).sumOf { day ->
            entryMap[prevMonth.atDay(day).toString()]?.steps ?: 0
        }
    }
    val monthTickIndices = remember(monthDayPoints.size) {
        val lastIdx = (monthDayPoints.size - 1).coerceAtLeast(0)
        listOf(0, 9.coerceAtMost(lastIdx), 19.coerceAtMost(lastIdx), lastIdx).distinct()
    }

    val sixMonthPoints = remember(analytics.monthlyTotals) {
        analytics.monthlyTotals.map { (label, total) ->
            AxisChartPoint(xLabel = label, value = total)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        item(key = "seven_day_graph") {
            val deltaText = formatDeltaCaption(
                current = sevenDayTotal,
                previous = priorSevenDayTotal,
                unit = "prior 7d",
                dailyAvg = sevenDayTotal / 7,
                nf = nf
            )
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = nf.format(sevenDayTotal),
                        style = MaterialTheme.typography.displayMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = deltaText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    StepAxisLineGraph(
                        points = sevenDayPoints,
                        goalLineValue = dailyGoal,
                        xLabelIndices = sevenDayPoints.indices.toList(),
                        showPointDots = true
                    )
                }
            }
        }

        item(key = "month_graph") {
            TrendDivider()
            val monthAvg = currentMonthTotal / elapsedDays
            val monthDeltaText = formatDeltaCaption(
                current = currentMonthTotal,
                previous = prevMonthTotal,
                unit = prevMonth.format(shortMonthFmt),
                dailyAvg = monthAvg,
                nf = nf
            )
            Text(
                text = currentMonth.format(monthTitleFmt),
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = monthDeltaText,
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(18.dp))
            StepAxisLineGraph(
                points = monthDayPoints,
                goalLineValue = dailyGoal,
                xLabelIndices = monthTickIndices,
                showPointDots = false
            )
        }

        item(key = "six_month_graph") {
            TrendDivider()
            Text(
                text = "6-Month Trend",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Monthly step totals over the last 6 months",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(18.dp))
            StepAxisLineGraph(
                points = sixMonthPoints,
                goalLineValue = null,
                xLabelIndices = sixMonthPoints.indices.toList(),
                showPointDots = true
            )
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StepAxisLineGraph(
    points: List<AxisChartPoint>,
    goalLineValue: Int?,
    xLabelIndices: List<Int>,
    showPointDots: Boolean,
    modifier: Modifier = Modifier
) {
    val activeValues = points.filter { !it.isFuture }.map { it.value }
    val peakData = activeValues.maxOrNull() ?: 0
    val rawMax = max(peakData, goalLineValue ?: 0).coerceAtLeast(1_000)
    val yMax = niceAxisMax(rawMax)
    val yMid = yMax / 2

    val gridColor = TrailPalette.RuleLine
    val axisColor = TrailPalette.RuleStrong
    val lineColor = TrailPalette.Vermilion
    val surfaceBg = TrailPalette.StoneSurface

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        ) {
            // Left Y-axis labels
            Column(
                modifier = Modifier
                    .width(40.dp)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatAxisStepLabel(yMax),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TrailPalette.InkSecondary
                )
                Text(
                    text = formatAxisStepLabel(yMid),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TrailPalette.InkSecondary
                )
                Text(
                    text = "0",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TrailPalette.InkSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(vertical = 6.dp)
            ) {
                val w = size.width
                val h = size.height
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                // Horizontal grid lines at yMax, yMid, 0
                listOf(0f, h / 2f, h).forEachIndexed { idx, y ->
                    drawLine(
                        color = if (idx == 2) axisColor else gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (idx == 2) 2f else 1.5f,
                        pathEffect = if (idx == 2) null else dashEffect
                    )
                }

                // Vertical Y-axis line on left edge
                drawLine(
                    color = axisColor,
                    start = Offset(0f, 0f),
                    end = Offset(0f, h),
                    strokeWidth = 2f
                )

                // Dashed goal threshold line when present
                if (goalLineValue != null && goalLineValue in 1..yMax) {
                    val goalY = h - (goalLineValue.toFloat() / yMax) * h
                    drawLine(
                        color = Color(0xFF9C9588).copy(alpha = 0.7f),
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 2f,
                        pathEffect = dashEffect
                    )
                }

                val plottedIndices = points.indices.filter { !points[it].isFuture }
                if (plottedIndices.isNotEmpty() && points.size > 1) {
                    val coords = plottedIndices.map { i ->
                        val x = (i.toFloat() / (points.size - 1)) * w
                        val y = (h - (points[i].value.toFloat() / yMax) * h).coerceIn(0f, h)
                        Offset(x, y)
                    }

                    if (coords.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(coords.first().x, h)
                            coords.forEach { pt -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().x, h)
                            close()
                        }
                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    lineColor.copy(alpha = 0.24f),
                                    lineColor.copy(alpha = 0.0f)
                                )
                            )
                        )

                        val linePath = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].x, coords[i].y)
                            }
                        }
                        drawPath(
                            path = linePath,
                            color = lineColor,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    if (showPointDots) {
                        coords.forEach { pt ->
                            drawCircle(color = surfaceBg, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = lineColor, radius = 2.8.dp.toPx(), center = pt)
                        }
                    } else if (coords.isNotEmpty()) {
                        val lastPt = coords.last()
                        drawCircle(color = surfaceBg, radius = 5.dp.toPx(), center = lastPt)
                        drawCircle(color = lineColor, radius = 3.2.dp.toPx(), center = lastPt)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Bottom X-axis labels aligned with plotted domain
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            xLabelIndices.forEach { idx ->
                val lbl = points.getOrNull(idx)?.xLabel.orEmpty()
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = TrailPalette.InkSecondary
                )
            }
        }

        if (goalLineValue != null && goalLineValue in 1..yMax) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Dashed line: ${formatAxisStepLabel(goalLineValue)} daily goal",
                style = MaterialTheme.typography.labelSmall,
                color = TrailPalette.InkSecondary,
                modifier = Modifier.padding(start = 48.dp)
            )
        }
    }
}

internal fun niceAxisMax(rawMax: Int): Int {
    val safe = rawMax.coerceAtLeast(1_000)
    val step = when {
        safe <= 12_000 -> 2_000
        safe <= 40_000 -> 5_000
        safe <= 120_000 -> 20_000
        else -> 50_000
    }
    return ceil(safe.toDouble() / step).toInt() * step
}

internal fun formatAxisStepLabel(steps: Int): String {
    if (steps == 0) return "0"
    if (steps < 1_000) return steps.toString()
    return if (steps % 1_000 == 0) {
        "${steps / 1_000}k"
    } else {
        val tenths = (steps + 50) / 100
        "${tenths / 10}.${tenths % 10}k"
    }
}

@Composable
private fun TrendDivider() {
    Spacer(modifier = Modifier.height(24.dp))
    HorizontalDivider(color = TrailPalette.RuleLine)
    Spacer(modifier = Modifier.height(20.dp))
}

private fun formatDeltaCaption(
    current: Int,
    previous: Int,
    unit: String,
    dailyAvg: Int,
    nf: NumberFormat
): String {
    val avgPart = "${nf.format(dailyAvg)} daily avg"
    if (previous <= 0) return avgPart
    val pct = (((current - previous).toDouble() / previous) * 100.0).roundToInt()
    val sign = if (pct > 0) "+" else ""
    return "$avgPart · $sign$pct% vs $unit"
}
