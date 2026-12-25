package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class WifiRttPositionEstimatorTest {
    @Test
    fun threeNonCollinearLocatedRespondersEstimateReceiverPosition() {
        val anchors = listOf(
            WifiRttAnchor("00:00:00:00:00:01", 60.0000, 24.0000, 68.0, 1.0, 1.0, false),
            WifiRttAnchor("00:00:00:00:00:02", 60.0000, 24.0020, 69.0, 1.0, 1.0, false),
            WifiRttAnchor("00:00:00:00:00:03", 60.0010, 24.0010, 71.0, 1.0, 1.0, false)
        )
        val estimate = WifiRttPositionEstimator.estimate(anchors, nowMillis = 1234L)
        assertNotNull(estimate)
        assertEquals(60.00036, estimate!!.latitude, 0.00015)
        assertEquals(24.00099, estimate.longitude, 0.00015)
        assertEquals(3, estimate.matchedCount)
        assertEquals(setOf("wifi-rtt-lci"), estimate.contributingSources)
    }

    @Test
    fun oneOrTwoLocatedRespondersDoNotProduceAnAmbiguousPointFix() {
        val anchors = listOf(
            WifiRttAnchor("00:00:00:00:00:01", 60.0, 24.0, 30.0, 1.0, 1.0, false),
            WifiRttAnchor("00:00:00:00:00:02", 60.0, 24.001, 30.0, 1.0, 1.0, false)
        )
        assertNull(WifiRttPositionEstimator.estimate(anchors))
    }

    @Test
    fun collinearRespondersDoNotProduceAnUnstableFix() {
        val anchors = listOf(
            WifiRttAnchor("00:00:00:00:00:01", 60.0, 24.000, 30.0, 1.0, 1.0, false),
            WifiRttAnchor("00:00:00:00:00:02", 60.0, 24.001, 30.0, 1.0, 1.0, false),
            WifiRttAnchor("00:00:00:00:00:03", 60.0, 24.002, 30.0, 1.0, 1.0, false)
        )
        assertNull(WifiRttPositionEstimator.estimate(anchors))
    }
}
