package com.traillog.steps

import com.traillog.steps.data.RoutePoint
import com.traillog.steps.data.StepRepository
import com.traillog.steps.sensor.AutoWalkTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingAccuracyTest {

    @Test
    fun firstHardwareReadingSetsBaselineWithoutSpuriousJump() {
        val delta = StepRepository.computeHardwareStepDelta(
            totalStepsSinceBoot = 4820f,
            lastRecordedSensor = -1f,
            currentBootEpochMs = 1_700_000_000_000L,
            savedBootEpochMs = -1L
        )
        assertEquals(0, delta)
    }

    @Test
    fun sameBootSensorDeltaCountsExactSteps() {
        val bootMs = 1_700_000_000_000L
        val delta = StepRepository.computeHardwareStepDelta(
            totalStepsSinceBoot = 1543f,
            lastRecordedSensor = 1200f,
            currentBootEpochMs = bootMs + 400L,
            savedBootEpochMs = bootMs
        )
        assertEquals(343, delta)
    }

    @Test
    fun rebootDetectedByBootEpochShiftResetsCleanlyToPostBootCount() {
        val delta = StepRepository.computeHardwareStepDelta(
            totalStepsSinceBoot = 820f,
            lastRecordedSensor = 500f,
            currentBootEpochMs = 1_700_050_000_000L,
            savedBootEpochMs = 1_700_000_000_000L
        )
        assertEquals(820, delta)
    }

    @Test
    fun sensorResetLowerThanLastCountsPostBootSteps() {
        val bootMs = 1_700_000_000_000L
        val delta = StepRepository.computeHardwareStepDelta(
            totalStepsSinceBoot = 215f,
            lastRecordedSensor = 9420f,
            currentBootEpochMs = bootMs,
            savedBootEpochMs = bootMs
        )
        assertEquals(215, delta)
    }

    @Test
    fun indoorMultipathTeleportWalkIsRejected() {
        // Simulates 156 steps inside a building with 370m of GPS multipath jump
        val pts = listOf(
            RoutePoint(25.4480, 81.8320, 1000L, 12f),
            RoutePoint(25.4485, 81.8326, 4000L, 14f),
            RoutePoint(25.4491, 81.8331, 7000L, 15f),
            RoutePoint(25.4487, 81.8324, 10000L, 12f),
            RoutePoint(25.4482, 81.8328, 13000L, 14f),
            RoutePoint(25.4488, 81.8333, 16000L, 13f)
        )
        assertFalse(
            AutoWalkTracker.isGenuineOutdoorWalk(
                points = pts,
                steps = 156,
                distanceMeters = 370.0
            )
        )
    }

    @Test
    fun indoorPacingWithinApartmentIsRejected() {
        // High step count (350 steps) pacing inside a 15m apartment
        val pts = listOf(
            RoutePoint(25.44800, 81.83200, 1000L, 10f),
            RoutePoint(25.44808, 81.83206, 4000L, 10f),
            RoutePoint(25.44802, 81.83210, 7000L, 10f),
            RoutePoint(25.44810, 81.83204, 10000L, 10f),
            RoutePoint(25.44801, 81.83208, 13000L, 10f),
            RoutePoint(25.44809, 81.83202, 16000L, 10f)
        )
        assertFalse(
            AutoWalkTracker.isGenuineOutdoorWalk(
                points = pts,
                steps = 350,
                distanceMeters = 180.0
            )
        )
    }

    @Test
    fun genuineOutdoorParkWalkPassesAllChecks() {
        val pts = listOf(
            RoutePoint(25.4510, 81.8400, 1000L, 6f),
            RoutePoint(25.4525, 81.8402, 60000L, 5f),
            RoutePoint(25.4545, 81.8415, 180000L, 5f),
            RoutePoint(25.4538, 81.8435, 300000L, 6f),
            RoutePoint(25.4518, 81.8425, 420000L, 5f),
            RoutePoint(25.4511, 81.8404, 540000L, 5f)
        )
        assertTrue(
            AutoWalkTracker.isGenuineOutdoorWalk(
                points = pts,
                steps = 4513,
                distanceMeters = 3840.0
            )
        )
    }

    @Test
    fun segmentConsistencyRejectsGpsJumpWithLowSteps() {
        assertFalse(AutoWalkTracker.isStepConsistentSegment(distM = 180.0, stepsDelta = 8))
        assertTrue(AutoWalkTracker.isStepConsistentSegment(distM = 90.0, stepsDelta = 95))
    }
}
