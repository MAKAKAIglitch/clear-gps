package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioAccuracyCalibrationTest {
    private fun reference(
        accuracy: Double = 5.0,
        source: String = "trusted-gps",
        timestamp: Long? = 10_000_000_000L
    ) = RadioReference(52.0, 13.0, accuracy, source, timestamp)

    private fun estimate(
        latitude: Double = 52.0001,
        longitude: Double = 13.0001,
        accuracy: Double = 40.0,
        timestamp: Long? = 10_500_000_000L
    ) = RadioEstimate(
        latitude = latitude, longitude = longitude, accuracyMeters = accuracy,
        updatedAt = 1_000L, fingerprint = "test", matchedCount = 5,
        measurementElapsedRealtimeNanos = timestamp
    )

    @Test fun onlyFreshPreciseAndroidLocationCanTrainTheModel() {
        assertTrue(RadioAccuracyCalibration.isTrustedReference(reference()))
        assertFalse(RadioAccuracyCalibration.isTrustedReference(reference(accuracy = 16.0)))
        assertFalse(RadioAccuracyCalibration.isTrustedReference(reference(source = "manual-anchor")))
        assertFalse(RadioAccuracyCalibration.isTrustedReference(reference(timestamp = null)))
    }

    @Test fun staleOrUntimestampedRadioEstimatesAreRejected() {
        assertTrue(RadioAccuracyCalibration.isTimeAligned(reference(), estimate()))
        assertFalse(RadioAccuracyCalibration.isTimeAligned(reference(), estimate(timestamp = 30_000_000_000L)))
        assertFalse(RadioAccuracyCalibration.isTimeAligned(reference(), estimate(timestamp = null)))
    }

    @Test fun modelRequiresEnoughSamplesAcrossDistinctAreas() {
        val sameCell = (0 until 40).map {
            RadioAccuracyCalibration.Sample(40.0, 50.0, "one-cell", it + 1L)
        }
        assertNull(RadioAccuracyCalibration.buildModel("local", sameCell))
        val diverse = (0 until 36).map {
            RadioAccuracyCalibration.Sample(40.0, 80.0, "cell-" + (it % 9), it + 1L)
        }
        val model = RadioAccuracyCalibration.buildModel("local", diverse)
        assertNotNull(model)
        assertEquals(2.0, model!!.multiplier, 0.000001)
        assertEquals(36, model.sampleCount)
        assertEquals(9, model.locationCellCount)
    }

    @Test fun modelUsesSixtyEighthPercentileAndCorrectsPredictedRadius() {
        val samples = (0 until 40).map {
            RadioAccuracyCalibration.Sample(
                20.0, if (it >= 32) 100.0 else 40.0, "cell-" + (it % 8), it + 1L
            )
        }
        val model = RadioAccuracyCalibration.buildModel("wifi-rtt-lci", samples)
        assertNotNull(model)
        assertEquals(2.0, model!!.multiplier, 0.000001)
        assertEquals(40.0, RadioAccuracyCalibration.apply(20.0, model), 0.000001)
        assertEquals(20.0, RadioAccuracyCalibration.apply(20.0, null), 0.000001)
    }

    @Test fun fusionTrainingRejectsAnyContributingSourceWithUnknownOrStaleTime() {
        val fresh = estimate(timestamp = 10_500_000_000L)
        val unknown = estimate(timestamp = null)
        val fused = estimate().copy(contributingSources = setOf("local", "beacondb"))
        val sources = listOf(
            RadioPositionFusion.SourceEstimate("local", fresh, 1.0),
            RadioPositionFusion.SourceEstimate("beacondb", unknown, 0.85)
        )
        assertFalse(RadioAccuracyCalibration.isFusionTimeAligned(reference(), fused, sources))
        assertTrue(RadioAccuracyCalibration.isFusionTimeAligned(
            reference(), fused.copy(contributingSources = setOf("local")), sources
        ))
    }

    @Test fun residualRemovesIndependentReferenceUncertaintyInQuadrature() {
        val distance = RadioAccuracyCalibration.distanceMeters(52.0001, 13.0001, 52.0, 13.0)
        val residual = RadioAccuracyCalibration.conservativeErrorBoundMeters(estimate(), reference())
        assertNotNull(residual)
        assertEquals(kotlin.math.sqrt((distance * distance - 25.0).coerceAtLeast(0.0)), residual!!, 0.001)
    }

    @Test fun residualNeverBecomesNegativeWhenReferenceNoiseExceedsObservedOffset() {
        val closeEstimate = estimate(latitude = 52.0, longitude = 13.0)
        assertEquals(0.0, RadioAccuracyCalibration.conservativeErrorBoundMeters(closeEstimate, reference())!!, 0.0)
    }

    @Test fun coarseLocationBucketDoesNotExposeExactCoordinates() {
        val first = RadioAccuracyCalibration.locationBucketHash(52.00001, 13.00001)
        val nearby = RadioAccuracyCalibration.locationBucketHash(52.00002, 13.00002)
        assertNotNull(first)
        assertEquals(first, nearby)
        assertNull(RadioAccuracyCalibration.locationBucketHash(91.0, 13.0))
    }
}
