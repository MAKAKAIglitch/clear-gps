package org.cleargps

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

class BleBeaconCentroidProfileTest {
    private val originLatitude = 52.0
    private val originLongitude = 13.0
    private val referenceRssi = -59
    private val pathLossExponent = 2.2

    @Test
    fun calibratedSquareLayoutFindsReceiverNearGroundTruth() {
        val expectedX = 4.0
        val expectedY = 3.0
        val anchors = listOf(
            anchor("a", 0.0, 0.0, expectedX, expectedY),
            anchor("b", 10.0, 0.0, expectedX, expectedY),
            anchor("c", 0.0, 10.0, expectedX, expectedY),
            anchor("d", 10.0, 10.0, expectedX, expectedY)
        )

        val estimate = BleBeaconCentroidProfile.estimate(anchors)

        assertNotNull(estimate)
        val actual = estimate!!
        val error = distanceMeters(
            expectedX, expectedY,
            (actual.longitude - originLongitude) * 111_320.0 * kotlin.math.cos(Math.toRadians(originLatitude)),
            (actual.latitude - originLatitude) * 111_320.0
        )
        assertTrue("position error was $error m", error < 4.0)
        assertTrue(actual.anchorCount >= 3)
        assertTrue(actual.accuracyMeters >= 2.5)
        assertTrue(actual.accuracyMeters <= 50.0)
    }

    @Test
    fun nearlyCollinearBeaconGeometryIsRejected() {
        val anchors = listOf(
            anchor("a", 0.0, 0.0, 5.0, 4.0),
            anchor("b", 10.0, 0.0, 5.0, 4.0),
            anchor("c", 20.0, 0.0, 5.0, 4.0),
            anchor("d", 30.0, 0.0, 5.0, 4.0)
        )

        assertNull(BleBeaconCentroidProfile.estimate(anchors))
    }

    @Test
    fun fewerThanThreeCalibratedAnchorsCannotProduceTwoDimensionalFix() {
        val anchors = listOf(
            anchor("a", 0.0, 0.0, 4.0, 3.0),
            anchor("b", 10.0, 0.0, 4.0, 3.0)
        )

        assertNull(BleBeaconCentroidProfile.estimate(anchors))
    }

    @Test
    fun weakDistantOutlierDoesNotPullTheCenterTowardIt() {
        val expectedX = 4.0
        val expectedY = 3.0
        val anchors = listOf(
            anchor("a", 0.0, 0.0, expectedX, expectedY),
            anchor("b", 10.0, 0.0, expectedX, expectedY),
            anchor("c", 0.0, 10.0, expectedX, expectedY),
            anchor("d", 10.0, 10.0, expectedX, expectedY),
            anchor("e", 5.0, 12.0, expectedX, expectedY).copy(rssiDbm = -88)
        )

        val estimate = BleBeaconCentroidProfile.estimate(anchors)

        assertNotNull(estimate)
        val actual = estimate!!
        val x = (actual.longitude - originLongitude) * 111_320.0 * kotlin.math.cos(Math.toRadians(originLatitude))
        val y = (actual.latitude - originLatitude) * 111_320.0
        val error = distanceMeters(expectedX, expectedY, x, y)
        assertTrue("outlier shifted solution by $error m", error < 5.0)
    }

    private fun anchor(
        id: String,
        xMeters: Double,
        yMeters: Double,
        targetX: Double,
        targetY: Double
    ): BleBeaconCentroidProfile.Anchor {
        val distance = distanceMeters(xMeters, yMeters, targetX, targetY)
        val rssi = (referenceRssi - 10.0 * pathLossExponent * log10(distance)).roundToInt()
        return BleBeaconCentroidProfile.Anchor(
            identifier = id,
            latitude = originLatitude + yMeters / 111_320.0,
            longitude = originLongitude + xMeters /
                (111_320.0 * kotlin.math.cos(Math.toRadians(originLatitude))),
            rssiDbm = rssi,
            referenceRssiAtOneMeterDbm = referenceRssi,
            rssiMadDb = 1.5,
            sampleCount = 10,
            coordinateAccuracyMeters = 0.5,
            pathLossExponent = pathLossExponent
        )
    }

    private fun distanceMeters(x1: Double, y1: Double, x2: Double, y2: Double): Double =
        sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
}
