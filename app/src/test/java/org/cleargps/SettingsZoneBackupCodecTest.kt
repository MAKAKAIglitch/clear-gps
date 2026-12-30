package org.cleargps

import org.cleargps.core.SavedRiskZone
import org.cleargps.core.ZonePoint
import org.cleargps.core.ZonePurpose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsZoneBackupCodecTest {
    private fun snapshot() = SettingsZoneBackupSnapshot(
        positionMode = "auto",
        mapTheme = "dark",
        mapSource = "offline",
        scanIntervalSeconds = 15,
        adaptiveScan = true,
        useWifi = true,
        useCells = false,
        useBle = true,
        zones = listOf(
            SavedRiskZone(
                id = "test-zone-1",
                name = "Проверочная зона | 1",
                points = listOf(
                    ZonePoint(55.75, 37.61),
                    ZonePoint(55.76, 37.62),
                    ZonePoint(55.74, 37.63)
                ),
                enabled = false,
                createdAt = 1_700_000_000_000L
            )
        )
    )

    @Test fun privacyZonePurposeSurvivesSettingsBackupRoundTrip() {
        val original = snapshot().copy(
            zones = snapshot().zones.map { it.copy(purpose = ZonePurpose.PRIVACY) }
        )
        assertEquals(original, SettingsZoneBackupCodec.decode(SettingsZoneBackupCodec.encode(original)))
    }

    @Test fun settingsAndZonesRoundTrip() {
        val original = snapshot()
        assertEquals(original, SettingsZoneBackupCodec.decode(SettingsZoneBackupCodec.encode(original)))
    }

    @Test fun v3BackupRoundTripsPowerPolicySettings() {
        val original = snapshot().copy(
            batteryProfile = BatteryProfile.ECO.key,
            powerSavingEnabled = false,
            lowBatteryThresholdPercent = 35
        )
        assertEquals(original, SettingsZoneBackupCodec.decode(SettingsZoneBackupCodec.encode(original)))
    }

    @Test fun v2BackupRemainsReadableAndDefaultsPowerPolicySettings() {
        val original = snapshot().copy(
            batteryProfile = BatteryProfile.ECO.key,
            powerSavingEnabled = false,
            lowBatteryThresholdPercent = 35
        )
        val v2 = SettingsZoneBackupCodec.encode(original)
            .lineSequence()
            .filterNot {
                it.startsWith("S|powerSavingEnabled|") ||
                    it.startsWith("S|lowBatteryThresholdPercent|")
            }
            .map { line ->
                if (line.startsWith("Z|")) {
                    val fields = line.split('|')
                    listOf(fields[0], fields[1], fields[2], fields[3], fields[4], fields[6]).joinToString("|")
                } else line
            }
            .joinToString("\n", postfix = "\n")
            .replaceFirst(SettingsZoneBackupCodec.HEADER, SettingsZoneBackupCodec.VERSION_2_HEADER)

        assertEquals(
            original.copy(
                powerSavingEnabled = true,
                lowBatteryThresholdPercent = PowerPolicy.DEFAULT_LOW_BATTERY_THRESHOLD_PERCENT
            ),
            SettingsZoneBackupCodec.decode(v2)
        )
    }

    @Test fun v1BackupRemainsReadableAndDefaultsBatteryAndPowerPolicySettings() {
        val original = snapshot().copy(
            powerSavingEnabled = false,
            lowBatteryThresholdPercent = 35
        )
        val v1 = SettingsZoneBackupCodec.encode(original)
            .lineSequence()
            .filterNot {
                it.startsWith("S|batteryProfile|") ||
                    it.startsWith("S|powerSavingEnabled|") ||
                    it.startsWith("S|lowBatteryThresholdPercent|")
            }
            .map { line ->
                if (line.startsWith("Z|")) {
                    val fields = line.split('|')
                    listOf(fields[0], fields[1], fields[2], fields[3], fields[4], fields[6]).joinToString("|")
                } else line
            }
            .joinToString("\n", postfix = "\n")
            .replaceFirst(SettingsZoneBackupCodec.HEADER, SettingsZoneBackupCodec.LEGACY_HEADER)

        assertEquals(
            original.copy(
                batteryProfile = BatteryProfile.NORMAL.key,
                powerSavingEnabled = true,
                lowBatteryThresholdPercent = PowerPolicy.DEFAULT_LOW_BATTERY_THRESHOLD_PERCENT
            ),
            SettingsZoneBackupCodec.decode(v1)
        )
    }

    @Test fun settingsBackupRejectsUnknownBatteryProfileAndInvalidPowerThreshold() {
        val invalidProfile = snapshot().copy(batteryProfile = "turbo")
        val invalidThreshold = snapshot().copy(lowBatteryThresholdPercent = 51)
        assertNotNull(runCatching { SettingsZoneBackupCodec.encode(invalidProfile) }.exceptionOrNull())
        assertNotNull(runCatching { SettingsZoneBackupCodec.encode(invalidThreshold) }.exceptionOrNull())
    }

    @Test fun rejectsUnsupportedVersionAndMissingFooter() {
        val encoded = SettingsZoneBackupCodec.encode(snapshot())
        assertNotNull(runCatching { SettingsZoneBackupCodec.decode(encoded.replaceFirst(SettingsZoneBackupCodec.HEADER, "CLEAR_GPS_SETTINGS_ZONES|99")) }.exceptionOrNull())
        assertNotNull(runCatching { SettingsZoneBackupCodec.decode(encoded.substringBefore("END|")) }.exceptionOrNull())
    }

    @Test fun rejectsInvalidCoordinatesAndOversizedFiles() {
        val encoded = SettingsZoneBackupCodec.encode(snapshot())
        val damaged = encoded.replace("55.75|37.61", "95.75|37.61")
        assertNotNull(runCatching { SettingsZoneBackupCodec.decode(damaged) }.exceptionOrNull())
        assertNotNull(runCatching { SettingsZoneBackupCodec.decode("x".repeat(SettingsZoneBackupCodec.MAX_BYTES + 1)) }.exceptionOrNull())
        assertTrue(SettingsZoneBackupCodec.MAX_ZONES == 100)
    }
}
