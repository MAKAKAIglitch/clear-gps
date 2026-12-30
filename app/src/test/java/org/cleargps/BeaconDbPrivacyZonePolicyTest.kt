package org.cleargps

import org.cleargps.core.SavedRiskZone
import org.cleargps.core.ZonePoint
import org.cleargps.core.ZonePurpose
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BeaconDbPrivacyZonePolicyTest {
    private val zone = SavedRiskZone(
        name = "Private area",
        points = listOf(
            ZonePoint(10.0, 10.0),
            ZonePoint(10.0, 10.01),
            ZonePoint(10.01, 10.01),
            ZonePoint(10.01, 10.0)
        ),
        purpose = ZonePurpose.PRIVACY
    )

    @Test fun blocksLookupInsidePrivacyZone() {
        assertTrue(BeaconDbPrivacyZonePolicy.blocksLookup(10.005, 10.005, 15.0, listOf(zone)))
    }

    @Test fun allowsLookupOutsidePrivacyZone() {
        assertFalse(BeaconDbPrivacyZonePolicy.blocksLookup(10.02, 10.02, 15.0, listOf(zone)))
    }

    @Test fun blocksLookupWhenPositionIsUnknownAndPrivacyZonesExist() {
        assertTrue(BeaconDbPrivacyZonePolicy.blocksLookup(null, null, null, listOf(zone)))
    }

    @Test fun blocksLookupWhenUncertaintyOverlapsPrivacyZone() {
        assertTrue(BeaconDbPrivacyZonePolicy.blocksLookup(10.015, 10.005, 900.0, listOf(zone)))
    }

    @Test fun blocksLookupWhenPositionUncertaintyIsTooLargeToCheckZone() {
        assertTrue(BeaconDbPrivacyZonePolicy.blocksLookup(10.005, 10.005, 100_000.0, listOf(zone)))
    }

    @Test fun disabledZonesDoNotBlockLookup() {
        assertFalse(BeaconDbPrivacyZonePolicy.blocksLookup(10.005, 10.005, 15.0, emptyList()))
    }
}
