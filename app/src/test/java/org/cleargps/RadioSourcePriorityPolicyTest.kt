package org.cleargps

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioSourcePriorityPolicyTest {
    @Test
    fun unknownWifiOrBleSignalsDoNotBlockCellFallback() {
        assertTrue(RadioSourcePriorityPolicy.shouldUseCellFallback(false))
    }

    @Test
    fun aUsableWifiBleDatabaseEstimatePreventsCellFallback() {
        assertFalse(RadioSourcePriorityPolicy.shouldUseCellFallback(true))
    }

    @Test
    fun cellCatalogueIsSkippedWhenPreferredWifiBleEstimateExists() {
        assertFalse(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = true,
                preferredBeaconDbEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellCatalogueIsSkippedWhenBeaconDbHasPreferredRadioData() {
        assertFalse(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredBeaconDbEstimateAvailable = true,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellCatalogueIsSkippedWhenPrimaryEstimateAlreadyUsesCells() {
        assertFalse(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredBeaconDbEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = true
            )
        )
    }

    @Test
    fun cellCatalogueIsUsedWhenNoPreferredDatabaseMatchExists() {
        assertTrue(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredBeaconDbEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellOnlyBeaconDbIsIgnoredWhenLocalWifiBleEstimateExists() {
        assertFalse(RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(true))
        assertTrue(RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(false))
    }
}
