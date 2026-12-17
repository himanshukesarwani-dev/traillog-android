package com.traillog.steps.data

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

data class WalkSession(
    val id: Long = 0L,
    val date: String,
    val title: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val steps: Int,
    val distanceMeters: Double,
    val points: List<RoutePoint>
) {
    val durationMs: Long get() = (endTimeMs - startTimeMs).coerceAtLeast(0L)
}

data class LiveWalkSnapshot(
    val isRecording: Boolean = false,
    val resumingWalkId: Long = 0L,
    val startTimeMs: Long = 0L,
    val steps: Int = 0,
    val distanceMeters: Double = 0.0,
    val points: List<RoutePoint> = emptyList()
)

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
        points = points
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
