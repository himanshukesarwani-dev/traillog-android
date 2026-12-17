package com.traillog.steps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class TrendBarItem(
    val label: String,
    val value: Int,
    val highlight: Boolean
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
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    val weekTrendBars = remember(weeks, today) {
        val byEnd = weeks.associateBy { it.weekEnd }
        (5L downTo 0L).map { offset ->
            val windowEnd = today.minusDays(offset * 7L)
            val total = byEnd[windowEnd]?.totalSteps ?: 0
            val label = if (offset == 0L) "Last 7d" else windowEnd.format(rangeFmt)
            TrendBarItem(label = label, value = total, highlight = offset == 0L)
        }
    }

    val currentMonthDays = remember(currentMonth, entryMap, today) {
        (1..currentMonth.lengthOfMonth()).map { day ->
            val date = currentMonth.atDay(day)
            val steps = if (date.isAfter(today)) 0 else (entryMap[date.toString()]?.steps ?: 0)
            date to steps
        }
    }
    val currentMonthTotal = remember(currentMonthDays) { currentMonthDays.sumOf { it.second } }
    val elapsedDays = remember(currentMonthDays, today) {
        currentMonthDays.count { !it.first.isAfter(today) }.coerceAtLeast(1)
    }
    val prevMonth = currentMonth.minusMonths(1)
    val prevMonthTotal = remember(prevMonth, entryMap) {
        (1..prevMonth.lengthOfMonth()).sumOf { day ->
            entryMap[prevMonth.atDay(day).toString()]?.steps ?: 0
        }
    }

    val sixMonthBars = remember(analytics.monthlyTotals) {
        analytics.monthlyTotals.mapIndexed { idx, (label, total) ->
            TrendBarItem(
                label = label,
                value = total,
                highlight = idx == analytics.monthlyTotals.lastIndex
            )
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // 1. All-Time Totals
        item(key = "all_time_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "All-Time",
                        style = MaterialTheme.typography.titleMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = nf.format(analytics.totalSteps),
                        style = MaterialTheme.typography.displayMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "${analytics.activeDays} active days · ${analytics.goalMetDays} goals hit",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = TrailPalette.RuleLine)
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TrendMetric("%.1f km".format(analytics.totalDistanceKm), "Distance")
                        TrendMetric(nf.format(analytics.dailyAverage), "Daily avg")
                        TrendMetric(nf.format(analytics.bestDaySteps), "Best · ${analytics.bestDayLabel}")
                    }
                }
            }
        }

        // 2. 7-Day Trend
        item(key = "week_trend_section") {
            TrendDivider()
            val currentWeekTotal = weekTrendBars.lastOrNull()?.value ?: 0
            val prevWeekTotal = weekTrendBars.getOrNull(weekTrendBars.lastIndex - 1)?.value ?: 0
            val weekDeltaText = formatDeltaCaption(
                current = currentWeekTotal,
                previous = prevWeekTotal,
                unit = "prior 7d",
                dailyAvg = weeks.firstOrNull()?.dailyAverage ?: 0,
                nf = nf
            )
            Text(
                text = "7-Day Trend",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = weekDeltaText,
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            MinimalTrendBars(items = weekTrendBars)
        }

        // 3. Month Trend
        item(key = "month_trend_section") {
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
                text = "Month Trend",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${currentMonth.format(monthTitleFmt)} · $monthDeltaText",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            MonthlyDailyTrendBars(
                days = currentMonthDays,
                dailyGoal = dailyGoal,
                today = today
            )
        }

        // 4. 6-Month Trend
        item(key = "six_month_trend_section") {
            TrendDivider()
            val sixMonthTotal = sixMonthBars.sumOf { it.value }
            Text(
                text = "6-Month Trend",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${nf.format(sixMonthTotal)} steps over last 6 months",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))
            MinimalTrendBars(items = sixMonthBars)
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun TrendDivider() {
    Spacer(modifier = Modifier.height(24.dp))
    HorizontalDivider(color = TrailPalette.RuleLine)
    Spacer(modifier = Modifier.height(20.dp))
}

@Composable
private fun TrendMetric(value: String, label: String) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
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

@Composable
private fun MinimalTrendBars(items: List<TrendBarItem>) {
    val maxVal = items.maxOfOrNull { it.value }?.coerceAtLeast(1) ?: 1
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEach { item ->
                val ratio = (item.value.toFloat() / maxVal).coerceIn(0f, 1f)
                val barDp = if (item.value == 0) 6.dp else (82f * ratio).coerceAtLeast(12f).dp
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(barDp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(
                                when {
                                    item.value == 0 -> TrailPalette.StoneSurface
                                    item.highlight -> TrailPalette.Vermilion
                                    else -> TrailPalette.InkPrimary.copy(alpha = 0.72f)
                                }
                            )
                    )
                }
            }
        }
        HorizontalDivider(color = TrailPalette.RuleLine)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            items.forEach { item ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (item.highlight) TrailPalette.InkPrimary else TrailPalette.InkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyDailyTrendBars(
    days: List<Pair<LocalDate, Int>>,
    dailyGoal: Int,
    today: LocalDate
) {
    val maxSteps = max(dailyGoal, days.maxOfOrNull { it.second } ?: dailyGoal).coerceAtLeast(1)
    val goalRatio = (dailyGoal.toFloat() / maxSteps).coerceIn(0.1f, 1f)
    val lastDay = days.size

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            HorizontalDivider(
                color = TrailPalette.RuleLine.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (72f * goalRatio).dp)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { (date, steps) ->
                    val ratio = (steps.toFloat() / maxSteps).coerceIn(0f, 1f)
                    val barDp = when {
                        date.isAfter(today) || steps == 0 -> 4.dp
                        else -> (72f * ratio).coerceAtLeast(10f).dp
                    }
                    val color = when {
                        date.isAfter(today) || steps == 0 -> TrailPalette.StoneSurface
                        steps >= dailyGoal -> TrailPalette.Vermilion
                        date == today -> TrailPalette.InkPrimary
                        else -> TrailPalette.InkDisabled
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(barDp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(color)
                    )
                }
            }
        }
        HorizontalDivider(color = TrailPalette.RuleLine)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf("1", "10", "20", lastDay.toString()).forEach { mark ->
                Text(
                    text = mark,
                    style = MaterialTheme.typography.labelMedium,
                    color = TrailPalette.InkSecondary
                )
            }
        }
    }
}
