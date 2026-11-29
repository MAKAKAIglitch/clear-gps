package org.cleargps.cell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CellTechnologyCentroidProfilesTest {
    private val baseLatitude = 52.0
    private val baseLongitude = 5.0

    @Test
    fun eachGenerationProducesAnIndependentEstimateWithItsOwnSignalMetrics() {
        val gsm = GsmCellCentroidProfile.estimate(
            listOf(
                gsmAnchor(1, 0.0, 0.0, -58, 12),
                gsmAnchor(2, 1_000.0, 0.0, -67, 18)
            )
        )
        val wcdma = WcdmaCellCentroidProfile.estimate(
            listOf(
                wcdmaAnchor(11, 0.0, 100_000.0, -72, -8),
                wcdmaAnchor(12, 1_000.0, 100_000.0, -82, -13)
            )
        )
        val lte = LteCellCentroidProfile.estimate(
            listOf(
                lteAnchor(21, 0.0, 200_000.0, -88, -9, 14, 640),
                lteAnchor(22, 1_000.0, 200_000.0, -96, -13, 4, 700)
            )
        )
        val nr = NrCellCentroidProfile.estimate(
            listOf(
                nrAnchor(31, 0.0, 300_000.0, -91, -12, 18, 3846),
                nrAnchor(32, 1_000.0, 300_000.0, -101, -17, 7, 1200)
            )
        )

        assertNotNull(gsm)
        assertNotNull(wcdma)
        assertNotNull(lte)
        assertNotNull(nr)
        assertEquals(GsmCellCentroidProfile.PROFILE_ID, gsm!!.profileId)
        assertEquals(WcdmaCellCentroidProfile.PROFILE_ID, wcdma!!.profileId)
        assertEquals(LteCellCentroidProfile.PROFILE_ID, lte!!.profileId)
        assertEquals(NrCellCentroidProfile.PROFILE_ID, nr!!.profileId)
        assertEquals(CellTechnology.GSM, gsm.technology)
        assertEquals(CellTechnology.WCDMA, wcdma.technology)
        assertEquals(CellTechnology.LTE, lte.technology)
        assertEquals(CellTechnology.NR, nr.technology)
        assertTrue(gsm.latitude < wcdma.latitude)
        assertTrue(wcdma.latitude < lte.latitude)
        assertTrue(lte.latitude < nr.latitude)
        listOf(gsm, wcdma, lte, nr).forEach {
            assertEquals(2, it.anchorCount)
            assertTrue(it.accuracyMeters >= 5_000.0)
            assertTrue(it.matchedIdentityKeys.all { key ->
                key.startsWith(it.technology.token + ":")
            })
        }
    }

    @Test
    fun everyProfileRejectsIdentitiesFromOtherRadioAccessTechnologies() {
        assertNull(
            GsmCellCentroidProfile.estimate(
                listOf(gsmAnchor(1, 0.0, 0.0, -60).copy(identity = identity(CellTechnology.WCDMA, 1)))
            )
        )
        assertNull(
            WcdmaCellCentroidProfile.estimate(
                listOf(wcdmaAnchor(1, 0.0, 0.0, -70, -8).copy(identity = identity(CellTechnology.LTE, 1)))
            )
        )
        assertNull(
            LteCellCentroidProfile.estimate(
                listOf(lteAnchor(1, 0.0, 0.0, -90).copy(identity = identity(CellTechnology.NR, 1)))
            )
        )
        assertNull(
            NrCellCentroidProfile.estimate(
                listOf(nrAnchor(1, 0.0, 0.0, -90).copy(identity = identity(CellTechnology.GSM, 1)))
            )
        )
    }

    @Test
    fun gsmProfileRejectsSpatialOutlierAndDoesNotBlendItIntoCentre() {
        val estimate = GsmCellCentroidProfile.estimate(
            listOf(
                gsmAnchor(1, 0.0, 0.0, -55),
                gsmAnchor(2, 1_000.0, 0.0, -60),
                gsmAnchor(3, 0.0, 1_000.0, -65),
                gsmAnchor(4, 150_000.0, 150_000.0, -58)
            )
        )

        assertNotNull(estimate)
        assertEquals(3, estimate!!.anchorCount)
        assertTrue(estimate.matchedIdentityKeys.none { it.endsWith(":4:4:known") })
    }

    @Test
    fun aSingleMappedTowerRemainsAConservativeFallbackAnchor() {
        val estimate = LteCellCentroidProfile.estimate(
            listOf(lteAnchor(1, 0.0, 0.0, -90))
        )

        assertNotNull(estimate)
        assertEquals(1, estimate!!.anchorCount)
        assertTrue(estimate.accuracyMeters >= 5_000.0)
    }


    @Test
    fun denseSpatialClusterDoesNotWinOnlyBecauseItContainsMoreSites() {
        val anchors = (1..10).map { index ->
            gsmAnchor(index.toLong(), index * 60.0, 0.0, -80)
        } + gsmAnchor(11L, 6_000.0, 0.0, -80)

        val estimate = GsmCellCentroidProfile.estimate(anchors)

        assertNotNull(estimate)
        val xMeters = (estimate!!.longitude - baseLongitude) *
            111_320.0 * kotlin.math.cos(Math.toRadians(baseLatitude))
        assertTrue("Two equally strong spatial groups should have comparable votes: $xMeters",
            xMeters in 2_500.0..3_500.0)
        assertEquals(11, estimate.anchorCount)
    }

    @Test
    fun strongestRssiSpatialGroupPullsCentreDespiteHavingFewerSites() {
        val anchors = (1..10).map { index ->
            gsmAnchor(index.toLong(), index * 60.0, 0.0, -105)
        } + gsmAnchor(11L, 6_000.0, 0.0, -55)

        val estimate = GsmCellCentroidProfile.estimate(anchors)

        assertNotNull(estimate)
        val xMeters = (estimate!!.longitude - baseLongitude) *
            111_320.0 * kotlin.math.cos(Math.toRadians(baseLatitude))
        assertTrue("The stronger-signal area should dominate the centre: $xMeters",
            xMeters > 4_000.0)
        assertEquals(11, estimate.anchorCount)
    }

    @Test
    fun invalidPrimarySignalMeasurementsAreNotUsed() {
        assertNull(
            WcdmaCellCentroidProfile.estimate(
                listOf(wcdmaAnchor(1, 0.0, 0.0, -150, -8))
            )
        )
        assertNull(
            LteCellCentroidProfile.estimate(
                listOf(lteAnchor(1, 0.0, 0.0, -20))
            )
        )
        assertNull(
            NrCellCentroidProfile.estimate(
                listOf(nrAnchor(1, 0.0, 0.0, -20))
            )
        )
        assertNull(
            GsmCellCentroidProfile.estimate(
                listOf(gsmAnchor(1, 0.0, 0.0, -20))
            )
        )
    }

    @Test
    fun invalidOptionalMetricsDoNotDiscardAValidPrimaryMeasurement() {
        assertNotNull(
            GsmCellCentroidProfile.estimate(
                listOf(gsmAnchor(1, 0.0, 0.0, -60).copy(timingAdvanceSymbols = 220))
            )
        )
        assertNotNull(
            WcdmaCellCentroidProfile.estimate(
                listOf(wcdmaAnchor(1, 0.0, 0.0, -80, -25))
            )
        )
        assertNotNull(
            LteCellCentroidProfile.estimate(
                listOf(lteAnchor(1, 0.0, 0.0, -90)
                    .copy(rsrqDb = -100, sinrDb = 100, timingAdvanceCommandIndex = 1_283))
            )
        )
        assertNotNull(
            NrCellCentroidProfile.estimate(
                listOf(nrAnchor(1, 0.0, 0.0, -90)
                    .copy(ssRsrqDb = 50, ssSinrDb = 100, timingAdvanceCommandIndex = 3_847))
            )
        )
    }

    private fun identity(technology: CellTechnology, id: Long) = CellIdentity(
        technology = technology,
        mcc = "001",
        mnc = "01",
        areaCode = id,
        cellId = id,
        mncLengthKnown = true
    )

    private fun coordinates(xMeters: Double, yMeters: Double): Pair<Double, Double> =
        (baseLatitude + yMeters / 111_320.0) to
            (baseLongitude + xMeters / (111_320.0 *
                kotlin.math.cos(Math.toRadians(baseLatitude))))

    private fun gsmAnchor(
        id: Long, x: Double, y: Double, rssi: Int, ta: Int? = null
    ): GsmCellCentroidProfile.Anchor {
        val (latitude, longitude) = coordinates(x, y)
        return GsmCellCentroidProfile.Anchor(
            identity(CellTechnology.GSM, id), id, latitude, longitude,
            100.0, 0.9, false, rssi, ta
        )
    }

    private fun wcdmaAnchor(
        id: Long, x: Double, y: Double, rscp: Int, ecNo: Int?
    ): WcdmaCellCentroidProfile.Anchor {
        val (latitude, longitude) = coordinates(x, y)
        return WcdmaCellCentroidProfile.Anchor(
            identity(CellTechnology.WCDMA, id), id, latitude, longitude,
            100.0, 0.9, false, rscp, ecNo
        )
    }

    private fun lteAnchor(
        id: Long, x: Double, y: Double, rsrp: Int, rsrq: Int? = null,
        sinr: Int? = null, ta: Int? = null
    ): LteCellCentroidProfile.Anchor {
        val (latitude, longitude) = coordinates(x, y)
        return LteCellCentroidProfile.Anchor(
            identity(CellTechnology.LTE, id), id, latitude, longitude,
            100.0, 0.9, false, rsrp, rsrq, sinr, ta
        )
    }

    private fun nrAnchor(
        id: Long, x: Double, y: Double, rsrp: Int, rsrq: Int? = null,
        sinr: Int? = null, ta: Int? = null
    ): NrCellCentroidProfile.Anchor {
        val (latitude, longitude) = coordinates(x, y)
        return NrCellCentroidProfile.Anchor(
            identity(CellTechnology.NR, id), id, latitude, longitude,
            100.0, 0.9, false, rsrp, rsrq, sinr, ta
        )
    }
}
