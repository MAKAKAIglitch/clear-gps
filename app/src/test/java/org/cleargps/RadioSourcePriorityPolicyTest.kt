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
                preferredExternalEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellCatalogueIsSkippedWhenBeaconDbHasPreferredRadioData() {
        assertFalse(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredExternalEstimateAvailable = true,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellCatalogueIsSkippedWhenPrimaryEstimateAlreadyUsesCells() {
        assertFalse(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredExternalEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = true
            )
        )
    }

    @Test
    fun cellCatalogueIsUsedWhenNoPreferredDatabaseMatchExists() {
        assertTrue(
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredWifiBleEstimateAvailable = false,
                preferredExternalEstimateAvailable = false,
                primaryEstimateAlreadyUsesCells = false
            )
        )
    }

    @Test
    fun cellOnlyBeaconDbIsIgnoredWhenLocalWifiBleEstimateExists() {
        assertFalse(RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(true, false))
        assertFalse(RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(false, true))
        assertTrue(RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(false, false))
    }
}
