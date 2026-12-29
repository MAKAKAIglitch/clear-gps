package org.cleargps

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.rtt.RangingRequest
import android.net.wifi.rtt.RangingResult
import android.net.wifi.rtt.RangingResultCallback
import android.net.wifi.rtt.ResponderConfig
import android.net.wifi.rtt.ResponderLocation
import android.net.wifi.rtt.WifiRttManager
import android.os.Build
import android.os.SystemClock
import java.lang.ref.WeakReference
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sqrt

internal data class WifiRttAnchor(
    val bssid: String,
    val latitude: Double,
    val longitude: Double,
    val distanceMeters: Double,
    val rangeStdDevMeters: Double,
    val coordinateUncertaintyMeters: Double,
    val oneSided: Boolean
)

internal data class WifiRttSnapshot(
    val estimate: RadioEstimate? = null,
    val responderCount: Int = 0,
    val successfulRangeCount: Int = 0,
    val locatedResponderCount: Int = 0,
    val oneSidedMeasurementCount: Int = 0,
    val twoSidedMeasurementCount: Int = 0,
    val oneSidedDeviceSupported: Boolean? = null,
    val message: String = "not-run"
)

internal object WifiRttPositioning {
    private const val REQUEST_TIMEOUT_MS = 3_000L
    private const val MIN_REQUEST_INTERVAL_MS = 10_000L
    private const val MAX_RESPONDERS = 8
    private var lastRequestAtElapsedMs = 0L
    @Volatile var lastSnapshot: WifiRttSnapshot = WifiRttSnapshot()
        private set

    suspend fun measure(context: Context, scanResults: List<ScanResult>): WifiRttSnapshot {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return publish(WifiRttSnapshot(message = "android-api-below-28"))
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)) {
            return publish(WifiRttSnapshot(message = "wifi-rtt-hardware-feature-missing"))
        }
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return publish(WifiRttSnapshot(message = "fine-location-permission-missing"))
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
            return publish(WifiRttSnapshot(message = "nearby-wifi-devices-permission-missing"))
        }
        val manager = context.getSystemService(Context.WIFI_RTT_RANGING_SERVICE) as? WifiRttManager
            ?: return publish(WifiRttSnapshot(message = "wifi-rtt-service-missing"))
        val available = try { manager.isAvailable } catch (_: RuntimeException) { false }
        if (!available) return publish(WifiRttSnapshot(message = "wifi-rtt-unavailable"))
        val oneSidedSupported = if (Build.VERSION.SDK_INT >= 34) {
            try {
                manager.rttCharacteristics.getBoolean(WifiRttManager.CHARACTERISTICS_KEY_BOOLEAN_ONE_SIDED_RTT, false)
            } catch (_: RuntimeException) { false }
        } else null

        val now = SystemClock.elapsedRealtime()
        if (lastRequestAtElapsedMs > 0L && now >= lastRequestAtElapsedMs &&
            now - lastRequestAtElapsedMs < MIN_REQUEST_INTERVAL_MS
        ) {
            val ageMillis = now - lastRequestAtElapsedMs
            val cachedSnapshot = lastSnapshot
            val previousEstimate = cachedSnapshot.estimate
            val cachedEstimate = previousEstimate?.copy(
                accuracyMeters = (previousEstimate.accuracyMeters + ageMillis * 0.002).coerceAtMost(500.0)
            )
            return cachedSnapshot.copy(estimate = cachedEstimate, message = "rate-limited")
        }

        val validScanResults = scanResults.asSequence()
            .filter { it.BSSID.isNotBlank() && it.BSSID.matches(Regex("(?i)^[0-9a-f]{2}(:[0-9a-f]{2}){5}$")) }
            .distinctBy { it.BSSID.lowercase(Locale.ROOT) }
            .sortedByDescending { it.level }
            .toList()
        val candidates = when {
            Build.VERSION.SDK_INT >= 33 -> validScanResults.take(MAX_RESPONDERS)
            Build.VERSION.SDK_INT >= 31 -> validScanResults.take(MAX_RESPONDERS)
            else -> validScanResults.filter { it.is80211mcResponder() }.take(MAX_RESPONDERS)
        }
        if (candidates.isEmpty()) {
            return publish(WifiRttSnapshot(oneSidedDeviceSupported = oneSidedSupported, message = "no-rtt-eligible-access-points"))
        }

        val request = try {
            val builder = RangingRequest.Builder()
            when {
                Build.VERSION.SDK_INT >= 33 -> {
                    candidates.forEach { builder.addResponder(ResponderConfig.fromScanResult(it)) }
                }
                Build.VERSION.SDK_INT >= 31 -> {
                    val twoSidedCandidates = candidates.filter { it.is80211mcResponder() }
                    val oneSidedCandidates = candidates.filterNot { it.is80211mcResponder() }
                    if (twoSidedCandidates.isNotEmpty()) builder.addAccessPoints(twoSidedCandidates.toMutableList())
                    if (oneSidedCandidates.isNotEmpty()) builder.addNon80211mcCapableAccessPoints(oneSidedCandidates.toMutableList())
                }
                else -> {
                    @Suppress("DEPRECATION")
                    builder.addAccessPoints(candidates.toMutableList())
                }
            }
            builder.build()
        } catch (_: RuntimeException) {
            return publish(WifiRttSnapshot(
                responderCount = candidates.size,
                oneSidedDeviceSupported = oneSidedSupported,
                message = "request-build-failed"
            ))
        }

        lastRequestAtElapsedMs = now
        val results = withTimeoutOrNull(REQUEST_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                // WifiRttManager's Binder callback can outlive the requesting coroutine.
                // Keep only a weak reference so the system-held callback cannot retain the
                // continuation context (and, through LaunchedEffect, a destroyed Activity).
                val continuationRef = WeakReference(continuation)
                val callback = object : RangingResultCallback() {
                    override fun onRangingFailure(code: Int) {
                        continuationRef.get()?.let {
                            if (it.isActive) it.resume(emptyList())
                        }
                    }
                    override fun onRangingResults(results: MutableList<RangingResult>) {
                        continuationRef.get()?.let {
                            if (it.isActive) it.resume(results.toList())
                        }
                    }
                }
                try {
                    manager.startRanging(request, context.mainExecutor, callback)
                } catch (_: SecurityException) {
                    continuationRef.get()?.let {
                        if (it.isActive) it.resume(emptyList())
                    }
                } catch (_: RuntimeException) {
                    continuationRef.get()?.let {
                        if (it.isActive) it.resume(emptyList())
                    }
                }
            }
        } ?: emptyList()

        val scanByBssid = candidates.associateBy { it.BSSID.lowercase(Locale.ROOT) }
        val anchors = ArrayList<WifiRttAnchor>(results.size)
        var successful = 0
        var oneSidedMeasurements = 0
        var twoSidedMeasurements = 0
        for (result in results) {
            if (result.status != RangingResult.STATUS_SUCCESS) continue
            successful++
            val bssid = result.macAddress?.toString()?.lowercase(Locale.ROOT) ?: continue
            val scan = scanByBssid[bssid] ?: continue
            val oneSided = result.isOneSidedMeasurement(scan)
            if (oneSided) oneSidedMeasurements++ else twoSidedMeasurements++
            val location = try {
                if (Build.VERSION.SDK_INT >= 29) result.unverifiedResponderLocation else null
            } catch (_: RuntimeException) { null } ?: continue
            val anchor = location.toAnchor(
                bssid,
                result.distanceMm / 1_000.0,
                result.distanceStdDevMm.coerceAtLeast(0) / 1_000.0,
                oneSided
            ) ?: continue
            anchors += anchor
        }

        val estimate = WifiRttPositionEstimator.estimate(anchors)
        return publish(WifiRttSnapshot(
            estimate = estimate,
            responderCount = candidates.size,
            successfulRangeCount = successful,
            locatedResponderCount = anchors.size,
            oneSidedMeasurementCount = oneSidedMeasurements,
            twoSidedMeasurementCount = twoSidedMeasurements,
            oneSidedDeviceSupported = oneSidedSupported,
            message = when {
                results.isEmpty() -> "no-ranging-results"
                anchors.size < 3 -> "fewer-than-three-located-responders"
                estimate == null -> "ranging-geometry-or-quality-insufficient"
                else -> "position-estimated"
            }
        ))
    }

    private fun publish(snapshot: WifiRttSnapshot): WifiRttSnapshot {
        lastSnapshot = snapshot
        return snapshot
    }

    private fun RangingResult.isOneSidedMeasurement(scan: ScanResult): Boolean {
        if (Build.VERSION.SDK_INT >= 35) return !is80211mcMeasurement && !is80211azNtbMeasurement
        if (Build.VERSION.SDK_INT >= 31) return !is80211mcMeasurement
        return !scan.is80211mcResponder()
    }

    private fun ResponderLocation.toAnchor(
        bssid: String,
        distanceMeters: Double,
        rangeStdDevMeters: Double,
        oneSided: Boolean
    ): WifiRttAnchor? {
        if (!isLciSubelementValid || datum != ResponderLocation.DATUM_WGS84) return null
        val lat = latitude
        val lon = longitude
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        if (!distanceMeters.isFinite() || distanceMeters <= 0.0) return null
        val latUncertainty = latitudeUncertainty
        val lonUncertainty = longitudeUncertainty
        val coordinateUncertainty = if (latUncertainty > 0.0 && lonUncertainty > 0.0) {
            max(latUncertainty * 111_320.0, lonUncertainty * 111_320.0 * cos(Math.toRadians(lat)).coerceAtLeast(0.01))
        } else 25.0
        val measuredStdDev = rangeStdDevMeters.takeIf { it > 0.0 } ?: 3.0
        val effectiveRangeStdDev = if (oneSided) max(measuredStdDev, 250.0) else measuredStdDev
        return WifiRttAnchor(bssid, lat, lon, distanceMeters, effectiveRangeStdDev, coordinateUncertainty, oneSided)
    }
}

internal object WifiRttPositionEstimator {
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    fun estimate(anchors: List<WifiRttAnchor>, nowMillis: Long = System.currentTimeMillis()): RadioEstimate? {
        val usable = anchors.distinctBy { it.bssid.lowercase(Locale.ROOT) }.filter {
            it.latitude.isFinite() && it.longitude.isFinite() && it.distanceMeters.isFinite() &&
                it.distanceMeters > 0.0 && it.rangeStdDevMeters.isFinite() && it.rangeStdDevMeters > 0.0 &&
                it.coordinateUncertaintyMeters.isFinite() && it.coordinateUncertaintyMeters > 0.0
        }
        if (usable.size < 3) return null
        val originLat = usable.map { it.latitude }.average()
        val originLon = usable.map { it.longitude }.average()
        val cosLat = cos(Math.toRadians(originLat)).coerceAtLeast(0.01)
        val local = usable.map { anchor ->
            val deltaLon = normalizeLongitude(anchor.longitude - originLon)
            LocalAnchor(
                Math.toRadians(deltaLon) * EARTH_RADIUS_METERS * cosLat,
                Math.toRadians(anchor.latitude - originLat) * EARTH_RADIUS_METERS,
                anchor.distanceMeters,
                sqrt(anchor.rangeStdDevMeters * anchor.rangeStdDevMeters +
                    anchor.coordinateUncertaintyMeters * anchor.coordinateUncertaintyMeters)
            )
        }
        var x = local.map { it.x }.average()
        var y = local.map { it.y }.average()
        var finalDeterminant = 0.0
        for (iteration in 0 until 30) {
            var h00 = 0.0; var h01 = 0.0; var h11 = 0.0; var g0 = 0.0; var g1 = 0.0
            for (anchor in local) {
                val dx = x - anchor.x; val dy = y - anchor.y
                val predicted = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01)
                val residual = predicted - anchor.distance
                val jx = dx / predicted; val jy = dy / predicted
                val weight = 1.0 / (anchor.sigma * anchor.sigma)
                h00 += weight * jx * jx; h01 += weight * jx * jy; h11 += weight * jy * jy
                g0 += weight * jx * residual; g1 += weight * jy * residual
            }
            val determinant = h00 * h11 - h01 * h01
            finalDeterminant = determinant
            if (!determinant.isFinite() || determinant <= 1e-12 * (h00 * h11).coerceAtLeast(1e-30)) return null
            val deltaX = (h11 * g0 - h01 * g1) / determinant
            val deltaY = (-h01 * g0 + h00 * g1) / determinant
            x -= deltaX; y -= deltaY
            if (sqrt(deltaX * deltaX + deltaY * deltaY) < 0.05) break
        }
        if (!finalDeterminant.isFinite() || finalDeterminant <= 0.0) return null
        val residualRms = sqrt(local.map { anchor ->
            val residual = sqrt((x - anchor.x) * (x - anchor.x) + (y - anchor.y) * (y - anchor.y)) - anchor.distance
            residual * residual
        }.average())
        val meanSigma = sqrt(local.map { it.sigma * it.sigma }.average())
        val accuracy = (2.0 * sqrt(meanSigma * meanSigma + residualRms * residualRms)).coerceIn(5.0, 500.0)
        val latitude = originLat + Math.toDegrees(y / EARTH_RADIUS_METERS)
        val longitude = normalizeLongitude(originLon + Math.toDegrees(x / (EARTH_RADIUS_METERS * cosLat)))
        if (!latitude.isFinite() || !longitude.isFinite() || latitude !in -90.0..90.0) return null
        return RadioEstimate(
            latitude, longitude, accuracy, nowMillis, "wifi-rtt-lci",
            fallbackUsed = usable.all { it.oneSided },
            matchedCount = usable.size,
            matchedRadioTypes = setOf("wifi"),
            matchedRadioIdentifiers = usable.mapTo(linkedSetOf()) { "wifi|" + it.bssid.lowercase(Locale.ROOT) },
            contributingSources = setOf("wifi-rtt-lci")
        )
    }

    private data class LocalAnchor(val x: Double, val y: Double, val distance: Double, val sigma: Double)

    private fun normalizeLongitude(value: Double): Double {
        var normalized = value
        while (normalized > 180.0) normalized -= 360.0
        while (normalized < -180.0) normalized += 360.0
        return normalized
    }
}
