package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BleBeaconProximityProfileTest {
    private fun anchor(
        id: String = "ibeacon:test:1:1",
        latitude: Double = 51.5,
        longitude: Double = -0.1,
        rssi: Int = -65,
        mad: Double = 1.0,
        samples: Int = 10
    ) = BleBeaconCentroidProfile.Anchor(
        identifier = id,
        latitude = latitude,
        longitude = longitude,
        rssiDbm = rssi,
        referenceRssiAtOneMeterDbm = -59,
        rssiMadDb = mad,
        sampleCount = samples,
        coordinateAccuracyMeters = 1.0
    )

    @Test
    fun singleBeaconProducesConservativeRangeNotAbsoluteFix() {
        val range = BleBeaconProximityProfile.estimate(listOf(anchor())).single()
        assertTrue(range.distanceMeters > 1.0)
        assertTrue(range.minimumDistanceMeters < range.distanceMeters)
        assertTrue(range.maximumDistanceMeters > range.distanceMeters)
    }

    @Test
    fun twoBeaconsRemainTwoIndependentProximityConstraints() {
        val ranges = BleBeaconProximityProfile.estimate(
            listOf(anchor(), anchor(id = "ibeacon:test:1:2", longitude = -0.099))
        )
        assertEquals(2, ranges.size)
    }

    @Test
    fun insufficientSamplesAndInvalidRssiAreRejected() {
        assertTrue(BleBeaconProximityProfile.estimate(listOf(anchor(samples = 2))).isEmpty())
        assertTrue(BleBeaconProximityProfile.estimate(listOf(anchor(rssi = -10))).isEmpty())
    }

    @Test
    fun candidateMustFitTheMeasuredBeaconAnnulus() {
        val range = BleBeaconProximityProfile.estimate(listOf(anchor())).single()
        val insideDistance = (range.minimumDistanceMeters + range.maximumDistanceMeters) / 2.0
        val latitude = 51.5 + insideDistance / 111_320.0
        assertTrue(BleBeaconProximityProfile.supportsCandidate(listOf(range), latitude, -0.1))
        assertFalse(BleBeaconProximityProfile.supportsCandidate(listOf(range), 51.51, -0.1))
    }
}
