package org.cleargps.cell

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Result from one radio-access-technology-specific cell centroid profile.
 *
 * The coordinate is a coarse handset-positioning anchor derived from mapped cell sites,
 * not a surveyed handset fix and not the physical centre of a radio antenna array.
 */
data class CellTechnologyCentroidEstimate(
    val profileId: String,
    val technology: CellTechnology,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val confidenceScore: Double,
    val anchorCount: Int,
    val averageSignalWeight: Double,
    val matchedIdentityKeys: Set<String>
)

internal data class CellCentroidAnchor(
    val identity: CellIdentity,
    val siteId: Long,
    val latitude: Double,
    val longitude: Double,
    val coordinateUncertaintyMeters: Double,
    val siteConfidence: Double,
    val lockedByUser: Boolean,
    val signalWeight: Double
)

internal data class CellCentroidGeometryConfig(
    val uncertaintyFloorMeters: Double = 5_000.0,
    val minimumClusterRadiusMeters: Double = 15_000.0,
    val maximumClusterRadiusMeters: Double = 80_000.0,
    val uncertaintyRadiusMultiplier: Double = 2.0,
    val minimumInlierWeightRatio: Double = 0.60,
    val maximumAnchors: Int = 32
) {
    init {
        require(uncertaintyFloorMeters.isFinite() && uncertaintyFloorMeters > 0.0)
        require(minimumClusterRadiusMeters.isFinite() && minimumClusterRadiusMeters > 0.0)
        require(maximumClusterRadiusMeters.isFinite() &&
            maximumClusterRadiusMeters >= minimumClusterRadiusMeters)
        require(uncertaintyRadiusMultiplier.isFinite() && uncertaintyRadiusMultiplier > 0.0)
        require(minimumInlierWeightRatio.isFinite() && minimumInlierWeightRatio in 0.5..1.0)
        require(maximumAnchors >= 1)
    }
}

/**
 * Shared geometry only. Each RAT profile supplies its own typed input and computes its own
 * signal-quality weight before this function is called. Calls are never made with mixed RATs.
 */
internal object CellCentroidGeometry {
    private const val EARTH_RADIUS_METERS = 6_371_008.8
    private const val MAX_REPORTED_UNCERTAINTY_METERS = 100_000.0

    private data class Candidate(
        val anchor: CellCentroidAnchor,
        val uncertaintyMeters: Double,
        val weight: Double
    )

    fun estimate(
        technology: CellTechnology,
        profileId: String,
        anchors: List<CellCentroidAnchor>,
        config: CellCentroidGeometryConfig = CellCentroidGeometryConfig()
    ): CellTechnologyCentroidEstimate? {
        if (profileId.isBlank()) return null

        val valid = anchors.asSequence()
            .filter { it.identity.technology == technology && it.identity.mncLengthKnown }
            .filter {
                it.siteId > 0L &&
                    it.latitude.isFinite() && it.latitude in -90.0..90.0 &&
                    it.longitude.isFinite() && it.longitude in -180.0..180.0 &&
                    it.coordinateUncertaintyMeters.isFinite() &&
                    it.coordinateUncertaintyMeters > 0.0 &&
                    it.siteConfidence.isFinite() && it.siteConfidence in 0.0..1.0 &&
                    it.signalWeight.isFinite() && it.signalWeight in 0.1..3.0 &&
                    (it.lockedByUser || it.siteConfidence > 0.0)
            }
            .map { anchor ->
                val uncertainty = max(config.uncertaintyFloorMeters, anchor.coordinateUncertaintyMeters)
                    .coerceAtMost(MAX_REPORTED_UNCERTAINTY_METERS)
                val reliability = if (anchor.lockedByUser) 1.0 else anchor.siteConfidence
                val weight = anchor.signalWeight * reliability / (uncertainty * uncertainty)
                Candidate(anchor, uncertainty, weight)
            }
            .filter { it.weight.isFinite() && it.weight > 0.0 }
            .groupBy { it.anchor.siteId }
            .values
            .mapNotNull { sameSite ->
                sameSite.maxWithOrNull(
                    compareBy<Candidate> { it.anchor.lockedByUser }
                        .thenBy { it.weight }
                        .thenBy { it.anchor.identity.stableKey }
                )
            }
            .sortedBy { it.anchor.identity.stableKey }
            .take(config.maximumAnchors)
            .toList()

        if (valid.isEmpty()) return null
        val totalWeight = valid.sumOf { it.weight }
        if (!totalWeight.isFinite() || totalWeight <= 0.0) return null

        fun distance(first: Candidate, second: Candidate): Double =
            distanceMeters(
                first.anchor.latitude, first.anchor.longitude,
                second.anchor.latitude, second.anchor.longitude
            )

        fun allowedRadius(first: Candidate, second: Candidate): Double =
            ((first.uncertaintyMeters + second.uncertaintyMeters) *
                config.uncertaintyRadiusMultiplier)
                .coerceIn(config.minimumClusterRadiusMeters, config.maximumClusterRadiusMeters)

        // Choose the seed with the strongest spatially supported neighbourhood.
        val seed = valid.maxWithOrNull(
            compareBy<Candidate> { candidate ->
                valid.filter { distance(candidate, it) <= allowedRadius(candidate, it) }
                    .sumOf { neighbour ->
                        val ratio = (distance(candidate, neighbour) /
                            allowedRadius(candidate, neighbour)).coerceIn(0.0, 1.0)
                        neighbour.weight * (1.0 - 0.25 * ratio)
                    }
            }.thenBy { it.anchor.identity.stableKey }
        ) ?: return null

        val inliers = valid.filter { distance(seed, it) <= allowedRadius(seed, it) }
        val inlierWeight = inliers.sumOf { it.weight }
        val inlierRatio = inlierWeight / totalWeight
        if (inliers.isEmpty() || !inlierRatio.isFinite() ||
            inlierRatio < config.minimumInlierWeightRatio
        ) return null

        val centre = sphericalCentre(inliers) ?: return null
        val spreadSquared = inliers.sumOf {
            it.weight * distanceMeters(
                centre.first, centre.second,
                it.anchor.latitude, it.anchor.longitude
            ).let { distance -> distance * distance }
        } / inlierWeight
        val coordinateUncertaintySquared = inliers.sumOf {
            it.weight * it.uncertaintyMeters * it.uncertaintyMeters
        } / inlierWeight
        if (!spreadSquared.isFinite() || !coordinateUncertaintySquared.isFinite()) return null

        val discardedPenaltyMeters = (valid.size - inliers.size) * 2_500.0
        val accuracy = (sqrt(spreadSquared + coordinateUncertaintySquared) +
            discardedPenaltyMeters).coerceIn(config.uncertaintyFloorMeters, 100_000.0)
        val averageSignalWeight = inliers.sumOf {
            it.anchor.signalWeight * it.weight
        } / inlierWeight
        val meanReliability = inliers.sumOf {
            (if (it.anchor.lockedByUser) 1.0 else it.anchor.siteConfidence) * it.weight
        } / inlierWeight
        val spreadRatio = sqrt(spreadSquared) / config.maximumClusterRadiusMeters
        val geometrySupport = if (inliers.size == 1) 0.35 else {
            (1.0 - spreadRatio).coerceIn(0.25, 1.0)
        }
        val sampleSupport = 1.0 - exp(-0.45 * inliers.size)
        val confidence = (meanReliability * sampleSupport * inlierRatio * geometrySupport)
            .coerceIn(0.0, 1.0)
        if (!accuracy.isFinite() || !confidence.isFinite() ||
            !averageSignalWeight.isFinite()
        ) return null

        return CellTechnologyCentroidEstimate(
            profileId = profileId,
            technology = technology,
            latitude = centre.first,
            longitude = centre.second,
            accuracyMeters = accuracy,
            confidenceScore = confidence,
            anchorCount = inliers.size,
            averageSignalWeight = averageSignalWeight,
            matchedIdentityKeys = inliers.map { it.anchor.identity.stableKey }.toSet()
        )
    }

    private fun sphericalCentre(candidates: List<Candidate>): Pair<Double, Double>? {
        val totalWeight = candidates.sumOf { it.weight }
        if (!totalWeight.isFinite() || totalWeight <= 0.0) return null
        var x = 0.0
        var y = 0.0
        var z = 0.0
        candidates.forEach { candidate ->
            val latitude = Math.toRadians(candidate.anchor.latitude)
            val longitude = Math.toRadians(candidate.anchor.longitude)
            x += cos(latitude) * cos(longitude) * candidate.weight
            y += cos(latitude) * sin(longitude) * candidate.weight
            z += sin(latitude) * candidate.weight
        }
        val horizontal = sqrt(x * x + y * y)
        if (!horizontal.isFinite() || (horizontal < 1e-15 && kotlin.math.abs(z) < 1e-15)) return null
        val latitude = Math.toDegrees(atan2(z, horizontal))
        val longitude = normalizeLongitude(Math.toDegrees(atan2(y, x)))
        return if (latitude.isFinite() && longitude.isFinite()) latitude to longitude else null
    }

    private fun distanceMeters(
        latitude1: Double,
        longitude1: Double,
        latitude2: Double,
        longitude2: Double
    ): Double {
        val firstLatitude = Math.toRadians(latitude1)
        val secondLatitude = Math.toRadians(latitude2)
        val deltaLatitude = secondLatitude - firstLatitude
        val deltaLongitude = Math.toRadians(normalizeLongitude(longitude2 - longitude1))
        val latitudeTerm = sin(deltaLatitude / 2.0)
        val longitudeTerm = sin(deltaLongitude / 2.0)
        val a = (latitudeTerm * latitudeTerm +
            cos(firstLatitude) * cos(secondLatitude) *
            longitudeTerm * longitudeTerm).coerceIn(0.0, 1.0)
        return 2.0 * EARTH_RADIUS_METERS * atan2(sqrt(a), sqrt(1.0 - a))
    }

    private fun normalizeLongitude(value: Double): Double {
        val longitude = ((value + 540.0) % 360.0) - 180.0
        return if (longitude == -180.0 && value > 0.0) 180.0 else longitude
    }
}
