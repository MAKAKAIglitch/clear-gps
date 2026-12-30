package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CellEnvironmentIdentityPolicyTest {
    @Test
    fun infersOperatorOnlyWhenRegisteredCellsAgree() {
        assertEquals(
            "250:02",
            CellEnvironmentIdentityPolicy.inferUniqueRegisteredPlmn(
                listOf("250" to "02", "250" to "02")
            )
        )
        assertNull(
            CellEnvironmentIdentityPolicy.inferUniqueRegisteredPlmn(
                listOf("250" to "02", "250" to "11")
            )
        )
        assertNull(CellEnvironmentIdentityPolicy.inferUniqueRegisteredPlmn(emptyList()))
    }

    @Test
    fun fillsOnlyUnknownOperatorOnPartialEnvironmentSignature() {
        assertEquals(
            "env:lte:250:02:channel:6300:pci:50",
            CellEnvironmentIdentityPolicy.resolveUnknownOperator(
                "env:lte:operator-unknown:channel:6300:pci:50", "250:02"
            )
        )
        assertEquals(
            "lte:250:02:36820:176364575",
            CellEnvironmentIdentityPolicy.resolveUnknownOperator(
                "lte:250:02:36820:176364575", "250:11"
            )
        )
    }

    @Test
    fun weakPartialCellSignalsRemainUsableButHaveLessWeight() {
        val strong = CellEnvironmentIdentityPolicy.rssiReliability(
            "cell", "env:lte:250:02:channel:6300:pci:50", -90
        )
        val weak = CellEnvironmentIdentityPolicy.rssiReliability(
            "cell", "env:lte:250:02:channel:6300:pci:50", -120
        )
        val veryWeak = CellEnvironmentIdentityPolicy.rssiReliability(
            "cell", "env:lte:250:02:channel:6300:pci:50", -131
        )
        assertEquals(1.0, strong, 0.0001)
        assertEquals(0.5, weak, 0.0001)
        assertEquals(0.25, veryWeak, 0.0001)
        assertEquals(
            1.0,
            CellEnvironmentIdentityPolicy.rssiReliability("wifi", "aa:bb:cc:dd:ee:ff", -120),
            0.0001
        )
    }
}
