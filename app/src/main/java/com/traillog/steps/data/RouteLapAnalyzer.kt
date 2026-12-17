package com.traillog.steps.data

import com.traillog.steps.sensor.AutoWalkTracker
import kotlin.math.abs

data class WalkLap(
    val lapNumber: Int,
    val isComplete: Boolean,
    val points: List<RoutePoint>,
    val distanceMeters: Double,
    val durationMs: Long
)

data class RouteLapSummary(
    val completedRounds: Int,
    val laps: List<WalkLap>,
    val hasTrailingPartial: Boolean
)

/**
 * Splits a continuous GPS route trace into individual circular park laps / rounds.
 * Works both when loops begin right at the walk start and when a user first walks an
 * approach path into a park before circling an inner loop.
 */
object RouteLapAnalyzer {

    private const val MIN_POINTS_FOR_LAP = 4
    private const val MIN_LAP_PATH_M = 120.0
    private const val MIN_LOOP_SPREAD_M = 38.0
    private const val GATE_RADIUS_M = 35.0
    private const val MIN_SUBSEQUENT_LAP_FRACTION = 0.62
    private const val MIN_TRAILING_PARTIAL_M = 35.0

    fun analyze(points: List<RoutePoint>): RouteLapSummary {
        if (points.size < MIN_POINTS_FOR_LAP) {
            val dist = pathDistance(points)
            val dur = duration(points)
            return RouteLapSummary(
                completedRounds = 0,
                laps = if (points.size >= 2) {
                    listOf(WalkLap(1, isComplete = false, points = points, distanceMeters = dist, durationMs = dur))
                } else {
                    emptyList()
                },
                hasTrailingPartial = false
            )
        }

        val cumDist = DoubleArray(points.size)
        for (i in 1 until points.size) {
            cumDist[i] = cumDist[i - 1] + AutoWalkTracker.haversineMeters(
                points[i - 1].lat,
                points[i - 1].lng,
                points[i].lat,
                points[i].lng
            )
        }

        val laps = mutableListOf<WalkLap>()
        var segStartIdx = 0
        var anchorGateIdx: Int? = null
        var referenceLapDist = 0.0
        var i = 3

        while (i < points.size) {
            val candidateAnchorIdx = if (anchorGateIdx != null) {
                findGateReentryAnchor(
                    points = points,
                    cumDist = cumDist,
                    segStartIdx = segStartIdx,
                    gateIdx = anchorGateIdx,
                    curIdx = i,
                    minPath = maxOf(MIN_LAP_PATH_M, referenceLapDist * MIN_SUBSEQUENT_LAP_FRACTION)
                )
            } else {
                findInitialLoopClosureAnchor(
                    points = points,
                    cumDist = cumDist,
                    segStartIdx = segStartIdx,
                    curIdx = i
                )
            }

            if (candidateAnchorIdx != null) {
                // Refine closure index to the closest point inside the gate pass
                val gateRefIdx = anchorGateIdx ?: candidateAnchorIdx
                var bestIdx = i
                var bestDist = AutoWalkTracker.haversineMeters(
                    points[gateRefIdx].lat,
                    points[gateRefIdx].lng,
                    points[i].lat,
                    points[i].lng
                )
                var lookAhead = i + 1
                while (lookAhead < points.size) {
                    val d = AutoWalkTracker.haversineMeters(
                        points[gateRefIdx].lat,
                        points[gateRefIdx].lng,
                        points[lookAhead].lat,
                        points[lookAhead].lng
                    )
                    if (d <= bestDist) {
                        bestDist = d
                        bestIdx = lookAhead
                        lookAhead++
                    } else {
                        break
                    }
                }

                // If the user walked a long approach (> 70m) before entering the park loop,
                // lock future laps onto the loop anchor itself rather than the outside entrance.
                if (anchorGateIdx == null) {
                    anchorGateIdx = if (cumDist[candidateAnchorIdx] - cumDist[segStartIdx] > 70.0) {
                        candidateAnchorIdx
                    } else {
                        segStartIdx
                    }
                }

                val slice = points.subList(segStartIdx, bestIdx + 1)
                val lapDist = cumDist[bestIdx] - cumDist[segStartIdx]
                if (referenceLapDist <= 0.0) {
                    val innerDist = cumDist[bestIdx] - cumDist[anchorGateIdx]
                    referenceLapDist = innerDist.coerceAtLeast(MIN_LAP_PATH_M)
                }

                laps.add(
                    WalkLap(
                        lapNumber = laps.size + 1,
                        isComplete = true,
                        points = slice,
                        distanceMeters = lapDist,
                        durationMs = duration(slice)
                    )
                )

                segStartIdx = bestIdx
                i = bestIdx + 3
            } else {
                i++
            }
        }

        val completed = laps.size
        var hasTrailing = false
        if (completed > 0 && segStartIdx < points.lastIndex) {
            val tail = points.subList(segStartIdx, points.size)
            val tailDist = cumDist.last() - cumDist[segStartIdx]
            if (tailDist >= MIN_TRAILING_PARTIAL_M && tail.size >= 2) {
                laps.add(
                    WalkLap(
                        lapNumber = laps.size + 1,
                        isComplete = false,
                        points = tail,
                        distanceMeters = tailDist,
                        durationMs = duration(tail)
                    )
                )
                hasTrailing = true
            }
        } else if (completed == 0) {
            laps.add(
                WalkLap(
                    lapNumber = 1,
                    isComplete = false,
                    points = points,
                    distanceMeters = cumDist.last(),
                    durationMs = duration(points)
                )
            )
        }

        return RouteLapSummary(
            completedRounds = completed,
            laps = laps,
            hasTrailingPartial = hasTrailing
        )
    }

    private fun findInitialLoopClosureAnchor(
        points: List<RoutePoint>,
        cumDist: DoubleArray,
        segStartIdx: Int,
        curIdx: Int
    ): Int? {
        val cur = points[curIdx]
        var maxDist = 0.0
        for (a in (curIdx - 1) downTo segStartIdx) {
            val d = AutoWalkTracker.haversineMeters(
                points[a].lat,
                points[a].lng,
                cur.lat,
                cur.lng
            )
            if (d > maxDist) {
                maxDist = d
            }
            val pathLen = cumDist[curIdx] - cumDist[a]
            if (d <= GATE_RADIUS_M && pathLen >= MIN_LAP_PATH_M && maxDist >= MIN_LOOP_SPREAD_M) {
                return a
            }
        }
        return null
    }

    private fun findGateReentryAnchor(
        points: List<RoutePoint>,
        cumDist: DoubleArray,
        segStartIdx: Int,
        gateIdx: Int,
        curIdx: Int,
        minPath: Double
    ): Int? {
        if (cumDist[curIdx] - cumDist[segStartIdx] < minPath) return null
        val gate = points[gateIdx]
        val cur = points[curIdx]
        val distToGate = AutoWalkTracker.haversineMeters(gate.lat, gate.lng, cur.lat, cur.lng)
        if (distToGate > GATE_RADIUS_M) return null

        var maxSpread = 0.0
        for (k in (segStartIdx + 1) until curIdx) {
            val d = AutoWalkTracker.haversineMeters(gate.lat, gate.lng, points[k].lat, points[k].lng)
            if (d > maxSpread) maxSpread = d
            if (maxSpread >= MIN_LOOP_SPREAD_M) return gateIdx
        }
        return null
    }

    private fun pathDistance(points: List<RoutePoint>): Double {
        var total = 0.0
        for (i in 1 until points.size) {
            total += AutoWalkTracker.haversineMeters(
                points[i - 1].lat,
                points[i - 1].lng,
                points[i].lat,
                points[i].lng
            )
        }
        return total
    }

    private fun duration(points: List<RoutePoint>): Long {
        if (points.size < 2) return 0L
        return abs(points.last().timestampMs - points.first().timestampMs)
    }
}
