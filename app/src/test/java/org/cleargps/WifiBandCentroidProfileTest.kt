package org.cleargps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WifiBandCentroidProfileTest {
    private val now = 1_800_000_000_000L
    private val baseLat = 52.0
    private val baseLon = 5.0

    private fun anchor(
        id: String,
        xMeters: Double,
        yMeters: Double,
        frequency: Int,
        rssi: Int = -55,
        source: String = "manual-edit",
        accuracy: Double = 12.0,
        age: Long = 1_000L
    ) = WifiBandCentroidProfile.Anchor(
        identifier = id,
        latitude = baseLat + yMeters / 111_320.0,
        longitude = baseLon + xMeters / (111_320.0 * kotlin.math.cos(Math.toRadians(baseLat))),
        accuracyMeters = accuracy,
        rssiDbm = rssi,
        frequencyMhz = frequency,
        ageMillis = age,
        positionSource = source
    )

    private fun square(frequency: Int, prefix: String, offsetX: Double = 0.0) = listOf(
        anchor("${prefix}a", offsetX, 0.0, frequency),
        anchor("${prefix}b", offsetX + 30.0, 0.0, frequency),
        anchor("${prefix}c", offsetX, 30.0, frequency),
        anchor("${prefix}d", offsetX + 30.0, 30.0, frequency)
    )

    @Test
    fun frequencyRangesMapToTheThreeWifiProfiles() {
        assertEquals(WifiBandCentroidProfile.Band.GHZ_2_4,
            WifiBandCentroidProfile.Band.fromFrequencyMhz(2_412))
        assertEquals(WifiBandCentroidProfile.Band.GHZ_5,
            WifiBandCentroidProfile.Band.fromFrequencyMhz(5_180))
        assertEquals(WifiBandCentroidProfile.Band.GHZ_6,
            WifiBandCentroidProfile.Band.fromFrequencyMhz(5_955))
        assertNull(WifiBandCentroidProfile.Band.fromFrequencyMhz(900))
        assertNull(WifiBandCentroidProfile.Band.fromFrequencyMhz(60_000))
    }

    @Test
    fun eachBandProducesItsOwnIndependentEstimate() {
        val input = square(2_412, "24-") +
            square(5_180, "5-", 1_000.0) +
            square(5_955, "6-", 2_000.0)

        val evaluation = WifiBandCentroidProfile.estimate(input)

        assertEquals(3, evaluation.bandEstimates.size)
        assertEquals(
            setOf(
                WifiBandCentroidProfile.Band.GHZ_2_4,
                WifiBandCentroidProfile.Band.GHZ_5,
                WifiBandCentroidProfile.Band.GHZ_6
            ),
            evaluation.bandEstimates.map { it.band }.toSet()
        )
        evaluation.bandEstimates.forEach { estimate ->
            val prefix = when (estimate.band) {
                WifiBandCentroidProfile.Band.GHZ_2_4 -> "24-"
                WifiBandCentroidProfile.Band.GHZ_5 -> "5-"
                WifiBandCentroidProfile.Band.GHZ_6 -> "6-"
            }
            assertTrue(estimate.matchedIdentifiers.all { it.startsWith(prefix) })
        }
    }

    @Test
    fun macAliasesCountAsOneAnchorAndKeepTheStrongestObservation() {
        val estimate = Wifi24GHzCentroidProfile.estimate(listOf(
            anchor("AA:BB:CC:DD:EE:01", 5_000.0, 5_000.0, 2_412, rssi = -90),
            anchor("aa-bb-cc-dd-ee-01", 0.0, 0.0, 2_412, rssi = -45),
            anchor("AA:BB:CC:DD:EE:02", 30.0, 0.0, 2_412, rssi = -55)
        ))

        assertNotNull(estimate)
        assertEquals(2, estimate!!.anchorCount)
        assertEquals(
            setOf("aa:bb:cc:dd:ee:01", "aa:bb:cc:dd:ee:02"),
            estimate.matchedIdentifiers
        )
        // The stronger alias is selected, not the distant weaker duplicate.
        assertTrue(abs(estimate.longitude - baseLon) < 0.001)
        assertTrue(abs(estimate.latitude - baseLat) < 0.001)
    }

    @Test
    fun namedProfileRejectsOtherBands() {
        val mixed = square(2_412, "24-") + square(5_180, "5-")

        val estimate = Wifi5GHzCentroidProfile.estimate(mixed)

        assertNotNull(estimate)
        assertEquals(WifiBandCentroidProfile.Band.GHZ_5, estimate!!.band)
        assertTrue(estimate.matchedIdentifiers.all { it.startsWith("5-") })
        assertNull(Wifi6GHzCentroidProfile.estimate(mixed))
    }

    @Test
    fun isolatedDistantOutlierIsRejected() {
        val input = square(5_180, "near-") +
            listOf(anchor("far-outlier", 5_000.0, 5_000.0, 5_180, rssi = -95))

        val estimate = Wifi5GHzCentroidProfile.estimate(input)

        assertNotNull(estimate)
        assertEquals(4, estimate!!.anchorCount)
        assertTrue(estimate.matchedIdentifiers.none { it == "far-outlier" })
        assertTrue(abs(estimate.longitude - baseLon) < 0.001)
    }

    @Test
    fun nearbyStrongAnchorsBeatLargerClusterOfVeryWeakDistantAccessPoints() {
        val input = listOf(
            anchor("near-a", 0.0, 0.0, 5_180, rssi = -48),
            anchor("near-b", 25.0, 10.0, 5_180, rssi = -55),
            anchor("far-a", 4_000.0, 4_000.0, 5_180, rssi = -99),
            anchor("far-b", 4_030.0, 4_000.0, 5_180, rssi = -101),
            anchor("far-c", 4_000.0, 4_030.0, 5_180, rssi = -103),
            anchor("far-d", 4_030.0, 4_030.0, 5_180, rssi = -105)
        )

        val estimate = Wifi5GHzCentroidProfile.estimate(input)

        assertNotNull(estimate)
        assertEquals(setOf("near-a", "near-b"), estimate!!.matchedIdentifiers)
        assertTrue(abs(estimate.latitude - baseLat) < 0.001)
        assertTrue(abs(estimate.longitude - baseLon) < 0.001)
    }

    @Test
    fun clusterAcrossAntimeridianProducesNearbyCenter() {
        val nearWest = listOf(
            anchor("west-a", 0.0, 0.0, 2_412).copy(longitude = 179.9998),
            anchor("west-b", 10.0, 0.0, 2_412).copy(longitude = 179.9999)
        )
        val nearEast = listOf(
            anchor("east-a", 20.0, 0.0, 2_412).copy(longitude = -179.9999),
            anchor("east-b", 30.0, 0.0, 2_412).copy(longitude = -179.9998)
        )
        val estimate = Wifi24GHzCentroidProfile.estimate(nearWest + nearEast)
        assertNotNull(estimate)
        assertTrue(kotlin.math.abs(estimate!!.longitude) > 179.9)
    }

    @Test
    fun fewerThanTwoMappedAccessPointsDoNotCreateACenter() {
        val estimate = Wifi24GHzCentroidProfile.estimate(
            listOf(anchor("single", 0.0, 0.0, 2_412))
        )
        assertNull(estimate)
    }

    @Test
    fun databaseAdapterPassesOnlyWifiAnchorsIntoWifiProfile() {
        val nowMillis = 1_800_000_000_000L
        val wifi = square(2_412, "wifi-")
        val matches = wifi.mapIndexed { index, item ->
            val signal = RadioSignal(
                type = "wifi",
                identifier = item.identifier,
                rssi = item.rssiDbm,
                frequency = item.frequencyMhz
            )
            val point = RadioPointRecord(
                id = index.toLong() + 1,
                type = "wifi",
                identifier = item.identifier,
                label = item.identifier,
                ssid = "",
                notes = "",
                latitude = item.latitude,
                longitude = item.longitude,
                accuracyMeters = item.accuracyMeters,
                rssi = item.rssiDbm,
                peakRssi = item.rssiDbm,
                frequency = item.frequencyMhz,
                firstSeen = nowMillis - 1_000L,
                lastSeen = nowMillis - 1_000L,
                sightings = 3,
                positionSource = "manual-edit"
            )
            signal to point
        } + listOf(
            RadioSignal("cell", "cell-1", -70, 0) to RadioPointRecord(
                id = 100,
                type = "cell",
                identifier = "cell-1",
                label = "cell",
                ssid = "",
                notes = "",
                latitude = 52.1,
                longitude = 5.1,
                accuracyMeters = 100.0,
                rssi = -70,
                peakRssi = -65,
                frequency = 0,
                firstSeen = nowMillis - 1_000L,
                lastSeen = nowMillis - 1_000L,
                sightings = 3,
                positionSource = "manual-edit"
            )
        )

        val estimate = estimateWifiBandCentroidPosition(matches, nowMillis)

        assertNotNull(estimate)
        assertEquals(setOf("wifi"), estimate!!.matchedRadioTypes)
        assertEquals(4, estimate.matchedCount)
        assertEquals(estimate.matchedCount, estimate.matchedRadioIdentifiers.size)
        assertEquals(
            setOf("wifi|wifi-a", "wifi|wifi-b", "wifi|wifi-c", "wifi|wifi-d"),
            estimate.matchedRadioIdentifiers
        )
        assertTrue(estimate.matchedRadioIdentifiers.all { it.startsWith("wifi|") })
        assertEquals(setOf(Wifi24GHzCentroidProfile.PROFILE_ID), estimate.contributingSources)
    }

    @Test
    fun unsupportedFrequencyAndFutureDatedObservationAreIgnored() {
        val valid = square(2_412, "valid-")
        val invalid = listOf(
            anchor("wrong-band", 0.0, 0.0, 900),
            anchor("future", 0.0, 0.0, 2_412, age = -1L)
        )
        val evaluation = WifiBandCentroidProfile.estimate(valid + invalid)
        assertEquals(1, evaluation.bandEstimates.size)
        assertEquals(WifiBandCentroidProfile.Band.GHZ_2_4, evaluation.selected?.band)
        assertTrue(evaluation.selected!!.matchedIdentifiers.all { it.startsWith("valid-") })
    }
}
