package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CellIntelligenceMemoryModeTest {
    @Test
    fun allThreeModesHaveIncreasingBudgetsAndDifferentWarmupDepths() {
        val modes = CellIntelligenceMemoryMode.values()
        assertEquals(3, modes.size)
        assertTrue(modes[0].targetBudgetBytes < modes[1].targetBudgetBytes)
        assertTrue(modes[1].targetBudgetBytes < modes[2].targetBudgetBytes)
        assertTrue(modes[0].siteLimit < modes[1].siteLimit)
        assertTrue(modes[1].siteLimit < modes[2].siteLimit)
    }

    @Test
    fun effectiveBudgetNeverExceeds256MiBOrQuarterOfHeapClass() {
        val mode = CellIntelligenceMemoryMode.FULL_WARMUP
        assertTrue(
            CellIntelligenceMemoryMode.effectiveBudgetBytes(mode, 512) <=
                CellIntelligenceMemoryMode.HARD_MAX_BUDGET_BYTES
        )
        assertEquals(
            64L * 1024L * 1024L,
            CellIntelligenceMemoryMode.effectiveBudgetBytes(mode, 256)
        )
    }

    @Test
    fun unknownPreferenceFallsBackToBalancedCellMode() {
        assertEquals(
            CellIntelligenceMemoryMode.CELL_INTELLIGENCE,
            CellIntelligenceMemoryMode.fromKey("not-a-mode")
        )
    }
}
