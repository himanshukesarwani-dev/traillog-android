package com.traillog.steps.sensor

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.traillog.steps.data.LiveWalkSnapshot
import com.traillog.steps.data.RoutePoint
import com.traillog.steps.data.StepRepository
import com.traillog.steps.data.WalkSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class AutoWalkTracker(
    context: Context,
    private val repository: StepRepository,
    private val onStateUpdated: () -> Unit
) {
    private val appContext = context.applicationContext
    private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)
    private val powerManager =
        appContext.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val handler = Handler(Looper.getMainLooper())

    private var walkWakeLock: PowerManager.WakeLock? = null
    private val recentBursts = ArrayDeque<Pair<Long, Int>>()
    private val recentPings = ArrayDeque<Long>()
    private var activeWalkDate: String = ""
    private var walkStartTimeMs: Long = 0L
    private var lastStepTimeMs: Long = 0L
    private var walkSteps: Int = 0
    private var walkDistanceMeters: Double = 0.0
    private val walkPoints = mutableListOf<RoutePoint>()
    private var isRecording = false
    private var locationActive = false
    private var highSpeedStrikes = 0

    private val idleChecker = object : Runnable {
        override fun run() {
            if (!isRecording) return
            val now = System.currentTimeMillis()
            val today = LocalDate.now().toString()
            if (now - lastStepTimeMs >= IDLE_TIMEOUT_MS || today != activeWalkDate) {
                finishWalkIfActive()
            } else {
                handler.postDelayed(this, IDLE_CHECK_INTERVAL_MS)
            }
        }
    }

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            for (loc in result.locations) {
                handleLocation(loc)
            }
        }
    }

    fun isWalkActive(): Boolean = isRecording

    fun onStepDelta(delta: Int, nowMs: Long = System.currentTimeMillis()) {
        if (delta <= 0) return

        val today = LocalDate.now().toString()
        if (isRecording && today != activeWalkDate) {
            finishWalkIfActive()
        }

        if (isRecording) {
            walkSteps += delta
            lastStepTimeMs = nowMs
            publishLiveState()
            return
        }

        if (repository.isInVehicle()) {
            recentBursts.clear()
            recentPings.clear()
            return
        }

        recentBursts.addLast(nowMs to delta)
        while (recentBursts.isNotEmpty() && nowMs - recentBursts.first().first > BURST_WINDOW_MS) {
            recentBursts.removeFirst()
        }

        val rollingSteps = recentBursts.sumOf { it.second }
        if (rollingSteps >= BURST_START_STEPS) {
            val startMs = recentBursts.firstOrNull()?.first ?: nowMs
            recentBursts.clear()
            recentPings.clear()
            startWalk(startMs = startMs, initialSteps = rollingSteps, nowMs = nowMs)
        }
    }

    fun onStepDetectedPing(nowMs: Long = System.currentTimeMillis()) {
        if (isRecording) {
            lastStepTimeMs = nowMs
            return
        }
        recentPings.addLast(nowMs)
        while (recentPings.isNotEmpty() && nowMs - recentPings.first() > BURST_WINDOW_MS) {
            recentPings.removeFirst()
        }
        if (recentPings.size >= BURST_START_STEPS) {
            val startMs = recentPings.firstOrNull() ?: nowMs
            val buffered = recentBursts.sumOf { it.second }
            recentPings.clear()
            recentBursts.clear()
            startWalk(startMs = startMs, initialSteps = buffered, nowMs = nowMs)
        }
    }

    fun forceStartTestWalk(nowMs: Long = System.currentTimeMillis()) {
        if (isRecording) return
        recentPings.clear()
        recentBursts.clear()
        startWalk(startMs = nowMs, initialSteps = 0, nowMs = nowMs)
    }

    fun onActivityTransitionWalkStarted(nowMs: Long = System.currentTimeMillis()) {
        if (isRecording) {
            lastStepTimeMs = nowMs
            return
        }
        val buffered = recentBursts.sumOf { it.second }
        recentBursts.clear()
        startWalk(startMs = nowMs, initialSteps = buffered, nowMs = nowMs)
    }

    fun onActivityTransitionStill(nowMs: Long = System.currentTimeMillis()) {
        if (!isRecording) return
        // Give a short grace window after STILL before auto-saving
        if (nowMs - lastStepTimeMs >= 45_000L) {
            finishWalkIfActive()
        }
    }

    fun finishWalkIfActive() {
        if (!isRecording) return
        stopLocationUpdates()
        releaseWakeLock()
        handler.removeCallbacks(idleChecker)

        val endMs = lastStepTimeMs.coerceAtLeast(walkStartTimeMs)
        if (isGenuineOutdoorWalk()) {
            val session = WalkSession(
                date = activeWalkDate,
                title = buildWalkTitle(walkStartTimeMs),
                startTimeMs = walkStartTimeMs,
                endTimeMs = endMs,
                steps = walkSteps,
                distanceMeters = walkDistanceMeters,
                points = walkPoints.toList()
            )
            repository.saveWalkSession(session)
        }

        isRecording = false
        highSpeedStrikes = 0
        walkSteps = 0
        walkDistanceMeters = 0.0
        walkPoints.clear()
        repository.updateLiveWalk(LiveWalkSnapshot())
        onStateUpdated()
    }

    fun stop() {
        finishWalkIfActive()
    }

    private fun startWalk(startMs: Long, initialSteps: Int, nowMs: Long) {
        isRecording = true
        highSpeedStrikes = 0
        activeWalkDate = LocalDate.now().toString()
        walkStartTimeMs = startMs
        lastStepTimeMs = nowMs
        walkSteps = initialSteps
        walkDistanceMeters = 0.0
        walkPoints.clear()

        acquireWakeLock()
        seedLastFusedLocation(nowMs)
        startLocationUpdates()
        handler.removeCallbacks(idleChecker)
        handler.postDelayed(idleChecker, IDLE_CHECK_INTERVAL_MS)
        publishLiveState()
        onStateUpdated()
    }

    @SuppressLint("MissingPermission")
    private fun seedLastFusedLocation(nowMs: Long) {
        if (!hasLocationPermission()) return
        fusedClient.lastLocation.addOnSuccessListener { loc ->
            if (!isRecording || loc == null) return@addOnSuccessListener
            if (nowMs - loc.time <= SEED_MAX_AGE_MS &&
                (!loc.hasAccuracy() || loc.accuracy <= MAX_ACCURACY_M) &&
                walkPoints.isEmpty()
            ) {
                walkPoints.add(
                    RoutePoint(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        timestampMs = loc.time,
                        accuracyM = if (loc.hasAccuracy()) loc.accuracy else 0f
                    )
                )
                publishLiveState()
                onStateUpdated()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        if (locationActive || !hasLocationPermission()) return
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, GPS_INTERVAL_MS)
            .setMinUpdateIntervalMillis(GPS_MIN_INTERVAL_MS)
            .setMinUpdateDistanceMeters(GPS_MIN_DISTANCE_M)
            .setWaitForAccurateLocation(false)
            .build()

        runCatching {
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
            locationActive = true
        }
    }

    private fun stopLocationUpdates() {
        if (!locationActive) return
        runCatching {
            fusedClient.removeLocationUpdates(locationCallback)
        }
        locationActive = false
    }

    private fun handleLocation(location: Location) {
        if (!isRecording) return
        if (repository.isInVehicle()) {
            finishWalkIfActive()
            return
        }
        val nowMs = System.currentTimeMillis()
        // Do not append GPS points after the user stopped stepping (e.g., sitting in slow traffic)
        if (nowMs - lastStepTimeMs > MAX_STEP_GAP_FOR_POINT_MS) return
        if (location.hasAccuracy() && location.accuracy > MAX_ACCURACY_M) return

        // Reject driving/riding immediately via hardware Doppler speed or point-to-point speed
        if (location.hasSpeed() && location.speed > MAX_FOOT_SPEED_MPS) {
            highSpeedStrikes++
            if (location.speed > INSTANT_VEHICLE_SPEED_MPS || highSpeedStrikes >= 2) {
                finishWalkIfActive()
            }
            return
        }

        val ts = if (location.time > 0L) location.time else nowMs
        val prev = walkPoints.lastOrNull()
        if (prev != null) {
            val results = FloatArray(1)
            Location.distanceBetween(prev.lat, prev.lng, location.latitude, location.longitude, results)
            val distM = results[0].toDouble()
            if (distM < MIN_POINT_SPACING_M) return

            val dtSec = ((ts - prev.timestampMs) / 1000.0).coerceAtLeast(1.0)
            val speedMps = distM / dtSec
            if (speedMps > MAX_FOOT_SPEED_MPS) {
                highSpeedStrikes++
                if (speedMps > INSTANT_VEHICLE_SPEED_MPS || highSpeedStrikes >= 2) {
                    finishWalkIfActive()
                }
                return
            }

            highSpeedStrikes = 0
            walkDistanceMeters += distM
        }

        walkPoints.add(
            RoutePoint(
                lat = location.latitude,
                lng = location.longitude,
                timestampMs = ts,
                accuracyM = if (location.hasAccuracy()) location.accuracy else 0f
            )
        )
        publishLiveState()
        onStateUpdated()
    }

    @SuppressLint("WakelockTimeout")
    private fun acquireWakeLock() {
        if (walkWakeLock?.isHeld == true) return
        runCatching {
            val wl = powerManager.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "TrailLog::ActiveWalkGps"
            )
            wl.setReferenceCounted(false)
            wl.acquire(WAKE_LOCK_TIMEOUT_MS)
            walkWakeLock = wl
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (walkWakeLock?.isHeld == true) {
                walkWakeLock?.release()
            }
        }
        walkWakeLock = null
    }

    private fun publishLiveState() {
        repository.updateLiveWalk(
            LiveWalkSnapshot(
                isRecording = isRecording,
                startTimeMs = walkStartTimeMs,
                steps = walkSteps,
                distanceMeters = walkDistanceMeters,
                points = walkPoints.toList()
            )
        )
    }

    private fun isGenuineOutdoorWalk(): Boolean {
        if (walkPoints.size < MIN_SAVE_POINTS) return false
        if (walkSteps < MIN_SAVE_STEPS) return false
        if (walkDistanceMeters < MIN_SAVE_DISTANCE_M) return false
        val start = walkPoints.first()
        val results = FloatArray(1)
        val maxDisplacement = walkPoints.maxOf { p ->
            Location.distanceBetween(start.lat, start.lng, p.lat, p.lng, results)
            results[0].toDouble()
        }
        return maxDisplacement >= MIN_DISPLACEMENT_M
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun buildWalkTitle(startMs: Long): String {
        val hour = Instant.ofEpochMilli(startMs)
            .atZone(ZoneId.systemDefault())
            .hour
        return when (hour) {
            in 5..10 -> "Morning Walk"
            in 11..13 -> "Midday Walk"
            in 14..16 -> "Afternoon Walk"
            in 17..20 -> "Evening Walk"
            else -> "Night Walk"
        }
    }

    companion object {
        private const val BURST_WINDOW_MS = 25_000L
        private const val BURST_START_STEPS = 20
        private const val IDLE_TIMEOUT_MS = 90_000L
        private const val IDLE_CHECK_INTERVAL_MS = 20_000L
        private const val MAX_STEP_GAP_FOR_POINT_MS = 45_000L
        private const val GPS_INTERVAL_MS = 3_000L
        private const val GPS_MIN_INTERVAL_MS = 2_000L
        private const val GPS_MIN_DISTANCE_M = 4f
        private const val SEED_MAX_AGE_MS = 30_000L
        private const val MAX_ACCURACY_M = 28f
        private const val MIN_POINT_SPACING_M = 4.0
        private const val MAX_FOOT_SPEED_MPS = 3.8 // ~13.7 km/h: stops recording if riding/driving
        private const val INSTANT_VEHICLE_SPEED_MPS = 5.2 // ~18.7 km/h: immediate cutoff
        private const val MIN_SAVE_STEPS = 80
        private const val MIN_SAVE_POINTS = 5
        private const val MIN_SAVE_DISTANCE_M = 120.0
        private const val MIN_DISPLACEMENT_M = 45.0
        private const val WAKE_LOCK_TIMEOUT_MS = 3 * 60 * 60 * 1000L
    }
}
