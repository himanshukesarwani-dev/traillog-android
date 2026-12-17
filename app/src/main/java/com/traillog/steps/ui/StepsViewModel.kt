package com.traillog.steps.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.traillog.steps.data.CloudConfig
import com.traillog.steps.data.DailyStepEntry
import com.traillog.steps.data.LeaderboardEntry
import com.traillog.steps.data.LiveWalkSnapshot
import com.traillog.steps.data.OverallAnalytics
import com.traillog.steps.data.PermissionReadiness
import com.traillog.steps.data.SocialGroup
import com.traillog.steps.data.StepRepository
import com.traillog.steps.data.SupabaseSyncClient
import com.traillog.steps.data.TrackingStatus
import com.traillog.steps.data.WalkSession
import com.traillog.steps.data.WalkTag
import com.traillog.steps.data.WeeklyDayRow
import com.traillog.steps.data.WeeklySummary
import com.traillog.steps.sensor.StepCounterService
import com.traillog.steps.sensor.StepSnapshotWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

enum class LeaderboardPeriod(val label: String) {
    TODAY("Today"),
    WEEK("This Week")
}

class StepsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StepRepository.getInstance(application)
    private val syncClient = SupabaseSyncClient()

    val entries: StateFlow<List<DailyStepEntry>> = repository.entries
    val walks: StateFlow<List<WalkSession>> = repository.walks
    val liveWalk: StateFlow<LiveWalkSnapshot> = repository.liveWalk
    val dailyGoal: StateFlow<Int> = repository.dailyGoal
    val trackingEnabled: StateFlow<Boolean> = repository.trackingEnabled
    val darkTheme: StateFlow<Boolean> = repository.darkTheme
    val cloudConfig: StateFlow<CloudConfig> = repository.cloudConfig

    private val _trackingStatus = MutableStateFlow(resolveTrackingStatus())
    val trackingStatus: StateFlow<TrackingStatus> = _trackingStatus.asStateFlow()

    private val _readiness = MutableStateFlow(resolveReadiness())
    val readiness: StateFlow<PermissionReadiness> = _readiness.asStateFlow()

    private val _groups = MutableStateFlow<List<SocialGroup>>(emptyList())
    val groups: StateFlow<List<SocialGroup>> = _groups.asStateFlow()

    private val _selectedGroup = MutableStateFlow<SocialGroup?>(null)
    val selectedGroup: StateFlow<SocialGroup?> = _selectedGroup.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    private val _leaderboardPeriod = MutableStateFlow(LeaderboardPeriod.TODAY)
    val leaderboardPeriod: StateFlow<LeaderboardPeriod> = _leaderboardPeriod.asStateFlow()

    private val _syncBusy = MutableStateFlow(false)
    val syncBusy: StateFlow<Boolean> = _syncBusy.asStateFlow()

    private val _syncError = MutableStateFlow<String?>(null)
    val syncError: StateFlow<String?> = _syncError.asStateFlow()

    private val _pendingInviteCode = MutableStateFlow<String?>(null)
    val pendingInviteCode: StateFlow<String?> = _pendingInviteCode.asStateFlow()

    private val _lastSyncEpochMs = MutableStateFlow(0L)
    val lastSyncEpochMs: StateFlow<Long> = _lastSyncEpochMs.asStateFlow()

    private var realtimePollingJob: Job? = null

    fun syncPermissionsAndService() {
        val status = resolveTrackingStatus()
        _trackingStatus.value = status
        _readiness.value = resolveReadiness()
        val ctx = getApplication<Application>()
        if (status == TrackingStatus.ACTIVE) {
            StepCounterService.start(ctx, fromUi = true)
            StepCounterService.flushNow(ctx)
            StepSnapshotWorker.schedule(ctx)
        }
        if (repository.cloudConfig.value.isConfigured && _groups.value.isEmpty()) {
            refreshSocial(syncStepsFirst = true)
        }
    }

    fun toggleTracking(enabled: Boolean) {
        repository.setTrackingEnabled(enabled)
        val ctx = getApplication<Application>()
        if (enabled) {
            syncPermissionsAndService()
        } else {
            StepCounterService.stop(ctx)
            _trackingStatus.value = TrackingStatus.PAUSED
        }
    }

    fun saveNote(date: String, note: String, tag: WalkTag) {
        repository.saveNote(date, note, tag)
    }

    fun deleteEntry(date: String) {
        repository.deleteEntry(date)
    }

    fun deleteWalk(walkId: Long) {
        repository.deleteWalkSession(walkId)
    }

    fun startWalkNow() {
        StepCounterService.forceStartWalk(getApplication())
    }

    fun finishWalkNow() {
        StepCounterService.forceFinishWalk(getApplication())
    }

    fun updateDailyGoal(goal: Int) {
        repository.setDailyGoal(goal)
    }

    fun toggleDarkTheme(enabled: Boolean) {
        repository.setDarkTheme(enabled)
    }

    fun buildCsvExport(): String = repository.exportCsv()

    fun buildJsonExport(): String = repository.exportJson()

    fun importJsonBackup(rawJson: String, onDone: (Result<Pair<Int, Int>>) -> Unit) {
        val result = repository.importJson(rawJson)
        onDone(result)
    }

    fun handleDeepLinkInvite(rawUrlOrCode: String) {
        val code = SupabaseSyncClient.extractInviteCode(rawUrlOrCode)
        if (code.isNotBlank()) {
            _pendingInviteCode.value = code
        }
    }

    fun clearPendingInviteCode() {
        _pendingInviteCode.value = null
    }

    fun saveCloudSetup(
        url: String,
        anonKey: String,
        athleteName: String,
        onComplete: () -> Unit
    ) {
        repository.updateCloudConfig(url, anonKey, athleteName)
        _syncError.value = null
        if (repository.cloudConfig.value.isConfigured) {
            refreshSocial(syncStepsFirst = true)
        }
        onComplete()
    }

    fun updateAthleteName(name: String) {
        repository.updateAthleteName(name)
        if (repository.cloudConfig.value.isConfigured) {
            refreshSocial(syncStepsFirst = true)
        }
    }

    fun refreshSocial(syncStepsFirst: Boolean = true) {
        val cfg = repository.cloudConfig.value
        if (!cfg.isConfigured) return
        viewModelScope.launch {
            _syncBusy.value = true
            _syncError.value = null
            if (syncStepsFirst) {
                syncClient.syncDailyTotals(cfg, repository.entries.value, repository.walks.value)
                    .onFailure { _syncError.value = it.message }
            }
            syncClient.fetchMyGroups(cfg)
                .onSuccess { list ->
                    _groups.value = list
                    val currentId = _selectedGroup.value?.id
                    val target = list.firstOrNull { it.id == currentId } ?: list.firstOrNull()
                    _selectedGroup.value = target
                    if (target != null) {
                        loadLeaderboardForGroup(cfg, target.id, _leaderboardPeriod.value)
                    } else {
                        _leaderboard.value = emptyList()
                    }
                }
                .onFailure { err ->
                    _syncError.value = err.message ?: "Could not load groups"
                }
            _syncBusy.value = false
        }
    }

    fun startRealtimeLeaderboardPolling() {
        if (realtimePollingJob?.isActive == true) return
        realtimePollingJob = viewModelScope.launch {
            while (isActive) {
                val cfg = repository.cloudConfig.value
                val group = _selectedGroup.value
                if (cfg.isConfigured) {
                    val today = LocalDate.now().toString()
                    val todaySteps = repository.entries.value.firstOrNull { it.date == today }?.steps ?: 0
                    val todayMeters = repository.walks.value.filter { it.date == today }.sumOf { it.distanceMeters }
                    syncClient.syncTodayRealtime(cfg, today, todaySteps, todayMeters)
                    if (group != null) {
                        loadLeaderboardForGroup(cfg, group.id, _leaderboardPeriod.value)
                    }
                }
                delay(5_000L)
            }
        }
    }

    fun stopRealtimeLeaderboardPolling() {
        realtimePollingJob?.cancel()
        realtimePollingJob = null
    }

    fun selectGroup(group: SocialGroup) {
        _selectedGroup.value = group
        val cfg = repository.cloudConfig.value
        if (!cfg.isConfigured) return
        viewModelScope.launch {
            _syncBusy.value = true
            _syncError.value = null
            loadLeaderboardForGroup(cfg, group.id, _leaderboardPeriod.value)
            _syncBusy.value = false
        }
    }

    fun setLeaderboardPeriod(period: LeaderboardPeriod) {
        _leaderboardPeriod.value = period
        val cfg = repository.cloudConfig.value
        val group = _selectedGroup.value ?: return
        if (!cfg.isConfigured) return
        viewModelScope.launch {
            _syncBusy.value = true
            _syncError.value = null
            loadLeaderboardForGroup(cfg, group.id, period)
            _syncBusy.value = false
        }
    }

    fun createGroup(name: String, onSuccess: (SocialGroup) -> Unit, onError: (String) -> Unit) {
        val cfg = repository.cloudConfig.value
        if (!cfg.isConfigured) {
            onError("Connect Supabase first.")
            return
        }
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            onError("Enter a group name.")
            return
        }
        viewModelScope.launch {
            _syncBusy.value = true
            _syncError.value = null
            syncClient.syncDailyTotals(cfg, repository.entries.value, repository.walks.value)
            val code = SupabaseSyncClient.generateInviteCode()
            syncClient.createGroup(cfg, cleanName, code)
                .onSuccess { created ->
                    _groups.value = listOf(created) + _groups.value.filterNot { it.id == created.id }
                    _selectedGroup.value = created
                    loadLeaderboardForGroup(cfg, created.id, _leaderboardPeriod.value)
                    onSuccess(created)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Failed to create group"
                    _syncError.value = msg
                    onError(msg)
                }
            _syncBusy.value = false
        }
    }

    fun joinGroup(
        codeOrLink: String,
        onSuccess: (SocialGroup) -> Unit,
        onError: (String) -> Unit
    ) {
        val cfg = repository.cloudConfig.value
        if (!cfg.isConfigured) {
            onError("Connect Supabase first.")
            return
        }
        viewModelScope.launch {
            _syncBusy.value = true
            _syncError.value = null
            syncClient.syncDailyTotals(cfg, repository.entries.value, repository.walks.value)
            syncClient.joinGroupByCode(cfg, codeOrLink)
                .onSuccess { joined ->
                    _groups.value = listOf(joined) + _groups.value.filterNot { it.id == joined.id }
                    _selectedGroup.value = joined
                    _pendingInviteCode.value = null
                    loadLeaderboardForGroup(cfg, joined.id, _leaderboardPeriod.value)
                    onSuccess(joined)
                }
                .onFailure { err ->
                    val msg = err.message ?: "Could not join group"
                    _syncError.value = msg
                    onError(msg)
                }
            _syncBusy.value = false
        }
    }

    private suspend fun loadLeaderboardForGroup(
        cfg: CloudConfig,
        groupId: String,
        period: LeaderboardPeriod
    ) {
        val today = LocalDate.now()
        val start = when (period) {
            LeaderboardPeriod.TODAY -> today
            LeaderboardPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        }
        syncClient.fetchLeaderboard(
            config = cfg,
            groupId = groupId,
            startDate = start.toString(),
            endDate = today.toString()
        ).onSuccess { rows ->
            _leaderboard.value = rows
            _lastSyncEpochMs.value = System.currentTimeMillis()
        }.onFailure { err ->
            _syncError.value = err.message ?: "Failed to load leaderboard"
        }
    }

    fun currentStreak(entriesList: List<DailyStepEntry>, goal: Int): Int {
        val byDate = entriesList.associateBy { it.date }
        val today = LocalDate.now()
        val todaySteps = byDate[today.toString()]?.steps ?: 0
        var cursor = if (todaySteps >= goal) today else today.minusDays(1)
        var streak = 0
        while (true) {
            val steps = byDate[cursor.toString()]?.steps ?: 0
            if (steps >= goal) {
                streak++
                cursor = cursor.minusDays(1)
            } else {
                break
            }
        }
        return streak
    }

    fun buildWeeklySummaries(
        entriesList: List<DailyStepEntry>,
        walksList: List<WalkSession>,
        goal: Int
    ): List<WeeklySummary> = buildRollingSevenDaySummaries(
        entriesList = entriesList,
        walksList = walksList,
        goal = goal
    )

    fun buildOverallAnalytics(
        entriesList: List<DailyStepEntry>,
        walksList: List<WalkSession>,
        goal: Int
    ): OverallAnalytics {
        val totalSteps = entriesList.sumOf { it.steps }
        val activeEntries = entriesList.filter { it.steps > 0 }
        val activeDays = activeEntries.size
        val dailyAvg = if (activeDays > 0) totalSteps / activeDays else 0
        val goalMetDays = entriesList.count { it.steps >= goal }
        val streakStats = computeWalkStreakStats(entriesList, walksList)

        val walksByDate = walksList.groupBy { it.date }
        val totalKm = entriesList.sumOf { entry ->
            val dayWalks = walksByDate[entry.date].orEmpty()
            val mappedM = dayWalks.sumOf { it.distanceMeters }
            if (mappedM > 0.0) mappedM / 1000.0 else (entry.steps * 0.74) / 1000.0
        }

        val best = activeEntries.maxByOrNull { it.steps }
        val bestFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        val bestLabel = best?.let { e ->
            runCatching { LocalDate.parse(e.date).format(bestFmt) }.getOrNull() ?: e.date
        } ?: "--"

        val monthFmt = DateTimeFormatter.ofPattern("MMM", Locale.getDefault())
        val byMonth = entriesList
            .mapNotNull { e ->
                runCatching { YearMonth.from(LocalDate.parse(e.date)) to e.steps }.getOrNull()
            }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
        val currentMonth = YearMonth.now()
        val recentMonths = (5L downTo 0L).map { offset ->
            val ym = currentMonth.minusMonths(offset)
            val sum = byMonth[ym]?.sum() ?: 0
            ym.format(monthFmt) to sum
        }

        return OverallAnalytics(
            totalSteps = totalSteps,
            totalDistanceKm = totalKm,
            dailyAverage = dailyAvg,
            activeDays = activeDays,
            goalMetDays = goalMetDays,
            currentStreak = streakStats.currentStreak,
            bestStreak = streakStats.bestStreak,
            todayStreakActive = streakStats.todayActive,
            lastSevenStreakDays = streakStats.lastSevenActive,
            bestDaySteps = best?.steps ?: 0,
            bestDayLabel = bestLabel,
            totalRoutesMapped = walksList.size,
            monthlyTotals = recentMonths
        )
    }

    private fun resolveTrackingStatus(): TrackingStatus {
        val ctx = getApplication<Application>()
        val sensorManager = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) {
            return TrackingStatus.SENSOR_UNAVAILABLE
        }
        if (!repository.trackingEnabled.value) {
            return TrackingStatus.PAUSED
        }
        return if (hasActivityPermission(ctx)) {
            TrackingStatus.ACTIVE
        } else {
            TrackingStatus.PERMISSION_REQUIRED
        }
    }

    private fun resolveReadiness(): PermissionReadiness {
        val ctx = getApplication<Application>()
        val hasActivity = hasActivityPermission(ctx)
        val hasFine = ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasBg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val powerManager = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = powerManager.isIgnoringBatteryOptimizations(ctx.packageName)

        return PermissionReadiness(
            hasActivityRecognition = hasActivity,
            hasFineLocation = hasFine,
            hasBackgroundLocation = hasBg,
            hasNotifications = hasNotif,
            isBatteryUnrestricted = batteryOk
        )
    }

    private fun hasActivityPermission(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                ctx,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    companion object {
        internal const val MIN_STREAK_STEPS = 1_000

        internal data class StreakStats(
            val currentStreak: Int,
            val bestStreak: Int,
            val todayActive: Boolean,
            val lastSevenActive: List<Boolean>
        )

        /**
         * Builds daily walking streaks whenever the user logs any mapped walk or walks at least
         * 1,000 steps (~0.74 km), rather than requiring hitting the full daily target every day.
         */
        internal fun computeWalkStreakStats(
            entriesList: List<DailyStepEntry>,
            walksList: List<WalkSession>,
            today: LocalDate = LocalDate.now()
        ): StreakStats {
            val stepsByDate = entriesList.associate { it.date to it.steps }
            val walkDates = walksList.map { it.date }.toSet()

            fun qualifies(date: LocalDate): Boolean {
                if (date.isAfter(today)) return false
                val key = date.toString()
                return (stepsByDate[key] ?: 0) >= MIN_STREAK_STEPS || walkDates.contains(key)
            }

            val todayQualified = qualifies(today)
            var cursor = if (todayQualified) today else today.minusDays(1)
            var currentStreak = 0
            while (qualifies(cursor)) {
                currentStreak++
                cursor = cursor.minusDays(1)
            }

            val qualifiedDates = buildSet {
                entriesList.forEach { e ->
                    if (e.steps >= MIN_STREAK_STEPS) {
                        runCatching { LocalDate.parse(e.date) }.getOrNull()
                            ?.takeIf { !it.isAfter(today) }
                            ?.let(::add)
                    }
                }
                walksList.forEach { w ->
                    runCatching { LocalDate.parse(w.date) }.getOrNull()
                        ?.takeIf { !it.isAfter(today) }
                        ?.let(::add)
                }
            }.sorted()

            var bestStreak = currentStreak
            var runLen = 0
            var prevDate: LocalDate? = null
            for (d in qualifiedDates) {
                runLen = if (prevDate != null && d == prevDate.plusDays(1)) {
                    runLen + 1
                } else {
                    1
                }
                if (runLen > bestStreak) bestStreak = runLen
                prevDate = d
            }

            val lastSeven = (6L downTo 0L).map { offset -> qualifies(today.minusDays(offset)) }

            return StreakStats(
                currentStreak = currentStreak,
                bestStreak = bestStreak,
                todayActive = todayQualified,
                lastSevenActive = lastSeven
            )
        }

        internal fun buildRollingSevenDaySummaries(
            entriesList: List<DailyStepEntry>,
            walksList: List<WalkSession>,
            goal: Int,
            today: LocalDate = LocalDate.now()
        ): List<WeeklySummary> {
            val entryMap = entriesList.associateBy { it.date }
            val walksByDate = walksList.groupBy { it.date }

            val earliestDate = buildList {
                entriesList.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                    .forEach { if (!it.isAfter(today)) add(it) }
                walksList.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
                    .forEach { if (!it.isAfter(today)) add(it) }
            }.minOrNull() ?: today

            val spanDays = ChronoUnit.DAYS.between(earliestDate, today).coerceAtLeast(0L)
            val windowCount = (spanDays / 7L).toInt() + 1
            val rangeFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())

            return (0 until windowCount).map { idx ->
                val windowEnd = today.minusDays(idx * 7L)
                val windowStart = windowEnd.minusDays(6L)
                val days = (0L..6L).map { offset ->
                    val d = windowStart.plusDays(offset)
                    val key = d.toString()
                    val entry = entryMap[key]
                    WeeklyDayRow(
                        date = d,
                        steps = entry?.steps ?: 0,
                        note = entry?.note.orEmpty(),
                        tag = entry?.tag ?: WalkTag.NONE,
                        walks = walksByDate[key].orEmpty()
                    )
                }

                val windowWalks = days.flatMap { it.walks }
                val totalSteps = days.sumOf { it.steps }
                val totalDistance = windowWalks.sumOf { it.distanceMeters }
                val totalDuration = windowWalks.sumOf { it.durationMs }
                val goalMetDays = days.count { it.steps >= goal }
                val activeDays = days.count { it.steps > 0 }

                val label = when (idx) {
                    0 -> "Last 7 Days"
                    1 -> "Prior 7 Days"
                    else -> "${windowStart.format(rangeFormatter)} – ${windowEnd.format(rangeFormatter)}"
                }

                WeeklySummary(
                    weekStart = windowStart,
                    weekEnd = windowEnd,
                    label = label,
                    totalSteps = totalSteps,
                    totalDistanceMeters = totalDistance,
                    totalDurationMs = totalDuration,
                    goalMetDays = goalMetDays,
                    activeDays = activeDays,
                    dailyAverage = totalSteps / 7,
                    walks = windowWalks,
                    days = days
                )
            }
        }
    }
}
