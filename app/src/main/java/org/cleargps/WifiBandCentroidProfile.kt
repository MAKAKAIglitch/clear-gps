package org.cleargps

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Isolated Wi-Fi access-point coordinate centroid.
 *
 * Each band gets its own independent cluster/weighting profile. RSSI is used only
 * as a relative confidence signal; it is NOT converted to metres because ordinary
 * Android Wi-Fi scan results do not provide a universal per-AP RSSI-at-1m calibration.
 */
internal object WifiBandCentroidProfile {
    const val PROFILE_ID = "wifi-band-centroid"
    const val RADIO_TYPE = "wifi"

    enum class Band(val id: String, val label: String) {
        GHZ_2_4("wifi-2.4ghz-centroid", "2.4 GHz"),
        GHZ_5("wifi-5ghz-centroid", "5 GHz"),
        GHZ_6("wifi-6ghz-centroid", "6 GHz");

        companion object {
            fun fromFrequencyMhz(frequencyMhz: Int): Band? = when (frequencyMhz) {
                in 2_400..2_500 -> GHZ_2_4
                in 4_900..5_924 -> GHZ_5
                in 5_925..7_125 -> GHZ_6
                else -> null
            }
        }
    }

    data class Anchor(
        val identifier: String,
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
        val rssiDbm: Int,
        val frequencyMhz: Int,
        val ageMillis: Long,
        val positionSource: String
    )

    data class Estimate(
        val band: Band,
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
        val anchorCount: Int,
        val averageRssiDbm: Double,
        val matchedIdentifiers: Set<String>
    )

    data class Evaluation(
        /** One independently calculated result per band with sufficient evidence. */
        val bandEstimates: List<Estimate>,
        /** Best-supported single-band result; estimates from different bands are never averaged. */
        val selected: Estimate?
    )

    private data class Settings(
        val radiusScale: Double,
        val radiusOffsetMeters: Double,
        val minRadiusMeters: Double,
        val maxRadiusMeters: Double,
        val rssiScaleDb: Double,
        val weakSignalPenaltyDb: Double
    )

    private val settings = mapOf(
        Band.GHZ_2_4 to Settings(
            radiusScale = 1.45, radiusOffsetMeters = 110.0,
            minRadiusMeters = 280.0, maxRadiusMeters = 1_800.0,
            rssiScaleDb = 36.0, weakSignalPenaltyDb = 76.0
        ),
        Band.GHZ_5 to Settings(
            radiusScale = 1.30, radiusOffsetMeters = 90.0,
            minRadiusMeters = 230.0, maxRadiusMeters = 1_500.0,
            rssiScaleDb = 35.0, weakSignalPenaltyDb = 75.0
        ),
        Band.GHZ_6 to Settings(
            radiusScale = 1.18, radiusOffsetMeters = 70.0,
            minRadiusMeters = 180.0, maxRadiusMeters = 1_250.0,
            rssiScaleDb = 34.0, weakSignalPenaltyDb = 74.0
        )
    )

    fun estimate(input: List<Anchor>): Evaluation {
        val valid = input.asSequence()
            .filter { anchor ->
                anchor.latitude.isFinite() && anchor.latitude in -90.0..90.0 &&
                    anchor.longitude.isFinite() && anchor.longitude in -180.0..180.0 &&
                    anchor.accuracyMeters.isFinite() && anchor.accuracyMeters in 1.0..50_000.0 &&
                    anchor.rssiDbm in -110..0 &&
                    anchor.ageMillis in 0L..(5L * 365L * 24L * 60L * 60L * 1_000L) &&
                    anchor.positionSource.isNotBlank() &&
                    Band.fromFrequencyMhz(anchor.frequencyMhz) != null
            }
            // Validate before grouping so a malformed alias cannot hide a valid observation.
            .groupBy {
                canonicalRadioIdentifier(it.identifier) + "|" + it.frequencyMhz
            }
            .values
            .mapNotNull { aliases -> aliases.maxByOrNull { it.rssiDbm } }
            .take(120)

        val bandEstimates = Band.values().mapNotNull { band ->
            estimateBand(valid.filter { Band.fromFrequencyMhz(it.frequencyMhz) == band }, band)
        }
        // Never blend 2.4, 5 and 6 GHz coordinates into one synthetic centroid.
        val selected = bandEstimates.minWithOrNull(
            compareBy<Estimate> { it.accuracyMeters }
                .thenByDescending { it.anchorCount }
                .thenByDescending { it.averageRssiDbm }
        )
        return Evaluation(bandEstimates, selected)
    }

    private fun estimateBand(input: List<Anchor>, band: Band): Estimate? {
        val uniqueAnchors = input
            .groupBy { canonicalRadioIdentifier(it.identifier) }
            .values
            .mapNotNull { aliases -> aliases.maxByOrNull { it.rssiDbm } }
        if (uniqueAnchors.size < MIN_ANCHORS) return null
        val config = settings.getValue(band)
        val candidates = uniqueAnchors.map { anchor ->
            val agePenalty = (anchor.ageMillis / DAY_MS.toDouble() * 0.35).coerceAtMost(750.0)
            val effectiveAccuracy = (anchor.accuracyMeters + agePenalty).coerceIn(20.0, 50_000.0)
            val accuracyWeight = (100.0 / effectiveAccuracy).pow(0.8).coerceIn(0.12, 3.5)
            // RSSI is not a distance measurement, but it helps resolve conflicting AP clusters.
            // The old 0.45 floor let a -100 dBm distant AP retain too much influence.
            val rssiWeight = exp((anchor.rssiDbm.coerceIn(-110, -25) + 70.0) / 18.0)
                .coerceIn(0.08, 2.2)
            val sourceWeight = when (anchor.positionSource.lowercase()) {
                "manual-edit" -> 1.2
                "wigle-import", "neostumbler-import" -> 0.85
                "strongest-signal-sample" -> 0.95
                else -> 1.0
            }
            Candidate(anchor, effectiveAccuracy, accuracyWeight * rssiWeight * sourceWeight)
        }
        if (candidates.size < MIN_ANCHORS) return null

        fun radius(a: Candidate, b: Candidate): Double =
            ((a.accuracyMeters + b.accuracyMeters) * config.radiusScale + config.radiusOffsetMeters)
                .coerceIn(config.minRadiusMeters, config.maxRadiusMeters)

        val seed = candidates.maxByOrNull { candidate ->
            val neighbours = candidates.filter {
                distanceMeters(candidate.anchor.latitude, candidate.anchor.longitude,
                    it.anchor.latitude, it.anchor.longitude) <= radius(candidate, it)
            }
            neighbours.sumOf { neighbour ->
                val distance = distanceMeters(candidate.anchor.latitude, candidate.anchor.longitude,
                    neighbour.anchor.latitude, neighbour.anchor.longitude)
                neighbour.weight * (1.0 - 0.30 * distance / radius(candidate, neighbour))
            } + neighbours.size * 0.8
        } ?: return null

        val inliers = candidates.filter {
            distanceMeters(seed.anchor.latitude, seed.anchor.longitude,
                it.anchor.latitude, it.anchor.longitude) <= radius(seed, it)
        }
        if (inliers.size < MIN_ANCHORS) return null
        val totalWeight = candidates.sumOf { it.weight }.coerceAtLeast(1e-12)
        val inlierWeight = inliers.sumOf { it.weight }
        if (inlierWeight / totalWeight < 0.55) return null

        val weightSum = inlierWeight.coerceAtLeast(1e-12)
        val latitude = inliers.sumOf { it.anchor.latitude * it.weight } / weightSum
        // Circular longitude mean handles clusters that cross the antimeridian.
        val longitudeX = inliers.sumOf { kotlin.math.cos(Math.toRadians(it.anchor.longitude)) * it.weight }
        val longitudeY = inliers.sumOf { kotlin.math.sin(Math.toRadians(it.anchor.longitude)) * it.weight }
        val longitude = Math.toDegrees(kotlin.math.atan2(longitudeY, longitudeX))
        if (!latitude.isFinite() || !longitude.isFinite()) return null

        val spreadSquared = inliers.sumOf {
            it.weight * distanceMeters(latitude, longitude, it.anchor.latitude, it.anchor.longitude).pow(2.0)
        } / weightSum
        val coordinateErrorSquared = inliers.sumOf {
            it.weight * it.accuracyMeters.pow(2.0)
        } / weightSum
        val averageRssi = inliers.sumOf { it.anchor.rssiDbm * it.weight } / weightSum
        val weakPenalty = ((-averageRssi - config.weakSignalPenaltyDb).coerceAtLeast(0.0) * 5.0)
        val discardedPenalty = (candidates.size - inliers.size) * 100.0
        val accuracy = (sqrt(spreadSquared + coordinateErrorSquared) + weakPenalty + discardedPenalty)
            .coerceIn(50.0, 50_000.0)

        return Estimate(
            band = band,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            anchorCount = inliers.size,
            averageRssiDbm = averageRssi,
            matchedIdentifiers = inliers.map {
                canonicalRadioIdentifier(it.anchor.identifier)
            }.toSet()
        )
    }

    private data class Candidate(
        val anchor: Anchor,
        val accuracyMeters: Double,
        val weight: Double
    )

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val meanLatitude = Math.toRadians((lat1 + lat2) / 2.0)
        var longitudeDelta = lon2 - lon1
        if (longitudeDelta > 180.0) longitudeDelta -= 360.0
        if (longitudeDelta < -180.0) longitudeDelta += 360.0
        val dx = Math.toRadians(longitudeDelta) * EARTH_RADIUS_METERS * kotlin.math.cos(meanLatitude)
        val dy = Math.toRadians(lat2 - lat1) * EARTH_RADIUS_METERS
        return sqrt(dx * dx + dy * dy)
    }

    private const val MIN_ANCHORS = 2
    private const val DAY_MS = 86_400_000.0
    private const val EARTH_RADIUS_METERS = 6_371_000.0
}

/** Named band profiles make each frequency model independently tunable and testable. */
internal object Wifi24GHzCentroidProfile {
    const val PROFILE_ID = "wifi-2.4ghz-centroid"
    fun estimate(input: List<WifiBandCentroidProfile.Anchor>) =
        WifiBandCentroidProfile.estimate(input.filter {
            WifiBandCentroidProfile.Band.fromFrequencyMhz(it.frequencyMhz) ==
                WifiBandCentroidProfile.Band.GHZ_2_4
        }).bandEstimates.firstOrNull()
}

internal object Wifi5GHzCentroidProfile {
    const val PROFILE_ID = "wifi-5ghz-centroid"
    fun estimate(input: List<WifiBandCentroidProfile.Anchor>) =
        WifiBandCentroidProfile.estimate(input.filter {
            WifiBandCentroidProfile.Band.fromFrequencyMhz(it.frequencyMhz) ==
                WifiBandCentroidProfile.Band.GHZ_5
        }).bandEstimates.firstOrNull()
}

internal object Wifi6GHzCentroidProfile {
    const val PROFILE_ID = "wifi-6ghz-centroid"
    fun estimate(input: List<WifiBandCentroidProfile.Anchor>) =
        WifiBandCentroidProfile.estimate(input.filter {
            WifiBandCentroidProfile.Band.fromFrequencyMhz(it.frequencyMhz) ==
                WifiBandCentroidProfile.Band.GHZ_6
        }).bandEstimates.firstOrNull()
}
