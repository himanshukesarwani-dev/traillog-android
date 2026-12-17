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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.WalkSession
import com.traillog.steps.data.WeeklyDayRow
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.ui.components.formatDuration
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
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
    var selectedWeekIdx by remember { mutableStateOf(0) }
    var viewedMonth by remember { mutableStateOf(currentMonth) }
    var selectedDate by remember { mutableStateOf(today) }

    val entryMap = remember(entries) { entries.associateBy { it.date } }
    val walksByDate = remember(walks) { walks.groupBy { it.date } }
    val nf = NumberFormat.getIntegerInstance()
    val monthTitleFmt = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
    val selectedFmt = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
    val rangeFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

    val clampedWeekIdx = selectedWeekIdx.coerceIn(0, (weeks.lastIndex).coerceAtLeast(0))
    val activeWeek = weeks.getOrNull(clampedWeekIdx)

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

    val selectedKey = selectedDate.toString()
    val selectedSteps = entryMap[selectedKey]?.steps ?: 0
    val selectedWalks = walksByDate[selectedKey].orEmpty()
    val mappedKm = selectedWalks.sumOf { it.distanceMeters } / 1000.0
    val estKm = (selectedSteps * 0.74) / 1000.0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // 1. Last 7 Days first: what we did in the past week
        if (activeWeek != null) {
            item(key = "week_section") {
                val weekKm = if (activeWeek.totalDistanceMeters > 0.0) {
                    activeWeek.totalDistanceMeters / 1000.0
                } else {
                    (activeWeek.totalSteps * 0.74) / 1000.0
                }
                val weekWalkLabel = if (activeWeek.totalDurationMs > 0L) {
                    formatDuration(activeWeek.totalDurationMs, fallbackMin = 1)
                } else {
                    "0m"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (clampedWeekIdx == 0) "Last 7 Days" else "7-Day Window",
                            style = MaterialTheme.typography.headlineSmall,
                            color = TrailPalette.InkPrimary
                        )
                        Text(
                            text = "${activeWeek.weekStart.format(rangeFmt)} - ${activeWeek.weekEnd.format(rangeFmt)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TrailPalette.InkSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { if (clampedWeekIdx < weeks.lastIndex) selectedWeekIdx = clampedWeekIdx + 1 },
                            enabled = clampedWeekIdx < weeks.lastIndex,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrailPalette.StoneSurface)
                                .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(12.dp))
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TrailPalette.StoneSurface)
                                .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(12.dp))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next 7 days",
                                tint = if (clampedWeekIdx > 0) TrailPalette.InkPrimary else TrailPalette.InkDisabled
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = nf.format(activeWeek.totalSteps),
                    style = MaterialTheme.typography.displayMedium,
                    color = TrailPalette.InkPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "%.1f km · %s walked · %d %s · %d/%d goals".format(
                        weekKm,
                        weekWalkLabel,
                        activeWeek.walks.size,
                        if (activeWeek.walks.size == 1) "walk" else "walks",
                        activeWeek.goalMetDays,
                        7
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary
                )

                Spacer(modifier = Modifier.height(18.dp))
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

        // 2. Goal Streak
        item(key = "streak_section") {
            if (activeWeek != null) {
                SectionSpacerDivider()
            }
            GoalStreakCard(
                analytics = analytics,
                dailyGoal = dailyGoal,
                today = today,
                nf = nf
            )
        }

        // 3. Calendar
        item(key = "month_section") {
            SectionSpacerDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = viewedMonth.format(monthTitleFmt),
                        style = MaterialTheme.typography.headlineSmall,
                        color = TrailPalette.InkPrimary
                    )
                    Text(
                        text = "${nf.format(viewedMonthTotal)} steps · $viewedMonthActiveDays days · $viewedMonthGoalMet goals",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TrailPalette.InkSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = {
                            viewedMonth = viewedMonth.minusMonths(1)
                            selectedDate = viewedMonth.atEndOfMonth().let { if (it.isAfter(today)) today else it }
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TrailPalette.StoneSurface)
                            .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous month",
                            tint = TrailPalette.InkPrimary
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
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TrailPalette.StoneSurface)
                            .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next month",
                            tint = if (viewedMonth.isBefore(currentMonth)) TrailPalette.InkPrimary else TrailPalette.InkDisabled
                        )
                    }
                }
            }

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
                            Box(modifier = Modifier.weight(1f).aspectRatio(0.95f))
                        } else {
                            val date = viewedMonth.atDay(dayNum)
                            val isFuture = date.isAfter(today)
                            val isSelected = date == selectedDate
                            val daySteps = entryMap[date.toString()]?.steps ?: 0
                            val goalMet = daySteps >= dailyGoal
                            val stepLabel = if (isFuture) "" else formatCompactCalendarSteps(daySteps)
                            val stepColor = when {
                                isSelected -> TrailPalette.PuttyGround.copy(alpha = 0.85f)
                                isFuture || daySteps == 0 -> Color.Transparent
                                goalMet -> TrailPalette.Vermilion
                                else -> TrailPalette.InkSecondary
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.95f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) TrailPalette.InkPrimary else Color.Transparent)
                                    .clickable(enabled = !isFuture) { selectedDate = date },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontSize = 13.sp,
                                            lineHeight = 15.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isSelected -> TrailPalette.PuttyGround
                                            isFuture -> TrailPalette.InkDisabled
                                            else -> TrailPalette.InkPrimary
                                        }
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
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GoalStreakCard(
    analytics: OverallAnalytics,
    dailyGoal: Int,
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

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (analytics.todayStreakActive) TrailPalette.VermilionTint else TrailPalette.StoneElevated,
                    border = BorderStroke(1.dp, TrailPalette.RuleLine)
                ) {
                    Text(
                        text = if (analytics.todayStreakActive) "Goal met today" else "In progress",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (analytics.todayStreakActive) TrailPalette.Vermilion else TrailPalette.InkSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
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
                                        active -> TrailPalette.InkPrimary
                                        else -> TrailPalette.PuttyGround
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isToday && !active) TrailPalette.Vermilion else TrailPalette.RuleLine,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Goal met",
                                    tint = TrailPalette.PuttyGround,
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

@Composable
private fun SectionSpacerDivider() {
    Spacer(modifier = Modifier.height(24.dp))
    HorizontalDivider(color = TrailPalette.RuleLine)
    Spacer(modifier = Modifier.height(20.dp))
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
                        day.steps >= dailyGoal -> TrailPalette.Vermilion
                        day.steps > 0 -> TrailPalette.InkPrimary.copy(alpha = 0.65f)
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
                        color = if (day.date == today) TrailPalette.InkPrimary else TrailPalette.InkSecondary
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
            .border(1.dp, TrailPalette.RuleLine, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = TrailPalette.InkPrimary
                )
                if (goalMet) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(TrailPalette.Vermilion)
                    )
                }
            }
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
                    color = TrailPalette.InkSecondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = "Open day",
                    tint = TrailPalette.InkSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Text(
            text = nf.format(day.steps),
            style = MaterialTheme.typography.headlineSmall,
            color = TrailPalette.InkPrimary
        )
    }
}

internal fun formatCompactCalendarSteps(steps: Int): String {
    if (steps <= 0) return ""
    if (steps < 1_000) return steps.toString()
    val tenths = (steps + 50) / 100
    return "${tenths / 10}.${tenths % 10}k"
}
