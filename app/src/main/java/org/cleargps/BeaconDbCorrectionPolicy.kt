package org.cleargps

import kotlin.math.*

/** Accepts BeaconDB as a correction only when it is materially more accurate and spatially compatible. */
internal object BeaconDbCorrectionPolicy {
    fun shouldUse(local: RadioEstimate?, external: RadioEstimate): Boolean {
        if (local == null) return true
        if (!valid(local.latitude, local.longitude, local.accuracyMeters) ||
            !valid(external.latitude, external.longitude, external.accuracyMeters)
        ) return false
        if (external.accuracyMeters >= local.accuracyMeters * 0.85) return false
        val distance = distanceMeters(local.latitude, local.longitude, external.latitude, external.longitude)
        return distance <= maxOf(100.0, local.accuracyMeters + external.accuracyMeters)
    }

    private fun valid(latitude: Double, longitude: Double, accuracy: Double): Boolean =
        latitude.isFinite() && latitude in -90.0..90.0 &&
            longitude.isFinite() && longitude in -180.0..180.0 &&
            accuracy.isFinite() && accuracy in 1.0..100_000.0

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earth = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) *
            cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return earth * 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
    }
}
