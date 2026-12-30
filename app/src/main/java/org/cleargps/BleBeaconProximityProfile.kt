package org.cleargps

import kotlin.math.max
import kotlin.math.pow

/**
 * One/two-beacon proximity ranges. These are annuli around known transmitter coordinates,
 * not handset coordinates. A single range must never be promoted to a 2-D position fix.
 */
internal object BleBeaconProximityProfile {
    private const val DEFAULT_PATH_LOSS_EXPONENT = 2.2
    private const val MAX_RANGE_METERS = 80.0

    data class Range(
        val identifier: String,
        val latitude: Double,
        val longitude: Double,
        val distanceMeters: Double,
        val minimumDistanceMeters: Double,
        val maximumDistanceMeters: Double,
        val confidence: Double
    )

    fun estimate(anchors: List<BleBeaconCentroidProfile.Anchor>): List<Range> =
        anchors.asSequence()
            .distinctBy { it.identifier }
            .mapNotNull { anchor ->
                if (!anchor.latitude.isFinite() || anchor.latitude !in -90.0..90.0 ||
                    !anchor.longitude.isFinite() || anchor.longitude !in -180.0..180.0 ||
                    anchor.rssiDbm !in -110..-20 ||
                    anchor.referenceRssiAtOneMeterDbm !in -100..-20 ||
                    !anchor.rssiMadDb.isFinite() || anchor.rssiMadDb !in 0.0..20.0 ||
                    anchor.sampleCount < 3 ||
                    !anchor.coordinateAccuracyMeters.isFinite() ||
                    anchor.coordinateAccuracyMeters !in 0.0..25.0
                ) return@mapNotNull null

                val exponent = anchor.pathLossExponent.takeIf { it.isFinite() && it in 1.4..4.5 }
                    ?: DEFAULT_PATH_LOSS_EXPONENT
                val distance = 10.0.pow(
                    (anchor.referenceRssiAtOneMeterDbm - anchor.rssiDbm) / (10.0 * exponent)
                )
                if (!distance.isFinite() || distance !in 0.5..MAX_RANGE_METERS) {
                    return@mapNotNull null
                }

                // RSSI is noisy indoors. Use a conservative dB envelope, widened by the
                // observed packet spread, instead of presenting a false exact distance.
                val uncertaintyDb = max(6.0, anchor.rssiMadDb * 1.4826 + 3.0)
                val factor = 10.0.pow(uncertaintyDb / (10.0 * exponent))
                Range(
                    identifier = anchor.identifier,
                    latitude = anchor.latitude,
                    longitude = anchor.longitude,
                    distanceMeters = distance,
                    minimumDistanceMeters = (distance / factor).coerceAtLeast(0.5),
                    maximumDistanceMeters = (distance * factor + anchor.coordinateAccuracyMeters)
                        .coerceAtMost(MAX_RANGE_METERS),
                    confidence = (1.0 / (1.0 + anchor.rssiMadDb / 6.0)).coerceIn(0.2, 1.0)
                )
            }
            .take(24)
            .toList()

    /** True when a separately estimated handset fix is compatible with every measured range. */
    fun supportsCandidate(
        ranges: List<Range>,
        latitude: Double,
        longitude: Double
    ): Boolean {
        if (ranges.isEmpty() || !latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return false
        return ranges.all { range ->
            val latMeters = Math.toRadians(latitude - range.latitude) * EARTH_RADIUS_METERS
            val lonMeters = Math.toRadians(longitude - range.longitude) *
                EARTH_RADIUS_METERS * kotlin.math.cos(Math.toRadians(range.latitude))
            val distance = kotlin.math.sqrt(latMeters * latMeters + lonMeters * lonMeters)
            distance in range.minimumDistanceMeters..range.maximumDistanceMeters
        }
    }

    private const val EARTH_RADIUS_METERS = 6_371_000.0
}
