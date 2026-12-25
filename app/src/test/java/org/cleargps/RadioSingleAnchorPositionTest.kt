package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioSingleAnchorPositionTest {
    @Test
    fun oneKnownRadioAnchorCanProduceConservativePositionEstimate() {
        val now = 1_000_000L
        val signal = RadioSignal(type = "wifi", identifier = "aa:bb:cc:dd:ee:ff", rssi = -42)
        val point = RadioPointRecord(
            id = 1L,
            type = "wifi",
            identifier = signal.identifier,
            label = "",
            ssid = "",
            notes = "",
            latitude = 60.1699,
            longitude = 24.9384,
            accuracyMeters = 35.0,
            rssi = -42,
            peakRssi = -42,
            frequency = 2412,
            firstSeen = now - 1_000L,
            lastSeen = now - 1_000L,
            sightings = 4,
            positionSource = "manual-edit"
        )

        val estimate = estimateRadioAnchorPosition(listOf(signal to point), now)

        assertNotNull("A single trusted, fresh anchor should still be attempted", estimate)
        assertEquals(60.1699, estimate!!.latitude, 0.000001)
        assertEquals(24.9384, estimate.longitude, 0.000001)
        assertEquals(1, estimate.matchedCount)
        assertTrue("Single-anchor uncertainty must remain conservative", estimate.accuracyMeters >= 300.0)
        assertEquals(setOf("wifi"), estimate.matchedRadioTypes)
    }
}
