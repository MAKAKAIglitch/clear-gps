package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Test

class RadioSourceTrustPolicyTest {
    @Test fun trustWeightIsBoundedAndNonFiniteValuesAreRejectedConservatively() {
        assertEquals(0.0, RadioSourceTrustPolicy.normalizeWeight(-1.0), 0.0)
        assertEquals(0.25, RadioSourceTrustPolicy.normalizeWeight(0.25), 0.0)
        assertEquals(1.0, RadioSourceTrustPolicy.normalizeWeight(2.0), 0.0)
        assertEquals(0.0, RadioSourceTrustPolicy.normalizeWeight(Double.NaN), 0.0)
        assertEquals(0.0, RadioSourceTrustPolicy.normalizeWeight(Double.POSITIVE_INFINITY), 0.0)
    }

    @Test fun lowerTrustReducesInfluenceByIncreasingEffectiveAccuracy() {
        assertEquals(100.0, RadioSourceTrustPolicy.effectiveAccuracy(100.0, 1.0), 0.0)
        assertEquals(200.0, RadioSourceTrustPolicy.effectiveAccuracy(100.0, 0.5), 0.0)
        assertEquals(10_000.0, RadioSourceTrustPolicy.effectiveAccuracy(100.0, 0.01), 0.0)
        assertEquals(1_000_000.0, RadioSourceTrustPolicy.effectiveAccuracy(100_000.0, 0.01), 0.0)
    }

    @Test fun cellOnlyLocalFingerprintIsClassifiedAsConservativeCellSource() {
        assertEquals(
            "local-cell-fingerprint" to RadioSourceTrustPolicy.CELL_ONLY_LOCAL_FINGERPRINT_WEIGHT,
            RadioSourceTrustPolicy.classifyLocalFingerprint(setOf("cell"))
        )
        assertEquals(
            "local" to 1.0,
            RadioSourceTrustPolicy.classifyLocalFingerprint(setOf("wifi", "ble"))
        )
        assertEquals(
            "local" to 1.0,
            RadioSourceTrustPolicy.classifyLocalFingerprint(setOf("cell", "wifi"))
        )
    }

    @Test fun cellOnlyBeaconDbResultDoesNotReceiveMixedRadioTrust() {
        assertEquals(
            RadioSourceTrustPolicy.CELL_ONLY_BEACONDB_WEIGHT,
            RadioSourceTrustPolicy.beaconDbTrustWeight(setOf("cell")),
            0.0
        )
        assertEquals(
            RadioSourceTrustPolicy.BEACONDB_MIXED_RADIO_WEIGHT,
            RadioSourceTrustPolicy.beaconDbTrustWeight(setOf("cell", "wifi")),
            0.0
        )
        assertEquals(
            RadioSourceTrustPolicy.BEACONDB_MIXED_RADIO_WEIGHT,
            RadioSourceTrustPolicy.beaconDbTrustWeight(emptySet()),
            0.0
        )
    }
}
