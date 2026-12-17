package com.traillog.steps.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val rawProgress = if (dailyGoal > 0) (todaySteps.toFloat() / dailyGoal).coerceIn(0f, 1f) else 0f
    val displayProgress = if (todaySteps > 0) rawProgress.coerceAtLeast(0.035f) else 0f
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        if (trackingStatus == TrackingStatus.SENSOR_UNAVAILABLE) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TrailPalette.StoneSurface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Step and motion sensors are unavailable on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TrailPalette.InkSecondary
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
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TrailPalette.Vermilion,
                    contentColor = TrailPalette.OnVermilion
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
            ) {
                Text(
                    text = setupAction.first,
                    style = MaterialTheme.typography.labelLarge
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = nf.format(todaySteps),
            style = MaterialTheme.typography.displayLarge,
            color = TrailPalette.InkPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "steps today",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
            Text(
                text = if (goalMet) "Goal met · ${nf.format(dailyGoal)}" else "${(rawProgress * 100).toInt()}% of ${nf.format(dailyGoal)}",
                style = MaterialTheme.typography.labelMedium,
                color = if (goalMet) TrailPalette.Vermilion else TrailPalette.InkSecondary
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(TrailPalette.StoneSurface)
        ) {
            if (displayProgress > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(displayProgress)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (goalMet) TrailPalette.InkPrimary else TrailPalette.Vermilion)
                )
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            DayStat("%.2f km".format(displayKm), if (mappedMetersToday > 0.0) "Mapped today" else "Distance today")
            DayStat("${walkMinutes}m", "Walk time")
            DayStat(todayWalks.size.toString(), "Walks")
        }

        Spacer(modifier = Modifier.height(22.dp))
        HorizontalDivider(color = TrailPalette.RuleLine)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Walks Today",
            style = MaterialTheme.typography.headlineSmall,
            color = TrailPalette.InkPrimary
        )
        Spacer(modifier = Modifier.height(14.dp))

        if (liveWalk.isRecording && liveWalk.points.size >= 2 && liveWalk.distanceMeters >= 30.0) {
            val liveLapSummary = remember(liveWalk.points.size) {
                RouteLapAnalyzer.analyze(liveWalk.points)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(TrailPalette.StoneSurface)
                    .clickable(onClick = onOpenLiveWalk)
                    .padding(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                                color = TrailPalette.Vermilion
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
                            color = TrailPalette.Vermilion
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
                            color = TrailPalette.Vermilion
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Open live map",
                            tint = TrailPalette.Vermilion,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (visibleTodayWalks.isEmpty() && !liveWalk.isRecording) {
            Text(
                text = "Take your phone for an outdoor walk. Routes are mapped automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = TrailPalette.InkSecondary
            )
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
private fun DayStat(value: String, label: String) {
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
