package org.cleargps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeaconDbCorrectionPolicyTest {
    private fun estimate(latitude: Double, longitude: Double, accuracy: Double) = RadioEstimate(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracy,
        updatedAt = 1_000L,
        fingerprint = "test",
        matchedCount = 3,
        matchedRadioTypes = setOf("wifi"),
        matchedRadioIdentifiers = setOf("wifi:test"),
        contributingSources = setOf("test")
    )

    @Test fun usesBeaconDbWhenThereIsNoLocalEstimate() {
        assertTrue(BeaconDbCorrectionPolicy.shouldUse(null, estimate(10.0, 10.0, 100.0)))
    }

    @Test fun usesMateriallyBetterAndSpatiallyCompatibleEstimate() {
        assertTrue(BeaconDbCorrectionPolicy.shouldUse(
            estimate(10.0, 10.0, 1_000.0), estimate(10.0005, 10.0005, 300.0)
        ))
    }

    @Test fun rejectsWorseEstimate() {
        assertFalse(BeaconDbCorrectionPolicy.shouldUse(
            estimate(10.0, 10.0, 300.0), estimate(10.0001, 10.0001, 500.0)
        ))
    }

    @Test fun rejectsSpatiallyInconsistentEstimate() {
        assertFalse(BeaconDbCorrectionPolicy.shouldUse(
            estimate(10.0, 10.0, 300.0), estimate(10.1, 10.1, 50.0)
        ))
    }
}
