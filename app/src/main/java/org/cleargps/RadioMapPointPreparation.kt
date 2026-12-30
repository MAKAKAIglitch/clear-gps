package org.cleargps

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Fully prepared immutable input for the MapLibre radio-point layer. */
internal data class PreparedRadioMapPoints(
    val points: List<RadioPointRecord>,
    val markers: List<WifiMapMarker>
)

/** Performs CPU-heavy map filtering and marker grouping away from the main thread. */
internal object RadioMapPointPreparation {
    private const val CANCELLATION_CHECK_INTERVAL = 256

    suspend fun prepare(
        points: List<RadioPointRecord>,
        limit: Int
    ): PreparedRadioMapPoints {
        val context = currentCoroutineContext()
        val safeLimit = limit.coerceAtLeast(0)
        if (safeLimit == 0) return PreparedRadioMapPoints(emptyList(), emptyList())
        val filtered = ArrayList<RadioPointRecord>(minOf(points.size, safeLimit))
        for (index in points.indices) {
            if (index % CANCELLATION_CHECK_INTERVAL == 0) context.ensureActive()
            val point = points[index]
            val latitude = point.latitude ?: continue
            val longitude = point.longitude ?: continue
            if (!latitude.isFinite() || !longitude.isFinite() ||
                latitude !in -90.0..90.0 || longitude !in -180.0..180.0
            ) continue
            filtered += point
            if (filtered.size >= safeLimit) break
        }
        context.ensureActive()
        val markers = WifiNetworkGroupingPolicy.buildMapMarkersCancellable(filtered) {
            context.ensureActive()
        }
        context.ensureActive()
        return PreparedRadioMapPoints(filtered, markers)
    }
}
