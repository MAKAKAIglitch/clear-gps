package org.cleargps

import android.content.Context
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RadioScanEvidenceTest {
    private lateinit var context: Context
    private lateinit var database: LocalRadioDatabase

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        context.deleteDatabase(DB_NAME)
        database = LocalRadioDatabase(context)
    }

    @After
    fun tearDown() {
        if (::database.isInitialized) database.close()
        if (::context.isInitialized) context.deleteDatabase(DB_NAME)
    }

    @Test
    fun pointEvidenceRestoresProvidersAndSignalsFromCoordinateScan() {
        val estimate = RadioEstimate(
            latitude = 52.0,
            longitude = 4.0,
            accuracyMeters = 18.0,
            updatedAt = System.currentTimeMillis(),
            fingerprint = "radio-fusion:test",
            fallbackUsed = true,
            matchedCount = 2,
            matchedRadioTypes = setOf("wifi", "cell"),
            contributingSources = setOf("local", "beacondb"),
            sourceConflictDetected = true,
            ambiguousFingerprint = true
        )
        val signals = listOf(
            RadioSignal("wifi", "aa:bb:cc:dd:ee:01", -48, 2412, "Test Wi-Fi"),
            RadioSignal("cell", "lte:250:1:123:456789", -91)
        )

        database.recordScan(
            signals = signals,
            reference = RadioReference(52.0001, 4.0001, 12.0, "trusted-gps"),
            estimate = estimate,
            mode = "auto",
            wifiCount = 1,
            cellCount = 1,
            bleCount = 0,
            shouldRecord = true
        )

        val point = database.findPoint("wifi", "aa:bb:cc:dd:ee:01")
        assertNotNull(point)
        val evidence = database.getRadioScanEvidence(point!!.positionObservedAt)
        assertNotNull(evidence)
        evidence!!
        assertEquals("trusted-gps", evidence.referenceSource)
        assertEquals(setOf("local", "beacondb"), evidence.contributingSources)
        assertEquals(setOf("wifi", "cell"), evidence.matchedRadioTypes)
        assertEquals(2, evidence.matchedCount)
        assertEquals(18.0, evidence.estimateAccuracyMeters!!, 0.001)
        assertEquals(12.0, evidence.referenceAccuracyMeters!!, 0.001)
        assertTrue(evidence.fallbackUsed)
        assertTrue(evidence.sourceConflictDetected)
        assertTrue(evidence.ambiguousFingerprint)
        assertEquals(2, evidence.signals.size)
        assertEquals(setOf("wifi", "cell"), evidence.signals.map { it.type }.toSet())
        assertNull(database.getRadioScanEvidence(null))
    }

    companion object {
        private const val DB_NAME = "clear_gps_radio.sqlite"
    }
}
