package com.traillog.steps.sensor

import kotlin.math.sqrt

/**
 * Filters out bike/scooter road vibrations and isolated pocket shakes while preserving
 * genuine rhythmic human steps without losing real short walks.
 */
class HumanStepFilter {

    private val recentStepTimestampsMs = ArrayDeque<Long>()
    private val recentWallTimestampsMs = ArrayDeque<Long>()
    private val recentIntervalsMs = ArrayDeque<Long>()
    private var lastDetectorStepMs: Long = 0L
    private var pendingCounterSteps: Int = 0
    private var pendingStartMs: Long = 0L
    private var lastVerifiedStepMs: Long = 0L
    private var gaitVerified: Boolean = false

    fun onDetectorStep(stepTimestampMs: Long, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (lastDetectorStepMs > 0L) {
            val dt = stepTimestampMs - lastDetectorStepMs
            if (dt < 0L) return gaitVerified
            // Sub-240ms (>4.1 steps/sec) is mechanical buzz or bumpy wheel chatter, not human gait.
            if (dt < MIN_HUMAN_STEP_INTERVAL_MS) {
                return gaitVerified
            }
            if (dt > GAIT_RESET_GAP_MS) {
                resetStreak()
            } else {
                recentIntervalsMs.addLast(dt)
                while (recentIntervalsMs.size > INTERVAL_WINDOW_SIZE) {
                    recentIntervalsMs.removeFirst()
                }
            }
        }

        lastDetectorStepMs = stepTimestampMs
        recentStepTimestampsMs.addLast(stepTimestampMs)
        recentWallTimestampsMs.addLast(nowMs)
        while (recentStepTimestampsMs.size > STEP_WINDOW_SIZE) {
            recentStepTimestampsMs.removeFirst()
        }
        while (recentWallTimestampsMs.size > STEP_WINDOW_SIZE) {
            recentWallTimestampsMs.removeFirst()
        }

        if (isCadenceRegular()) {
            gaitVerified = true
            lastVerifiedStepMs = nowMs
        } else if (gaitVerified && nowMs - lastVerifiedStepMs > VERIFIED_GRACE_MS) {
            gaitVerified = false
        }
        return gaitVerified
    }

    /**
     * Evaluates a delta from `Sensor.TYPE_STEP_COUNTER`.
     * Returns verified human steps ready to persist, holding brief initial ramp-up steps until
     * human gait rhythm is confirmed so bike bumps and shakes never pollute daily totals.
     */
    fun filterCounterDelta(
        rawDelta: Int,
        nowMs: Long = System.currentTimeMillis(),
        hasStepDetector: Boolean
    ): Int {
        if (rawDelta <= 0) {
            expireStalePending(nowMs)
            return 0
        }

        if (!hasStepDetector) {
            // Fallback for devices lacking TYPE_STEP_DETECTOR: ignore single isolated bumps (>= 4 steps confirms walk)
            if (gaitVerified && nowMs - lastVerifiedStepMs <= VERIFIED_GRACE_MS) {
                lastVerifiedStepMs = nowMs
                return rawDelta
            }
            pendingCounterSteps += rawDelta
            if (pendingStartMs == 0L) pendingStartMs = nowMs
            if (pendingCounterSteps >= MIN_FALLBACK_CONFIRM_STEPS) {
                val release = pendingCounterSteps
                pendingCounterSteps = 0
                pendingStartMs = 0L
                gaitVerified = true
                lastVerifiedStepMs = nowMs
                return release
            }
            expireStalePending(nowMs)
            return 0
        }

        expireStalePending(nowMs)

        if (gaitVerified && nowMs - lastVerifiedStepMs <= VERIFIED_GRACE_MS) {
            val release = pendingCounterSteps + rawDelta
            pendingCounterSteps = 0
            pendingStartMs = 0L
            lastVerifiedStepMs = nowMs
            return release
        }

        pendingCounterSteps += rawDelta
        if (pendingStartMs == 0L) pendingStartMs = nowMs

        if (isCadenceRegular()) {
            gaitVerified = true
            lastVerifiedStepMs = nowMs
            val release = pendingCounterSteps
            pendingCounterSteps = 0
            pendingStartMs = 0L
            return release
        }
        return 0
    }

    fun recentStepsPerSecond(nowMs: Long = System.currentTimeMillis(), windowMs: Long = 10_000L): Double {
        val count = recentWallTimestampsMs.count { nowMs - it in 0..windowMs }
        return count / (windowMs / 1000.0)
    }

    fun resetAll() {
        recentStepTimestampsMs.clear()
        recentWallTimestampsMs.clear()
        recentIntervalsMs.clear()
        lastDetectorStepMs = 0L
        pendingCounterSteps = 0
        pendingStartMs = 0L
        lastVerifiedStepMs = 0L
        gaitVerified = false
    }

    private fun resetStreak() {
        recentIntervalsMs.clear()
        recentStepTimestampsMs.clear()
        recentWallTimestampsMs.clear()
        gaitVerified = false
    }

    private fun expireStalePending(nowMs: Long) {
        if (pendingCounterSteps > 0 && pendingStartMs > 0L && nowMs - pendingStartMs > PENDING_EXPIRY_MS) {
            pendingCounterSteps = 0
            pendingStartMs = 0L
            if (nowMs - lastVerifiedStepMs > VERIFIED_GRACE_MS) {
                gaitVerified = false
            }
        }
    }

    private fun isCadenceRegular(): Boolean {
        if (recentIntervalsMs.size < MIN_CONFIRM_INTERVALS) return false
        val mean = recentIntervalsMs.average()
        if (mean < MIN_MEAN_INTERVAL_MS || mean > MAX_MEAN_INTERVAL_MS) return false
        val variance = recentIntervalsMs.sumOf { dt ->
            val diff = dt - mean
            diff * diff
        } / recentIntervalsMs.size
        val cv = sqrt(variance) / mean
        return cv <= MAX_INTERVAL_CV
    }

    companion object {
        private const val MIN_HUMAN_STEP_INTERVAL_MS = 240L
        private const val GAIT_RESET_GAP_MS = 2_200L
        private const val VERIFIED_GRACE_MS = 5_000L
        private const val PENDING_EXPIRY_MS = 9_000L
        private const val MIN_CONFIRM_INTERVALS = 5 // 6 rhythmic steps = ~3 seconds of walking
        private const val MIN_FALLBACK_CONFIRM_STEPS = 6
        private const val INTERVAL_WINDOW_SIZE = 10
        private const val STEP_WINDOW_SIZE = 24
        private const val MIN_MEAN_INTERVAL_MS = 280.0
        private const val MAX_MEAN_INTERVAL_MS = 1_250.0
        private const val MAX_INTERVAL_CV = 0.45
    }
}

/**
 * Software fallback step detector using `Sensor.TYPE_ACCELEROMETER` for phones that lack
 * hardware `TYPE_STEP_COUNTER` / `TYPE_STEP_DETECTOR` chips. Routes peaks through [HumanStepFilter]
 * so shakes and vehicle chatter stay ignored.
 */
class AccelerometerStepDetector(
    private val stepFilter: HumanStepFilter = HumanStepFilter()
) {
    private var avgMag = 0f
    private var initialized = false
    private var peakArmed = false
    private var lastStepMs = 0L

    fun onAccelerometerSample(
        ax: Float,
        ay: Float,
        az: Float,
        sensorTimestampMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val mag = sqrt((ax * ax + ay * ay + az * az).toDouble()).toFloat()
        if (!initialized) {
            avgMag = mag
            initialized = true
            return 0
        }
        avgMag = 0.90f * avgMag + 0.10f * mag
        val net = mag - avgMag

        if (!peakArmed && net >= PEAK_HIGH_MPS2) {
            peakArmed = true
            return 0
        }

        if (peakArmed && net <= PEAK_LOW_MPS2) {
            peakArmed = false
            if (lastStepMs == 0L || sensorTimestampMs - lastStepMs >= MIN_PEAK_GAP_MS) {
                lastStepMs = sensorTimestampMs
                stepFilter.onDetectorStep(sensorTimestampMs, nowMs)
                return stepFilter.filterCounterDelta(1, nowMs, hasStepDetector = true)
            }
        }
        return 0
    }

    fun reset() {
        initialized = false
        peakArmed = false
        lastStepMs = 0L
        stepFilter.resetAll()
    }

    companion object {
        private const val PEAK_HIGH_MPS2 = 1.65f
        private const val PEAK_LOW_MPS2 = 0.45f
        private const val MIN_PEAK_GAP_MS = 280L
    }
}
