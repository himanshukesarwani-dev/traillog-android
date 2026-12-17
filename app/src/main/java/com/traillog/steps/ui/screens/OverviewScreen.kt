package com.traillog.steps.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.WalkSession
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.ui.components.formatDuration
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

@Composable
fun OverviewScreen(
    entries: List<DailyStepEntry>,
    walks: List<WalkSession>,
    weeks: List<WeeklySummary>,
    analytics: OverallAnalytics,
    dailyGoal: Int,
    onOpenDay: (dateKey: String, dateLabel: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val currentMonth = YearMonth.from(today)
    var viewedMonth by remember { mutableStateOf(currentMonth) }
    var selectedDate by remember { mutableStateOf(today) }
    var showLastMonthInTrends by remember { mutableStateOf(true) }

    val entryMap = remember(entries) { entries.associateBy { it.date } }
    val walksByDate = remember(walks) { walks.groupBy { it.date } }
    val nf = NumberFormat.getIntegerInstance()
    val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val shortMonthFmt = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    val isDark = TrailPalette.isDark
    val goalGreen = if (isDark) Color(0xFF22C55E) else Color(0xFF16A34A)

    val firstOfMonth = viewedMonth.atDay(1)
    val startPad = firstOfMonth.dayOfWeek.value - 1
    val daysInMonth = viewedMonth.lengthOfMonth()
    val totalSlots = ((startPad + daysInMonth + 6) / 7) * 7
    val rowsCount = totalSlots / 7

    val monthSummary = remember(viewedMonth, entryMap, dailyGoal, today) {
        computeMonthGoalSummary(viewedMonth, entryMap, dailyGoal, today)
    }

    val selectedKey = selectedDate.toString()
    val selectedSteps = entryMap[selectedKey]?.steps ?: 0
    val selectedWalks = walksByDate[selectedKey].orEmpty()
    val mappedKm = selectedWalks.sumOf { it.distanceMeters } / 1000.0
    val estKm = (selectedSteps * 0.74) / 1000.0

    val activeWeek = weeks.firstOrNull()
    val priorWeek = weeks.getOrNull(1)

    val lastMonth = currentMonth.minusMonths(1)
    val twoMonthsAgo = currentMonth.minusMonths(2)
    val trendMonth = if (showLastMonthInTrends) lastMonth else currentMonth
    val trendMonthPrev = if (showLastMonthInTrends) twoMonthsAgo else lastMonth
    val trendMonthBrief = remember(trendMonth, entryMap, walksByDate, dailyGoal, today) {
        computeMonthBriefSummary(trendMonth, entryMap, walksByDate, dailyGoal, today)
    }
    val trendMonthPrevBrief = remember(trendMonthPrev, entryMap, walksByDate, dailyGoal, today) {
        computeMonthBriefSummary(trendMonthPrev, entryMap, walksByDate, dailyGoal, today)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // 1. Daily Goal Streak
        item(key = "streak_section") {
            GoalStreakCard(
                analytics = analytics,
                dailyGoal = dailyGoal,
                goalGreen = goalGreen,
                today = today,
                nf = nf
            )
            Spacer(modifier = Modifier.height(22.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 2. Monthly Calendar + selected day steps pill
        item(key = "month_section") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = viewedMonth.format(monthTitleFmt),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "${nf.format(monthSummary.totalSteps)} steps · ${nf.format(dailyGoal)}/day goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            viewedMonth = viewedMonth.minusMonths(1)
                            selectedDate = viewedMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it }
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = TrailPalette.InkPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (viewedMonth.isBefore(currentMonth)) {
                                viewedMonth = viewedMonth.plusMonths(1)
                                selectedDate = if (viewedMonth == currentMonth) today else viewedMonth.atDay(1)
                            }
                        },
                        enabled = viewedMonth.isBefore(currentMonth),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = if (viewedMonth.isBefore(currentMonth)) TrailPalette.InkPrimary else TrailPalette.InkDisabled,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthGoalPill(
                    count = monthSummary.goalsHit,
                    label = "On target",
                    accentColor = goalGreen,
                    modifier = Modifier.weight(1f)
                )
                MonthGoalPill(
                    count = monthSummary.goalsMissed,
                    label = "Missed",
                    accentColor = TrailPalette.InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { dow ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(
                            text = dow,
                            style = MaterialTheme.typography.labelMedium,
                            color = TrailPalette.InkSecondary
                        )
                    }
                }
            }

            for (weekRow in 0 until rowsCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (col in 0 until 7) {
                        val slot = weekRow * 7 + col
                        val dayNum = slot - startPad + 1
                        if (dayNum < 1 || dayNum > daysInMonth) {
                            Box(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                        } else {
                            val date = viewedMonth.atDay(dayNum)
                            val isFuture = date.isAfter(today)
                            val isToday = date == today
                            val isSelected = date == selectedDate
                            val daySteps = entryMap[date.toString()]?.steps ?: 0
                            val tier = if (isFuture) CalendarGoalTier.NONE else classifyCalendarGoalTier(daySteps, dailyGoal)
                            val stepLabel = if (isFuture) "" else formatCompactCalendarSteps(daySteps)

                            val dayNumColor = when {
                                isFuture -> TrailPalette.InkDisabled
                                isSelected || isToday -> TrailPalette.InkPrimary
                                else -> TrailPalette.InkPrimary
                            }
                            val stepColor = when (tier) {
                                CalendarGoalTier.MET -> goalGreen
                                CalendarGoalTier.CLOSE -> TrailPalette.Vermilion
                                CalendarGoalTier.BELOW -> TrailPalette.InkSecondary
                                CalendarGoalTier.NONE -> Color.Transparent
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (!isToday && isSelected) {
                                            Modifier
                                                .background(TrailPalette.StoneElevated, CircleShape)
                                                .border(1.dp, TrailPalette.RuleStrong, CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(enabled = !isFuture) { selectedDate = date },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isToday) {
                                    val ringColor = TrailPalette.InkSecondary.copy(
                                        alpha = if (isSelected) 0.90f else 0.55f
                                    )
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val r = (minOf(size.width, size.height) / 2f) - 2.dp.toPx()
                                        drawCircle(
                                            color = ringColor,
                                            radius = r.coerceAtLeast(1f),
                                            style = Stroke(
                                                width = 1.4.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(
                                                    floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                                    0f
                                                )
                                            )
                                        )
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = dayNumColor
                                    )
                                    if (stepLabel.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = stepLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = stepColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Clip
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            val selectedLabel = formatCalendarSelectedDateLabel(selectedDate, today)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TrailPalette.StoneSurface)
                    .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(18.dp))
                    .clickable { onOpenDay(selectedKey, selectedLabel) }
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val sub = if (selectedWalks.isNotEmpty()) {
                        "View %.2f km · %d walk%s".format(
                            mappedKm,
                            selectedWalks.size,
                            if (selectedWalks.size == 1) "" else "s"
                        )
                    } else {
                        "~%.2f km · View day".format(estKm)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelLarge,
                            color = TrailPalette.InkSecondary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "View walks",
                            tint = TrailPalette.InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = nf.format(selectedSteps),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TrailPalette.InkPrimary
                )
            }
        }

        // 3. Trends Section (Last 7 Days overview + X/Y graph, Last/This Month overview + X/Y graph, 6-Month graph)
        item(key = "trends_section") {
            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Trends",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 3A. Last 7 Days Card (Brief Overview + Plotted X/Y Bar Graph)
            val weekStepsList = if (activeWeek != null) {
                activeWeek.days.map { row ->
                    AxisBarPoint(
                        xLabel = row.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        value = row.steps,
                        goalMet = row.steps >= dailyGoal
                    )
                }
            } else {
                (6L downTo 0L).map { off ->
                    val d = today.minusDays(off)
                    val s = entryMap[d.toString()]?.steps ?: 0
                    AxisBarPoint(
                        xLabel = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        value = s,
                        goalMet = s >= dailyGoal
                    )
                }
            }
            val weekTotalSteps = activeWeek?.totalSteps ?: weekStepsList.sumOf { it.value }
            val weekKm = if (activeWeek != null && activeWeek.totalDistanceMeters > 0.0) {
                activeWeek.totalDistanceMeters / 1000.0
            } else {
                (weekTotalSteps * 0.74) / 1000.0
            }
            val weekDurLabel = if (activeWeek != null && activeWeek.totalDurationMs > 0L) {
                formatDuration(activeWeek.totalDurationMs, fallbackMin = 1)
            } else {
                "0m"
            }
            val weekGoals = activeWeek?.goalMetDays ?: weekStepsList.count { it.goalMet }
            val weekRangeStr = if (activeWeek != null) {
                "${activeWeek.weekStart.format(rangeFmt)} to ${activeWeek.weekEnd.format(rangeFmt)}"
            } else {
                "${today.minusDays(6).format(rangeFmt)} to ${today.format(rangeFmt)}"
            }
            val priorWeekTotal = priorWeek?.totalSteps ?: 0
            val weekDeltaPart = formatTrendDelta(weekTotalSteps, priorWeekTotal, "prior 7d")

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Last 7 Days",
                            style = MaterialTheme.typography.titleMedium,
                            color = TrailPalette.InkPrimary
                        )
                        Text(
                            text = weekRangeStr,
                            style = MaterialTheme.typography.labelMedium,
                            color = TrailPalette.InkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = nf.format(weekTotalSteps),
                        style = MaterialTheme.typography.displayMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val weekCaption = buildString {
                        append("%.1f km · %s walked · %d/7 goals".format(weekKm, weekDurLabel, weekGoals))
                        if (weekDeltaPart.isNotEmpty()) append(" · $weekDeltaPart")
                    }
                    Text(
                        text = weekCaption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    SevenDayAxisBarGraph(
                        bars = weekStepsList,
                        dailyGoal = dailyGoal,
                        goalGreen = goalGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3B. Monthly Overview Card (Last Month / This Month switch + Brief Overview + X/Y Line Graph)
            val trendMonthPoints = remember(trendMonth, entryMap, dailyGoal, today) {
                (1..trendMonth.lengthOfMonth()).map { day ->
                    val d = trendMonth.atDay(day)
                    val isFut = d.isAfter(today)
                    val s = if (isFut) 0 else (entryMap[d.toString()]?.steps ?: 0)
                    AxisLinePoint(
                        xLabel = day.toString(),
                        value = s,
                        goalMet = !isFut && s >= dailyGoal,
                        isFuture = isFut
                    )
                }
            }
            val monthTickIndices = remember(trendMonthPoints.size) {
                val lastIdx = (trendMonthPoints.size - 1).coerceAtLeast(0)
                listOf(0, 9.coerceAtMost(lastIdx), 19.coerceAtMost(lastIdx), lastIdx).distinct()
            }
            val monthDeltaPart = formatTrendDelta(
                current = trendMonthBrief.totalSteps,
                previous = trendMonthPrevBrief.totalSteps,
                unit = trendMonthPrev.format(shortMonthFmt)
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trendMonth.format(monthTitleFmt),
                                style = MaterialTheme.typography.titleMedium,
                                color = TrailPalette.InkPrimary
                            )
                            Text(
                                text = if (showLastMonthInTrends) "Last month" else "This month",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(TrailPalette.PuttyGround)
                                .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(999.dp))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(true to "Last", false to "Current").forEach { (isLast, lbl) ->
                                val active = showLastMonthInTrends == isLast
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) TrailPalette.StoneElevated else Color.Transparent)
                                        .clickable { showLastMonthInTrends = isLast }
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active) TrailPalette.InkPrimary else TrailPalette.InkSecondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = nf.format(trendMonthBrief.totalSteps),
                        style = MaterialTheme.typography.displayMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val mDur = if (trendMonthBrief.totalDurationMs > 0L) {
                        formatDuration(trendMonthBrief.totalDurationMs, fallbackMin = 1)
                    } else {
                        "0m"
                    }
                    val mCaption = buildString {
                        append("%.1f km · %s walked · %d/%d goals · %s avg/day".format(
                            trendMonthBrief.totalKm,
                            mDur,
                            trendMonthBrief.goalsHit,
                            trendMonthBrief.elapsedDays.coerceAtLeast(1),
                            nf.format(trendMonthBrief.dailyAvg)
                        ))
                        if (monthDeltaPart.isNotEmpty()) append(" · $monthDeltaPart")
                    }
                    Text(
                        text = mCaption,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    StepAxisLineGraph(
                        points = trendMonthPoints,
                        goalLineValue = dailyGoal,
                        goalGreen = goalGreen,
                        xLabelIndices = monthTickIndices,
                        showPointDots = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3C. 6-Month Trend X/Y Graph
            val sixMonthPoints = remember(analytics.monthlyTotals, dailyGoal) {
                analytics.monthlyTotals.map { (label, total) ->
                    AxisLinePoint(xLabel = label, value = total, goalMet = total >= dailyGoal * 15)
                }
            }
            val sixMonthTotal = remember(sixMonthPoints) { sixMonthPoints.sumOf { it.value } }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "6-Month Trend",
                        style = MaterialTheme.typography.titleMedium,
                        color = TrailPalette.InkPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${nf.format(sixMonthTotal)} total steps across the last 6 months",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    StepAxisLineGraph(
                        points = sixMonthPoints,
                        goalLineValue = null,
                        goalGreen = goalGreen,
                        xLabelIndices = sixMonthPoints.indices.toList(),
                        showPointDots = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private data class AxisBarPoint(
    val xLabel: String,
    val value: Int,
    val goalMet: Boolean
)

private data class AxisLinePoint(
    val xLabel: String,
    val value: Int,
    val goalMet: Boolean = false,
    val isFuture: Boolean = false
)

@Composable
private fun SevenDayAxisBarGraph(
    bars: List<AxisBarPoint>,
    dailyGoal: Int,
    goalGreen: Color,
    modifier: Modifier = Modifier
) {
    val peakData = bars.maxOfOrNull { it.value } ?: 0
    val yMax = niceAxisMax(max(peakData, dailyGoal))
    val yMid = yMax / 2

    val gridColor = TrailPalette.RuleLine
    val axisColor = TrailPalette.RuleStrong
    val defaultBarColor = TrailPalette.InkPrimary.copy(alpha = 0.65f)
    val emptyBarColor = TrailPalette.PuttyGround

    Column(modifier = modifier.fillMaxWidth()) {
        // Value labels row above each bar aligned over the plot area
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEach { bar ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (bar.value > 0) formatAxisStepLabel(bar.value) else "",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (bar.goalMet) goalGreen else TrailPalette.InkSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            YAxisScaleLabels(yMax = yMax, yMid = yMid)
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

                listOf(0f, h / 2f, h).forEachIndexed { idx, y ->
                    drawLine(
                        color = if (idx == 2) axisColor else gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (idx == 2) 2f else 1.5f,
                        pathEffect = if (idx == 2) null else dashEffect
                    )
                }
                drawLine(color = axisColor, start = Offset(0f, 0f), end = Offset(0f, h), strokeWidth = 2f)

                val n = bars.size.coerceAtLeast(1)
                val slotW = w / n
                val barW = (slotW * 0.42f).coerceIn(14f, 36f)
                bars.forEachIndexed { idx, bar ->
                    val ratio = (bar.value.toFloat() / yMax).coerceIn(0f, 1f)
                    val barH = if (bar.value == 0) 6f else (h * ratio).coerceAtLeast(10f)
                    val left = idx * slotW + (slotW - barW) / 2f
                    val top = (h - barH).coerceIn(0f, h)
                    val color = when {
                        bar.value == 0 -> emptyBarColor
                        bar.goalMet -> goalGreen
                        else -> defaultBarColor
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                if (dailyGoal in 1..yMax) {
                    val goalY = h - (dailyGoal.toFloat() / yMax) * h
                    drawLine(
                        color = goalGreen.copy(alpha = 0.78f),
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 2.2f,
                        pathEffect = dashEffect
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            bars.forEach { bar ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = bar.xLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = TrailPalette.InkSecondary
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Green dashed line: ${formatAxisStepLabel(dailyGoal)} daily goal",
            style = MaterialTheme.typography.labelSmall,
            color = TrailPalette.InkSecondary,
            modifier = Modifier.padding(start = 46.dp)
        )
    }
}

@Composable
private fun StepAxisLineGraph(
    points: List<AxisLinePoint>,
    goalLineValue: Int?,
    goalGreen: Color,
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
                .height(144.dp)
        ) {
            YAxisScaleLabels(yMax = yMax, yMid = yMid)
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

                listOf(0f, h / 2f, h).forEachIndexed { idx, y ->
                    drawLine(
                        color = if (idx == 2) axisColor else gridColor,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = if (idx == 2) 2f else 1.5f,
                        pathEffect = if (idx == 2) null else dashEffect
                    )
                }
                drawLine(color = axisColor, start = Offset(0f, 0f), end = Offset(0f, h), strokeWidth = 2f)

                if (goalLineValue != null && goalLineValue in 1..yMax) {
                    val goalY = h - (goalLineValue.toFloat() / yMax) * h
                    drawLine(
                        color = goalGreen.copy(alpha = 0.78f),
                        start = Offset(0f, goalY),
                        end = Offset(w, goalY),
                        strokeWidth = 2.2f,
                        pathEffect = dashEffect
                    )
                }

                val plottedIndices = points.indices.filter { !points[it].isFuture }
                if (plottedIndices.isNotEmpty() && points.size > 1) {
                    val coords = plottedIndices.map { i ->
                        val x = (i.toFloat() / (points.size - 1)) * w
                        val y = (h - (points[i].value.toFloat() / yMax) * h).coerceIn(0f, h)
                        Offset(x, y) to points[i]
                    }

                    if (coords.size >= 2) {
                        val areaPath = Path().apply {
                            moveTo(coords.first().first.x, h)
                            coords.forEach { (pt, _) -> lineTo(pt.x, pt.y) }
                            lineTo(coords.last().first.x, h)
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
                            moveTo(coords.first().first.x, coords.first().first.y)
                            for (i in 1 until coords.size) {
                                lineTo(coords[i].first.x, coords[i].first.y)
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
                        coords.forEach { (pt, p) ->
                            val dotC = if (goalLineValue != null && p.goalMet) goalGreen else lineColor
                            drawCircle(color = surfaceBg, radius = 4.5.dp.toPx(), center = pt)
                            drawCircle(color = dotC, radius = 2.8.dp.toPx(), center = pt)
                        }
                    } else {
                        coords.filter { (_, p) -> p.goalMet }.forEach { (pt, _) ->
                            drawCircle(color = surfaceBg, radius = 3.6.dp.toPx(), center = pt)
                            drawCircle(color = goalGreen, radius = 2.2.dp.toPx(), center = pt)
                        }
                        val lastPt = coords.last().first
                        drawCircle(color = surfaceBg, radius = 4.8.dp.toPx(), center = lastPt)
                        drawCircle(color = lineColor, radius = 3.0.dp.toPx(), center = lastPt)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 46.dp),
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
                text = "Green dashed line: ${formatAxisStepLabel(goalLineValue)} daily goal",
                style = MaterialTheme.typography.labelSmall,
                color = TrailPalette.InkSecondary,
                modifier = Modifier.padding(start = 46.dp)
            )
        }
    }
}

@Composable
private fun YAxisScaleLabels(yMax: Int, yMid: Int) {
    Column(
        modifier = Modifier
            .width(38.dp)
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
}

@Composable
private fun GoalStreakCard(
    analytics: OverallAnalytics,
    dailyGoal: Int,
    goalGreen: Color,
    today: LocalDate,
    nf: NumberFormat
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = TrailPalette.StoneSurface,
        border = BorderStroke(1.dp, TrailPalette.RuleLine),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "${analytics.currentStreak}",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (analytics.currentStreak > 0) TrailPalette.Vermilion else TrailPalette.InkPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (analytics.currentStreak == 1) "day streak" else "days streak",
                            style = MaterialTheme.typography.titleMedium,
                            color = TrailPalette.InkSecondary,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    Text(
                        text = "Best ${analytics.bestStreak}d · ${nf.format(dailyGoal)} daily goal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }

                if (analytics.todayStreakActive) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = goalGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, goalGreen.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = "Goal met today",
                            style = MaterialTheme.typography.labelMedium,
                            color = goalGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(14.dp))

            val streakFlags = analytics.lastSevenStreakDays
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                (6 downTo 0).forEachIndexed { idx, daysAgo ->
                    val d = today.minusDays(daysAgo.toLong())
                    val dow = d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    val active = streakFlags.getOrNull(idx) == true
                    val isToday = daysAgo == 0
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        active -> goalGreen
                                        else -> TrailPalette.PuttyGround
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        active -> goalGreen
                                        isToday -> TrailPalette.Vermilion
                                        else -> TrailPalette.RuleLine
                                    },
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Goal met",
                                    tint = Color(0xFF0A140D),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dow,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) TrailPalette.InkPrimary else TrailPalette.InkSecondary
                        )
                    }
                }
            }
        }
    }
}

internal data class MonthGoalSummary(
    val totalSteps: Int,
    val elapsedDays: Int,
    val goalsHit: Int,
    val goalsMissed: Int
)

internal data class MonthBriefSummary(
    val totalSteps: Int,
    val totalKm: Double,
    val totalDurationMs: Long,
    val elapsedDays: Int,
    val goalsHit: Int,
    val dailyAvg: Int
)

internal fun computeMonthGoalSummary(
    month: YearMonth,
    entryMap: Map<String, DailyStepEntry>,
    dailyGoal: Int,
    today: LocalDate = LocalDate.now()
): MonthGoalSummary {
    val safeGoal = dailyGoal.coerceAtLeast(1)
    var totalSteps = 0
    var elapsedDays = 0
    var goalsHit = 0
    for (day in 1..month.lengthOfMonth()) {
        val date = month.atDay(day)
        if (date.isAfter(today)) continue
        elapsedDays++
        val steps = entryMap[date.toString()]?.steps ?: 0
        totalSteps += steps
        if (steps >= safeGoal) {
            goalsHit++
        }
    }
    return MonthGoalSummary(
        totalSteps = totalSteps,
        elapsedDays = elapsedDays,
        goalsHit = goalsHit,
        goalsMissed = (elapsedDays - goalsHit).coerceAtLeast(0)
    )
}

internal fun computeMonthBriefSummary(
    month: YearMonth,
    entryMap: Map<String, DailyStepEntry>,
    walksByDate: Map<String, List<WalkSession>>,
    dailyGoal: Int,
    today: LocalDate = LocalDate.now()
): MonthBriefSummary {
    val safeGoal = dailyGoal.coerceAtLeast(1)
    var totalSteps = 0
    var mappedMeters = 0.0
    var totalDurationMs = 0L
    var elapsedDays = 0
    var goalsHit = 0

    for (day in 1..month.lengthOfMonth()) {
        val date = month.atDay(day)
        if (date.isAfter(today)) continue
        elapsedDays++
        val key = date.toString()
        val steps = entryMap[key]?.steps ?: 0
        totalSteps += steps
        if (steps >= safeGoal) goalsHit++
        val dayWalks = walksByDate[key].orEmpty()
        mappedMeters += dayWalks.sumOf { it.distanceMeters }
        totalDurationMs += dayWalks.sumOf { it.durationMs }
    }

    val km = if (mappedMeters > 0.0) mappedMeters / 1000.0 else (totalSteps * 0.74) / 1000.0
    val dailyAvg = if (elapsedDays > 0) totalSteps / elapsedDays else 0
    return MonthBriefSummary(
        totalSteps = totalSteps,
        totalKm = km,
        totalDurationMs = totalDurationMs,
        elapsedDays = elapsedDays,
        goalsHit = goalsHit,
        dailyAvg = dailyAvg
    )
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

private fun formatTrendDelta(current: Int, previous: Int, unit: String): String {
    if (previous <= 0) return ""
    val pct = (((current - previous).toDouble() / previous) * 100.0).roundToInt()
    val sign = if (pct > 0) "+" else ""
    return "$sign$pct% vs $unit"
}

@Composable
private fun MonthGoalPill(
    count: Int,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val unit = if (count == 1) "day" else "days"
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TrailPalette.StoneSurface,
        border = BorderStroke(1.dp, TrailPalette.RuleLine),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentColor
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelLarge,
                    color = TrailPalette.InkSecondary,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TrailPalette.InkSecondary
            )
        }
    }
}

internal enum class CalendarGoalTier {
    NONE,
    BELOW,
    CLOSE,
    MET
}

internal fun classifyCalendarGoalTier(steps: Int, dailyGoal: Int): CalendarGoalTier {
    if (steps <= 0) return CalendarGoalTier.NONE
    val safeGoal = dailyGoal.coerceAtLeast(1)
    return when {
        steps >= safeGoal -> CalendarGoalTier.MET
        steps * 4 >= safeGoal * 3 -> CalendarGoalTier.CLOSE
        else -> CalendarGoalTier.BELOW
    }
}

internal fun formatCompactCalendarSteps(steps: Int): String {
    if (steps <= 0) return ""
    if (steps < 1_000) return steps.toString()
    val tenths = (steps + 50) / 100
    return "${tenths / 10}.${tenths % 10}k"
}

internal fun formatCalendarSelectedDateLabel(
    selectedDate: LocalDate,
    today: LocalDate = LocalDate.now()
): String {
    return if (selectedDate == today) {
        "Today · ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
    } else {
        selectedDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
    }
}
