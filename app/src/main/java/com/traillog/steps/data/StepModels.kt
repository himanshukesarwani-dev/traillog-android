package com.traillog.steps.data

import com.traillog.steps.sensor.AutoWalkTracker
import java.time.LocalDate

enum class WalkTag(val label: String) {
    NONE(""),
    MORNING("Morning"),
    LUNCH("Lunch"),
    EVENING("Evening"),
    TRAIL("Trail"),
    ERRANDS("Errands"),
    GYM("Gym");

    companion object {
        fun fromLabel(raw: String): WalkTag =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class DailyStepEntry(
    val date: String,
    val steps: Int,
    val note: String,
    val tag: WalkTag,
    val updatedAt: String
)

data class RoutePoint(
    val lat: Double,
    val lng: Double,
    val timestampMs: Long,
    val accuracyM: Float = 0f
)

data class WalkBreak(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val lat: Double? = null,
    val lng: Double? = null
) {
    val durationMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
}

object WalkBreakAnalyzer {
    private const val MIN_EXPLICIT_BREAK_MS = 30_000L
    private const val MIN_INFERRED_GAP_BREAK_MS = 120_000L
    private const val MAX_INFERRED_BREAK_DRIFT_M = 85.0
    private const val MAX_INFERRED_BREAK_SPEED_MPS = 0.25

    fun resolveEffectiveBreaks(
        walkStartMs: Long,
        walkEndMs: Long,
        points: List<RoutePoint>,
        explicitBreaks: List<WalkBreak>
    ): List<WalkBreak> {
        if (walkEndMs <= walkStartMs) return emptyList()
        val raw = if (explicitBreaks.isNotEmpty()) {
            explicitBreaks
        } else {
            inferFromPointGaps(points)
        }
        val clamped = raw
            .mapNotNull { b ->
                val s = b.startTimeMs.coerceIn(walkStartMs, walkEndMs)
                val e = b.endTimeMs.coerceIn(walkStartMs, walkEndMs)
                if (e - s >= MIN_EXPLICIT_BREAK_MS) {
                    WalkBreak(s, e, b.lat, b.lng)
                } else {
                    null
                }
            }
            .sortedBy { it.startTimeMs }

        if (clamped.size <= 1) return clamped
        val merged = mutableListOf<WalkBreak>()
        for (b in clamped) {
            val prev = merged.lastOrNull()
            if (prev != null && b.startTimeMs <= prev.endTimeMs) {
                merged[merged.lastIndex] = prev.copy(
                    endTimeMs = maxOf(prev.endTimeMs, b.endTimeMs),
                    lat = prev.lat ?: b.lat,
                    lng = prev.lng ?: b.lng
                )
            } else {
                merged.add(b)
            }
        }
        return merged
    }

    private fun inferFromPointGaps(points: List<RoutePoint>): List<WalkBreak> {
        if (points.size < 2) return emptyList()
        val out = mutableListOf<WalkBreak>()
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val cur = points[i]
            val gapMs = cur.timestampMs - prev.timestampMs
            if (gapMs < MIN_INFERRED_GAP_BREAK_MS) continue
            val distM = AutoWalkTracker.haversineMeters(prev.lat, prev.lng, cur.lat, cur.lng)
            val speedMps = distM / (gapMs / 1000.0)
            if (distM <= MAX_INFERRED_BREAK_DRIFT_M && speedMps <= MAX_INFERRED_BREAK_SPEED_MPS) {
                out.add(
                    WalkBreak(
                        startTimeMs = prev.timestampMs,
                        endTimeMs = cur.timestampMs,
                        lat = prev.lat,
                        lng = prev.lng
                    )
                )
            }
        }
        return out
    }
}

data class WalkSession(
    val id: Long = 0L,
    val date: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val steps: Int,
    val distanceMeters: Double,
    val points: List<RoutePoint>,
    val breaks: List<WalkBreak> = emptyList()
) {
    val elapsedSpanMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
    val effectiveBreaks: List<WalkBreak>
        get() = WalkBreakAnalyzer.resolveEffectiveBreaks(startTimeMs, endTimeMs, points, breaks)
    val totalBreakMs: Long
        get() = effectiveBreaks.sumOf { it.durationMs }.coerceAtMost(elapsedSpanMs)
    val durationMs: Long
        get() = (elapsedSpanMs - totalBreakMs).coerceAtLeast(0L)
}

data class LiveWalkSnapshot(
    val isRecording: Boolean = false,
    val resumingWalkId: Long = 0L,
    val startTimeMs: Long = 0L,
    val steps: Int = 0,
    val distanceMeters: Double = 0.0,
    val points: List<RoutePoint> = emptyList(),
    val breaks: List<WalkBreak> = emptyList()
) {
    fun activeDurationMs(nowMs: Long = System.currentTimeMillis()): Long {
        if (!isRecording || startTimeMs <= 0L) return 0L
        val endMs = points.lastOrNull()?.timestampMs?.coerceAtLeast(startTimeMs)
            ?: nowMs.coerceAtLeast(startTimeMs)
        val span = (endMs - startTimeMs).coerceAtLeast(0L)
        val breakMs = WalkBreakAnalyzer.resolveEffectiveBreaks(startTimeMs, endMs, points, breaks)
            .sumOf { it.durationMs }
            .coerceAtMost(span)
        return (span - breakMs).coerceAtLeast(0L)
    }
}

data class PermissionReadiness(
    val hasActivityRecognition: Boolean,
    val hasFineLocation: Boolean,
    val hasBackgroundLocation: Boolean,
    val hasNotifications: Boolean,
    val isBatteryUnrestricted: Boolean
) {
    val isFullyHandsFree: Boolean
        get() = hasActivityRecognition &&
            hasFineLocation &&
            hasBackgroundLocation &&
            hasNotifications &&
            isBatteryUnrestricted
}

data class WeeklySummary(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val label: String,
    val totalSteps: Int,
    val totalDistanceMeters: Double,
    val totalDurationMs: Long,
    val goalMetDays: Int,
    val activeDays: Int,
    val dailyAverage: Int,
    val walks: List<WalkSession>,
    val days: List<WeeklyDayRow>
)

data class WeeklyDayRow(
    val date: LocalDate,
    val steps: Int,
    val note: String,
    val tag: WalkTag,
    val walks: List<WalkSession>
)

data class OverallAnalytics(
    val totalSteps: Int,
    val totalDistanceKm: Double,
    val dailyAverage: Int,
    val activeDays: Int,
    val goalMetDays: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val todayStreakActive: Boolean,
    val lastSevenStreakDays: List<Boolean>,
    val bestDaySteps: Int,
    val bestDayLabel: String,
    val totalRoutesMapped: Int,
    val monthlyTotals: List<Pair<String, Int>>
)

data class SocialGroup(
    val id: String,
    val name: String,
    val inviteCode: String,
    val memberCount: Int
)

data class LeaderboardEntry(
    val deviceId: String,
    val displayName: String,
    val totalSteps: Int,
    val totalMeters: Double,
    val activeDays: Int,
    val routeCount: Int = 0,
    val isLiveWalking: Boolean = false,
    val previewPoints: List<RoutePoint> = emptyList(),
    val isMe: Boolean
)

data class MemberRoute(
    val remoteId: Long,
    val deviceId: String,
    val displayName: String = "",
    val date: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val steps: Int,
    val distanceMeters: Double,
    val points: List<RoutePoint>,
    val breaks: List<WalkBreak> = emptyList(),
    val isLive: Boolean = false
) {
    fun toWalkSession(): WalkSession = WalkSession(
        id = remoteId,
        date = date,
        title = title,
        startTimeMs = startTimeMs,
        endTimeMs = endTimeMs,
        steps = steps,
        distanceMeters = distanceMeters,
        points = points,
        breaks = breaks
    )
}

data class CloudConfig(
    val supabaseUrl: String,
    val supabaseAnonKey: String,
    val athleteName: String,
    val deviceId: String
) {
    val isConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") && supabaseAnonKey.length > 20
}

enum class TrackingStatus {
    ACTIVE,
    PERMISSION_REQUIRED,
    SENSOR_UNAVAILABLE,
    PAUSED
}
