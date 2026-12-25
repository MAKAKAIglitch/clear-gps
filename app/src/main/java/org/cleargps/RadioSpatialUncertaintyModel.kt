package org.cleargps

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Converts reported transmitter coverage radii and anchor geometry into a conservative
 * horizontal uncertainty. A coverage radius is an area constraint, not a measured handset
 * distance, so it is never treated as a direct range observation.
 */
internal object RadioSpatialUncertaintyModel {
    data class CoverageSample(
        val latitude: Double,
        val longitude: Double,
        val coverageRadiusMeters: Double,
        val coordinateUncertaintyMeters: Double,
        val weight: Double
    )

    data class CoverageResult(
        val uncertaintyMeters: Double,
        val representativeCoverageRadiusMeters: Double,
        val geometryFactor: Double,
        val anchorSpreadMeters: Double,
        val anchorCount: Int
    )

    fun estimateCoverageUncertainty(
        samples: List<CoverageSample>,
        minimumUncertaintyMeters: Double
    ): CoverageResult? {
        val valid = samples.filter {
            it.latitude.isFinite() && it.latitude in -90.0..90.0 &&
                it.longitude.isFinite() && it.longitude in -180.0..180.0 &&
                it.coverageRadiusMeters.isFinite() && it.coverageRadiusMeters in 100.0..100_000.0 &&
                it.coordinateUncertaintyMeters.isFinite() && it.coordinateUncertaintyMeters in 0.0..100_000.0 &&
                it.weight.isFinite() && it.weight > 0.0
        }
        if (valid.isEmpty() || !minimumUncertaintyMeters.isFinite() || minimumUncertaintyMeters <= 0.0) {
            return null
        }

        val totalWeight = valid.sumOf { it.weight }
        if (!totalWeight.isFinite() || totalWeight <= 0.0) return null
        val originLatitude = valid.sumOf { it.latitude * it.weight } / totalWeight
        val originLongitude = valid.sumOf { it.longitude * it.weight } / totalWeight
        val longitudeScale = cos(Math.toRadians(originLatitude)).coerceAtLeast(0.01)

        val local = valid.map { sample ->
            val x = Math.toRadians(normalizeLongitude(sample.longitude - originLongitude)) *
                EARTH_RADIUS_METERS * longitudeScale
            val y = Math.toRadians(sample.latitude - originLatitude) * EARTH_RADIUS_METERS
            LocalSample(sample, x, y)
        }
        val meanX = local.sumOf { it.x * it.sample.weight } / totalWeight
        val meanY = local.sumOf { it.y * it.sample.weight } / totalWeight
        val spreadSquared = local.sumOf {
            it.sample.weight * ((it.x - meanX) * (it.x - meanX) + (it.y - meanY) * (it.y - meanY))
        } / totalWeight
        val xx = local.sumOf { it.sample.weight * (it.x - meanX) * (it.x - meanX) } / totalWeight
        val yy = local.sumOf { it.sample.weight * (it.y - meanY) * (it.y - meanY) } / totalWeight
        val xy = local.sumOf { it.sample.weight * (it.x - meanX) * (it.y - meanY) } / totalWeight
        val largestEigenvalue = ((xx + yy) / 2.0 +
            sqrt((((xx - yy) / 2.0).pow2()) + xy * xy)).coerceAtLeast(0.0)
        val smallestEigenvalue = ((xx + yy) / 2.0 -
            sqrt((((xx - yy) / 2.0).pow2()) + xy * xy)).coerceAtLeast(0.0)
        val anisotropy = if (largestEigenvalue + smallestEigenvalue > 1e-9) {
            ((largestEigenvalue - smallestEigenvalue) /
                (largestEigenvalue + smallestEigenvalue)).coerceIn(0.0, 1.0)
        } else 0.0

        // Use a weighted upper quartile rather than the mean: a few broad-coverage cells
        // must not disappear merely because many small cells were also observed.
        val sortedRadii = valid.sortedBy { it.coverageRadiusMeters }
        var cumulative = 0.0
        var representativeRadius = sortedRadii.last().coverageRadiusMeters
        for (sample in sortedRadii) {
            cumulative += sample.weight
            if (cumulative >= totalWeight * 0.75) {
                representativeRadius = sample.coverageRadiusMeters
                break
            }
        }
        val coordinateVariance = valid.sumOf {
            it.weight * it.coordinateUncertaintyMeters * it.coordinateUncertaintyMeters
        } / totalWeight
        val geometryFactor = 1.0 + 0.25 * anisotropy
        val uncertainty = sqrt(
            coordinateVariance +
                (representativeRadius * geometryFactor) * (representativeRadius * geometryFactor) +
                spreadSquared
        ).coerceIn(minimumUncertaintyMeters, 100_000.0)

        return CoverageResult(
            uncertaintyMeters = uncertainty,
            representativeCoverageRadiusMeters = representativeRadius,
            geometryFactor = geometryFactor,
            anchorSpreadMeters = sqrt(spreadSquared),
            anchorCount = valid.size
        )
    }

    /**
     * Converts the largest horizontal covariance axis into an approximately 68% radial
     * spread. This prevents a line-like arrangement of independent fixes from looking as
     * certain as a well-balanced two-dimensional arrangement.
     */
    fun fusionSpreadRadiusMeters(
        offsets: List<Triple<Double, Double, Double>>
    ): Double {
        val valid = offsets.filter { (x, y, weight) ->
            x.isFinite() && y.isFinite() && weight.isFinite() && weight > 0.0
        }
        if (valid.size < 2) return 0.0
        val totalWeight = valid.sumOf { it.third }
        if (!totalWeight.isFinite() || totalWeight <= 0.0) return 0.0
        val meanX = valid.sumOf { it.first * it.third } / totalWeight
        val meanY = valid.sumOf { it.second * it.third } / totalWeight
        val xx = valid.sumOf { it.third * (it.first - meanX) * (it.first - meanX) } / totalWeight
        val yy = valid.sumOf { it.third * (it.second - meanY) * (it.second - meanY) } / totalWeight
        val xy = valid.sumOf { it.third * (it.first - meanX) * (it.second - meanY) } / totalWeight
        val largestEigenvalue = ((xx + yy) / 2.0 +
            sqrt((((xx - yy) / 2.0) * ((xx - yy) / 2.0)) + xy * xy)).coerceAtLeast(0.0)
        return sqrt(2.28 * largestEigenvalue).coerceIn(0.0, 100_000.0)
    }

    private data class LocalSample(val sample: CoverageSample, val x: Double, val y: Double)

    private fun normalizeLongitude(value: Double): Double {
        var normalized = value
        while (normalized > 180.0) normalized -= 360.0
        while (normalized < -180.0) normalized += 360.0
        return normalized
    }

    private fun Double.pow2(): Double = this * this

    private const val EARTH_RADIUS_METERS = 6_371_000.0
}
