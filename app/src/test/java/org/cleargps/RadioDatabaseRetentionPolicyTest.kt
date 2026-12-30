package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioDatabaseRetentionPolicyTest {
    @Test fun defaultModeUsesFourHundredFiftyThousandRecords() {
        assertEquals(450_000, RadioDatabaseRetentionPolicy.DEFAULT_LIMIT)
        assertEquals(450_000, RadioDatabaseRetentionPolicy.normalizeLimit(450_000))
        assertEquals(20_000, RadioDatabaseRetentionPolicy.normalizeLimit(20_000))
        assertEquals(450_000, RadioDatabaseRetentionPolicy.normalizeLimit(-2))
        assertFalse(RadioDatabaseRetentionPolicy.isUnlimited(450_000))
    }

    @Test fun unlimitedModeDoesNotPruneExistingOrNewObservations() {
        assertEquals(-1, RadioDatabaseRetentionPolicy.UNLIMITED_LIMIT)
        assertEquals(-1, RadioDatabaseRetentionPolicy.normalizeLimit(-1))
        assertTrue(RadioDatabaseRetentionPolicy.isUnlimited(-1))
        assertEquals(0, RadioDatabaseRetentionPolicy.recordsToDelete(900_000, -1))
        assertEquals(450_000, RadioDatabaseRetentionPolicy.recordsToDelete(900_000, 450_000))
        assertEquals(15_000, RadioDatabaseRetentionPolicy.recordsToDelete(35_000, 20_000))
    }

    @Test fun defaultModePrunesOnlyRowsAboveTheCap() {
        assertEquals(0, RadioDatabaseRetentionPolicy.recordsToDelete(0, 450_000))
        assertEquals(0, RadioDatabaseRetentionPolicy.recordsToDelete(450_000, 450_000))
        assertEquals(1, RadioDatabaseRetentionPolicy.recordsToDelete(450_001, 450_000))
        assertEquals(50_000, RadioDatabaseRetentionPolicy.recordsToDelete(500_000, 450_000))
    }

    @Test fun modesHaveReadableLabels() {
        assertEquals("450 тыс.", RadioDatabaseRetentionPolicy.label(450_000))
        assertEquals("20 тыс.", RadioDatabaseRetentionPolicy.label(20_000))
        assertEquals("Без лимита", RadioDatabaseRetentionPolicy.label(-1))
    }
}
