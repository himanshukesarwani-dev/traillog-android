package com.traillog.steps.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.LiveWalkSnapshot
import com.traillog.steps.data.PermissionReadiness
import com.traillog.steps.data.RouteLapAnalyzer
import com.traillog.steps.data.TrackingStatus
import com.traillog.steps.data.WalkSession
import com.traillog.steps.ui.components.OsmRouteMapView
import com.traillog.steps.ui.components.RoutePathThumbnail
import com.traillog.steps.ui.components.WalkSessionItem
import com.traillog.steps.ui.theme.TrailPalette
import java.text.NumberFormat
import kotlin.math.max

@Composable
fun TodayScreen(
    todayEntry: DailyStepEntry?,
    todayWalks: List<WalkSession>,
    liveWalk: LiveWalkSnapshot,
    dailyGoal: Int,
    trackingStatus: TrackingStatus,
    readiness: PermissionReadiness,
    onRequestCorePermissions: () -> Unit,
    onRequestBackgroundLocation: () -> Unit,
    onRequestUnrestrictedBattery: () -> Unit,
    onOpenLiveWalk: () -> Unit,
    onOpenWalk: (WalkSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val nf = NumberFormat.getIntegerInstance()
    val todaySteps = todayEntry?.steps ?: 0
    val stepProgress = if (dailyGoal > 0) (todaySteps.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f
    val goalMet = todaySteps >= dailyGoal
    val mappedMetersToday = todayWalks
        .filter { !liveWalk.isRecording || it.id != liveWalk.resumingWalkId }
        .sumOf { it.distanceMeters } +
        if (liveWalk.isRecording && liveWalk.resumingWalkId > 0L) liveWalk.distanceMeters else 0.0
    val visibleTodayWalks = todayWalks.filter { !liveWalk.isRecording || it.id != liveWalk.resumingWalkId }
    val displayKm = if (mappedMetersToday > 0.0) mappedMetersToday / 1000.0 else (todaySteps * 0.74) / 1000.0
    val liveActiveMin = if (liveWalk.isRecording && liveWalk.distanceMeters >= 30.0) {
        (liveWalk.activeDurationMs() / 60_000L).toInt()
    } else {
        0
    }
    val walkMinutes = visibleTodayWalks.sumOf { max(1, (it.durationMs / 60_000L).toInt()) } + liveActiveMin
    val estimatedMoveMin = max(walkMinutes, (todaySteps / 105f).toInt())
    val moveProgress = (estimatedMoveMin / 45f).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (trackingStatus == TrackingStatus.SENSOR_UNAVAILABLE) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TrailPalette.StoneSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Step and motion sensors are unavailable on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        val setupAction: Pair<String, () -> Unit>? = when {
            trackingStatus == TrackingStatus.PERMISSION_REQUIRED ->
                "Enable Step & Location Tracking" to onRequestCorePermissions
            trackingStatus == TrackingStatus.ACTIVE && (!readiness.hasFineLocation || !readiness.hasNotifications) ->
                "Enable Precise Location for Maps" to onRequestCorePermissions
            trackingStatus == TrackingStatus.ACTIVE && !readiness.hasBackgroundLocation ->
                "Allow Background Location \"All the time\"" to onRequestBackgroundLocation
            trackingStatus == TrackingStatus.ACTIVE && !readiness.isBatteryUnrestricted ->
                "Turn Off Battery Restrictions" to onRequestUnrestrictedBattery
            else -> null
        }

        if (setupAction != null) {
            Button(
                onClick = setupAction.second,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrailPalette.FitBlue,
                    contentColor = TrailPalette.OnVermilion
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            ) {
                Text(
                    text = setupAction.first,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // Google Fit Hero: Concentric Dual Progress Rings
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            FitConcentricGoalGauge(
                steps = todaySteps,
                dailyGoal = dailyGoal,
                stepProgress = if (todaySteps > 0) stepProgress.coerceAtLeast(0.03f) else 0f,
                moveProgress = if (estimatedMoveMin > 0) moveProgress.coerceAtLeast(0.04f) else 0f,
                goalMet = goalMet,
                formattedSteps = nf.format(todaySteps),
                formattedGoal = nf.format(dailyGoal)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Google Fit Tonal 3-Stat Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = TrailPalette.StoneSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FitDayStat(
                    value = "%.2f".format(displayKm),
                    unit = "km",
                    label = if (mappedMetersToday > 0.0) "Mapped" else "Distance",
                    accentColor = TrailPalette.FitBlue,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(TrailPalette.RuleLine)
                )
                FitDayStat(
                    value = "$walkMinutes",
                    unit = "min",
                    label = "Walk time",
                    accentColor = TrailPalette.FitEmerald,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(34.dp)
                        .background(TrailPalette.RuleLine)
                )
                FitDayStat(
                    value = todayWalks.size.toString(),
                    unit = "",
                    label = if (todayWalks.size == 1) "Walk" else "Walks",
                    accentColor = TrailPalette.InkPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Walks today",
                style = MaterialTheme.typography.headlineSmall,
                color = TrailPalette.InkPrimary
            )
            if (visibleTodayWalks.isNotEmpty()) {
                Text(
                    text = "${visibleTodayWalks.size} ${if (visibleTodayWalks.size == 1) "session" else "sessions"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrailPalette.InkSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (liveWalk.isRecording && liveWalk.points.size >= 2 && liveWalk.distanceMeters >= 30.0) {
            val liveLapSummary = remember(liveWalk.points.size) {
                RouteLapAnalyzer.analyze(liveWalk.points)
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TrailPalette.StoneSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenLiveWalk)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(TrailPalette.DayMapCanvas)
                    ) {
                        RoutePathThumbnail(
                            points = liveWalk.points,
                            lapSummary = liveLapSummary,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (liveWalk.points.size >= 2) {
                            OsmRouteMapView(
                                points = liveWalk.points,
                                lapSummary = liveLapSummary,
                                interactive = false,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = onOpenLiveWalk)
                            )
                        }
                        if (liveLapSummary.completedRounds >= 1) {
                            val badgeLabel = when {
                                liveLapSummary.completedRounds >= 2 -> "${liveLapSummary.completedRounds} rounds"
                                else -> "1 round"
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(TrailPalette.PuttyGround.copy(alpha = 0.90f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TrailPalette.FitBlue
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val liveRoundPrefix = if (liveLapSummary.completedRounds >= 2) {
                            "${liveLapSummary.completedRounds} rounds · "
                        } else if (liveLapSummary.completedRounds == 1 && liveLapSummary.hasTrailingPartial) {
                            "Round 2 · "
                        } else {
                            ""
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Walking now · $liveRoundPrefix%.2f km".format(liveWalk.distanceMeters / 1000.0),
                                style = MaterialTheme.typography.titleMedium,
                                color = TrailPalette.FitBlue
                            )
                            Text(
                                text = "Saves automatically when you stop",
                                style = MaterialTheme.typography.labelMedium,
                                color = TrailPalette.InkSecondary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Map",
                                style = MaterialTheme.typography.labelLarge,
                                color = TrailPalette.FitBlue
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = "Open live map",
                                tint = TrailPalette.FitBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (visibleTodayWalks.isEmpty() && !liveWalk.isRecording) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = TrailPalette.StoneSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No outdoor walks recorded yet today. Carry your phone on a walk and your route appears here automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                visibleTodayWalks.forEach { walk ->
                    WalkSessionItem(
                        walk = walk,
                        onClick = { onOpenWalk(walk) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
private fun FitConcentricGoalGauge(
    steps: Int,
    dailyGoal: Int,
    stepProgress: Float,
    moveProgress: Float,
    goalMet: Boolean,
    formattedSteps: String,
    formattedGoal: String
) {
    val outerColor = TrailPalette.FitEmerald
    val innerColor = TrailPalette.FitBlue
    val animatedStepSweep by animateFloatAsState(
        targetValue = stepProgress * 360f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "outerRingSweep"
    )
    val animatedMoveSweep by animateFloatAsState(
        targetValue = moveProgress * 360f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "innerRingSweep"
    )
    val pct = if (dailyGoal > 0) ((steps.toFloat() / dailyGoal) * 100f).toInt() else 0

    Box(
        modifier = Modifier.size(238.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 13.dp.toPx()
            val innerStroke = 11.dp.toPx()
            val ringGap = 7.dp.toPx()

            val outerInset = outerStroke / 2f + 4.dp.toPx()
            val outerDiameter = size.minDimension - outerInset * 2f
            drawArc(
                color = outerColor.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(outerDiameter, outerDiameter),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            if (animatedStepSweep > 0f) {
                drawArc(
                    color = outerColor,
                    startAngle = -90f,
                    sweepAngle = animatedStepSweep,
                    useCenter = false,
                    topLeft = Offset(outerInset, outerInset),
                    size = Size(outerDiameter, outerDiameter),
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                )
            }

            val innerInset = outerInset + outerStroke / 2f + ringGap + innerStroke / 2f
            val innerDiameter = size.minDimension - innerInset * 2f
            drawArc(
                color = innerColor.copy(alpha = 0.16f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(innerDiameter, innerDiameter),
                style = Stroke(width = innerStroke, cap = StrokeCap.Round)
            )
            if (animatedMoveSweep > 0f) {
                drawArc(
                    color = innerColor,
                    startAngle = -90f,
                    sweepAngle = animatedMoveSweep,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(innerDiameter, innerDiameter),
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 36.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(outerColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Goal",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrailPalette.InkSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(innerColor)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Move",
                        style = MaterialTheme.typography.labelSmall,
                        color = TrailPalette.InkSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formattedSteps,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = if (formattedSteps.length >= 6) 34.sp else 40.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = TrailPalette.InkPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (goalMet) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = outerColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Goal met",
                        style = MaterialTheme.typography.labelMedium,
                        color = outerColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Text(
                    text = "$pct% of $formattedGoal",
                    style = MaterialTheme.typography.labelMedium,
                    color = TrailPalette.InkSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FitDayStat(
    value: String,
    unit: String,
    label: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = accentColor
            )
            if (unit.isNotEmpty()) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TrailPalette.InkSecondary
        )
    }
}
