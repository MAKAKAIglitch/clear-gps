package org.cleargps

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

/** Empirical uncertainty calibration based on independent, time-aligned Android location fixes. */
internal object RadioAccuracyCalibration {
    const val FUSION_PROVIDER = "fusion"
    const val MIN_REFERENCE_ACCURACY_METERS = 1.0
    const val MAX_REFERENCE_ACCURACY_METERS = 15.0
    const val MAX_REFERENCE_TIME_DELTA_NANOS = 12_000_000_000L
    const val MIN_MODEL_SAMPLES = 30
    const val MIN_LOCATION_CELLS = 6
    const val MAX_SAMPLES_PER_LOCATION_CELL = 6
    const val MAX_MODEL_INPUT_SAMPLES = 500
    const val MAX_STORED_SAMPLES = 6_000
    const val SAMPLE_TIME_BUCKET_MILLIS = 15L * 60L * 1_000L
    const val RETENTION_MILLIS = 180L * 24L * 60L * 60L * 1_000L
    private const val EARTH_RADIUS_METERS = 6_371_000.0

    data class Sample(
        val predictedAccuracyMeters: Double,
        val errorBoundMeters: Double,
        val locationBucket: String,
        val recordedAtMillis: Long
    )
    data class Model(
        val provider: String,
        val multiplier: Double,
        val sampleCount: Int,
        val locationCellCount: Int
    )

    fun isTrustedReference(reference: RadioReference): Boolean =
        reference.source == "trusted-gps" &&
            reference.accuracyMeters.isFinite() &&
            reference.accuracyMeters in MIN_REFERENCE_ACCURACY_METERS..MAX_REFERENCE_ACCURACY_METERS &&
            reference.measurementElapsedRealtimeNanos?.let { it > 0L } == true

    fun isTimeAligned(reference: RadioReference, estimate: RadioEstimate): Boolean {
        if (!isTrustedReference(reference) ||
            !estimate.accuracyMeters.isFinite() || estimate.accuracyMeters !in 1.0..100_000.0 ||
            estimate.measurementElapsedRealtimeNanos == null ||
            estimate.measurementElapsedRealtimeNanos <= 0L
        ) return false
        val referenceTime = reference.measurementElapsedRealtimeNanos ?: return false
        val estimateTime = estimate.measurementElapsedRealtimeNanos
        val delta = if (referenceTime >= estimateTime) referenceTime - estimateTime
            else estimateTime - referenceTime
        return delta <= MAX_REFERENCE_TIME_DELTA_NANOS
    }

    fun isFusionTimeAligned(
        reference: RadioReference,
        fusedEstimate: RadioEstimate,
        sourceEstimates: List<RadioPositionFusion.SourceEstimate>
    ): Boolean {
        if (!isTimeAligned(reference, fusedEstimate)) return false
        val contributors = sourceEstimates.filter { it.source in fusedEstimate.contributingSources }
        return contributors.isNotEmpty() &&
            contributors.all { isTimeAligned(reference, it.estimate) }
    }

    fun conservativeErrorBoundMeters(estimate: RadioEstimate, reference: RadioReference): Double? {
        if (!isTimeAligned(reference, estimate)) return null
        val distance = distanceMeters(
            estimate.latitude, estimate.longitude, reference.latitude, reference.longitude
        )
        // Independent horizontal 68% radii approximately combine in quadrature.
        // Remove the reference contribution instead of adding its full radius.
        // This is a statistical approximation, not an exact per-sample radio error.
        val radioResidual = sqrt(
            (distance * distance - reference.accuracyMeters * reference.accuracyMeters)
                .coerceAtLeast(0.0)
        )
        return radioResidual.takeIf { it.isFinite() && it in 0.0..100_000.0 }
    }

    fun apply(predictedAccuracyMeters: Double, model: Model?): Double {
        if (!predictedAccuracyMeters.isFinite() || predictedAccuracyMeters <= 0.0) return 100_000.0
        return (predictedAccuracyMeters * (model?.multiplier ?: 1.0)).coerceIn(1.0, 100_000.0)
    }

    fun buildModel(provider: String, input: List<Sample>): Model? {
        if (provider.isBlank()) return null
        val valid = input.filter {
            it.predictedAccuracyMeters.isFinite() && it.predictedAccuracyMeters in 1.0..100_000.0 &&
                it.errorBoundMeters.isFinite() && it.errorBoundMeters in 0.0..100_000.0 &&
                it.locationBucket.isNotBlank() && it.recordedAtMillis > 0L
        }.sortedByDescending { it.recordedAtMillis }
        // Repeated stationary scans must not dominate calibration.
        val balanced = valid.groupBy { it.locationBucket }
            .values.flatMap { cell -> cell.take(MAX_SAMPLES_PER_LOCATION_CELL) }
        val locationCellCount = balanced.map { it.locationBucket }.distinct().size
        if (balanced.size < MIN_MODEL_SAMPLES || locationCellCount < MIN_LOCATION_CELLS) return null
        val ratios = balanced.map {
            (it.errorBoundMeters / it.predictedAccuracyMeters).coerceIn(0.01, 1_000.0)
        }.sorted()
        // Android horizontal accuracy is a 68% radial confidence radius.
        val percentileIndex = (ceil(ratios.size * 0.68).toInt() - 1).coerceIn(ratios.indices)
        val multiplier = ratios[percentileIndex]
        if (!multiplier.isFinite() || multiplier <= 0.0) return null
        return Model(provider, multiplier, balanced.size, locationCellCount)
    }

    /** Hashes a coarse ~200 m cell; exact GNSS coordinates are never stored. */
    fun locationBucketHash(latitude: Double, longitude: Double): String? {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return null
        val latitudeCell = (latitude * 500.0).roundToLong()
        val longitudeCell = (longitude * 500.0).roundToLong()
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$latitudeCell:$longitudeCell".toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") {
            String.format(Locale.ROOT, "%02x", it.toInt() and 0xff)
        }
    }

    fun distanceMeters(latitude1: Double, longitude1: Double, latitude2: Double, longitude2: Double): Double {
        if (!latitude1.isFinite() || !longitude1.isFinite() ||
            !latitude2.isFinite() || !longitude2.isFinite()
        ) return Double.NaN
        val lat1 = Math.toRadians(latitude1)
        val lat2 = Math.toRadians(latitude2)
        val deltaLat = lat2 - lat1
        var deltaLon = Math.toRadians(longitude2 - longitude1)
        if (deltaLon > Math.PI) deltaLon -= 2.0 * Math.PI
        if (deltaLon < -Math.PI) deltaLon += 2.0 * Math.PI
        val a = (sin(deltaLat / 2.0) * sin(deltaLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0) * sin(deltaLon / 2.0))
            .coerceIn(0.0, 1.0)
        return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(a))
    }
}
