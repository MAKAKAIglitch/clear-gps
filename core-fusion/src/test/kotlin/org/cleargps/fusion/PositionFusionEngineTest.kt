package org.cleargps.fusion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.PI

class PositionFusionEngineTest {
    @Test
    fun initializesFromFirstFixAndRecordsItsSource() {
        val engine = PositionFusionEngine()
        val result = engine.update(measurement(
            latitude = 52.1,
            longitude = 5.1,
            uncertainty = 5.0,
            timestampSeconds = 10
        ))

        assertEquals(PositionFusionUpdateStatus.INITIALIZED, result.status)
        assertNull(result.rejectionReason)
        assertNotNull(result.estimate)
        assertEquals(52.1, result.estimate!!.latitude, 0.000001)
        assertEquals(5.1, result.estimate!!.longitude, 0.000001)
        assertEquals(setOf(PositionMeasurementSource.GNSS), result.estimate!!.sourcesUsed)
    }

    @Test
    fun trustedInitialVelocitySupportsBoundedDeadReckoningBeforeSecondFix() {
        val engine = PositionFusionEngine(
            PositionFusionConfig(maximumPredictionAgeNanos = seconds(30))
        )
        val initialized = engine.update(
            measurement(52.0, 0.0, 5.0, 1, PositionMeasurementSource.GNSS).copy(
                initialSpeedMetersPerSecond = 20.0,
                initialBearingDegrees = 90.0
            )
        )

        assertEquals(PositionFusionUpdateStatus.INITIALIZED, initialized.status)
        val predicted = engine.estimate(seconds(21))
        assertNotNull(predicted)
        assertTrue(predicted!!.longitude > 0.0)
        assertEquals(20.0, predicted.speedMetersPerSecond, 1e-6)
        assertEquals(90.0, predicted.bearingDegrees!!, 1e-6)
        assertEquals(seconds(1), predicted.lastMeasurementElapsedRealtimeNanos)
    }

    @Test
    fun rejectsSeededSpeedWithoutAHeading() {
        val engine = PositionFusionEngine()
        val result = engine.update(
            measurement(52.0, 0.0, 5.0, 1).copy(initialSpeedMetersPerSecond = 15.0)
        )

        assertEquals(PositionFusionUpdateStatus.REJECTED, result.status)
        assertEquals(PositionFusionRejectionReason.INVALID_INITIAL_VELOCITY, result.rejectionReason)
        assertNull(engine.estimate(seconds(1)))
    }

    @Test
    fun consistentRadioAndGnssFixesProduceSmoothedMotionEstimate() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 1, PositionMeasurementSource.GNSS))
        val nextLongitude = longitudeAfterEastwardTravel(0.0, 52.0, 8.0)
        val update = engine.update(
            measurement(52.0, nextLongitude, 5.0, 2, PositionMeasurementSource.RADIO)
        )

        assertEquals(PositionFusionUpdateStatus.UPDATED, update.status)
        assertNotNull(update.estimate)
        assertTrue(update.estimate!!.speedMetersPerSecond in 1.0..10.0)
        assertTrue(update.estimate!!.longitude > 0.0)
        assertEquals(
            setOf(PositionMeasurementSource.GNSS, PositionMeasurementSource.RADIO),
            update.estimate!!.sourcesUsed
        )
        assertEquals(2, update.estimate!!.acceptedMeasurementCount)
    }

    @Test
    fun largeStatisticalOutlierIsRejectedWithoutAdvancingFilterClock() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 1))
        val outlierLongitude = longitudeAfterEastwardTravel(0.0, 52.0, 1_000.0)

        val rejected = engine.update(measurement(52.0, outlierLongitude, 5.0, 2))
        assertEquals(PositionFusionUpdateStatus.REJECTED, rejected.status)
        assertEquals(PositionFusionRejectionReason.STATISTICAL_OUTLIER, rejected.rejectionReason)
        assertEquals(seconds(1), engine.estimate(seconds(1))!!.lastMeasurementElapsedRealtimeNanos)

        // Because the rejected sample did not advance the clock, a plausible fix at the same
        // timestamp remains eligible and can recover the filter.
        val plausibleLongitude = longitudeAfterEastwardTravel(0.0, 52.0, 8.0)
        val accepted = engine.update(measurement(52.0, plausibleLongitude, 5.0, 2))
        assertEquals(PositionFusionUpdateStatus.UPDATED, accepted.status)
    }

    @Test
    fun invalidCoordinatesAccuracyAndTimeAreRejectedWithoutInitialization() {
        val engine = PositionFusionEngine()

        assertEquals(
            PositionFusionRejectionReason.INVALID_COORDINATES,
            engine.update(measurement(latitude = Double.NaN, longitude = 0.0, uncertainty = 5.0, timestampSeconds = 1))
                .rejectionReason
        )
        assertEquals(
            PositionFusionRejectionReason.INVALID_UNCERTAINTY,
            engine.update(measurement(latitude = 52.0, longitude = 0.0, uncertainty = 0.0, timestampSeconds = 1))
                .rejectionReason
        )
        assertEquals(
            PositionFusionRejectionReason.INVALID_TIMESTAMP,
            engine.update(measurement(latitude = 52.0, longitude = 0.0, uncertainty = 5.0, timestampSeconds = 0))
                .rejectionReason
        )
        assertNull(engine.estimate(seconds(1)))
    }

    @Test
    fun duplicateAndOlderTimestampsAreRejected() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 10))

        val older = engine.update(measurement(52.0, 0.0, 5.0, 9))
        assertEquals(PositionFusionRejectionReason.OUT_OF_ORDER_TIMESTAMP, older.rejectionReason)
        val duplicate = engine.update(measurement(52.0, 0.0, 5.0, 10))
        assertEquals(PositionFusionRejectionReason.OUT_OF_ORDER_TIMESTAMP, duplicate.rejectionReason)
    }

    @Test
    fun predictionExpiresAndFutureRequestsAreNeverReturned() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 10))

        assertNotNull(engine.estimate(seconds(11)))
        assertNull(engine.estimate(seconds(13)))
        assertNull(engine.estimate(seconds(9)))
        assertNull(engine.estimate(0))
    }

    @Test
    fun longMeasurementGapStartsANewSegmentInsteadOfExtrapolatingOldVelocity() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 1))
        engine.update(
            measurement(52.0, longitudeAfterEastwardTravel(0.0, 52.0, 8.0), 5.0, 2)
        )

        val next = engine.update(measurement(52.1, 5.1, 7.0, 20, PositionMeasurementSource.RADIO))
        assertEquals(PositionFusionUpdateStatus.REINITIALIZED_AFTER_GAP, next.status)
        assertNotNull(next.estimate)
        assertEquals(0.0, next.estimate!!.speedMetersPerSecond, 0.000001)
        assertEquals(setOf(PositionMeasurementSource.RADIO), next.estimate!!.sourcesUsed)
        assertEquals(1, next.estimate!!.acceptedMeasurementCount)
    }

    @Test
    fun longitudeWrapAcrossAntimeridianIsHandledAsShortDistance() {
        val engine = PositionFusionEngine()
        engine.update(measurement(0.0, 179.9999, 5.0, 1))
        val acrossAntimeridian = engine.update(measurement(0.0, -179.9999, 5.0, 2))

        assertEquals(PositionFusionUpdateStatus.UPDATED, acrossAntimeridian.status)
        assertNotNull(acrossAntimeridian.estimate)
        assertTrue(acrossAntimeridian.estimate!!.longitude in -180.0..180.0)
        assertTrue(acrossAntimeridian.estimate!!.speedMetersPerSecond > 0.0)
    }

    @Test
    fun resetClearsAllFusionState() {
        val engine = PositionFusionEngine()
        engine.update(measurement(52.0, 0.0, 5.0, 1))
        engine.reset()
        assertNull(engine.estimate(seconds(1)))
        val next = engine.update(measurement(40.0, 30.0, 10.0, 2, PositionMeasurementSource.RADIO))
        assertEquals(PositionFusionUpdateStatus.INITIALIZED, next.status)
        assertEquals(setOf(PositionMeasurementSource.RADIO), next.estimate!!.sourcesUsed)
    }

    @Test
    fun sensorConfirmedStationaryStateSuppressesGpsCoordinateJitter() {
        val engine = PositionFusionEngine()
        val offsets = listOf(0.0, 3.0, -2.0, 4.0, -3.0, 2.0)
        var stationaryAnchorLongitude: Double? = null

        offsets.forEachIndexed { index, offsetMeters ->
            val longitude = longitudeAfterEastwardTravel(0.0, 52.0, offsetMeters)
            val result = engine.update(
                measurement(52.0, longitude, 4.0, (index + 1).toLong()).copy(
                    // A spoofed GNSS speed must not override the sensor decision.
                    initialSpeedMetersPerSecond = 25.0,
                    initialBearingDegrees = 90.0
                ),
                PositionMotionState.STATIONARY
            )
            assertTrue(result.status != PositionFusionUpdateStatus.REJECTED)
            if (index == 2) stationaryAnchorLongitude = result.estimate!!.longitude
        }

        val estimate = engine.estimate(seconds(6))
        assertNotNull(estimate)
        assertEquals(stationaryAnchorLongitude!!, estimate!!.longitude, 0.000000001)
        assertEquals(0.0, estimate.speedMetersPerSecond, 0.000001)
    }

    @Test
    fun sensorMovementReleasesAnchorEvenWhenGnssReportsZeroSpeed() {
        val engine = PositionFusionEngine()
        for (second in 1L..3L) {
            val result = engine.update(
                measurement(52.0, 0.0, 4.0, second).copy(initialSpeedMetersPerSecond = 0.0),
                PositionMotionState.STATIONARY
            )
            assertTrue(result.status != PositionFusionUpdateStatus.REJECTED)
        }
        val stationary = engine.estimate(seconds(3))!!
        val movedLongitude = longitudeAfterEastwardTravel(0.0, 52.0, 20.0)

        val moving = engine.update(
            measurement(52.0, movedLongitude, 4.0, 4).copy(initialSpeedMetersPerSecond = 0.0),
            PositionMotionState.MOVING
        )

        assertEquals(PositionFusionUpdateStatus.UPDATED, moving.status)
        assertNotNull(moving.estimate)
        assertTrue(moving.estimate!!.longitude > stationary.longitude)
    }

    @Test
    fun unknownOrUnavailableSensorsNeverCreateStationaryAnchor() {
        val engine = PositionFusionEngine()
        for (second in 1L..6L) {
            val longitude = longitudeAfterEastwardTravel(0.0, 52.0, (second % 2L) * 3.0)
            engine.update(measurement(52.0, longitude, 4.0, second), PositionMotionState.UNKNOWN)
        }
        val estimate = engine.estimate(seconds(6))
        assertNotNull(estimate)
        assertTrue(estimate!!.speedMetersPerSecond >= 0.0)
    }

    private fun measurement(
        latitude: Double,
        longitude: Double,
        uncertainty: Double,
        timestampSeconds: Long,
        source: PositionMeasurementSource = PositionMeasurementSource.GNSS
    ) = PositionMeasurement(
        source = source,
        latitude = latitude,
        longitude = longitude,
        horizontalUncertaintyMeters = uncertainty,
        elapsedRealtimeNanos = seconds(timestampSeconds)
    )

    private fun longitudeAfterEastwardTravel(longitude: Double, latitude: Double, distanceMeters: Double): Double {
        val scale = 6_371_000.0 * cos(latitude * PI / 180.0)
        return longitude + Math.toDegrees(distanceMeters / scale)
    }

    private fun seconds(value: Long) = value * 1_000_000_000L
}
