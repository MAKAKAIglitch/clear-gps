package org.cleargps

import android.content.Context
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BleBeaconCentroidIntegrationTest {
    private lateinit var context: Context
    private lateinit var database: LocalRadioDatabase

    private val testDatabaseName = "ble_centroid_integration_test.sqlite"

    private val originLatitude = 52.0
    private val originLongitude = 13.0
    private val referenceRssi = -59
    private val pathLossExponent = 2.2

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(testDatabaseName)
        database = LocalRadioDatabase(context, databaseName = testDatabaseName)
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
        if (::context.isInitialized) context.deleteDatabase(testDatabaseName)
    }

    @Test
    fun calibratedLiveBleSignalsUseManuallyConfirmedTransmitterCoordinates() {
        val expectedX = 4.0
        val expectedY = 3.0
        val anchors = listOf(
            signal("anchor-a", 0.0, 0.0, expectedX, expectedY),
            signal("anchor-b", 10.0, 0.0, expectedX, expectedY),
            signal("anchor-c", 0.0, 10.0, expectedX, expectedY),
            signal("anchor-d", 10.0, 10.0, expectedX, expectedY)
        )
        anchors.forEach { beacon ->
            assertNotNull(
                database.saveManualRadioGroundTruth(
                    signal = beacon.signal,
                    latitude = beacon.latitude,
                    longitude = beacon.longitude,
                    accuracyMeters = 1.0
                )
            )
        }

        val estimate = database.estimatePosition(
            signals = anchors.map { it.signal },
            useWifi = false,
            useCells = false,
            useBle = true
        )

        assertNotNull(estimate)
        val actual = estimate!!
        assertTrue(actual.contributingSources.contains(BleBeaconCentroidProfile.PROFILE_ID))
        assertTrue(actual.matchedRadioTypes == setOf("ble"))
        assertTrue(actual.matchedCount >= 3)
        val x = (actual.longitude - originLongitude) * 111_320.0 *
            kotlin.math.cos(Math.toRadians(originLatitude))
        val y = (actual.latitude - originLatitude) * 111_320.0
        val error = sqrt((x - expectedX) * (x - expectedX) + (y - expectedY) * (y - expectedY))
        assertTrue("BLE estimate error was $error m", error < 5.0)
    }

    @Test
    fun ordinaryObservationCoordinatesAreNotTreatedAsBeaconGroundTruth() {
        val signals = listOf(
            signal("unconfirmed-a", 0.0, 0.0, 4.0, 3.0),
            signal("unconfirmed-b", 10.0, 0.0, 4.0, 3.0),
            signal("unconfirmed-c", 0.0, 10.0, 4.0, 3.0)
        )
        signals.forEach { beacon ->
            database.saveManualRadioObservation(
                signal = beacon.signal,
                latitude = beacon.latitude,
                longitude = beacon.longitude,
                accuracyMeters = 1.0
            )
        }

        val estimate = database.estimatePosition(
            signals = signals.map { it.signal },
            useWifi = false,
            useCells = false,
            useBle = true
        )

        assertNull("Receiver observations must not be used as BLE transmitter coordinates", estimate)
    }

    private data class TestBeacon(
        val signal: RadioSignal,
        val latitude: Double,
        val longitude: Double
    )

    private fun signal(
        id: String,
        xMeters: Double,
        yMeters: Double,
        targetX: Double,
        targetY: Double
    ): TestBeacon {
        val distance = sqrt(
            (xMeters - targetX) * (xMeters - targetX) +
                (yMeters - targetY) * (yMeters - targetY)
        )
        val rssi = (referenceRssi - 10.0 * pathLossExponent * log10(distance)).roundToInt()
        val latitude = originLatitude + yMeters / 111_320.0
        val longitude = originLongitude + xMeters /
            (111_320.0 * kotlin.math.cos(Math.toRadians(originLatitude)))
        return TestBeacon(
            signal = RadioSignal(
                type = "ble",
                identifier = "ibeacon:$id",
                rssi = rssi,
                bleReferenceRssiAtOneMeterDbm = referenceRssi,
                bleRssiMadDb = 1.5,
                bleRssiSampleCount = 10
            ),
            latitude = latitude,
            longitude = longitude
        )
    }
}
