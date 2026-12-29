package org.cleargps

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A short-lived point in the in-memory inertial navigation trail. */
internal data class InertialNavigationTrailPoint(
    val latitude: Double,
    val longitude: Double,
    val elapsedRealtimeNanos: Long
)

/**
 * Keeps only a short visual breadcrumb trail. Coordinates are process-memory-only:
 * this store does not write to preferences, files, logs, or the radio database.
 */
internal object InertialNavigationTrailStore {
    private const val MAX_POINTS = 80
    private const val RETENTION_NANOS = 30_000_000_000L
    private const val MIN_SAMPLE_INTERVAL_NANOS = 750_000_000L
    private const val MIN_SAMPLE_DISTANCE_METERS = 1.5
    private const val MAX_CONTINUOUS_STEP_METERS = 100.0
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    private val points = ArrayDeque<InertialNavigationTrailPoint>()

    @Synchronized
    fun append(latitude: Double, longitude: Double, elapsedRealtimeNanos: Long) {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            elapsedRealtimeNanos <= 0L
        ) return

        val next = InertialNavigationTrailPoint(latitude, longitude, elapsedRealtimeNanos)
        val previous = points.lastOrNull()
        if (previous != null) {
            if (elapsedRealtimeNanos <= previous.elapsedRealtimeNanos) return
            val distance = distanceMeters(previous, next)
            if (!distance.isFinite()) return
            if (distance > MAX_CONTINUOUS_STEP_METERS) points.clear()
            else if (elapsedRealtimeNanos - previous.elapsedRealtimeNanos < MIN_SAMPLE_INTERVAL_NANOS &&
                distance < MIN_SAMPLE_DISTANCE_METERS
            ) return
        }

        points.addLast(next)
        while (points.size > MAX_POINTS ||
            (points.size > 1 && points.last().elapsedRealtimeNanos - points.first().elapsedRealtimeNanos > RETENTION_NANOS)
        ) {
            points.removeFirst()
        }
    }

    @Synchronized
    fun snapshot(nowElapsedRealtimeNanos: Long = 0L): List<InertialNavigationTrailPoint> {
        val newestTimestamp = points.lastOrNull()?.elapsedRealtimeNanos
        if (nowElapsedRealtimeNanos > 0L && newestTimestamp != null &&
            nowElapsedRealtimeNanos >= newestTimestamp &&
            nowElapsedRealtimeNanos - newestTimestamp > RETENTION_NANOS
        ) {
            points.clear()
        }
        return points.toList()
    }

    @Synchronized
    fun clear() {
        points.clear()
    }

    private fun distanceMeters(a: InertialNavigationTrailPoint, b: InertialNavigationTrailPoint): Double {
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val deltaLat = lat2 - lat1
        val deltaLon = Math.toRadians(b.longitude - a.longitude)
        val haversine = sin(deltaLat / 2.0) * sin(deltaLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0) * sin(deltaLon / 2.0)
        return 2.0 * EARTH_RADIUS_METERS * atan2(sqrt(haversine.coerceIn(0.0, 1.0)), sqrt((1.0 - haversine).coerceAtLeast(0.0)))
    }
}
