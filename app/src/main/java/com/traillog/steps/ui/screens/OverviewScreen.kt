package com.traillog.steps.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import java.util.Locale
import kotlin.math.max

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

    val entryMap = remember(entries) { entries.associateBy { it.date } }
    val walksByDate = remember(walks) { walks.groupBy { it.date } }
    val nf = NumberFormat.getIntegerInstance()
    val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val selectedFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    val firstOfMonth = viewedMonth.atDay(1)
    val startPad = firstOfMonth.dayOfWeek.value - 1
    val daysInMonth = viewedMonth.lengthOfMonth()
    val totalSlots = ((startPad + daysInMonth + 6) / 7) * 7
    val rowsCount = totalSlots / 7

    val selectedKey = selectedDate.toString()
    val selectedSteps = entryMap[selectedKey]?.steps ?: 0
    val selectedWalks = walksByDate[selectedKey].orEmpty()
    val mappedKm = selectedWalks.sumOf { it.distanceMeters } / 1000.0
    val estKm = (selectedSteps * 0.74) / 1000.0
    val maxMonth = analytics.monthlyTotals.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // 1. Weekly Update first
        item(key = "weeks_header") {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Weekly",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        itemsIndexed(weeks, key = { _, w -> "week_${w.weekStart}" }) { idx, week ->
            Column(modifier = Modifier.fillMaxWidth()) {
                if (idx > 0) {
                    Spacer(modifier = Modifier.height(26.dp))
                }
                Text(
                    text = nf.format(week.totalSteps),
                    style = MaterialTheme.typography.displayMedium,
                    color = TrailPalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = week.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                    Text(
                        text = "${week.weekStart.format(rangeFmt)} – ${week.weekEnd.format(rangeFmt)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                MinimalWeekBars(days = week.days, dailyGoal = dailyGoal)
                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    week.days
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

        // 2. Monthly Calendar second
        item(key = "calendar_section") {
            Spacer(modifier = Modifier.height(26.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Calendar",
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

        // 3. Overall Analytics last
        item(key = "overall_analytics") {
            Spacer(modifier = Modifier.height(26.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Overall",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = nf.format(analytics.totalSteps),
                style = MaterialTheme.typography.displayMedium,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "all-time steps · ${analytics.activeDays} active days",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyticsMetric("%.1f km".format(analytics.totalDistanceKm), "Total distance")
                AnalyticsMetric(nf.format(analytics.dailyAverage), "Daily avg")
                AnalyticsMetric("${analytics.currentStreak}d", "Streak")
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyticsMetric(nf.format(analytics.bestDaySteps), "Best day")
                AnalyticsMetric(analytics.goalMetDays.toString(), "Goals met")
                AnalyticsMetric(analytics.totalRoutesMapped.toString(), "Routes")
            }

            Spacer(modifier = Modifier.height(24.dp))
            HorizontalDivider(color = TrailPalette.RuleLine)
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "6-Month Trend",
                style = MaterialTheme.typography.titleMedium,
                color = TrailPalette.InkPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    analytics.monthlyTotals.forEachIndexed { idx, (_, total) ->
                        val ratio = (total.toFloat() / maxMonth).coerceIn(0f, 1f)
                        val barDp = if (total == 0) 6.dp else (82f * ratio).coerceAtLeast(12f).dp
                        val isCurrent = idx == analytics.monthlyTotals.lastIndex
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(12.dp)
                                    .height(barDp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(
                                        when {
                                            total == 0 -> TrailPalette.StoneSurface
                                            isCurrent -> TrailPalette.Vermilion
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
                    analytics.monthlyTotals.forEach { (monthLabel, _) ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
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
    dailyGoal: Int
) {
    val maxSteps = max(dailyGoal, days.maxOfOrNull { it.steps } ?: dailyGoal).coerceAtLeast(1)
    val goalRatio = (dailyGoal.toFloat() / maxSteps).coerceIn(0.1f, 1f)
    val shortDay = listOf("M", "T", "W", "T", "F", "S", "S")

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
            shortDay.forEach { label ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = TrailPalette.InkSecondary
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
