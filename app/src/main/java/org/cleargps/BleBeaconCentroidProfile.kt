package org.cleargps

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * BLE-only position profile for known, fixed beacon coordinates.
 *
 * It uses protocol-calibrated RSSI at 1 m (iBeacon / AltBeacon), a log-distance
 * path-loss model, and robust weighted least squares. It deliberately refuses
 * uncalibrated MAC-only, Eddystone-UID (0 m reference), and Ruuvi TX-power data:
 * those values are not interchangeable with a measured RSSI at 1 metre.
 */
internal object BleBeaconCentroidProfile {
    const val PROFILE_ID = "ble-beacon-centroid"
    const val RADIO_TYPE = "ble"
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val DEFAULT_PATH_LOSS_EXPONENT = 2.2
    private const val MIN_ANCHORS = 3
    private const val MAX_RANGE_METERS = 30.0
    private const val MIN_GEOMETRY_RATIO = 0.025
    private const val HUBER_K = 1.5

    data class Anchor(
        val identifier: String,
        val latitude: Double,
        val longitude: Double,
        val rssiDbm: Int,
        val referenceRssiAtOneMeterDbm: Int,
        val rssiMadDb: Double,
        val sampleCount: Int,
        val coordinateAccuracyMeters: Double,
        val pathLossExponent: Double = DEFAULT_PATH_LOSS_EXPONENT
    )

    data class Estimate(
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
        val anchorCount: Int,
        val residualRmsMeters: Double,
        val matchedIdentifiers: Set<String>
    )

    private data class Point(
        val anchor: Anchor,
        val x: Double,
        val y: Double,
        val distance: Double,
        val sigmaMeters: Double,
        val baseWeight: Double
    )

    /** Accepts BLE beacon anchors only; this profile has no Wi-Fi or cellular inputs. */
    fun estimate(input: List<Anchor>): Estimate? {
        val anchors = input.asSequence()
            .distinctBy { it.identifier }
            .filter { anchor ->
                anchor.latitude.isFinite() && anchor.latitude in -90.0..90.0 &&
                    anchor.longitude.isFinite() && anchor.longitude in -180.0..180.0 &&
                    anchor.rssiDbm in -110..-20 &&
                    anchor.referenceRssiAtOneMeterDbm in -100..-20 &&
                    anchor.rssiMadDb.isFinite() && anchor.rssiMadDb in 0.0..20.0 &&
                    anchor.sampleCount >= 1 &&
                    anchor.coordinateAccuracyMeters.isFinite() &&
                    anchor.coordinateAccuracyMeters in 0.0..25.0 &&
                    anchor.pathLossExponent.isFinite() &&
                    anchor.pathLossExponent in 1.4..4.5
            }
            .take(24)
            .toList()
        if (anchors.size < MIN_ANCHORS) return null

        val originLat = anchors.map { it.latitude }.average()
        val originLon = anchors.map { it.longitude }.average()
        val longitudeScale = EARTH_RADIUS_METERS * cos(Math.toRadians(originLat))
        if (!longitudeScale.isFinite() || abs(longitudeScale) < 1.0) return null

        val points = anchors.mapNotNull { anchor ->
            val distance = 10.0.pow(
                (anchor.referenceRssiAtOneMeterDbm - anchor.rssiDbm) /
                    (10.0 * anchor.pathLossExponent)
            )
            if (!distance.isFinite() || distance !in 0.35..MAX_RANGE_METERS) return@mapNotNull null

            val rssiSigma = max(3.0, anchor.rssiMadDb * 1.4826) +
                if (anchor.sampleCount < 3) 2.5 else 0.0
            val sigmaMeters = distance * ln(10.0) /
                (10.0 * anchor.pathLossExponent) * rssiSigma
            val combinedSigmaSquared = sigmaMeters * sigmaMeters +
                anchor.coordinateAccuracyMeters * anchor.coordinateAccuracyMeters + 1.0
            val weight = 1.0 / combinedSigmaSquared
            if (!weight.isFinite() || weight <= 0.0) return@mapNotNull null
            Point(
                anchor = anchor,
                x = Math.toRadians(anchor.longitude - originLon) * longitudeScale,
                y = Math.toRadians(anchor.latitude - originLat) * EARTH_RADIUS_METERS,
                distance = distance,
                sigmaMeters = sqrt(combinedSigmaSquared),
                baseWeight = weight
            )
        }
        if (points.size < MIN_ANCHORS) return null

        // Reject nearly collinear anchor layouts before attempting to solve a 2-D fix.
        val totalWeight = points.sumOf { it.baseWeight }
        val meanX = points.sumOf { it.x * it.baseWeight } / totalWeight
        val meanY = points.sumOf { it.y * it.baseWeight } / totalWeight
        val xx = points.sumOf { it.baseWeight * (it.x - meanX).pow(2.0) }
        val yy = points.sumOf { it.baseWeight * (it.y - meanY).pow(2.0) }
        val xy = points.sumOf { it.baseWeight * (it.x - meanX) * (it.y - meanY) }
        val geometryRatio = if (xx > 0.0 && yy > 0.0) {
            ((xx * yy - xy * xy) / (xx * yy)).coerceIn(0.0, 1.0)
        } else 0.0
        if (!geometryRatio.isFinite() || geometryRatio < MIN_GEOMETRY_RATIO) return null

        var position = linearInitialPosition(points) ?: return null

        // Robust Gauss-Newton refinement. Huber weights reduce the influence of a
        // reflected/obstructed path without allowing one RSSI outlier to pull the fix.
        repeat(10) {
            var a = 0.0
            var b = 0.0
            var c = 0.0
            var gx = 0.0
            var gy = 0.0
            val normalizedResiduals = points.map { point ->
                val dx = position.first - point.x
                val dy = position.second - point.y
                val predicted = sqrt(dx * dx + dy * dy).coerceAtLeast(0.05)
                abs(predicted - point.distance) / point.sigmaMeters
            }
            val robustScale = max(1.0, median(normalizedResiduals) * 1.4826)
            points.forEach { point ->
                val dx = position.first - point.x
                val dy = position.second - point.y
                val predicted = sqrt(dx * dx + dy * dy).coerceAtLeast(0.05)
                val residual = predicted - point.distance
                val normalized = abs(residual) / (point.sigmaMeters * robustScale)
                val huberWeight = if (normalized <= HUBER_K) 1.0 else HUBER_K / normalized
                val weight = point.baseWeight * huberWeight
                val jx = dx / predicted
                val jy = dy / predicted
                a += weight * jx * jx
                b += weight * jx * jy
                c += weight * jy * jy
                gx += weight * jx * residual
                gy += weight * jy * residual
            }
            val determinant = a * c - b * b
            if (!determinant.isFinite() || determinant <= 1e-12) return@repeat
            val stepX = (-c * gx + b * gy) / determinant
            val stepY = (b * gx - a * gy) / determinant
            if (!stepX.isFinite() || !stepY.isFinite()) return@repeat
            position = (position.first + stepX) to (position.second + stepY)
            if (sqrt(stepX * stepX + stepY * stepY) < 0.02) return@repeat
        }

        if (!position.first.isFinite() || !position.second.isFinite()) return null
        val residuals = points.map { point ->
            val predicted = sqrt(
                (position.first - point.x).pow(2.0) +
                    (position.second - point.y).pow(2.0)
            )
            predicted - point.distance
        }
        val inliers = points.indices.filter { index ->
            abs(residuals[index]) <= max(8.0, points[index].sigmaMeters * 2.5)
        }
        if (inliers.size < MIN_ANCHORS || inliers.size.toDouble() / points.size < 0.6) return null

        val inlierWeight = inliers.sumOf { points[it].baseWeight }
        val residualRms = sqrt(
            inliers.sumOf { index ->
                points[index].baseWeight * residuals[index] * residuals[index]
            } / inlierWeight.coerceAtLeast(1e-12)
        )
        val meanMeasurementSigma = inliers.sumOf { points[it].sigmaMeters } / inliers.size
        val meanCoordinateSigma = inliers.map { points[it].anchor.coordinateAccuracyMeters }.average()
        val accuracy = sqrt(
            residualRms * residualRms +
                meanMeasurementSigma * meanMeasurementSigma +
                meanCoordinateSigma * meanCoordinateSigma
        ).coerceIn(2.5, 50.0)

        // Keep the solution within a physically plausible envelope around the anchor set.
        val maximumAnchorDistance = points.maxOf {
            sqrt((position.first - it.x).pow(2.0) + (position.second - it.y).pow(2.0))
        }
        if (maximumAnchorDistance > MAX_RANGE_METERS * 1.75) return null

        val latitude = originLat + Math.toDegrees(position.second / EARTH_RADIUS_METERS)
        val longitude = originLon + Math.toDegrees(position.first / longitudeScale)
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return null

        return Estimate(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            anchorCount = inliers.size,
            residualRmsMeters = residualRms,
            matchedIdentifiers = inliers.map { points[it].anchor.identifier }.toSet()
        )
    }

    private fun linearInitialPosition(points: List<Point>): Pair<Double, Double>? {
        val reference = points.maxByOrNull { it.baseWeight } ?: return null
        var xx = 0.0
        var xy = 0.0
        var yy = 0.0
        var xb = 0.0
        var yb = 0.0
        points.filter { it !== reference }.forEach { point ->
            val ax = 2.0 * (point.x - reference.x)
            val ay = 2.0 * (point.y - reference.y)
            val rhs = reference.distance * reference.distance - point.distance * point.distance +
                point.x * point.x - reference.x * reference.x +
                point.y * point.y - reference.y * reference.y
            val weight = 1.0 / (
                reference.sigmaMeters * reference.sigmaMeters +
                    point.sigmaMeters * point.sigmaMeters + 1.0
                )
            xx += weight * ax * ax
            xy += weight * ax * ay
            yy += weight * ay * ay
            xb += weight * ax * rhs
            yb += weight * ay * rhs
        }
        val determinant = xx * yy - xy * xy
        if (!determinant.isFinite() || determinant <= 1e-12) return null
        val x = (xb * yy - yb * xy) / determinant
        val y = (yb * xx - xb * xy) / determinant
        return if (x.isFinite() && y.isFinite()) x to y else null
    }

    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        } else sorted[middle]
    }
}
