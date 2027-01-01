package org.cleargps

import org.cleargps.cell.CellIdentity
import org.cleargps.cell.CellSignalMetadata

data class RadioSignal(
    val type: String, val identifier: String, val rssi: Int,
    val frequency: Int = 0, val ssid: String = "",
    /** Monotonic measurement timestamp when exposed by Android; never persisted. */
    val observedAtElapsedRealtimeNanos: Long? = null,
    /** Android's stable Wi-Fi 7 Multi-Link Device address, when the scan API exposes it. */
    val wifiMldMac: String? = null,
    val cellMetadata: CellSignalMetadata? = null,
    /** Protocol-calibrated RSSI at one metre; populated only by supported beacon frames. */
    val bleReferenceRssiAtOneMeterDbm: Int? = null,
    /** Median absolute deviation of the BLE packet RSSI window, in dB. */
    val bleRssiMadDb: Double? = null,
    /** Number of packets represented by the BLE RSSI aggregate. */
    val bleRssiSampleCount: Int? = null,
)

data class BeaconDbRefinementCandidate(
    val identifier: String,
    val rssi: Int,
    val frequency: Int,
    val ssid: String,
    val observedAtMillis: Long,
    val sightings: Int,
    val accuracyMeters: Double?,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val selectionKind: String = "recent-scan"
)

data class BeaconDbRefinementSelection(
    val groups: List<List<BeaconDbRefinementCandidate>>,
    val totalWifiPoints: Int,
    val freshLocatedWifiPoints: Int,
    val usableStoredWifiPoints: Int,
    val recentScanGroupCount: Int,
    val storedPointGroupCount: Int,
    val nearbyGroupCount: Int,
    val largestNearbyGroupSize: Int
)

data class RadioAutoRefinementRecord(
    val provider: String,
    val radioType: String,
    val identifier: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val observedAtMillis: Long
)

data class RadioAutoRefinementAttempt(
    val attempts: Int,
    val lastAttemptAtMillis: Long,
    val nextAllowedAtMillis: Long,
    val status: String
)

data class TransmitterGroundTruth(
    val pointId: Long,
    val radioType: String,
    val identifier: String,
    val label: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: Long,
    val accuracyMeters: Double? = null
)

data class RadioPointRecord(
    val id: Long, val type: String, val identifier: String, val label: String, val ssid: String, val notes: String,
    val latitude: Double?, val longitude: Double?, val accuracyMeters: Double?,
    val rssi: Int, val peakRssi: Int, val frequency: Int, val firstSeen: Long, val lastSeen: Long,
    val sightings: Int, val positionSource: String, val sourceId: Long? = null,
    val positionObservedAt: Long? = null,
    val wifiMldMac: String? = null
)

data class WifiNetworkGroupRecord(
    val id: Long,
    val label: String,
    val createdAt: Long,
    val members: List<RadioPointRecord>
)

data class CellSiteRecord(
    val id: Long,
    val stableKey: String,
    val latitude: Double,
    val longitude: Double,
    val uncertaintyMeters: Double,
    val confidenceScore: Double,
    val lockedByUser: Boolean,
    val algorithmVersion: String,
    val calculatedAtMillis: Long,
    val batchId: String,
    val members: List<CellIdentity>
)

data class CellSitePersistenceResult(
    val inserted: Int,
    val updated: Int,
    val removed: Int,
    val preservedLockedGroups: Int,
    val batchId: String
)

data class CellSiteSectorRecord(
    val id: Long,
    val siteId: Long,
    val identity: CellIdentity,
    val azimuthDegrees: Double,
    val widthDegrees: Double,
    val confidenceScore: Double,
    val sampleCount: Int,
    val occupiedBearingBins: Int,
    val signalContrastDb: Double,
    val modelDirectionSpreadDegrees: Double,
    val receiverProfileId: String,
    val frequencyKeys: List<Int>,
    val algorithmVersion: String,
    val calculatedAtMillis: Long,
    val batchId: String
)

data class CellSiteBatchRecord(
    val batchId: String,
    val calculatedAtMillis: Long,
    val algorithmVersion: String,
    val candidateSiteCount: Int,
    val insertedCount: Int,
    val updatedCount: Int,
    val removedCount: Int
)

data class OpenStreetMapCellSiteQueueTask(
    val id: Long,
    val requestKey: String,
    val siteStableKey: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val status: String,
    val attemptCount: Int,
    val createdAtMillis: Long,
    val nextAttemptAtMillis: Long,
    val lastAttemptAtMillis: Long?,
    val lastHttpStatus: Int?,
    val lastMessage: String
)

data class OpenStreetMapCellSiteEnqueueResult(
    val taskId: Long,
    val created: Boolean,
    val cachedResultAvailable: Boolean
)

data class RadioScanHistoryItem(
    val id: Long, val time: Long, val wifiCount: Int, val cellCount: Int, val bleCount: Int,
    val matchedCount: Int, val latitude: Double?, val longitude: Double?,
    val accuracyMeters: Double?, val mode: String, val recorded: Boolean
)

data class RadioScanSignalEvidence(
    val type: String, val identifier: String, val rssi: Int, val frequency: Int,
    val qualityStatus: String, val qualityReason: String, val positionSource: String,
    val sourceName: String?
)

data class RadioScanEvidence(
    val scannedAt: Long, val wifiCount: Int, val cellCount: Int, val bleCount: Int,
    val matchedCount: Int, val estimateAccuracyMeters: Double?, val referenceAccuracyMeters: Double?,
    val mode: String, val recorded: Boolean,
    val fingerprint: String, val fallbackUsed: Boolean, val matchedRadioTypes: Set<String>,
    val contributingSources: Set<String>, val referenceSource: String,
    val sourceConflictDetected: Boolean, val ambiguousFingerprint: Boolean,
    val signals: List<RadioScanSignalEvidence>
)

data class RadioImportResult(
    val observationsImported: Int,
    val uniqueRadios: Int,
    val newRadios: Int,
    val format: String,
    val sourceId: Long? = null
)

data class RadioEstimate(
    val latitude: Double, val longitude: Double, val accuracyMeters: Double, val updatedAt: Long,
    val fingerprint: String, val fallbackUsed: Boolean = false, val matchedCount: Int = 0,
    /** Radio types that actually contributed matched identifiers to this estimate. */
    val matchedRadioTypes: Set<String> = emptySet(),
    /** Ephemeral type-qualified keys (radioType|identifier) matched by this scan; not persisted. */
    val matchedRadioIdentifiers: Set<String> = emptySet(),
    /**
     * Monotonic timestamp of the oldest matched live radio observation, when available.
     * This is process/boot-local evidence only: it is never persisted or reconstructed from wall time.
     */
    val measurementElapsedRealtimeNanos: Long? = null,
    /** Positioning providers that actually contributed to this combined fix. */
    val contributingSources: Set<String> = emptySet(),
    /** True when providers disagreed beyond their declared uncertainty. */
    val sourceConflictDetected: Boolean = false,
    /** Similar historical radio fingerprints also exist at distant coordinates. */
    val ambiguousFingerprint: Boolean = false,
    /** Reported transmitter coverage radius, when the provider exposes one. */
    val coverageRadiusMeters: Double? = null
)

data class RadioPointObservation(
    val id: Long,
    val observedAt: Long,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Double?,
    val rssi: Int,
    val frequency: Int,
    val positionSource: String,
    val sourceId: Long? = null,
    val sourceName: String? = null
)

data class RadioSourceRecord(
    val id: Long, val kind: String, val name: String,
    val createdAt: Long, val lastSeen: Long, val enabled: Boolean,
    val trustWeight: Double, val observationCount: Int, val radioCount: Int
)

data class RadioSourceDayRecord(
    val sourceId: Long,
    val dayKey: String,
    val firstObservedAt: Long,
    val lastObservedAt: Long,
    val observationCount: Int,
    val radioCount: Int,
    val wifiObservations: Int,
    val cellObservations: Int,
    val bleObservations: Int
)

data class RadioSourceDayDeleteResult(
    val observationsDeleted: Int,
    val scanHistoryDeleted: Int,
    val radiosRecalculated: Int,
    val undoToken: String? = null
)

data class RadioSourceSegmentRecord(
    val sourceId: Long,
    val dayKey: String,
    val radioType: String,
    val firstObservedAt: Long,
    val lastObservedAt: Long,
    val observationCount: Int,
    val radioCount: Int,
    val minRssi: Int,
    val maxRssi: Int,
    val enabled: Boolean,
    val trustWeight: Double
)

data class RadioSourceSegmentDeleteResult(
    val observationsDeleted: Int,
    val radiosRecalculated: Int,
    val undoToken: String? = null
)

data class RadioPointCenter(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val sampleCount: Int
)
