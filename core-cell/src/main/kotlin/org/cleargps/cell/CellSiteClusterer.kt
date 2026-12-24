package org.cleargps.cell

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CellSiteCandidate(
    val identity: CellIdentity,
    val estimate: CellSiteCoordinateEstimate
)

enum class CellSiteExclusionReason {
    UNKNOWN_MNC_WIDTH, INVALID_ESTIMATE, CONFLICTING_EVIDENCE,
    INSUFFICIENT_EVIDENCE, LOW_CONFIDENCE, HIGH_UNCERTAINTY
}

data class CellSiteGroupingConfig(
    val minimumMergeDistanceMeters: Double = 15.0,
    val maximumMergeDistanceMeters: Double = 50.0,
    val uncertaintyMultiplier: Double = 1.25,
    val minimumConfidenceScore: Double = 0.25,
    val minimumIndependentEvidenceCount: Int = 2,
    val maximumCandidateUncertaintyMeters: Double = 500.0,
    val algorithmVersion: String = "cell-site-grouping-1"
) {
    init {
        require(minimumMergeDistanceMeters.isFinite() && minimumMergeDistanceMeters > 0.0)
        require(maximumMergeDistanceMeters.isFinite() &&
            maximumMergeDistanceMeters >= minimumMergeDistanceMeters)
        require(uncertaintyMultiplier.isFinite() && uncertaintyMultiplier > 0.0)
        require(minimumConfidenceScore.isFinite() && minimumConfidenceScore in 0.0..1.0)
        require(minimumIndependentEvidenceCount >= 1)
        require(maximumCandidateUncertaintyMeters.isFinite() && maximumCandidateUncertaintyMeters > 0.0)
        require(algorithmVersion.isNotBlank())
    }
}

/**
 * A conservative site proposal. The uncertainty radius encloses each member's uncertainty
 * radius around the returned centre. Confidence is the weakest member score: estimates may
 * share handset fixes, so grouping them must not artificially increase confidence.
 */
data class CellSiteGroup(
    val stableKey: String,
    val members: List<CellIdentity>,
    val latitude: Double,
    val longitude: Double,
    val uncertaintyRadiusMeters: Double,
    val confidenceScore: Double,
    val lockedByUser: Boolean,
    val algorithmVersion: String = "cell-site-grouping-1"
) {
    val memberCount: Int get() = members.size
    val technologies: Set<CellTechnology> get() = members.mapTo(linkedSetOf()) { it.technology }
}

data class CellSiteGroupingResult(
    val groups: List<CellSiteGroup>,
    val excludedIdentityReasons: Map<String, CellSiteExclusionReason>,
    val duplicateIdentityKeys: List<String>
)

object CellSiteClusterer {
    private data class Cluster(val candidates: MutableList<CellSiteCandidate>)

    /**
     * Deterministic complete-link assignment: a candidate joins a group only when it is
     * geometrically compatible with every member. This prevents A~B and B~C from silently
     * creating an A~B~C chain when A and C are too far apart.
     *
     * Different RATs and operators may share a physical site. Their identities are preserved.
     * A user-locked coordinate remains the site's anchor and is never moved by averaging.
     */
    fun group(
        candidates: List<CellSiteCandidate>,
        config: CellSiteGroupingConfig = CellSiteGroupingConfig()
    ): CellSiteGroupingResult {
        val excluded = linkedMapOf<String, CellSiteExclusionReason>()
        val valid = ArrayList<CellSiteCandidate>()

        candidates.forEach { candidate ->
            val reason = exclusionReason(candidate, config)
            if (reason == null) valid += candidate
            else excluded[candidate.identity.stableKey] = reason
        }

        val duplicateKeys = ArrayList<String>()
        val uniqueCandidates = ArrayList<CellSiteCandidate>()
        valid.groupBy { it.identity.stableKey }.toSortedMap().forEach { (key, sameIdentity) ->
            if (sameIdentity.size > 1) duplicateKeys += key
            val lockedCandidates = sameIdentity.filter { it.estimate.lockedByUser }
            val lockedAnchor = lockedCandidates.firstOrNull()
            val conflictingLockedCoordinates = lockedAnchor != null &&
                lockedCandidates.drop(1).any { other ->
                    CellSiteCoordinateEstimator.distanceMeters(
                        lockedAnchor.estimate.latitude, lockedAnchor.estimate.longitude,
                        other.estimate.latitude, other.estimate.longitude
                    ) > 0.01
                }
            if (conflictingLockedCoordinates) {
                excluded[key] = CellSiteExclusionReason.CONFLICTING_EVIDENCE
            } else {
                uniqueCandidates += sameIdentity.sortedWith(
                    compareByDescending<CellSiteCandidate> { it.estimate.lockedByUser }
                        .thenByDescending { it.estimate.confidenceScore }
                        .thenByDescending { it.estimate.independentEvidenceCount }
                        .thenBy { it.estimate.uncertaintyRadiusMeters }
                        .thenBy { it.estimate.latitude }
                        .thenBy { it.estimate.longitude }
                ).first()
            }
        }
        val unique = uniqueCandidates.sortedWith(
            compareByDescending<CellSiteCandidate> { it.estimate.lockedByUser }
                .thenByDescending { it.estimate.confidenceScore }
                .thenByDescending { it.estimate.independentEvidenceCount }
                .thenBy { it.estimate.uncertaintyRadiusMeters }
                .thenBy { it.identity.stableKey }
        )

        val clusters = ArrayList<Cluster>()
        val spatialIndex = ClusterSpatialIndex(config.maximumMergeDistanceMeters)
        unique.forEach { candidate ->
            // A cluster can only be compatible when at least one of its members is within
            // maximumMergeDistanceMeters. Query nearby ECEF buckets before the exact complete-link
            // checks; this avoids scanning every geographically unrelated cluster.
            val nearbyClusterIndexes = spatialIndex.nearbyClusterIndexes(candidate)
            var destination: Int? = null
            var bestCompatibilityScore = Double.POSITIVE_INFINITY
            var bestClusterKey: String? = null

            for (clusterIndex in nearbyClusterIndexes) {
                val cluster = clusters[clusterIndex]
                var compatible = true
                var compatibilityScore = 0.0

                for (existing in cluster.candidates) {
                    val distance = CellSiteCoordinateEstimator.distanceMeters(
                        candidate.estimate.latitude,
                        candidate.estimate.longitude,
                        existing.estimate.latitude,
                        existing.estimate.longitude
                    )
                    // Two different manual anchors are distinct user decisions. Never auto-merge them.
                    if (candidate.estimate.lockedByUser && existing.estimate.lockedByUser &&
                        distance > 0.01
                    ) {
                        compatible = false
                        break
                    }

                    val maximumDistance = allowedDistance(candidate.estimate, existing.estimate, config)
                    if (distance > maximumDistance) {
                        compatible = false
                        break
                    }
                    compatibilityScore = maxOf(compatibilityScore, distance / maximumDistance)
                    // A worse score cannot win, so avoid calculating the cluster's sorted string key.
                    if (compatibilityScore > bestCompatibilityScore) {
                        compatible = false
                        break
                    }
                }

                if (!compatible) continue
                if (compatibilityScore < bestCompatibilityScore) {
                    destination = clusterIndex
                    bestCompatibilityScore = compatibilityScore
                    bestClusterKey = clusterKey(cluster)
                } else if (compatibilityScore == bestCompatibilityScore) {
                    val candidateClusterKey = clusterKey(cluster)
                    if (bestClusterKey == null || candidateClusterKey < bestClusterKey!!) {
                        destination = clusterIndex
                        bestClusterKey = candidateClusterKey
                    }
                }
            }

            if (destination == null) {
                val clusterIndex = clusters.size
                clusters += Cluster(mutableListOf(candidate))
                spatialIndex.add(clusterIndex, candidate)
            } else {
                clusters[destination].candidates += candidate
                spatialIndex.add(destination, candidate)
            }
        }

        val groups = clusters.mapNotNull { buildGroup(it.candidates, config.algorithmVersion) }
            .sortedBy { it.stableKey }
        return CellSiteGroupingResult(groups, excluded.toSortedMap(), duplicateKeys.sorted())
    }

    /**
     * Three-dimensional Earth-centred spatial hash. Unlike latitude/longitude grids this has
     * no date-line or pole special cases. The bucket width equals the configured maximum
     * merge distance, so any pair that could pass the exact distance gate is in the same or
     * one of the 26 adjacent buckets.
     */
    private class ClusterSpatialIndex(private val bucketSizeMeters: Double) {
        private data class Bucket(val x: Int, val y: Int, val z: Int)

        private val buckets = HashMap<Bucket, MutableSet<Int>>()

        fun nearbyClusterIndexes(candidate: CellSiteCandidate): List<Int> {
            val (x, y, z) = toEarthCentredMeters(
                candidate.estimate.latitude,
                candidate.estimate.longitude
            )
            val center = bucket(x, y, z)
            val nearby = linkedSetOf<Int>()
            for (dx in -1..1) {
                for (dy in -1..1) {
                    for (dz in -1..1) {
                        buckets[Bucket(center.x + dx, center.y + dy, center.z + dz)]
                            ?.let(nearby::addAll)
                    }
                }
            }
            return nearby.toList()
        }

        fun add(clusterIndex: Int, candidate: CellSiteCandidate) {
            val (x, y, z) = toEarthCentredMeters(
                candidate.estimate.latitude,
                candidate.estimate.longitude
            )
            buckets.getOrPut(bucket(x, y, z)) { linkedSetOf() }.add(clusterIndex)
        }

        private fun bucket(x: Double, y: Double, z: Double) = Bucket(
            kotlin.math.floor(x / bucketSizeMeters).toInt(),
            kotlin.math.floor(y / bucketSizeMeters).toInt(),
            kotlin.math.floor(z / bucketSizeMeters).toInt()
        )

        private fun toEarthCentredMeters(latitude: Double, longitude: Double): Triple<Double, Double, Double> {
            val lat = Math.toRadians(latitude)
            val lon = Math.toRadians(longitude)
            val radius = 6_371_008.8
            val horizontal = radius * cos(lat)
            return Triple(
                horizontal * cos(lon),
                horizontal * sin(lon),
                radius * sin(lat)
            )
        }
    }

    private fun exclusionReason(
        candidate: CellSiteCandidate,
        config: CellSiteGroupingConfig
    ): CellSiteExclusionReason? {
        val identity = candidate.identity
        val estimate = candidate.estimate
        if (!identity.mncLengthKnown) return CellSiteExclusionReason.UNKNOWN_MNC_WIDTH
        if (!estimate.latitude.isFinite() || estimate.latitude !in -90.0..90.0 ||
            !estimate.longitude.isFinite() || estimate.longitude !in -180.0..180.0 ||
            !estimate.uncertaintyRadiusMeters.isFinite() || estimate.uncertaintyRadiusMeters <= 0.0 ||
            !estimate.confidenceScore.isFinite() || estimate.confidenceScore !in 0.0..1.0
        ) return CellSiteExclusionReason.INVALID_ESTIMATE
        if (estimate.conflictDetected) return CellSiteExclusionReason.CONFLICTING_EVIDENCE
        if (!estimate.lockedByUser &&
            estimate.independentEvidenceCount < config.minimumIndependentEvidenceCount
        ) return CellSiteExclusionReason.INSUFFICIENT_EVIDENCE
        if (estimate.confidenceScore < config.minimumConfidenceScore) {
            return CellSiteExclusionReason.LOW_CONFIDENCE
        }
        if (estimate.uncertaintyRadiusMeters > config.maximumCandidateUncertaintyMeters) {
            return CellSiteExclusionReason.HIGH_UNCERTAINTY
        }
        return null
    }

    private fun allowedDistance(
        first: CellSiteCoordinateEstimate,
        second: CellSiteCoordinateEstimate,
        config: CellSiteGroupingConfig
    ): Double {
        val combinedUncertainty = sqrt(
            first.uncertaintyRadiusMeters * first.uncertaintyRadiusMeters +
                second.uncertaintyRadiusMeters * second.uncertaintyRadiusMeters
        )
        return (combinedUncertainty * config.uncertaintyMultiplier)
            .coerceIn(config.minimumMergeDistanceMeters, config.maximumMergeDistanceMeters)
    }

    private fun clusterKey(cluster: Cluster): String =
        cluster.candidates.map { it.identity.stableKey }.sorted().joinToString("|")

    private fun buildGroup(
        candidates: List<CellSiteCandidate>,
        algorithmVersion: String
    ): CellSiteGroup? {
        if (candidates.isEmpty()) return null
        val members = candidates.map { it.identity }.sortedBy { it.stableKey }
        val locked = candidates.filter { it.estimate.lockedByUser }
            .minByOrNull { it.identity.stableKey }

        val centre = if (locked != null) {
            // Preserve the exact user-entered coordinate, including its decimal representation.
            locked.estimate.latitude to locked.estimate.longitude
        } else {
            // Weighted spherical mean is stable across the date line and high latitudes.
            var x = 0.0
            var y = 0.0
            var z = 0.0
            candidates.forEach { candidate ->
                val estimate = candidate.estimate
                val weight = estimate.confidenceScore.coerceAtLeast(0.01) /
                    (estimate.uncertaintyRadiusMeters * estimate.uncertaintyRadiusMeters)
                val latitude = Math.toRadians(estimate.latitude)
                val longitude = Math.toRadians(estimate.longitude)
                x += weight * cos(latitude) * cos(longitude)
                y += weight * cos(latitude) * sin(longitude)
                z += weight * sin(latitude)
            }
            val horizontal = sqrt(x * x + y * y)
            if (!horizontal.isFinite() || !z.isFinite() ||
                (horizontal < 1e-15 && kotlin.math.abs(z) < 1e-15)
            ) return null
            Math.toDegrees(kotlin.math.atan2(z, horizontal)) to
                normalizeLongitude(Math.toDegrees(kotlin.math.atan2(y, x)))
        }
        val latitude = centre.first
        val longitude = centre.second
        if (!latitude.isFinite() || !longitude.isFinite()) return null

        // Keep a conservative bound; cell estimates may share correlated handset-location error.
        val uncertainty = candidates.maxOf { candidate ->
            candidate.estimate.uncertaintyRadiusMeters +
                CellSiteCoordinateEstimator.distanceMeters(
                    latitude, longitude, candidate.estimate.latitude, candidate.estimate.longitude
                )
        }
        val confidence = candidates.minOf { it.estimate.confidenceScore }
        val stableKey = "site:" + members.joinToString("~") { it.stableKey }
        return CellSiteGroup(
            stableKey, members, latitude, longitude, uncertainty, confidence,
            locked != null, algorithmVersion
        )
    }

    private fun normalizeLongitude(value: Double): Double {
        val normalized = ((value + 540.0) % 360.0) - 180.0
        return if (normalized == -180.0 && value > 0.0) 180.0 else normalized
    }
}
