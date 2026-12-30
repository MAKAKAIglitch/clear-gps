package org.cleargps

import org.junit.Assert.assertTrue
import org.junit.Test

class RadioDatabaseMemoryControllerTest {
    @Test fun databaseWorkBudgetHasOneGiBHardCeiling() {
        assertTrue(RadioDatabaseMemoryController.MAX_DATABASE_WORK_BUDGET_BYTES <= 1024L * 1024L * 1024L)
    }

    @Test fun formatBytesUsesReadableUnits() {
        assertTrue(RadioDatabaseMemoryController.formatBytes(64L * 1024L * 1024L).contains("64"))
        assertTrue(RadioDatabaseMemoryController.formatBytes(2L * 1024L * 1024L * 1024L).contains("2.0"))
    }
}
