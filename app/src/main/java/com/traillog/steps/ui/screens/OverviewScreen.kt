package com.traillog.steps.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.WalkSession
import com.traillog.steps.data.WeeklyDayRow
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

private data class TrendBarItem(
    val label: String,
    val value: Int,
    val highlight: Boolean
)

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
    var selectedWeekIdx by remember { mutableStateOf(0) }
    var viewedMonth by remember { mutableStateOf(currentMonth) }
    var selectedDate by remember { mutableStateOf(today) }

    val entryMap = remember(entries) { entries.associateBy { it.date } }
    val walksByDate = remember(walks) { walks.groupBy { it.date } }
    val nf = NumberFormat.getIntegerInstance()
    val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val shortMonthFmt = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
    val selectedFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    val clampedWeekIdx = selectedWeekIdx.coerceIn(0, (weeks.lastIndex).coerceAtLeast(0))
    val activeWeek = weeks.getOrNull(clampedWeekIdx)

    val weekTrendBars = remember(weeks, today) {
        val byEnd = weeks.associateBy { it.weekEnd }
        (5L downTo 0L).map { offset ->
            val windowEnd = today.minusDays(offset * 7L)
            val total = byEnd[windowEnd]?.totalSteps ?: 0
            val label = if (offset == 0L) "Last 7d" else windowEnd.format(rangeFmt)
            TrendBarItem(label = label, value = total, highlight = offset == 0L)
        }
    }

    val firstOfMonth = viewedMonth.atDay(1)
    val startPad = firstOfMonth.dayOfWeek.value - 1
    val daysInMonth = viewedMonth.lengthOfMonth()
    val totalSlots = ((startPad + daysInMonth + 6) / 7) * 7
    val rowsCount = totalSlots / 7

    val viewedMonthDays = remember(viewedMonth, entryMap, today) {
        (1..daysInMonth).map { day ->
            val date = viewedMonth.atDay(day)
            val steps = if (date.isAfter(today)) 0 else (entryMap[date.toString()]?.steps ?: 0)
            date to steps
        }
    }
    val viewedMonthTotal = remember(viewedMonthDays) { viewedMonthDays.sumOf { it.second } }
    val viewedMonthActiveDays = remember(viewedMonthDays) { viewedMonthDays.count { it.second > 0 } }
    val viewedMonthGoalMet = remember(viewedMonthDays, dailyGoal) {
        viewedMonthDays.count { it.second >= dailyGoal }
    }
    val viewedMonthElapsedDays = remember(viewedMonth, viewedMonthDays, today) {
        viewedMonthDays.count { !it.first.isAfter(today) }.coerceAtLeast(1)
    }

    val prevMonth = viewedMonth.minusMonths(1)
    val prevMonthTotal = remember(prevMonth, entryMap) {
        (1..prevMonth.lengthOfMonth()).sumOf { day ->
            entryMap[prevMonth.atDay(day).toString()]?.steps ?: 0
        }
    }

    val selectedKey = selectedDate.toString()
    val selectedSteps = entryMap[selectedKey]?.steps ?: 0
    val selectedWalks = walksByDate[selectedKey].orEmpty()
    val mappedKm = selectedWalks.sumOf { it.distanceMeters } / 1000.0
    val estKm = (selectedSteps * 0.74) / 1000.0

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
        // 1. Overall
        item(key = "overall_section") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Overall",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            // Hero Streak Card
            Surface(
                shape = RoundedCornerShape(18.dp),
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
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = analytics.currentStreak.toString(),
                                    style = MaterialTheme.typography.displayMedium,
                                    color = if (analytics.todayStreakActive) {
                                        TrailPalette.ForestGreen
                                    } else if (analytics.currentStreak > 0) {
                                        TrailPalette.Vermilion
                                    } else {
                                        TrailPalette.InkPrimary
                                    }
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
                                text = "Best ${analytics.bestStreak}d · Any walk or 1k+ steps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (analytics.todayStreakActive) {
                                        TrailPalette.ForestGreenTint
                                    } else {
                                        TrailPalette.VermilionTint
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (analytics.todayStreakActive) "Active today" else "Walk today",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (analytics.todayStreakActive) {
                                    TrailPalette.ForestGreen
                                } else {
                                    TrailPalette.Vermilion
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = TrailPalette.RuleLine)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val sevenStates = if (analytics.lastSevenStreakDays.size == 7) {
                            analytics.lastSevenStreakDays
                        } else {
                            List(7) { false }
                        }
                        sevenStates.forEachIndexed { idx, active ->
                            val dayDate = today.minusDays((6 - idx).toLong())
                            val dayLetter = dayDate.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                            val isToday = idx == 6
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> TrailPalette.ForestGreen
                                                isToday -> TrailPalette.VermilionTint
                                                else -> TrailPalette.PuttyGround
                                            }
                                        )
                                        .then(
                                            if (!active) {
                                                Modifier.border(
                                                    width = 1.dp,
                                                    color = if (isToday) TrailPalette.Vermilion else TrailPalette.RuleStrong,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Walked",
                                            tint = TrailPalette.PuttyGround,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = dayLetter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isToday) TrailPalette.Vermilion else TrailPalette.InkSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Lifetime Summary Bento Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TrailPalette.StoneSurface,
                border = BorderStroke(1.dp, TrailPalette.RuleLine),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "%.1f km".format(analytics.totalDistanceKm),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = TrailPalette.InkPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Total distance",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = nf.format(analytics.totalSteps),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = TrailPalette.InkPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "All-time steps",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = TrailPalette.RuleLine)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnalyticsMetric(nf.format(analytics.dailyAverage), "Daily avg")
                        AnalyticsMetric(
                            value = nf.format(analytics.bestDaySteps),
                            label = if (analytics.bestDayLabel != "--") "Best · ${analytics.bestDayLabel}" else "Best day"
                        )
                        AnalyticsMetric(
                            value = "${analytics.totalRoutesMapped}",
                            label = if (analytics.totalRoutesMapped == 1) "Route mapped" else "Routes mapped"
                        )
                    }
                }
            }
        }

        // 2. Week
        if (activeWeek != null) {
            item(key = "week_section") {
                SectionSpacerDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (clampedWeekIdx == 0) "Last 7 Days" else "7-Day Window",
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { if (clampedWeekIdx < weeks.lastIndex) selectedWeekIdx = clampedWeekIdx + 1 },
                            enabled = clampedWeekIdx < weeks.lastIndex,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrailPalette.StoneSurface)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous 7 days",
                                tint = if (clampedWeekIdx < weeks.lastIndex) TrailPalette.InkPrimary else TrailPalette.InkDisabled
                            )
                        }
                        IconButton(
                            onClick = { if (clampedWeekIdx > 0) selectedWeekIdx = clampedWeekIdx - 1 },
                            enabled = clampedWeekIdx > 0,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrailPalette.StoneSurface)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next 7 days",
                                tint = if (clampedWeekIdx > 0) TrailPalette.InkPrimary else TrailPalette.InkDisabled
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = nf.format(activeWeek.totalSteps),
                    style = MaterialTheme.typography.displayMedium,
                    color = TrailPalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${activeWeek.activeDays} active days · ${nf.format(activeWeek.dailyAverage)} avg/day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Text(
                        text = "${activeWeek.weekStart.format(rangeFmt)} – ${activeWeek.weekEnd.format(rangeFmt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                MinimalWeekBars(days = activeWeek.days, dailyGoal = dailyGoal, today = today)
                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeWeek.days
                        .filter { !it.date.isAfter(today) }
                        .reversed()
                        .forEach { day ->
                            DayRowItem(
                                day = day,
                                dailyGoal = dailyGoal,
                                today = today,
                                onClick = {
                                    val fmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
                                    val label = when (day.date) {
                                        today -> "Today"
                                        today.minusDays(1) -> "Yesterday"
                                        else -> day.date.format(fmt)
                                    }
                                    onOpenDay(day.date.toString(), label)
                                }
                            )
                        }
                }
            }
        }

        // 3. 7-Day Trend
        item(key = "week_trend_section") {
            SectionSpacerDivider()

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

        // 4. Month
        item(key = "month_section") {
            SectionSpacerDivider()

            Text(
                text = "Month",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        viewedMonth = viewedMonth.minusMonths(1)
                        selectedDate = viewedMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrailPalette.StoneSurface)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                        tint = TrailPalette.InkPrimary
                    )
                }
                Text(
                    text = viewedMonth.format(monthTitleFmt),
                    style = MaterialTheme.typography.titleMedium,
                    color = TrailPalette.InkPrimary
                )
                IconButton(
                    onClick = {
                        if (viewedMonth.isBefore(currentMonth)) {
                            viewedMonth = viewedMonth.plusMonths(1)
                            selectedDate = if (viewedMonth == currentMonth) today else viewedMonth.atDay(1)
                        }
                    },
                    enabled = viewedMonth.isBefore(currentMonth),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(TrailPalette.StoneSurface)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "Next month",
                        tint = if (viewedMonth.isBefore(currentMonth)) TrailPalette.InkPrimary else TrailPalette.InkDisabled
                    )
                }
            }

            Text(
                text = nf.format(viewedMonthTotal),
                style = MaterialTheme.typography.displayMedium,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$viewedMonthActiveDays active days · $viewedMonthGoalMet goals met",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))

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
                            Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                        } else {
                            val date = viewedMonth.atDay(dayNum)
                            val isFuture = date.isAfter(today)
                            val isSelected = date == selectedDate
                            val daySteps = entryMap[date.toString()]?.steps ?: 0
                            val goalMet = daySteps >= dailyGoal
                            val dotColor = when {
                                isSelected -> TrailPalette.OnVermilion
                                isFuture || daySteps == 0 -> Color.Transparent
                                goalMet -> TrailPalette.ForestGreen
                                else -> TrailPalette.InkPrimary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) TrailPalette.Vermilion else Color.Transparent)
                                    .clickable(enabled = !isFuture) { selectedDate = date },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isSelected -> TrailPalette.OnVermilion
                                            isFuture -> TrailPalette.InkDisabled
                                            else -> TrailPalette.InkPrimary
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            val selectedLabel = when (selectedDate) {
                today -> "Today · ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
                today.minusDays(1) -> "Yesterday · ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()))}"
                else -> selectedDate.format(selectedFmt)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TrailPalette.StoneSurface)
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
                            color = TrailPalette.Vermilion
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "View walks",
                            tint = TrailPalette.Vermilion,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = nf.format(selectedSteps),
                    style = MaterialTheme.typography.headlineSmall,
                    color = if (selectedSteps >= dailyGoal) TrailPalette.ForestGreen else TrailPalette.InkPrimary
                )
            }
        }

        // 5. Month Trend
        item(key = "month_trend_section") {
            SectionSpacerDivider()

            val monthAvg = viewedMonthTotal / viewedMonthElapsedDays
            val monthDeltaText = formatDeltaCaption(
                current = viewedMonthTotal,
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
                text = "${viewedMonth.format(monthTitleFmt)} · $monthDeltaText",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Spacer(modifier = Modifier.height(16.dp))

            MonthlyDailyTrendBars(
                days = viewedMonthDays,
                dailyGoal = dailyGoal,
                today = today
            )
        }

        // 6. 6-Month Trend
        item(key = "six_month_trend_section") {
            SectionSpacerDivider()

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
private fun SectionSpacerDivider() {
    Spacer(modifier = Modifier.height(26.dp))
    HorizontalDivider(color = TrailPalette.RuleLine)
    Spacer(modifier = Modifier.height(22.dp))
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
                                    else -> TrailPalette.InkPrimary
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
                        color = if (item.highlight) TrailPalette.Vermilion else TrailPalette.InkSecondary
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
                        date == today -> TrailPalette.Vermilion
                        steps >= dailyGoal -> TrailPalette.ForestGreen
                        else -> TrailPalette.InkPrimary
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

@Composable
private fun AnalyticsMetric(value: String, label: String) {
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

@Composable
private fun MinimalWeekBars(
    days: List<WeeklyDayRow>,
    dailyGoal: Int,
    today: LocalDate
) {
    val maxSteps = max(dailyGoal, days.maxOfOrNull { it.steps } ?: dailyGoal).coerceAtLeast(1)
    val goalRatio = (dailyGoal.toFloat() / maxSteps).coerceIn(0.1f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            // Goal baseline reference line
            HorizontalDivider(
                color = TrailPalette.RuleLine.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = (82f * goalRatio).dp)
            )
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val ratio = (day.steps.toFloat() / maxSteps).coerceIn(0f, 1f)
                    val barDp = if (day.steps == 0) 6.dp else (82f * ratio).coerceAtLeast(12f).dp
                    val color = when {
                        day.steps >= dailyGoal -> TrailPalette.ForestGreen
                        day.steps > 0 -> TrailPalette.Vermilion
                        else -> TrailPalette.StoneSurface
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(12.dp)
                                .height(barDp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                .background(color)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = TrailPalette.RuleLine)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { day ->
                val label = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (day.date == today) TrailPalette.Vermilion else TrailPalette.InkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun DayRowItem(
    day: WeeklyDayRow,
    dailyGoal: Int,
    today: LocalDate,
    onClick: () -> Unit
) {
    val nf = NumberFormat.getIntegerInstance()
    val fmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    val dayLabel = when (day.date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.date.format(fmt)
    }
    val goalMet = day.steps >= dailyGoal
    val mappedKm = day.walks.sumOf { it.distanceMeters } / 1000.0
    val estKm = (day.steps * 0.74) / 1000.0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(TrailPalette.StoneSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            val sub = if (day.walks.isNotEmpty()) {
                "%.2f km · %d walk%s".format(
                    mappedKm,
                    day.walks.size,
                    if (day.walks.size == 1) "" else "s"
                )
            } else {
                "~%.1f km".format(estKm)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (day.walks.isNotEmpty()) TrailPalette.Vermilion else TrailPalette.InkSecondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open day",
                    tint = if (day.walks.isNotEmpty()) TrailPalette.Vermilion else TrailPalette.InkSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            text = nf.format(day.steps),
            style = MaterialTheme.typography.headlineSmall,
            color = if (goalMet) TrailPalette.ForestGreen else TrailPalette.InkPrimary
        )
    }
}
