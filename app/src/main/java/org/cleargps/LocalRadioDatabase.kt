package org.cleargps

import org.cleargps.cell.CellIdentity
import org.cleargps.cell.CellObservationSample
import org.cleargps.cell.CellSiteGroup
import org.cleargps.cell.CellTechnology
import org.cleargps.cell.CellSignalMetadata
import org.cleargps.cell.ObservationLocationOrigin

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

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

/**
 * Estimates the centre of recorded observation locations, not the physical transmitter position.
 * More accurate fixes contribute more weight; spherical averaging also handles the date line.
 */
fun estimateObservationCenter(observations: List<RadioPointObservation>): RadioPointCenter? {
    data class Located(
        val observation: RadioPointObservation,
        val latitude: Double,
        val longitude: Double,
        val accuracy: Double,
        val robustDistanceMeters: Double
    )

    val valid = observations.mapNotNull { observation ->
        val latitude = observation.latitude ?: return@mapNotNull null
        val longitude = observation.longitude ?: return@mapNotNull null
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return@mapNotNull null
        val accuracy = observation.accuracyMeters
            ?.takeIf { it.isFinite() && it > 0.0 }
            ?.coerceIn(10.0, 100_000.0) ?: 250.0
        Triple(observation, latitude, longitude to accuracy)
    }
    if (valid.isEmpty()) return null

    // Find a robust coordinate median before weighting, using unwrapped longitudes so
    // observations around +/-180 degrees are treated as neighbours.
    val longitudeOrigin = valid.first().third.first
    fun unwrapLongitude(longitude: Double): Double {
        val delta = ((longitude - longitudeOrigin + 540.0) % 360.0) - 180.0
        return longitudeOrigin + delta
    }
    val medianLatitude = medianObservationValue(valid.map { it.second })
    val medianLongitude = medianObservationValue(valid.map { unwrapLongitude(it.third.first) })
    val robustDistances = valid.map { (_, latitude, longitudeAndAccuracy) ->
        observationDistanceMeters(
            medianLatitude, medianLongitude,
            latitude, unwrapLongitude(longitudeAndAccuracy.first)
        )
    }
    val medianDistance = medianObservationValue(robustDistances)
    val medianAbsoluteDeviation = medianObservationValue(
        robustDistances.map { kotlin.math.abs(it - medianDistance) }
    )
    val medianAccuracy = medianObservationValue(valid.map { it.third.second })
    val outlierLimitMeters = maxOf(
        100.0,
        medianDistance + 3.0 * 1.4826 * medianAbsoluteDeviation + medianAccuracy * 0.5
    )
    val retainedIndexes = if (valid.size >= 4) {
        robustDistances.indices.filter { robustDistances[it] <= outlierLimitMeters }
            .takeIf { it.size >= maxOf(3, (valid.size + 1) / 2) }
            ?: valid.indices.toList()
    } else valid.indices.toList()

    val strongestRssi = retainedIndexes.mapNotNull { index ->
        valid[index].first.rssi.takeIf { it in -127..-1 }
    }.maxOrNull()
    val located = retainedIndexes.map { index ->
        val (observation, latitude, longitudeAndAccuracy) = valid[index]
        val accuracy = longitudeAndAccuracy.second
        val measuredRssi = observation.rssi.takeIf { it in -127..-1 }
        val signalWeight = if (measuredRssi != null && strongestRssi != null) {
            (10.0.pow((measuredRssi - strongestRssi) / 20.0)).coerceIn(0.05, 1.0)
        } else 0.75
        val source = observation.positionSource.lowercase(Locale.ROOT)
        val sourceWeight = when {
            "opencellid" in source -> 0.20
            "beacondb" in source || "beacon_db" in source -> 0.25
            else -> 1.0
        }
        val accuracyWeight = 1.0 / (accuracy * accuracy)
        val weight = accuracyWeight * signalWeight * sourceWeight
        Located(
            observation = observation,
            latitude = latitude,
            longitude = longitudeAndAccuracy.first,
            accuracy = accuracy,
            robustDistanceMeters = robustDistances[index]
        ) to weight
    }
    val totalWeight = located.sumOf { it.second }
    if (!totalWeight.isFinite() || totalWeight <= 0.0) return null

    // Weighted spherical averaging avoids a longitude discontinuity at the date line.
    var x = 0.0
    var y = 0.0
    var z = 0.0
    located.forEach { (item, weight) ->
        val latitude = Math.toRadians(item.latitude)
        val longitude = Math.toRadians(item.longitude)
        x += cos(latitude) * cos(longitude) * weight
        y += cos(latitude) * sin(longitude) * weight
        z += sin(latitude) * weight
    }
    val horizontal = sqrt(x * x + y * y)
    if (!horizontal.isFinite() || (horizontal < 1e-12 && abs(z) < 1e-12)) return null
    val latitude = Math.toDegrees(atan2(z, horizontal)).coerceIn(-90.0, 90.0)
    val longitude = Math.toDegrees(atan2(y, x))
    val centerLatitude = Math.toRadians(latitude)
    val centerLongitude = Math.toRadians(longitude)
    val uncertaintySquared = located.sumOf { (item, weight) ->
        val observationLatitude = Math.toRadians(item.latitude)
        val observationLongitude = Math.toRadians(item.longitude)
        val distance = observationDistanceMeters(
            centerLatitude, centerLongitude, observationLatitude, observationLongitude,
            radians = true
        )
        weight * (distance * distance + item.accuracy * item.accuracy)
    } / totalWeight

    return RadioPointCenter(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = sqrt(uncertaintySquared).coerceIn(10.0, 100_000.0),
        sampleCount = located.size
    )
}

private fun medianObservationValue(values: List<Double>): Double {
    if (values.isEmpty()) return 0.0
    val sorted = values.sorted()
    val middle = sorted.size / 2
    return if (sorted.size % 2 == 0) {
        (sorted[middle - 1] + sorted[middle]) / 2.0
    } else sorted[middle]
}

private fun observationDistanceMeters(
    latitude1: Double,
    longitude1: Double,
    latitude2: Double,
    longitude2: Double,
    radians: Boolean = false
): Double {
    val lat1 = if (radians) latitude1 else Math.toRadians(latitude1)
    val lon1 = if (radians) longitude1 else Math.toRadians(longitude1)
    val lat2 = if (radians) latitude2 else Math.toRadians(latitude2)
    var deltaLongitude = (if (radians) longitude2 else Math.toRadians(longitude2)) - lon1
    if (deltaLongitude > Math.PI) deltaLongitude -= 2.0 * Math.PI
    if (deltaLongitude < -Math.PI) deltaLongitude += 2.0 * Math.PI
    val deltaLatitude = lat2 - lat1
    val haversine = (
        sin(deltaLatitude / 2.0).pow(2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLongitude / 2.0).pow(2.0)
        ).coerceIn(0.0, 1.0)
    return 2.0 * 6_371_000.0 * kotlin.math.asin(sqrt(haversine))
}

data class RadioLookupResult(
    val estimate: RadioEstimate?, val wifiCount: Int, val cellCount: Int, val beaconCount: Int,
    val fromCache: Boolean, val message: String, val matchedCount: Int = 0, val recordedCount: Int = 0,
    /** Signals present in the local DB, including records without usable coordinates. */
    val knownRadioCount: Int = 0,
    /** Known signals with usable coordinates and a non-synthetic position source. */
    val coordinateRadioCount: Int = 0,
    /** Signals from the same captured scan snapshot; exposed for the on-screen radio details sheet. */
    val observedSignals: List<RadioSignal> = emptyList()
)

data class RadioMatchCounts(val knownRadios: Int, val usableCoordinateRadios: Int)

/**
 * One immutable result from a local radio scan evaluation. Position estimation and match
 * diagnostics share the same normalized signal set and SQLite point snapshot.
 */
internal data class RadioPositionEvaluation(
    val estimate: RadioEstimate?,
    val matchCounts: RadioMatchCounts,
    val candidateSignalCount: Int,
    val pointLookupDurationMillis: Long,
    val fingerprintQueryDurationMillis: Long,
    val fingerprintCandidateQueryDurationMillis: Long,
    val fingerprintExpansionQueryDurationMillis: Long,
    val fingerprintLoadStageTimings: String,
    val fingerprintCandidateTimestampCount: Int,
    val fingerprintMacKeyCount: Int,
    val fingerprintExactKeyCount: Int,
    val fingerprintDatabaseVersion: Int,
    val fingerprintCacheHit: Boolean,
    val compactMacIndexAvailable: Boolean,
    val candidatePlanUsesCompactMacIndex: Boolean?,
    val fingerprintScoringDurationMillis: Long,
    val fallbackEstimateDurationMillis: Long,
    val fingerprintSampleCount: Int,
    val elapsedMillis: Long
)

/**
 * Normalize MAC-style identifiers from scanners and third-party CSV/SQLite exports.
 * This keeps colon, hyphen, dotted and compact MAC formats from becoming different radios.
 * Non-MAC identifiers (including cell keys) are preserved apart from case/whitespace.
 */
internal fun canonicalRadioIdentifier(value: String): String {
    val normalized = value.trim().lowercase(Locale.ROOT)
    val cellParts = normalized.split(':')
    if (cellParts.size == 5 &&
        cellParts[0] in setOf("gsm", "wcdma", "lte", "nr") &&
        cellParts[1].matches(Regex("^[0-9]{3}$")) &&
        cellParts[2].matches(Regex("^[0-9]{2,3}$")) &&
        cellParts[3].matches(Regex("^[0-9]+$")) &&
        cellParts[4].matches(Regex("^[0-9]+$"))
    ) {
        val area = cellParts[3].toLongOrNull()
        val cellId = cellParts[4].toLongOrNull()
        if (area != null && cellId != null) {
            // Android emits RAT:MCC:MNC:TAC/CID; imports store RAT:PLMN:TAC/CID.
            // Keep MNC as text so a leading zero and three-digit MNCs remain significant.
            return cellParts[0] + ":" + cellParts[1] + cellParts[2] + ":" + area + ":" + cellId
        }
    }
    val compact = normalized.filterNot { it == ':' || it == '-' || it == '.' }
    val hexOnly = normalized.all { it in '0'..'9' || it in 'a'..'f' || it == ':' || it == '-' || it == '.' }
    return if (hexOnly && compact.length == 12 && compact.all { it in '0'..'9' || it in 'a'..'f' }) {
        compact.chunked(2).joinToString(":")
    } else {
        normalized
    }
}

private fun compactRadioMacIdentifier(value: String): String? {
    val canonical = canonicalRadioIdentifier(value)
    if (!canonical.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$"))) return null
    return canonical.replace(":", "")
}

data class ManualAnchor(val latitude: Double, val longitude: Double)
data class RadioReference(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val source: String,
    val measurementElapsedRealtimeNanos: Long? = null
)

/**
 * Signal strength alone cannot triangulate a transmitter. This only promotes a recorded sample
 * as the approximate strongest-reception location when its position fix is also reasonably good.
 */
internal fun isBetterSignalSample(rssi: Int, peakRssi: Int, accuracyMeters: Double): Boolean =
    rssi >= peakRssi + 3 && accuracyMeters.isFinite() && accuracyMeters in 1.0..50.0

object ClearGpsPreferences {
    const val PREFS = "clear_gps"
    const val KEY_SCAN_INTERVAL_SECONDS = "scan_interval_seconds"
    const val KEY_ADAPTIVE_SCAN = "adaptive_scan_enabled"
    const val KEY_BATTERY_PROFILE = "battery_profile"
    const val KEY_POWER_SAVING_ENABLED = "power_saving_enabled"
    const val KEY_LOW_BATTERY_THRESHOLD_PERCENT = "low_battery_threshold_percent"
    const val KEY_MAP_SOURCE = "map_source_mode"
    const val KEY_MAP_RADIO_POINT_LIMIT = "map_radio_point_limit"
    const val KEY_LAST_LAT = "radio_last_lat"
    const val KEY_LAST_LON = "radio_last_lon"
    const val KEY_LAST_ACCURACY = "radio_last_accuracy"
    const val KEY_LAST_ESTIMATE_AT = "radio_last_estimate_at"
    const val KEY_LAST_FINGERPRINT = "radio_last_fingerprint"
    const val KEY_LAST_MATCHED_COUNT = "radio_last_matched_count"
    const val KEY_LAST_WIFI_COUNT = "radio_last_wifi_count"
    const val KEY_LAST_CELL_COUNT = "radio_last_cell_count"
    const val KEY_LAST_BLE_COUNT = "radio_last_ble_count"
    const val KEY_LAST_SCAN_AT = "radio_last_scan_at"
    const val KEY_LAST_SCAN_MESSAGE = "radio_last_scan_message"
    const val KEY_LAST_SCAN_HAS_ESTIMATE = "radio_last_scan_has_estimate"
    const val KEY_LAST_RECORDED_COUNT = "radio_last_recorded_count"
    const val KEY_MANUAL_LAT = "manual_anchor_lat"
    const val KEY_MANUAL_LON = "manual_anchor_lon"
    const val KEY_MANUAL_SET_AT = "manual_anchor_set_at"
    const val KEY_MANUAL_FALLBACK_ENABLED = "manual_anchor_fallback_enabled"
    const val KEY_POSITION_MODE = "position_mode"
    const val KEY_RECORDING = "radio_recording"
    const val KEY_USE_WIFI = "radio_use_wifi"
    const val KEY_USE_CELLS = "radio_use_cells"
    const val KEY_USE_BLE = "radio_use_ble"
    const val KEY_MAP_STYLE = "map_style"
    const val KEY_DATABASE_VIEW_SOURCE = "database_view_source"
    const val KEY_BEACONDB_LOOKUP_ENABLED = "beacondb_cell_lookup_enabled"
    const val KEY_OPENSTREETMAP_CELL_SITE_LOOKUP_ENABLED = "openstreetmap_cell_site_lookup_enabled"
    const val KEY_RADIO_SOURCE_LOCAL_ENABLED = "radio_source_local_enabled"
    const val KEY_RADIO_SOURCE_BEACONDB_ENABLED = "radio_source_beacondb_enabled"
    const val KEY_RADIO_SOURCE_OPENCELLID_ENABLED = "radio_source_opencellid_enabled"
    const val KEY_LAST_CONTRIBUTING_SOURCES = "radio_last_contributing_sources"
    const val KEY_LAST_SOURCE_CONFLICT = "radio_last_source_conflict"
    const val KEY_RADIO_OBSERVATION_LIMIT = "radio_observation_retention_limit"
    const val KEY_WIFI_SSID_BLACKLIST = "wifi_ssid_blacklist"
    const val KEY_AIRPORT_AVOIDANCE_ENABLED = "airport_avoidance_enabled"
    const val KEY_AIRPORT_RADIUS_METERS = "airport_avoidance_radius_m"
    const val KEY_AIRPORT_EXCLUSIONS = "airport_avoidance_exclusions"
    const val KEY_AIRPORT_CATALOG_ONLINE_ENABLED = "airport_catalog_online_enabled"
    const val KEY_BEACONDB_AUTO_REFINEMENT_ENABLED = "beacondb_auto_refinement_enabled"
    const val KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED = "opencellid_local_db_auto_lookup_enabled"
    const val KEY_PASSIVE_RADIO_CAPTURE_ENABLED = "passive_radio_capture_enabled"
}

object ManualLocationStore {
    fun load(context: Context): ManualAnchor? {
        val p = context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
        val lat = p.getString(ClearGpsPreferences.KEY_MANUAL_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = p.getString(ClearGpsPreferences.KEY_MANUAL_LON, null)?.toDoubleOrNull() ?: return null
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return ManualAnchor(lat, lon)
    }

    fun save(context: Context, anchor: ManualAnchor?) {
        val p = context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
        val e = p.edit()
        if (anchor == null) {
            e.remove(ClearGpsPreferences.KEY_MANUAL_LAT).remove(ClearGpsPreferences.KEY_MANUAL_LON)
                .remove(ClearGpsPreferences.KEY_MANUAL_SET_AT)
        } else {
            require(anchor.latitude.isFinite() && anchor.latitude in -90.0..90.0)
            require(anchor.longitude.isFinite() && anchor.longitude in -180.0..180.0)
            e.putString(ClearGpsPreferences.KEY_MANUAL_LAT, anchor.latitude.toString())
                .putString(ClearGpsPreferences.KEY_MANUAL_LON, anchor.longitude.toString())
                .putLong(ClearGpsPreferences.KEY_MANUAL_SET_AT, System.currentTimeMillis())
        }
        e.apply()
    }
}

/**
 * One geolocated radio observation, grouped with other observations captured by the same scan.
 * A recorded scan is a fingerprint of the radio environment at one known place.
 */
internal data class RadioFingerprintSample(
    val radioType: String,
    val identifier: String,
    val latitude: Double?,
    val longitude: Double?,
    val accuracyMeters: Double?,
    val rssi: Int,
    val observedAt: Long,
    val positionSource: String
)

internal data class RadioFingerprintLookup(val estimate: RadioEstimate?, val ambiguous: Boolean = false)

private data class WeightedRadioLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val weight: Double
)

private fun radioDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = (sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2))
        .coerceIn(0.0, 1.0)
    return 6_371_000.0 * 2.0 * kotlin.math.asin(sqrt(a))
}

private fun weightedRadioCenter(points: List<WeightedRadioLocation>): Pair<Double, Double>? {
    var x = 0.0
    var y = 0.0
    var z = 0.0
    var total = 0.0
    points.forEach { point ->
        if (!point.latitude.isFinite() || point.latitude !in -90.0..90.0 ||
            !point.longitude.isFinite() || point.longitude !in -180.0..180.0 ||
            !point.weight.isFinite() || point.weight <= 0.0) return@forEach
        val lat = Math.toRadians(point.latitude)
        val lon = Math.toRadians(point.longitude)
        x += cos(lat) * cos(lon) * point.weight
        y += cos(lat) * sin(lon) * point.weight
        z += sin(lat) * point.weight
        total += point.weight
    }
    if (total <= 0.0) return null
    val horizontal = sqrt(x * x + y * y)
    if (!horizontal.isFinite() || (horizontal < 1e-12 && kotlin.math.abs(z) < 1e-12)) return null
    return Math.toDegrees(atan2(z, horizontal)).coerceIn(-90.0, 90.0) to
        Math.toDegrees(atan2(y, x)).coerceIn(-180.0, 180.0)
}

private fun radioSignalHash(signals: List<RadioSignal>): String {
    val input = signals.distinctBy { it.type + "|" + it.identifier }
        .sortedWith(compareBy<RadioSignal> { it.type }.thenBy { it.identifier })
        .joinToString("|") { it.type + ":" + it.identifier }
    return java.security.MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
}

private fun radioTypeWeight(type: String): Double = when (type) {
    "wifi" -> 1.0
    "cell" -> 0.62
    "ble" -> 0.72
    else -> 0.0
}

private const val RADIO_POINT_DAY_MS = 24L * 60L * 60L * 1_000L
private const val MAX_WIFI_OR_CELL_POINT_AGE_MS = 5L * 365L * RADIO_POINT_DAY_MS
private const val MAX_BLE_POINT_AGE_MS = 180L * RADIO_POINT_DAY_MS

internal fun radioAnchorMaxAgeMillis(type: String): Long = when (type) {
    "wifi", "cell" -> MAX_WIFI_OR_CELL_POINT_AGE_MS
    "ble" -> MAX_BLE_POINT_AGE_MS
    else -> 0L
}

/**
 * Old imported/known coordinates remain usable for a bounded time, but their age reduces
 * their weight and inflates uncertainty. BLE identifiers are less stable, so they expire sooner.
 */
internal fun radioAnchorAgePenaltyMeters(type: String, ageMillis: Long): Double {
    val ageDays = ageMillis.coerceAtLeast(0L) / RADIO_POINT_DAY_MS.toDouble()
    return when (type) {
        "wifi" -> (ageDays * 0.35).coerceAtMost(750.0)
        "cell" -> (ageDays * 0.18).coerceAtMost(500.0)
        "ble" -> (ageDays * 1.5).coerceAtMost(300.0)
        else -> 50_000.0
    }
}

private fun fingerprintAccuracy(sample: RadioFingerprintSample): Double =
    sample.accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(10.0, 50_000.0) ?: 250.0

/**
 * Find a previously recorded scan with a similar local radio fingerprint.
 * This tends to be stronger evidence than averaging the coordinates of transmitters,
 * because every sample records where the phone was when those signals were observed.
 */
internal fun lookupRadioFingerprintPosition(
    signals: List<RadioSignal>,
    history: List<RadioFingerprintSample>,
    now: Long = System.currentTimeMillis()
): RadioFingerprintLookup {
    val currentSignals = signals.asSequence()
        .map { it.copy(identifier = canonicalRadioIdentifier(it.identifier)) }
        .filter { it.radioTypeIsUsable() && it.identifier.isNotBlank() && it.rssi in -115..0 }
        .distinctBy { it.type + "|" + it.identifier }
        .groupBy { it.type }
        .flatMap { (type, values) ->
            val limit = when (type) {
                "wifi" -> 32
                "cell" -> 16
                else -> 32
            }
            values.sortedByDescending { it.rssi }.take(limit)
        }
    val currentByType = currentSignals.groupBy { it.type }
    if (currentSignals.size < 2) return RadioFingerprintLookup(null)
    val currentByKey = currentSignals.associateBy { it.type + "|" + it.identifier }
    val activeTypeWeight = currentByType.keys.sumOf(::radioTypeWeight).coerceAtLeast(1e-9)
    val historyMaxAge = 90L * 24 * 60 * 60 * 1_000L

    data class Candidate(
        val observedAt: Long,
        val latitude: Double,
        val longitude: Double,
        val accuracyMeters: Double,
        val score: Double,
        val matchedSignals: List<RadioSignal>
    )

    val candidates = history.asSequence()
        .map { sample -> sample.copy(identifier = canonicalRadioIdentifier(sample.identifier)) }
        .filter { sample ->
            val age = now - sample.observedAt
            age in 0..historyMaxAge &&
                sample.radioType in setOf("wifi", "cell", "ble") &&
                sample.identifier.isNotBlank() &&
                sample.latitude != null && sample.longitude != null &&
                sample.latitude.isFinite() && sample.latitude in -90.0..90.0 &&
                sample.longitude.isFinite() && sample.longitude in -180.0..180.0 &&
                !sample.positionSource.equals("unlocated", ignoreCase = true) &&
                !sample.positionSource.equals("local-radio-estimate", ignoreCase = true) &&
                !sample.positionSource.equals("radio-estimate", ignoreCase = true)
        }
        .groupBy { it.observedAt }
        .mapNotNull { (observedAt, rows) ->
            val historical = rows.distinctBy { it.radioType + "|" + it.identifier }
            val historicalByType = historical.groupBy { it.radioType }
            val overlaps = historical.mapNotNull { sample ->
                currentByKey[sample.radioType + "|" + sample.identifier]?.let { it to sample }
            }
            if (overlaps.size < 2) return@mapNotNull null
            // Partial CellInfo signatures are reusable environment clues, not unique tower IDs.
            // Permit a cell-only historical fix only with at least three distinct partial
            // signatures; with fewer, require another radio family or a complete cell identity.
            val overlapsHaveIndependentAnchor = overlaps.any { (current, _) ->
                current.type != "cell" || !current.identifier.startsWith("env:", ignoreCase = true)
            }
            if (!overlapsHaveIndependentAnchor && overlaps.size < 3) return@mapNotNull null

            var weightedSimilarity = 0.0
            currentByType.forEach { (type, currentOfType) ->
                val oldOfType = historicalByType[type].orEmpty()
                val overlapOfType = overlaps.filter { it.first.type == type }
                val overlapReliability = overlapOfType.sumOf { (current, _) ->
                    CellEnvironmentIdentityPolicy.rssiReliability(
                        current.type, current.identifier, current.rssi
                    )
                }
                val coverage = if (oldOfType.isEmpty() || currentOfType.isEmpty()) 0.0 else {
                    (overlapReliability / sqrt(currentOfType.size.toDouble() * oldOfType.size.toDouble()))
                        .coerceIn(0.0, 1.0)
                }
                val rssiWeight = overlapOfType.sumOf { (current, _) ->
                    CellEnvironmentIdentityPolicy.rssiReliability(
                        current.type, current.identifier, current.rssi
                    )
                }
                val rssiSimilarity = if (rssiWeight > 0.0) {
                    overlapOfType.sumOf { (current, old) ->
                        val reliability = CellEnvironmentIdentityPolicy.rssiReliability(
                            current.type, current.identifier, current.rssi
                        )
                        exp(-abs(current.rssi - old.rssi).toDouble() / 18.0) * reliability
                    } / rssiWeight
                } else 0.0
                weightedSimilarity += radioTypeWeight(type) * coverage * (0.55 + 0.45 * rssiSimilarity)
            }
            val score = weightedSimilarity / activeTypeWeight
            if (!score.isFinite() || score < 0.12) return@mapNotNull null

            // A scan's rows normally share one fix. Use its best reported accuracy if a
            // timestamp collision or a partial historical record gives slightly different fixes.
            val locationSample = historical.asSequence()
                .filter { it.latitude != null && it.longitude != null }
                .minByOrNull(::fingerprintAccuracy) ?: return@mapNotNull null
            Candidate(
                observedAt = observedAt,
                latitude = locationSample.latitude!!,
                longitude = locationSample.longitude!!,
                accuracyMeters = fingerprintAccuracy(locationSample),
                score = score,
                matchedSignals = overlaps.map { it.first }.distinctBy { it.type + "|" + it.identifier }
            )
        }
        .sortedWith(
            compareByDescending<Candidate> { it.score }
                .thenByDescending { it.matchedSignals.size }
                .thenByDescending { it.observedAt }
        )
    if (candidates.isEmpty()) return RadioFingerprintLookup(null)
    val best = candidates.first()

    fun clusterRadius(a: Candidate, b: Candidate): Double =
        (2.0 * (a.accuracyMeters + b.accuracyMeters) + 50.0).coerceIn(100.0, 1_500.0)

    // Similar fingerprints can occur in multiple places (for example, apartment blocks
    // or cloned SSIDs). A distant near-tie is not a valid point estimate; reject it and
    // allow the caller to fall back to independently mapped radio anchors.
    val ambiguousCandidates = candidates.drop(1).filter { candidate ->
        candidate.score >= best.score * 0.88 &&
            radioDistanceMeters(best.latitude, best.longitude, candidate.latitude, candidate.longitude) >
                clusterRadius(best, candidate)
    }
    val ambiguous = ambiguousCandidates.isNotEmpty()

    // A two-radio fingerprint can still be useful when the history has one coherent
    // location cluster (for example, one Wi-Fi AP plus one cell). Reject it only when
    // similarly ranked matches point to distant places; never turn that ambiguity into
    // a point estimate.
    if (ambiguous) {
        return RadioFingerprintLookup(null, ambiguous = true)
    }

    val selected = candidates.asSequence()
        .filter { it.score >= maxOf(0.12, best.score * 0.60) }
        .filter {
            radioDistanceMeters(best.latitude, best.longitude, it.latitude, it.longitude) <= clusterRadius(best, it)
        }
        .take(12)
        .toList()
    val weightedLocations = selected.map { candidate ->
        val ageMs = now - candidate.observedAt
        val recency = exp(-ageMs.toDouble() / (45.0 * 24 * 60 * 60 * 1_000L)).coerceAtLeast(0.12)
        val accuracyFactor = (100.0 / candidate.accuracyMeters).pow(1.1).coerceIn(0.05, 8.0)
        val weight = candidate.score.pow(4.0) * recency * accuracyFactor
        WeightedRadioLocation(candidate.latitude, candidate.longitude, candidate.accuracyMeters, weight)
    }.filter { it.weight.isFinite() && it.weight > 0.0 }
    val center = weightedRadioCenter(weightedLocations) ?: return RadioFingerprintLookup(null)
    val totalWeight = weightedLocations.sumOf { it.weight }.coerceAtLeast(1e-12)
    val spreadSquared = weightedLocations.sumOf {
        it.weight * radioDistanceMeters(center.first, center.second, it.latitude, it.longitude).pow(2.0)
    } / totalWeight
    val fixErrorSquared = weightedLocations.sumOf { it.weight * it.accuracyMeters.pow(2.0) } / totalWeight
    val sparsePenalty = max(0, 3 - best.matchedSignals.size) * 180.0
    val matchPenalty = (1.0 - best.score).coerceIn(0.0, 1.0) * 650.0
    // An equally plausible match far away must be reflected in the uncertainty radius.
    // Keep the best candidate as the point estimate, but make the ambiguity visible on the map.
    val ambiguityPenalty = ambiguousCandidates.maxOfOrNull { candidate ->
        radioDistanceMeters(best.latitude, best.longitude, candidate.latitude, candidate.longitude) * 0.5
    } ?: 0.0
    val accuracy = (
        sqrt(spreadSquared + fixErrorSquared) + sparsePenalty + matchPenalty + ambiguityPenalty
    ).coerceIn(30.0, 50_000.0)

    return RadioFingerprintLookup(
        estimate = RadioEstimate(
            latitude = center.first,
            longitude = center.second,
            accuracyMeters = accuracy,
            updatedAt = now,
            fingerprint = radioSignalHash(best.matchedSignals),
            fallbackUsed = false,
            matchedCount = best.matchedSignals.size,
            matchedRadioTypes = best.matchedSignals.map { it.type }.toSet(),
            matchedRadioIdentifiers = best.matchedSignals.map {
                "${it.type}|${canonicalRadioIdentifier(it.identifier)}"
            }.toSet(),
            ambiguousFingerprint = ambiguous
        ),
        ambiguous = ambiguous
    )
}

internal fun estimateRadioFingerprintPosition(
    signals: List<RadioSignal>,
    history: List<RadioFingerprintSample>,
    now: Long = System.currentTimeMillis()
): RadioEstimate? = lookupRadioFingerprintPosition(signals, history, now).estimate

private fun RadioSignal.radioTypeIsUsable(): Boolean = radioTypeWeight(type) > 0.0

private data class WeightedRadioAnchor(
    val signal: RadioSignal,
    val point: RadioPointRecord,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val weight: Double
)

/**
 * Conservative fallback used for imported/manual radio-point coordinates when no matching
 * recorded scan fingerprint exists. RSSI only nudges the weight; it is not treated as distance.
 */
/**
 * Converts only Wi-Fi point matches into three independent band profiles.
 * If a Wi-Fi band has no defensible cluster, it returns no Wi-Fi estimate;
 * cellular and BLE anchors are evaluated separately by the caller.
 */
internal fun estimateWifiBandCentroidPosition(
    matches: List<Pair<RadioSignal, RadioPointRecord>>,
    now: Long = System.currentTimeMillis()
): RadioEstimate? {
    val wifiMatches = matches.filter { it.first.type == "wifi" }
    if (wifiMatches.isEmpty()) return null
    val anchors = wifiMatches.mapNotNull { (signal, point) ->
        val latitude = point.latitude ?: return@mapNotNull null
        val longitude = point.longitude ?: return@mapNotNull null
        val age = now - point.lastSeen
        if (age !in 0..radioAnchorMaxAgeMillis("wifi") ||
            point.positionSource.equals("local-radio-estimate", ignoreCase = true) ||
            point.positionSource.equals("radio-estimate", ignoreCase = true)
        ) return@mapNotNull null
        val accuracy = (point.accuracyMeters ?: 250.0)
            .takeIf { it.isFinite() && it > 0.0 } ?: 250.0
        WifiBandCentroidProfile.Anchor(
            identifier = signal.identifier,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracy,
            rssiDbm = signal.rssi,
            frequencyMhz = signal.frequency,
            ageMillis = age,
            positionSource = point.positionSource
        )
    }
    val selected = WifiBandCentroidProfile.estimate(anchors).selected ?: return null
    val matchedSignals = wifiMatches.map { it.first }
        .filter {
            canonicalRadioIdentifier(it.identifier) in selected.matchedIdentifiers &&
                WifiBandCentroidProfile.Band.fromFrequencyMhz(it.frequency) == selected.band
        }
        .distinctBy { canonicalRadioIdentifier(it.identifier) }
    if (matchedSignals.size < 2) return null
    val fingerprint = radioSignalHash(matchedSignals)
    return RadioEstimate(
        latitude = selected.latitude,
        longitude = selected.longitude,
        accuracyMeters = selected.accuracyMeters,
        updatedAt = now,
        fingerprint = fingerprint,
        fallbackUsed = true,
        matchedCount = selected.anchorCount,
        matchedRadioTypes = setOf("wifi"),
        matchedRadioIdentifiers = matchedSignals.map {
            "wifi|${canonicalRadioIdentifier(it.identifier)}"
        }.toSet(),
        measurementElapsedRealtimeNanos = matchedSignals.mapNotNull {
            it.observedAtElapsedRealtimeNanos
        }.minOrNull(),
        contributingSources = setOf(selected.band.id)
    )
}

internal fun estimateRadioAnchorPosition(
    matches: List<Pair<RadioSignal, RadioPointRecord>>,
    now: Long = System.currentTimeMillis()
): RadioEstimate? {
    // BLE observations are receiver locations, not transmitter locations. BLE anchors
    // are handled only by estimateBleBeaconCentroidPosition using transmitter_ground_truth.
    // Several exported MAC spellings can resolve to the same stored radio point.
    // Keep only the strongest observation for each canonical transmitter identity.
    val strongestMatches = matches
        .asSequence()
        .filter { it.first.type != "ble" }
        .groupBy { (signal, _) ->
            signal.type + "|" + canonicalRadioIdentifier(signal.identifier)
        }
        .values
        .mapNotNull { aliases -> aliases.maxByOrNull { it.first.rssi } }

    val candidates = strongestMatches.asSequence()
        .mapNotNull { (signal, point) ->
            val lat = point.latitude ?: return@mapNotNull null
            val lon = point.longitude ?: return@mapNotNull null
            val age = now - point.lastSeen
            if (signal.type !in setOf("wifi", "cell", "ble") ||
                !lat.isFinite() || lat !in -90.0..90.0 ||
                !lon.isFinite() || lon !in -180.0..180.0 ||
                age !in 0..radioAnchorMaxAgeMillis(signal.type) ||
                point.positionSource.equals("local-radio-estimate", ignoreCase = true) ||
                point.positionSource.equals("radio-estimate", ignoreCase = true)) return@mapNotNull null
            val baseAccuracy = (point.accuracyMeters ?: 250.0).takeIf { it.isFinite() && it > 0.0 }
                ?.coerceIn(20.0, 50_000.0) ?: 250.0
            val accuracy = (baseAccuracy + radioAnchorAgePenaltyMeters(signal.type, age))
                .coerceIn(20.0, 50_000.0)
            val accuracyFactor = (100.0 / accuracy).pow(0.8).coerceIn(0.12, 3.5)
            val rssiFactor = exp((signal.rssi.coerceIn(-110, -25) + 70.0) / 35.0).coerceIn(0.55, 1.8)
            val typeFactor = radioTypeWeight(signal.type)
            val sourceFactor = when (point.positionSource.lowercase(Locale.ROOT)) {
                "manual-edit" -> 1.2
                "wigle-import", "neostumbler-import" -> 0.85
                "strongest-signal-sample" -> 0.95
                else -> 1.0
            }
            val weight = accuracyFactor * rssiFactor * typeFactor * sourceFactor
            WeightedRadioAnchor(signal, point, lat, lon, accuracy, weight)
        }.toList()
    if (candidates.isEmpty()) return null

    val typeCaps = mapOf("wifi" to 6.0, "cell" to 2.5, "ble" to 3.0)
    val rawTypeWeights = candidates.groupBy { it.signal.type }.mapValues { (_, group) ->
        group.sumOf { it.weight }
    }
    val normalized = candidates.map { candidate ->
        val totalForType = rawTypeWeights[candidate.signal.type] ?: candidate.weight
        val cap = typeCaps[candidate.signal.type] ?: 1.0
        candidate.copy(weight = candidate.weight * (cap / totalForType).coerceAtMost(1.0))
    }

    fun neighborhoodRadius(a: WeightedRadioAnchor, b: WeightedRadioAnchor): Double {
        val combinedAccuracy = a.accuracyMeters + b.accuracyMeters
        return when {
            a.signal.type == "cell" || b.signal.type == "cell" ->
                (combinedAccuracy * 2.0 + 400.0).coerceIn(1_500.0, 5_000.0)
            a.signal.type == "ble" && b.signal.type == "ble" ->
                (combinedAccuracy * 1.2 + 100.0).coerceIn(150.0, 450.0)
            a.signal.type == "ble" || b.signal.type == "ble" ->
                (combinedAccuracy * 1.5 + 100.0).coerceIn(250.0, 1_000.0)
            else -> (combinedAccuracy * 1.5 + 100.0).coerceIn(250.0, 1_500.0)
        }
    }

    val bestSeed = normalized.maxByOrNull { seed ->
        val neighbors = normalized.filter { candidate ->
            radioDistanceMeters(seed.latitude, seed.longitude, candidate.latitude, candidate.longitude) <=
                neighborhoodRadius(seed, candidate)
        }
        val support = neighbors.sumOf { candidate ->
            val distance = radioDistanceMeters(seed.latitude, seed.longitude, candidate.latitude, candidate.longitude)
            candidate.weight * (1.0 - 0.30 * distance / neighborhoodRadius(seed, candidate))
        }
        support + neighbors.size * 0.8
    } ?: return null
    val inliers = normalized.filter { candidate ->
        radioDistanceMeters(bestSeed.latitude, bestSeed.longitude, candidate.latitude, candidate.longitude) <=
            neighborhoodRadius(bestSeed, candidate)
    }
    if (normalized.size > 1 && inliers.size < 2) return null
    val allWeight = normalized.sumOf { it.weight }.coerceAtLeast(1e-12)
    val inlierWeight = inliers.sumOf { it.weight }
    if (normalized.size > 1 && inlierWeight / allWeight < 0.30) return null

    val weightedLocations = inliers.map {
        WeightedRadioLocation(it.latitude, it.longitude, it.accuracyMeters, it.weight)
    }
    val center = weightedRadioCenter(weightedLocations) ?: return null
    val totalWeight = weightedLocations.sumOf { it.weight }.coerceAtLeast(1e-12)
    val spreadSquared = weightedLocations.sumOf {
        it.weight * radioDistanceMeters(center.first, center.second, it.latitude, it.longitude).pow(2.0)
    } / totalWeight
    val fixErrorSquared = weightedLocations.sumOf { it.weight * it.accuracyMeters.pow(2.0) } / totalWeight
    val averageRssi = inliers.map { it.signal.rssi.toDouble() }.average()
    val sparsePenalty = max(0, 3 - inliers.size) * 180.0
    val weakPenalty = ((-75.0 - averageRssi).coerceAtLeast(0.0) * 7.0)
    val discardedPenalty = (normalized.size - inliers.size) * 100.0
    val accuracy = (sqrt(spreadSquared + fixErrorSquared) + sparsePenalty + weakPenalty + discardedPenalty)
        .coerceIn(80.0, 50_000.0)

    return RadioEstimate(
        latitude = center.first,
        longitude = center.second,
        accuracyMeters = accuracy,
        updatedAt = now,
        fingerprint = radioSignalHash(inliers.map { it.signal }),
        fallbackUsed = true,
        matchedCount = inliers.size,
        matchedRadioTypes = inliers.map { it.signal.type }.toSet(),
        matchedRadioIdentifiers = inliers.map {
            "${it.signal.type}|${canonicalRadioIdentifier(it.signal.identifier)}"
        }.toSet()
    )
}

/**
 * Radio scans, matched coordinates, point aliases and history stay in app-private SQLite.
 * This database class has no HTTP client and never sends wireless identifiers to a service.
 * Pass a null database name to use an isolated in-memory database.
 */
class LocalRadioDatabase(context: Context, databaseName: String? = DB_NAME) : SQLiteOpenHelper(context.applicationContext, databaseName, null, DB_VERSION) {
    private val appContext = context.applicationContext

    private data class FingerprintCacheEntry(
        val generation: Long,
        val loadedAtNanos: Long,
        val candidateTimestamps: List<Long>,
        val result: FingerprintSampleLoadResult
    )
    private val fingerprintCacheLock = Any()
    private val fingerprintCache = LinkedHashMap<String, FingerprintCacheEntry>()

    init {
        // WAL allows readers to keep working while the serialized scan writer commits updates.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        if (!db.isReadOnly) {
            purgeRadioDeletionUndo(db)
            // Recover an incomplete/externally modified v23 database without changing its version
            // or touching existing site rows. The helper is idempotent and uses IF NOT EXISTS.
            val hasCellSiteBatches = db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'cell_site_batches' LIMIT 1",
                null
            ).use { it.moveToFirst() }
            if (!hasCellSiteBatches) createCellSiteTables(db)
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        createRadioSourcesTable(db)
        createOpenCellIdCellsTable(db)
        createRadioSourceSegmentSettingsTable(db)
        createRadioAutoRefinementTables(db)
        ensureLocalSource(db)
        db.execSQL("""
            CREATE TABLE radio_points (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                radio_type TEXT NOT NULL, identifier TEXT NOT NULL,
                label TEXT NOT NULL DEFAULT '', ssid TEXT NOT NULL DEFAULT '', notes TEXT NOT NULL DEFAULT '',
                latitude REAL, longitude REAL, accuracy REAL,
                last_rssi INTEGER NOT NULL DEFAULT -100, peak_rssi INTEGER NOT NULL DEFAULT -120, frequency INTEGER NOT NULL DEFAULT 0,
                first_seen INTEGER NOT NULL, last_seen INTEGER NOT NULL,
                sightings INTEGER NOT NULL DEFAULT 1, position_source TEXT NOT NULL DEFAULT 'unknown',
                source_id INTEGER REFERENCES radio_sources(id) ON DELETE SET NULL,
                position_observed_at INTEGER,
                wifi_mld_mac TEXT,
                UNIQUE(radio_type, identifier)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX radio_points_last_seen ON radio_points(last_seen DESC)")
        db.execSQL("""
            CREATE TABLE radio_observations (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                radio_type TEXT NOT NULL, identifier TEXT NOT NULL,
                latitude REAL, longitude REAL, accuracy REAL,
                rssi INTEGER NOT NULL, frequency INTEGER NOT NULL,
                observed_at INTEGER NOT NULL, position_source TEXT NOT NULL,
                source_id INTEGER NOT NULL REFERENCES radio_sources(id) ON DELETE CASCADE,
                quality_status TEXT NOT NULL DEFAULT 'trusted',
                quality_reason TEXT NOT NULL DEFAULT ''
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX radio_obs_quality ON radio_observations(quality_status, radio_type, identifier)")
        db.execSQL("CREATE INDEX radio_obs_time ON radio_observations(observed_at DESC)")
        db.execSQL("CREATE INDEX radio_obs_source_time ON radio_observations(source_id, observed_at DESC)")
        db.execSQL("CREATE INDEX radio_obs_radio_time ON radio_observations(radio_type, identifier, observed_at DESC)")
        createRadioObservationCompactMacIndex(db)
        createRadioFingerprintPerformanceSupport(db)
        db.execSQL("CREATE INDEX radio_obs_import_dedupe ON radio_observations(source_id, radio_type, identifier, observed_at, rssi, frequency)")
        db.execSQL("CREATE INDEX radio_points_source ON radio_points(source_id)")
        createCellObservationDetailsTable(db)
        createCellSiteTables(db)
        createOpenStreetMapCellSiteTables(db)
        createWifiNetworkGroupTables(db)
        db.execSQL("""
            CREATE TABLE scan_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                scanned_at INTEGER NOT NULL, wifi_count INTEGER NOT NULL, cell_count INTEGER NOT NULL,
                ble_count INTEGER NOT NULL, matched_count INTEGER NOT NULL,
                latitude REAL, longitude REAL, accuracy REAL, mode TEXT NOT NULL, recorded INTEGER NOT NULL,
                fingerprint TEXT NOT NULL DEFAULT '', fallback_used INTEGER NOT NULL DEFAULT 0,
                matched_radio_types TEXT NOT NULL DEFAULT '', contributing_sources TEXT NOT NULL DEFAULT '',
                reference_source TEXT NOT NULL DEFAULT '', reference_accuracy REAL,
                source_conflict INTEGER NOT NULL DEFAULT 0, ambiguous_fingerprint INTEGER NOT NULL DEFAULT 0
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX scan_history_time ON scan_history(scanned_at DESC)")
        createRadioDeletionUndoTables(db)
        createTransmitterGroundTruthTable(db)
        createCellSiteGroundTruthTable(db)
        createRadioAccuracyCalibrationTable(db)
    }

    private fun createCellSiteGroundTruthTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS cell_site_ground_truth (
                site_id INTEGER PRIMARY KEY REFERENCES cell_sites(id) ON DELETE CASCADE,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    fun saveCellSiteGroundTruth(siteId: Long, stableKey: String, latitude: Double, longitude: Double): TransmitterGroundTruth? {
        if (stableKey.isBlank() || !latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0) return null
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM cell_sites WHERE id = ? AND stable_key = ?", arrayOf(siteId.toString(), stableKey))
            .use { it.moveToFirst() }
        if (!exists) return null
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("site_id", siteId); put("latitude", latitude); put("longitude", longitude); put("created_at", now)
        }
        if (db.insertWithOnConflict("cell_site_ground_truth", null, values, SQLiteDatabase.CONFLICT_REPLACE) < 0L) return null
        return TransmitterGroundTruth(siteId, "cell-site", stableKey, "Сотовая площадка", latitude, longitude, now)
    }

    fun getCellSiteGroundTruth(siteId: Long): TransmitterGroundTruth? =
        readableDatabase.rawQuery(
            "SELECT s.id, s.stable_key, g.latitude, g.longitude, g.created_at FROM cell_site_ground_truth g " +
                "JOIN cell_sites s ON s.id = g.site_id WHERE g.site_id = ?",
            arrayOf(siteId.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else TransmitterGroundTruth(
                cursor.getLong(0), "cell-site", cursor.getString(1), "Сотовая площадка",
                cursor.getDouble(2), cursor.getDouble(3), cursor.getLong(4)
            )
        }

    private fun createRadioAccuracyCalibrationTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS radio_accuracy_samples (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                provider TEXT NOT NULL,
                predicted_accuracy REAL NOT NULL CHECK(predicted_accuracy > 0),
                error_bound REAL NOT NULL CHECK(error_bound >= 0),
                location_bucket TEXT NOT NULL,
                recorded_at INTEGER NOT NULL,
                time_bucket INTEGER NOT NULL,
                UNIQUE(provider, location_bucket, time_bucket)
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS radio_accuracy_provider_time ON radio_accuracy_samples(provider, recorded_at DESC)")
    }

    private fun createTransmitterGroundTruthTable(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS transmitter_ground_truth (
                point_id INTEGER PRIMARY KEY REFERENCES radio_points(id) ON DELETE CASCADE,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                accuracy REAL NOT NULL DEFAULT 25.0,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
    }

    fun saveTransmitterGroundTruth(
        pointId: Long,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double = 25.0
    ): TransmitterGroundTruth? {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..100_000.0) return null
        val db = writableDatabase
        val point = findPoint(pointId) ?: return null
        if (point.type !in setOf("wifi", "cell", "ble")) return null
        val now = System.currentTimeMillis()
        // Ground truth is independent of the radio point's calculated/observed position.
        val values = ContentValues().apply {
            put("point_id", pointId)
            put("latitude", latitude)
            put("longitude", longitude)
            put("accuracy", accuracyMeters)
            put("created_at", now)
        }
        if (db.insertWithOnConflict("transmitter_ground_truth", null, values, SQLiteDatabase.CONFLICT_REPLACE) < 0L) return null
        return TransmitterGroundTruth(point.id, point.type, point.identifier, point.ssid.ifBlank { point.label }, latitude, longitude, now, accuracyMeters)
    }

    /** Saves a manually placed receiver-location sample; it never creates transmitter ground truth. */
    fun saveManualRadioObservation(
        signal: RadioSignal,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double
    ): Long? {
        if (signal.type !in setOf("wifi", "cell", "ble") || signal.identifier.isBlank() ||
            !latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..100_000.0 ||
            signal.rssi !in -127..0
        ) return null

        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val identifier = canonicalIdentifier(signal.identifier)
            val sourceId = ensureLocalSource(db)
            val inserted = insertObservationIfAbsent(
                db, signal.type, identifier, now, latitude, longitude, accuracyMeters,
                signal.rssi, signal.frequency.coerceAtLeast(0), "user-confirmed", sourceId
            )
            if (!inserted) return null
            upsertImportedPoint(
                db, signal.type, identifier, signal.ssid.ifBlank { identifier },
                latitude, longitude, accuracyMeters, signal.rssi,
                signal.frequency.coerceAtLeast(0), now, "user-confirmed", sourceId
            )
            val point = findPoint(db, signal.type, identifier) ?: return null
            db.setTransactionSuccessful()
            return point.id
        } finally {
            db.endTransaction()
        }
    }

    /** Deletes one observation belonging to the supplied radio point and synchronizes its count. */
    fun deleteRadioObservation(pointId: Long, observationId: Long): Boolean {
        if (pointId <= 0L || observationId <= 0L) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            val identity = db.rawQuery(
                "SELECT radio_type, identifier FROM radio_points WHERE id = ?",
                arrayOf(pointId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) to cursor.getString(1) else null
            } ?: return false
            val deleted = db.delete(
                "radio_observations",
                "id = ? AND radio_type = ? AND identifier = ?",
                arrayOf(observationId.toString(), identity.first, identity.second)
            )
            if (deleted != 1) return false
            db.delete("cell_observation_details", "observation_id = ?", arrayOf(observationId.toString()))
            val count = db.rawQuery(
                "SELECT COUNT(*) FROM radio_observations WHERE radio_type = ? AND identifier = ?",
                arrayOf(identity.first, identity.second)
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            val remaining = ArrayList<RadioPointObservation>()
            db.rawQuery(
                "SELECT id, observed_at, latitude, longitude, accuracy, rssi, frequency, position_source " +
                    "FROM radio_observations WHERE radio_type = ? AND identifier = ? ORDER BY observed_at DESC",
                arrayOf(identity.first, identity.second)
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    remaining.add(
                        RadioPointObservation(
                            id = cursor.getLong(0),
                            observedAt = cursor.getLong(1),
                            latitude = if (cursor.isNull(2)) null else cursor.getDouble(2),
                            longitude = if (cursor.isNull(3)) null else cursor.getDouble(3),
                            accuracyMeters = if (cursor.isNull(4)) null else cursor.getDouble(4),
                            rssi = cursor.getInt(5),
                            frequency = cursor.getInt(6),
                            positionSource = cursor.getString(7).orEmpty()
                        )
                    )
                }
            }
            val currentPoint = findPoint(db, identity.first, identity.second)
            val summary = ContentValues().apply {
                put("sightings", count)
                if (currentPoint?.positionSource != "manual-edit") {
                    val center = estimateObservationCenter(remaining)
                    if (center != null) {
                        put("latitude", center.latitude)
                        put("longitude", center.longitude)
                        put("accuracy", center.accuracyMeters)
                        put("position_source", "observation-center")
                    } else {
                        putNull("latitude")
                        putNull("longitude")
                        putNull("accuracy")
                        put("position_source", "unlocated")
                    }
                    putNull("source_id")
                    putNull("position_observed_at")
                }
            }
            db.update("radio_points", summary, "id = ?", arrayOf(pointId.toString()))
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    /** Creates a local radio record when needed and pins its manually surveyed reference point. */
    fun saveManualRadioGroundTruth(
        signal: RadioSignal,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double
    ): TransmitterGroundTruth? {
        if (signal.type !in setOf("wifi", "cell", "ble") || signal.identifier.isBlank() ||
            !latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..100_000.0 ||
            signal.rssi !in -127..0) return null
        val db = writableDatabase
        db.beginTransaction()
        try {
            val canonical = canonicalIdentifier(signal.identifier)
            var point = findPoint(db, signal.type, canonical)
            val now = System.currentTimeMillis()
            if (point == null) {
                val label = signal.ssid.ifBlank { canonical }
                val values = ContentValues().apply {
                    put("radio_type", signal.type)
                    put("identifier", canonical)
                    put("label", label)
                    put("ssid", signal.ssid)
                    put("notes", "")
                    // Keep the calculated radio position empty until actual observations locate it.
                    put("last_rssi", signal.rssi)
                    put("peak_rssi", signal.rssi)
                    put("frequency", signal.frequency.coerceAtLeast(0))
                    put("first_seen", now)
                    put("last_seen", now)
                    put("sightings", 1)
                }
                val insertedId = db.insertWithOnConflict("radio_points", null, values, SQLiteDatabase.CONFLICT_IGNORE)
                if (insertedId < 0L) return null
                point = findPoint(db, signal.type, canonical) ?: return null
            } else {
                // Updating a reference point must not overwrite the calculated radio position.
                db.execSQL(
                    "UPDATE radio_points SET last_seen = MAX(last_seen, ?) WHERE id = ?",
                    arrayOf(now, point.id)
                )
                point = findPoint(db, signal.type, canonical) ?: return null
            }
            val truth = ContentValues().apply {
                put("point_id", point.id)
                put("latitude", latitude)
                put("longitude", longitude)
                put("accuracy", accuracyMeters)
                put("created_at", now)
            }
            if (db.insertWithOnConflict("transmitter_ground_truth", null, truth, SQLiteDatabase.CONFLICT_REPLACE) < 0L) return null
            db.setTransactionSuccessful()
            return TransmitterGroundTruth(point.id, point.type, point.identifier, point.ssid.ifBlank { point.label }, latitude, longitude, now, accuracyMeters)
        } finally {
            db.endTransaction()
        }
    }

    fun getTransmitterGroundTruth(pointId: Long): TransmitterGroundTruth? =
        readableDatabase.rawQuery(
            "SELECT p.id, p.radio_type, p.identifier, COALESCE(NULLIF(p.ssid, ''), p.label, ''), g.latitude, g.longitude, g.created_at, g.accuracy " +
                "FROM transmitter_ground_truth g JOIN radio_points p ON p.id = g.point_id WHERE g.point_id = ?",
            arrayOf(pointId.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else TransmitterGroundTruth(
                cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getString(3),
                cursor.getDouble(4), cursor.getDouble(5), cursor.getLong(6), cursor.getDouble(7)
            )
        }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Additive migration preserves points, observations and scan history.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE radio_points ADD COLUMN ssid TEXT NOT NULL DEFAULT ''")
            db.execSQL("UPDATE radio_points SET ssid = label WHERE radio_type = 'wifi' AND position_source = 'wigle-import' AND ssid = ''")
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE radio_points ADD COLUMN peak_rssi INTEGER NOT NULL DEFAULT -120")
            db.execSQL("UPDATE radio_points SET peak_rssi = last_rssi WHERE peak_rssi = -120")
        }
        if (oldVersion < 4) {
            normalizeIdentifiersAndMergeDuplicates(db)
        }
        if (oldVersion < 5) {
            createRadioSourcesTable(db)
            val localId = ensureLocalSource(db)
            val oldWigleBounds = db.rawQuery(
                "SELECT MIN(observed_at), MAX(observed_at) FROM radio_observations WHERE LOWER(position_source) LIKE 'wigle%'", null
            ).use { cursor ->
                if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0).coerceAtLeast(0L) to cursor.getLong(1).coerceAtLeast(0L) else null
            }
            val hasLegacyWiglePoints = db.rawQuery(
                "SELECT 1 FROM radio_points WHERE LOWER(position_source) LIKE 'wigle%' LIMIT 1", null
            ).use { it.moveToFirst() }
            val importedId = if (oldWigleBounds != null || hasLegacyWiglePoints) {
                val now = System.currentTimeMillis()
                val values = ContentValues().apply {
                    put("kind", "wigle"); put("name", "WiGLE — импорт до версии 0.5")
                    put("created_at", oldWigleBounds?.first ?: now)
                    put("last_seen", oldWigleBounds?.second ?: now)
                    put("enabled", 1); put("trust_weight", 1.0)
                }
                db.insert("radio_sources", null, values).takeIf { it > 0L }
            } else null
            db.execSQL("ALTER TABLE radio_points ADD COLUMN source_id INTEGER REFERENCES radio_sources(id) ON DELETE SET NULL")
            db.execSQL("ALTER TABLE radio_observations ADD COLUMN source_id INTEGER REFERENCES radio_sources(id) ON DELETE CASCADE")
            val legacyImportId = importedId ?: localId
            db.execSQL("UPDATE radio_points SET source_id = CASE WHEN position_source = 'manual-edit' THEN NULL " +
                "WHEN LOWER(position_source) LIKE 'wigle%' THEN $legacyImportId ELSE $localId END")
            db.execSQL("UPDATE radio_observations SET source_id = CASE WHEN LOWER(position_source) LIKE 'wigle%' " +
                "THEN $legacyImportId ELSE $localId END")
            db.execSQL("CREATE INDEX radio_obs_source_time ON radio_observations(source_id, observed_at DESC)")
            db.execSQL("CREATE INDEX radio_points_source ON radio_points(source_id)")
        }
        if (oldVersion < 6) {
            db.execSQL("ALTER TABLE radio_points ADD COLUMN position_observed_at INTEGER")
            // Existing selected coordinates predate per-coordinate provenance. last_seen is the safest
            // available timestamp; future writes record the actual position-source observation time.
            db.execSQL("UPDATE radio_points SET position_observed_at = last_seen " +
                "WHERE source_id IS NOT NULL AND latitude IS NOT NULL AND longitude IS NOT NULL " +
                "AND position_source <> 'manual-edit'")
        }
        if (oldVersion < 7) {
            createRadioSourceSegmentSettingsTable(db)
        }
        if (oldVersion < 8) {
            createRadioDeletionUndoTables(db)
        }
        if (oldVersion < 9) {
            // Supports radio-key lookups plus the observation-time window used by fingerprints.
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS radio_obs_radio_time " +
                    "ON radio_observations(radio_type, identifier, observed_at DESC)"
            )
        }
        if (oldVersion < 10) {
            // Isolated catalogue: tower coordinates must not become handset fingerprints.
            createOpenCellIdCellsTable(db)
        }
        if (oldVersion < 11) {
            // Speeds up the exact duplicate check performed for each imported observation.
            db.execSQL("CREATE INDEX IF NOT EXISTS radio_obs_import_dedupe " +
                "ON radio_observations(source_id, radio_type, identifier, observed_at, rssi, frequency)")
        }
        if (oldVersion < 12) {
            // Independent, deletable estimates stay outside radio_observations and detector training.
            createRadioAutoRefinementTables(db)
        }
        if (oldVersion < 13 && "wifi_mld_mac" !in tableColumns(db, "radio_points")) {
            // MLD identity is optional; the presence check also makes older-version recovery safe.
            db.execSQL("ALTER TABLE radio_points ADD COLUMN wifi_mld_mac TEXT")
        }
        if (oldVersion < 14) {
            createWifiNetworkGroupTables(db)
        }
        if (oldVersion < 15) {
            createCellObservationDetailsTable(db)
        }
        if (oldVersion < 16) {
            createCellSiteTables(db)
        }
        if (oldVersion < 17) {
            createOpenStreetMapCellSiteTables(db)
        }
        if (oldVersion < 18 &&
            "timing_advance_position_delta_ms" !in tableColumns(db, "cell_observation_details")
        ) {
            db.execSQL(
                "ALTER TABLE cell_observation_details ADD COLUMN timing_advance_position_delta_ms INTEGER " +
                    "CHECK(timing_advance_position_delta_ms IS NULL OR timing_advance_position_delta_ms >= 0)"
            )
        }
        if (oldVersion < 19) {
            createCellSiteSectorTables(db)
        }
        if (oldVersion < 20) {
            createRadioObservationCompactMacIndex(db)
        }
        if (oldVersion < 21) {
            createRadioFingerprintPerformanceSupport(db)
        }
        if (oldVersion < 22) createTransmitterGroundTruthTable(db)
        if (oldVersion < 23) createCellSiteGroundTruthTable(db)
        if (oldVersion < 24 && "accuracy" !in tableColumns(db, "transmitter_ground_truth")) {
            db.execSQL("ALTER TABLE transmitter_ground_truth ADD COLUMN accuracy REAL NOT NULL DEFAULT 25.0")
        }
        if (oldVersion < 25) createRadioAccuracyCalibrationTable(db)
        if (oldVersion < 26) {
            val observationColumns = tableColumns(db, "radio_observations")
            if ("quality_status" !in observationColumns) {
                db.execSQL("ALTER TABLE radio_observations ADD COLUMN quality_status TEXT NOT NULL DEFAULT 'trusted'")
            }
            if ("quality_reason" !in observationColumns) {
                db.execSQL("ALTER TABLE radio_observations ADD COLUMN quality_reason TEXT NOT NULL DEFAULT ''")
            }
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS radio_obs_quality " +
                    "ON radio_observations(quality_status, radio_type, identifier)"
            )
        }
        if (oldVersion < 27) {
            val columns = tableColumns(db, "scan_history")
            if ("fingerprint" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN fingerprint TEXT NOT NULL DEFAULT ''")
            if ("fallback_used" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN fallback_used INTEGER NOT NULL DEFAULT 0")
            if ("matched_radio_types" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN matched_radio_types TEXT NOT NULL DEFAULT ''")
            if ("contributing_sources" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN contributing_sources TEXT NOT NULL DEFAULT ''")
            if ("reference_source" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN reference_source TEXT NOT NULL DEFAULT ''")
            if ("reference_accuracy" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN reference_accuracy REAL")
            if ("source_conflict" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN source_conflict INTEGER NOT NULL DEFAULT 0")
            if ("ambiguous_fingerprint" !in columns) db.execSQL("ALTER TABLE scan_history ADD COLUMN ambiguous_fingerprint INTEGER NOT NULL DEFAULT 0")
        }
    }


    private fun createOpenStreetMapCellSiteTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_osm_queue (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                request_key TEXT NOT NULL UNIQUE,
                site_stable_key TEXT NOT NULL,
                latitude REAL NOT NULL CHECK(latitude BETWEEN -90 AND 90),
                longitude REAL NOT NULL CHECK(longitude BETWEEN -180 AND 180),
                radius_m INTEGER NOT NULL CHECK(radius_m BETWEEN 100 AND 5000),
                status TEXT NOT NULL CHECK(status IN ('pending','in_progress','completed','not_found','failed')),
                attempt_count INTEGER NOT NULL DEFAULT 0 CHECK(attempt_count >= 0),
                created_at INTEGER NOT NULL CHECK(created_at >= 0),
                updated_at INTEGER NOT NULL CHECK(updated_at >= 0),
                next_attempt_at INTEGER NOT NULL CHECK(next_attempt_at >= 0),
                last_attempt_at INTEGER,
                completed_at INTEGER,
                last_http_status INTEGER,
                last_message TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_osm_queue_due " +
                "ON cell_osm_queue(status, next_attempt_at, created_at)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_osm_objects (
                object_key TEXT PRIMARY KEY,
                element_type TEXT NOT NULL CHECK(element_type IN ('node','way','relation')),
                osm_id INTEGER NOT NULL CHECK(osm_id > 0),
                latitude REAL NOT NULL CHECK(latitude BETWEEN -90 AND 90),
                longitude REAL NOT NULL CHECK(longitude BETWEEN -180 AND 180),
                coordinate_uncertainty_m REAL NOT NULL CHECK(coordinate_uncertainty_m > 0),
                man_made TEXT,
                tower_type TEXT,
                mobile_phone_capable INTEGER CHECK(mobile_phone_capable IS NULL OR mobile_phone_capable IN (0,1)),
                telecom TEXT,
                operator TEXT,
                name TEXT,
                height_m REAL CHECK(height_m IS NULL OR height_m BETWEEN 0.1 AND 1000),
                checked_at INTEGER NOT NULL CHECK(checked_at >= 0),
                expires_at INTEGER NOT NULL CHECK(expires_at >= checked_at),
                last_request_key TEXT NOT NULL,
                UNIQUE(element_type, osm_id)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_osm_objects_expiry " +
                "ON cell_osm_objects(expires_at, element_type, osm_id)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_osm_attempts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                task_id INTEGER NOT NULL REFERENCES cell_osm_queue(id) ON DELETE CASCADE,
                attempted_at INTEGER NOT NULL CHECK(attempted_at >= 0),
                result_status TEXT NOT NULL DEFAULT 'started' CHECK(result_status IN (
                    'started','found','not_found','rate_limited','temporary_error',
                    'invalid_request','invalid_response'
                ))
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_osm_attempts_time " +
                "ON cell_osm_attempts(attempted_at DESC, task_id)"
        )
    }


    private fun createCellSiteTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_sites (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                stable_key TEXT NOT NULL UNIQUE,
                latitude REAL NOT NULL CHECK(latitude BETWEEN -90 AND 90),
                longitude REAL NOT NULL CHECK(longitude BETWEEN -180 AND 180),
                uncertainty_m REAL NOT NULL CHECK(uncertainty_m > 0),
                confidence REAL NOT NULL CHECK(confidence BETWEEN 0 AND 1),
                locked_by_user INTEGER NOT NULL DEFAULT 0 CHECK(locked_by_user IN (0,1)),
                algorithm_version TEXT NOT NULL,
                calculated_at INTEGER NOT NULL CHECK(calculated_at >= 0),
                batch_id TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_site_links (
                identity_key TEXT PRIMARY KEY,
                site_id INTEGER NOT NULL REFERENCES cell_sites(id) ON DELETE CASCADE,
                rat TEXT NOT NULL CHECK(rat IN ('gsm','wcdma','lte','nr')),
                mcc TEXT NOT NULL CHECK(length(mcc) = 3),
                mnc TEXT NOT NULL CHECK(length(mnc) BETWEEN 1 AND 3),
                mnc_length_known INTEGER NOT NULL CHECK(mnc_length_known IN (0,1)),
                area_code INTEGER NOT NULL CHECK(area_code >= 0),
                cell_id INTEGER NOT NULL CHECK(cell_id > 0)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_site_links_site " +
                "ON cell_site_links(site_id, rat, mcc, mnc, area_code, cell_id)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_sites_updated " +
                "ON cell_sites(calculated_at DESC, id DESC)"
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_site_batches (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                batch_id TEXT NOT NULL UNIQUE,
                calculated_at INTEGER NOT NULL CHECK(calculated_at >= 0),
                algorithm_version TEXT NOT NULL,
                candidate_site_count INTEGER NOT NULL CHECK(candidate_site_count >= 0),
                inserted_count INTEGER NOT NULL CHECK(inserted_count >= 0),
                updated_count INTEGER NOT NULL CHECK(updated_count >= 0),
                removed_count INTEGER NOT NULL CHECK(removed_count >= 0)
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_site_batches_time " +
                "ON cell_site_batches(calculated_at DESC, id DESC)"
        )
        createCellSiteSectorTables(db)
    }

    private fun createCellSiteSectorTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_site_sectors (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                identity_key TEXT NOT NULL UNIQUE,
                site_id INTEGER NOT NULL REFERENCES cell_sites(id) ON DELETE CASCADE,
                rat TEXT NOT NULL CHECK(rat IN ('gsm','wcdma','lte','nr')),
                mcc TEXT NOT NULL CHECK(length(mcc) = 3),
                mnc TEXT NOT NULL CHECK(length(mnc) BETWEEN 2 AND 3),
                area_code INTEGER NOT NULL CHECK(area_code >= 0),
                cell_id INTEGER NOT NULL CHECK(cell_id > 0),
                azimuth_degrees REAL NOT NULL CHECK(azimuth_degrees >= 0 AND azimuth_degrees < 360),
                width_degrees REAL NOT NULL CHECK(width_degrees > 0 AND width_degrees <= 360),
                confidence REAL NOT NULL CHECK(confidence BETWEEN 0 AND 1),
                sample_count INTEGER NOT NULL CHECK(sample_count >= 18),
                occupied_bearing_bins INTEGER NOT NULL CHECK(occupied_bearing_bins >= 3),
                signal_contrast_db REAL NOT NULL CHECK(signal_contrast_db >= 0),
                model_direction_spread_degrees REAL NOT NULL CHECK(model_direction_spread_degrees BETWEEN 0 AND 90),
                receiver_profile_id TEXT NOT NULL CHECK(length(receiver_profile_id) > 0),
                frequency_keys TEXT NOT NULL,
                algorithm_version TEXT NOT NULL,
                calculated_at INTEGER NOT NULL CHECK(calculated_at >= 0),
                batch_id TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_site_sectors_site " +
                "ON cell_site_sectors(site_id, azimuth_degrees, id)"
        )
    }


    private fun createCellObservationDetailsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS cell_observation_details (
                observation_id INTEGER PRIMARY KEY
                    REFERENCES radio_observations(id) ON DELETE CASCADE,
                rat TEXT NOT NULL CHECK(rat IN ('gsm','wcdma','lte','nr')),
                mcc TEXT NOT NULL CHECK(length(mcc) = 3),
                mnc TEXT NOT NULL CHECK(length(mnc) BETWEEN 1 AND 3),
                mnc_length_known INTEGER NOT NULL DEFAULT 0 CHECK(mnc_length_known IN (0,1)),
                area_code INTEGER NOT NULL CHECK(area_code >= 0),
                cell_id INTEGER NOT NULL CHECK(cell_id > 0),
                channel_number INTEGER CHECK(channel_number IS NULL OR channel_number >= 0),
                bsic INTEGER,
                psc INTEGER,
                pci INTEGER,
                rsrp_dbm INTEGER,
                rsrq_db INTEGER,
                sinr_db INTEGER,
                rscp_dbm INTEGER,
                ecno_db INTEGER,
                timing_advance_value INTEGER,
                timing_advance_unit TEXT,
                timing_advance_position_delta_ms INTEGER CHECK(
                    timing_advance_position_delta_ms IS NULL OR timing_advance_position_delta_ms >= 0
                ),
                CHECK((timing_advance_value IS NULL AND timing_advance_unit IS NULL) OR
                      (timing_advance_value >= 0 AND timing_advance_unit IS NOT NULL))
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS cell_observation_identity " +
                "ON cell_observation_details(rat, mcc, mnc, mnc_length_known, area_code, cell_id)"
        )
    }

    private fun saveCellObservationDetails(
        db: SQLiteDatabase,
        observationId: Long,
        metadata: CellSignalMetadata
    ) {
        val values = ContentValues().apply {
            put("observation_id", observationId)
            put("rat", metadata.technology.token)
            put("mcc", metadata.mcc)
            put("mnc", metadata.mnc)
            put("mnc_length_known", if (metadata.mncLengthKnown) 1 else 0)
            put("area_code", metadata.areaCode)
            put("cell_id", metadata.cellId)
            put("channel_number", metadata.channelNumber)
            put("bsic", metadata.bsic)
            put("psc", metadata.psc)
            put("pci", metadata.pci)
            put("rsrp_dbm", metadata.rsrpDbm)
            put("rsrq_db", metadata.rsrqDb)
            put("sinr_db", metadata.sinrDb)
            put("rscp_dbm", metadata.rscpDbm)
            put("ecno_db", metadata.ecNoDb)
            put("timing_advance_value", metadata.timingAdvanceValue)
            put("timing_advance_unit", metadata.timingAdvanceUnit)
            put("timing_advance_position_delta_ms", metadata.timingAdvancePositionDeltaMillis)
        }
        db.insertWithOnConflict(
            "cell_observation_details",
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    private fun copyCellObservationDetails(
        sourceDb: SQLiteDatabase,
        sourceObservationId: Long,
        targetDb: SQLiteDatabase,
        targetObservationId: Long
    ) {
        sourceDb.rawQuery(
            "SELECT * FROM cell_observation_details WHERE observation_id = ?",
            arrayOf(sourceObservationId.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) return
            val values = ContentValues().apply {
                put("observation_id", targetObservationId)
                put("rat", cursor.getString(cursor.getColumnIndexOrThrow("rat")))
                put("mcc", cursor.getString(cursor.getColumnIndexOrThrow("mcc")))
                put("mnc", cursor.getString(cursor.getColumnIndexOrThrow("mnc")))
                put("mnc_length_known", cursor.getInt(cursor.getColumnIndexOrThrow("mnc_length_known")))
                put("area_code", cursor.getLong(cursor.getColumnIndexOrThrow("area_code")))
                put("cell_id", cursor.getLong(cursor.getColumnIndexOrThrow("cell_id")))
                putNullableInt(cursor, this, "channel_number")
                putNullableInt(cursor, this, "bsic")
                putNullableInt(cursor, this, "psc")
                putNullableInt(cursor, this, "pci")
                putNullableInt(cursor, this, "rsrp_dbm")
                putNullableInt(cursor, this, "rsrq_db")
                putNullableInt(cursor, this, "sinr_db")
                putNullableInt(cursor, this, "rscp_dbm")
                putNullableInt(cursor, this, "ecno_db")
                putNullableInt(cursor, this, "timing_advance_value")
                put("timing_advance_unit", cursor.getString(cursor.getColumnIndexOrThrow("timing_advance_unit")))
                val timingDeltaIndex = cursor.getColumnIndex("timing_advance_position_delta_ms")
                if (timingDeltaIndex >= 0 && !cursor.isNull(timingDeltaIndex)) {
                    put("timing_advance_position_delta_ms", cursor.getLong(timingDeltaIndex))
                }
            }
            targetDb.insertWithOnConflict(
                "cell_observation_details",
                null,
                values,
                SQLiteDatabase.CONFLICT_IGNORE
            )
        }
    }

    private fun putNullableInt(cursor: Cursor, values: ContentValues, column: String) {
        val index = cursor.getColumnIndexOrThrow(column)
        if (cursor.isNull(index)) values.putNull(column) else values.put(column, cursor.getInt(index))
    }

    private fun createWifiNetworkGroupTables(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS wifi_network_groups (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                label TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS wifi_network_group_members (
                point_id INTEGER PRIMARY KEY REFERENCES radio_points(id) ON DELETE CASCADE,
                group_id INTEGER NOT NULL REFERENCES wifi_network_groups(id) ON DELETE CASCADE,
                added_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX IF NOT EXISTS wifi_network_group_members_group ON wifi_network_group_members(group_id)")
    }

    /**
     * Identifiers are case-insensitive MAC/network IDs in our collector. WiGLE exports can
     * use uppercase MACs while Android's scanner emits lowercase ones; merge these rows
     * before canonicalizing because radio_points has a UNIQUE(type, identifier) constraint.
     */
    private fun normalizeIdentifiersAndMergeDuplicates(db: SQLiteDatabase) {
        val groups = ArrayList<Pair<String, String>>()
        db.rawQuery(
            "SELECT LOWER(radio_type), LOWER(identifier) FROM radio_points " +
                "GROUP BY LOWER(radio_type), LOWER(identifier) HAVING COUNT(*) > 1",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) groups.add(cursor.getString(0) to cursor.getString(1))
        }

        groups.forEach { (type, identifier) ->
            val records = ArrayList<RadioPointRecord>()
            db.rawQuery(
                "SELECT * FROM radio_points WHERE LOWER(radio_type) = ? AND LOWER(identifier) = ? " +
                    "ORDER BY CASE WHEN position_source = 'manual-edit' THEN 0 " +
                    "WHEN latitude IS NOT NULL AND longitude IS NOT NULL THEN 1 ELSE 2 END, last_seen DESC",
                arrayOf(type, identifier)
            ).use { cursor -> while (cursor.moveToNext()) records.add(cursor.toRadioPoint()) }
            if (records.isEmpty()) return@forEach
            val keeper = records.minByOrNull { it.id } ?: return@forEach
            val newest = records.maxByOrNull { it.lastSeen } ?: keeper
            val position = records.filter {
                it.latitude != null && it.longitude != null &&
                    it.latitude.isFinite() && it.longitude.isFinite() &&
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
            }.minWithOrNull(
                compareBy<RadioPointRecord>(
                    { if (it.positionSource == "manual-edit") 0 else if (it.positionSource.startsWith("wigle")) 1 else 2 },
                    { it.accuracyMeters ?: Double.MAX_VALUE },
                    { -it.peakRssi }
                )
            )
            val notes = records.map { it.notes.trim() }.filter { it.isNotBlank() }.distinct().joinToString("\n")
            val merged = ContentValues().apply {
                put("radio_type", type)
                put("identifier", identifier)
                put("label", records.firstOrNull { it.label.isNotBlank() }?.label.orEmpty())
                put("ssid", records.firstOrNull { it.ssid.isNotBlank() }?.ssid.orEmpty())
                put("notes", notes.take(4_000))
                put("latitude", position?.latitude)
                put("longitude", position?.longitude)
                put("accuracy", position?.accuracyMeters)
                put("last_rssi", newest.rssi)
                put("peak_rssi", records.maxOfOrNull { it.peakRssi } ?: newest.peakRssi)
                put("frequency", records.firstOrNull { it.id == newest.id }?.frequency ?: newest.frequency)
                put("first_seen", records.minOfOrNull { it.firstSeen } ?: keeper.firstSeen)
                put("last_seen", records.maxOfOrNull { it.lastSeen } ?: newest.lastSeen)
                put("sightings", records.sumOf { it.sightings }.coerceAtLeast(1))
                put("position_source", position?.positionSource ?: newest.positionSource)
            }
            records.filter { it.id != keeper.id }.forEach { duplicate ->
                db.delete("radio_points", "id = ?", arrayOf(duplicate.id.toString()))
            }
            db.update("radio_points", merged, "id = ?", arrayOf(keeper.id.toString()))
        }
        db.execSQL("UPDATE radio_points SET radio_type = LOWER(radio_type), identifier = LOWER(identifier)")
        db.execSQL("UPDATE radio_observations SET radio_type = LOWER(radio_type), identifier = LOWER(identifier)")
    }

    private fun applyWifiSsidFilter(signals: List<RadioSignal>): List<RadioSignal> {
        val preferences = appContext.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
        val configured = preferences.getString(
            ClearGpsPreferences.KEY_WIFI_SSID_BLACKLIST, RadioSsidFilter.DEFAULT_PATTERNS
        ) ?: RadioSsidFilter.DEFAULT_PATTERNS
        val patterns = RadioSsidFilter.compilePatterns(configured)
        if (patterns.isEmpty()) return signals
        return signals.filterNot { signal -> RadioSsidFilter.excludes(signal.type, signal.ssid, patterns) }
    }

    /** Store only an error sample and a one-way coarse location bucket, never exact reference coordinates. */
    fun recordAccuracyCalibrationSample(
        provider: String, predictedAccuracyMeters: Double, errorBoundMeters: Double,
        referenceLatitude: Double, referenceLongitude: Double,
        recordedAtMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!provider.matches(Regex("^[a-z0-9._-]{1,64}$")) ||
            !predictedAccuracyMeters.isFinite() || predictedAccuracyMeters !in 1.0..100_000.0 ||
            !errorBoundMeters.isFinite() || errorBoundMeters !in 0.0..100_000.0 ||
            !referenceLatitude.isFinite() || referenceLatitude !in -90.0..90.0 ||
            !referenceLongitude.isFinite() || referenceLongitude !in -180.0..180.0 ||
            recordedAtMillis <= 0L
        ) return false
        val locationBucket = RadioAccuracyCalibration.locationBucketHash(referenceLatitude, referenceLongitude) ?: return false
        val values = ContentValues().apply {
            put("provider", provider); put("predicted_accuracy", predictedAccuracyMeters)
            put("error_bound", errorBoundMeters); put("location_bucket", locationBucket)
            put("recorded_at", recordedAtMillis)
            put("time_bucket", recordedAtMillis / RadioAccuracyCalibration.SAMPLE_TIME_BUCKET_MILLIS)
        }
        val db = writableDatabase
        val inserted = db.insertWithOnConflict("radio_accuracy_samples", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        if (inserted <= 0L) return false
        db.delete("radio_accuracy_samples", "recorded_at < ?", arrayOf(
            (recordedAtMillis - RadioAccuracyCalibration.RETENTION_MILLIS).coerceAtLeast(0L).toString()
        ))
        db.execSQL("DELETE FROM radio_accuracy_samples WHERE id NOT IN (" +
            "SELECT id FROM radio_accuracy_samples ORDER BY recorded_at DESC LIMIT " +
            RadioAccuracyCalibration.MAX_STORED_SAMPLES + ")")
        return true
    }

    internal fun getAccuracyCalibrationModel(provider: String): RadioAccuracyCalibration.Model? {
        if (!provider.matches(Regex("^[a-z0-9._-]{1,64}$"))) return null
        val samples = readableDatabase.rawQuery(
            "SELECT predicted_accuracy, error_bound, location_bucket, recorded_at " +
                "FROM radio_accuracy_samples WHERE provider = ? ORDER BY recorded_at DESC LIMIT " +
                RadioAccuracyCalibration.MAX_MODEL_INPUT_SAMPLES,
            arrayOf(provider)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(RadioAccuracyCalibration.Sample(
                    predictedAccuracyMeters = cursor.getDouble(0),
                    errorBoundMeters = cursor.getDouble(1),
                    locationBucket = cursor.getString(2).orEmpty(),
                    recordedAtMillis = cursor.getLong(3)
                ))
            }
        }
        return RadioAccuracyCalibration.buildModel(provider, samples)
    }

    private fun reclassifyRadioObservationQuality(db: SQLiteDatabase, type: String, identifier: String) {
        val samples = ArrayList<RadioObservationQualitySample>()
        db.rawQuery("SELECT id, observed_at, latitude, longitude, accuracy FROM radio_observations WHERE radio_type = ? AND identifier = ? ORDER BY observed_at, id", arrayOf(type, identifier)).use { c ->
            while (c.moveToNext()) samples += RadioObservationQualitySample(c.getLong(0), c.getLong(1),
                if (c.isNull(2)) null else c.getDouble(2), if (c.isNull(3)) null else c.getDouble(3),
                if (c.isNull(4)) null else c.getDouble(4))
        }
        RadioObservationQualityPolicy.classify(type, samples).forEach { q ->
            db.update("radio_observations", ContentValues().apply {
                put("quality_status", q.status.token); put("quality_reason", q.reason)
            }, "id = ?", arrayOf(q.observationId.toString()))
        }
    }

    /**
     * Reclassification is useful only when a new sample can change spatial/day corroboration.
     * Repeated scans in the same cluster inherit the previous classification instead.
     */
    private fun shouldReclassifyRadioObservationQuality(
        db: SQLiteDatabase, type: String, identifier: String, observedAt: Long,
        latitude: Double?, longitude: Double?
    ): Boolean {
        if (latitude == null || longitude == null) return false
        var previousAt = 0L
        var previousLat: Double? = null
        var previousLon: Double? = null
        db.rawQuery(
            "SELECT observed_at, latitude, longitude FROM radio_observations " +
                "WHERE radio_type = ? AND identifier = ? ORDER BY observed_at DESC, id DESC LIMIT 1",
            arrayOf(type, identifier)
        ).use { c ->
            if (!c.moveToFirst()) return true
            previousAt = c.getLong(0)
            previousLat = if (c.isNull(1)) null else c.getDouble(1)
            previousLon = if (c.isNull(2)) null else c.getDouble(2)
        }
        if (previousLat == null || previousLon == null) return true
        if (Math.floorDiv(previousAt, 86_400_000L) != Math.floorDiv(observedAt, 86_400_000L)) return true
        val radius = if (type.equals("cell", true)) 2_000.0 else 500.0
        val lat1 = Math.toRadians(previousLat!!)
        val lat2 = Math.toRadians(latitude)
        val dLat = lat2 - lat1
        val dLon = Math.toRadians(longitude - previousLon!!)
        val h = kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.cos(lat1) * kotlin.math.cos(lat2) *
            kotlin.math.sin(dLon / 2).let { it * it }
        val distance = 6_371_000.0 * 2.0 * kotlin.math.atan2(kotlin.math.sqrt(h), kotlin.math.sqrt(1.0 - h))
        return distance > radius * 0.5
    }

    private fun inheritRadioObservationQuality(
        db: SQLiteDatabase, type: String, identifier: String, observationId: Long,
        latitude: Double?, longitude: Double?
    ) {
        val values = if (latitude == null || longitude == null) {
            ContentValues().apply {
                put("quality_status", RadioObservationQualityStatus.UNLOCATED.token)
                put("quality_reason", "Нет координат наблюдения")
            }
        } else {
            val previous = db.rawQuery(
                "SELECT quality_status, quality_reason FROM radio_observations " +
                    "WHERE radio_type = ? AND identifier = ? AND id != ? " +
                    "ORDER BY observed_at DESC, id DESC LIMIT 1",
                arrayOf(type, identifier, observationId.toString())
            ).use { c ->
                if (c.moveToFirst()) c.getString(0).orEmpty() to c.getString(1).orEmpty() else null
            }
            ContentValues().apply {
                put("quality_status", previous?.first ?: RadioObservationQualityStatus.SUSPECT.token)
                put("quality_reason", previous?.second ?: "Ожидается подтверждение пространственного кластера")
            }
        }
        db.update("radio_observations", values, "id = ?", arrayOf(observationId.toString()))
    }

    fun recordScan(
        signals: List<RadioSignal>, reference: RadioReference?, estimate: RadioEstimate?,
        mode: String, wifiCount: Int, cellCount: Int, bleCount: Int, shouldRecord: Boolean,
        allowRadioWrite: Boolean = true,
        sourceIdOverride: Long? = null
    ): Int {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val localSourceId = if (shouldRecord && allowRadioWrite) {
            // A blocked zone/airport scan must not mutate radio points or invalidate an undo action.
            clearAllRadioDeletionUndo(db)
            val sourceId = sourceIdOverride ?: ensureLocalSource(db)
            val exists = db.rawQuery(
                "SELECT 1 FROM radio_sources WHERE id = ?",
                arrayOf(sourceId.toString())
            ).use { it.moveToFirst() }
            require(exists) { "Источник записи не найден." }
            db.update(
                "radio_sources",
                ContentValues().apply { put("last_seen", now) },
                "id = ?",
                arrayOf(sourceId.toString())
            )
            sourceId
        } else {
            -1L
        }
        val filteredSignals = applyWifiSsidFilter(signals)
            .filter { it.identifier.isNotBlank() && it.type in VALID_TYPES }
        val signalGroups = filteredSignals.groupBy { it.type + "|" + it.identifier }
        // One point update per radio identity, but keep one observation for each frequency.
        val unique = signalGroups.values.mapNotNull { group -> group.maxByOrNull { it.rssi } }
        var recorded = 0
        db.beginTransaction()
        try {
            if (shouldRecord && allowRadioWrite) {
                // Resolve only when this scan will be recorded; keep SQL work out of read-only scans.
                val pointMatches = loadCurrentPointMatches(db, unique)
                unique.forEach { signal ->
                    val old = pointMatches[radioPointLookupKey(signal.type, signal.identifier)]?.point
                    val values = ContentValues().apply {
                        put("last_rssi", signal.rssi)
                        put("peak_rssi", maxOf(old?.peakRssi ?: -120, signal.rssi))
                        put("frequency", signal.frequency)
                        if (signal.ssid.isNotBlank()) put("ssid", signal.ssid.take(100))
                        if (signal.type == "wifi" && signal.wifiMldMac != null) {
                            put("wifi_mld_mac", signal.wifiMldMac.lowercase(Locale.ROOT))
                        }
                        put("last_seen", now)
                        put("sightings", (old?.sightings ?: 0) + 1)
                        // Radio-only observations have no GPS reference, but still belong to
                        // the local recording source and must remain visible to local lookup.
                        if (shouldRecord && allowRadioWrite && localSourceId > 0L &&
                            (old == null || old.sourceId == null)
                        ) put("source_id", localSourceId)
                    }
                    if (old == null) {
                        values.put("radio_type", signal.type)
                        values.put("peak_rssi", signal.rssi)
                        values.put("identifier", signal.identifier)
                        values.put("first_seen", now)
                        values.put("position_source", reference?.source ?: "unlocated")
                        if (reference != null && validReference(reference)) values.put("source_id", localSourceId)
                        if (reference != null && validReference(reference)) {
                            values.put("latitude", reference.latitude)
                            values.put("longitude", reference.longitude)
                            values.put("accuracy", reference.accuracyMeters)
                            values.put("position_observed_at", now)
                        }
                        db.insertOrThrow("radio_points", null, values)
                    } else {
                        if (reference != null && validReference(reference) &&
                            shouldReplacePosition(old, reference, signal)) {
                            val newPeakSample = isBetterSignalSample(signal.rssi, old.peakRssi, reference.accuracyMeters)
                            values.put("latitude", reference.latitude)
                            values.put("longitude", reference.longitude)
                            values.put("source_id", localSourceId)
                            values.put("position_observed_at", now)
                            values.put("accuracy", if (newPeakSample) maxOf(reference.accuracyMeters, MIN_SIGNAL_POINT_ACCURACY_METERS)
                                else reference.accuracyMeters)
                            values.put("position_source", if (newPeakSample) "strongest-signal-sample" else reference.source)
                        }
                        db.update("radio_points", values, "id = ?", arrayOf(old.id.toString()))
                    }
                    val frequencyVariants = signalGroups[signal.type + "|" + signal.identifier]
                        .orEmpty()
                        .distinctBy { candidate ->
                            if (candidate.type == "cell") candidate.cellMetadata?.channelNumber ?: candidate.frequency
                            else candidate.frequency
                        }
                    frequencyVariants.forEach { observedSignal ->
                        val obs = ContentValues().apply {
                            put("radio_type", observedSignal.type)
                            put("identifier", observedSignal.identifier)
                            put("rssi", observedSignal.rssi)
                            put("frequency", observedSignal.frequency)
                            put("observed_at", now)
                            put("position_source", reference?.source ?: "unlocated")
                            put("source_id", localSourceId)
                            if (reference != null && validReference(reference)) {
                                put("latitude", reference.latitude)
                                put("longitude", reference.longitude)
                                put("accuracy", reference.accuracyMeters)
                            }
                        }
                        val shouldReclassify = shouldReclassifyRadioObservationQuality(
                            db, observedSignal.type, observedSignal.identifier, now,
                            if (reference != null && validReference(reference)) reference.latitude else null,
                            if (reference != null && validReference(reference)) reference.longitude else null
                        )
                        val observationId = db.insert("radio_observations", null, obs)
                        if (observationId > 0L) {
                            if (observedSignal.type == "cell") {
                                observedSignal.cellMetadata?.let {
                                    saveCellObservationDetails(db, observationId, it)
                                }
                            }
                            if (shouldReclassify) {
                                reclassifyRadioObservationQuality(db, observedSignal.type, observedSignal.identifier)
                            } else {
                                inheritRadioObservationQuality(
                                    db, observedSignal.type, observedSignal.identifier, observationId,
                                    if (reference != null && validReference(reference)) reference.latitude else null,
                                    if (reference != null && validReference(reference)) reference.longitude else null
                                )
                            }
                        }
                        recorded++
                    }
                }
            }

            val history = ContentValues().apply {
                put("scanned_at", now); put("wifi_count", wifiCount); put("cell_count", cellCount)
                put("ble_count", bleCount); put("matched_count", estimate?.matchedCount ?: 0)
                put("mode", mode); put("recorded", if (shouldRecord && allowRadioWrite) 1 else 0)
                put("reference_source", reference?.source.orEmpty())
                if (reference != null) put("reference_accuracy", reference.accuracyMeters)
                if (estimate != null) {
                    put("latitude", estimate.latitude); put("longitude", estimate.longitude); put("accuracy", estimate.accuracyMeters)
                    put("fingerprint", estimate.fingerprint)
                    put("fallback_used", if (estimate.fallbackUsed) 1 else 0)
                    put("matched_radio_types", estimate.matchedRadioTypes.sorted().joinToString(","))
                    put("contributing_sources", estimate.contributingSources.sorted().joinToString(","))
                    put("source_conflict", if (estimate.sourceConflictDetected) 1 else 0)
                    put("ambiguous_fingerprint", if (estimate.ambiguousFingerprint) 1 else 0)
                }
            }
            val scanHistoryId = db.insert("scan_history", null, history)
            // Retention maintenance is amortized: at most 19 scans can pass before cleanup.
            if (scanHistoryId > 0L && scanHistoryId % RADIO_HISTORY_MAINTENANCE_INTERVAL == 0L) {
                pruneObservations(db, observationRetentionLimit())
                prunePassiveObservations(db)
                db.execSQL("DELETE FROM scan_history WHERE id NOT IN (SELECT id FROM scan_history ORDER BY scanned_at DESC LIMIT 500)")
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return recorded
    }

    /**
     * Explain why an estimate was rejected without conflating "radio exists in DB" with
     * "radio has a recent, trustworthy coordinate". This is diagnostic only and never creates
     * an estimate from an unlocated or synthetic point.
     */
    fun countMatchingPoints(
        signals: List<RadioSignal>,
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean,
        now: Long = System.currentTimeMillis(),
        excludeCoordinate: ((Double, Double, Double?) -> Boolean)? = null
    ): RadioMatchCounts {
        val current = prepareCurrentRadioSignals(
            signals, useWifi, useCells, useBle, canonicalizeIdentifiers = true
        )
        val matches = loadCurrentPointMatches(readableDatabase, current)
        return countMatchingPointsForCurrent(current, matches, now, excludeCoordinate)
    }

    /**
     * Computes the local estimate and diagnostic match counts from one normalized scan and
     * one batched point/source-trust snapshot. The two previous repository calls independently
     * repeated the same SQLite point lookup on every scan.
     */
    internal fun evaluatePosition(
        signals: List<RadioSignal>,
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean,
        excludeCoordinate: ((Double, Double, Double?) -> Boolean)? = null
    ): RadioPositionEvaluation {
        val startedAtNanos = System.nanoTime()
        // Keep the legacy semantics: match counters deduplicate normalized MAC aliases,
        // while fingerprint estimation historically kept distinct stored string forms.
        val currentForCounts = prepareCurrentRadioSignals(
            signals, useWifi, useCells, useBle, canonicalizeIdentifiers = true
        )
        val currentForEstimate = prepareCurrentRadioSignals(
            signals, useWifi, useCells, useBle, canonicalizeIdentifiers = false
        )
        val now = System.currentTimeMillis()

        val lookupStartedAtNanos = System.nanoTime()
        // loadCurrentPointMatches deduplicates normalized keys internally, so the union is
        // fetched once while both callers can retain their previous list semantics.
        val pointMatches = loadCurrentPointMatches(
            readableDatabase,
            currentForEstimate + currentForCounts
        )
        val pointLookupDurationMillis =
            ((System.nanoTime() - lookupStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)

        val matchCounts = countMatchingPointsForCurrent(
            current = currentForCounts,
            matches = pointMatches,
            now = now,
            excludeCoordinate = excludeCoordinate
        )
        val estimateCalculation = estimatePositionForCurrent(
            current = currentForEstimate,
            now = now,
            excludeCoordinate = excludeCoordinate,
            preloadedPointMatches = pointMatches
        )

        return RadioPositionEvaluation(
            estimate = estimateCalculation.estimate,
            matchCounts = matchCounts,
            candidateSignalCount = currentForEstimate.size,
            pointLookupDurationMillis = pointLookupDurationMillis,
            fingerprintQueryDurationMillis = estimateCalculation.fingerprintQueryDurationMillis,
            fingerprintCandidateQueryDurationMillis = estimateCalculation.fingerprintCandidateQueryDurationMillis,
            fingerprintExpansionQueryDurationMillis = estimateCalculation.fingerprintExpansionQueryDurationMillis,
            fingerprintLoadStageTimings = estimateCalculation.fingerprintLoadStageTimings,
            fingerprintCandidateTimestampCount = estimateCalculation.fingerprintCandidateTimestampCount,
            fingerprintMacKeyCount = estimateCalculation.fingerprintMacKeyCount,
            fingerprintExactKeyCount = estimateCalculation.fingerprintExactKeyCount,
            fingerprintDatabaseVersion = estimateCalculation.fingerprintDatabaseVersion,
            fingerprintCacheHit = estimateCalculation.fingerprintCacheHit,
            compactMacIndexAvailable = estimateCalculation.compactMacIndexAvailable,
            candidatePlanUsesCompactMacIndex = estimateCalculation.candidatePlanUsesCompactMacIndex,
            fingerprintScoringDurationMillis = estimateCalculation.fingerprintScoringDurationMillis,
            fallbackEstimateDurationMillis = estimateCalculation.fallbackEstimateDurationMillis,
            fingerprintSampleCount = estimateCalculation.fingerprintSampleCount,
            elapsedMillis = ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        )
    }

    /**
     * Build calibrated BLE ranges only from user-confirmed transmitter coordinates.
     * Beacon observations/imported receiver positions are deliberately not anchor locations.
     */
    private fun estimateBleBeaconCentroidPosition(
        signals: List<RadioSignal>,
        now: Long
    ): RadioEstimate? {
        val eligible = signals.asSequence()
            .filter { signal ->
                signal.type == "ble" &&
                    signal.identifier.isNotBlank() &&
                    signal.rssi in -110..-20 &&
                    signal.bleReferenceRssiAtOneMeterDbm != null &&
                    signal.bleRssiMadDb != null &&
                    signal.bleRssiSampleCount != null
            }
            .distinctBy { canonicalIdentifier(it.identifier) }
            .sortedByDescending { it.rssi }
            .take(24)
            .toList()
        if (eligible.isEmpty()) return null

        val arguments = ArrayList<String>(eligible.size)
        val values = eligible.joinToString(",") {
            arguments += canonicalIdentifier(it.identifier)
            "(?)"
        }
        val sql = """
            WITH requested(identifier) AS (VALUES $values)
            SELECT requested.identifier,
                   g.latitude, g.longitude, g.accuracy
            FROM requested
            JOIN radio_points p
              ON p.radio_type = 'ble' AND p.identifier = requested.identifier
            JOIN transmitter_ground_truth g ON g.point_id = p.id
            ORDER BY requested.identifier
        """.trimIndent()
        val anchors = readableDatabase.rawQuery(sql, arguments.toTypedArray()).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val identifier = cursor.getString(0).orEmpty()
                    val signal = eligible.firstOrNull {
                        canonicalIdentifier(it.identifier) == identifier
                    } ?: continue
                    val referenceRssi = signal.bleReferenceRssiAtOneMeterDbm ?: continue
                    val mad = signal.bleRssiMadDb ?: continue
                    val sampleCount = signal.bleRssiSampleCount ?: continue
                    add(
                        BleBeaconCentroidProfile.Anchor(
                            identifier = identifier,
                            latitude = cursor.getDouble(1),
                            longitude = cursor.getDouble(2),
                            rssiDbm = signal.rssi,
                            referenceRssiAtOneMeterDbm = referenceRssi,
                            rssiMadDb = mad,
                            sampleCount = sampleCount,
                            coordinateAccuracyMeters = cursor.getDouble(3)
                        )
                    )
                }
            }
        }
        val proximityRanges = BleBeaconProximityProfile.estimate(anchors)
        if (proximityRanges.isNotEmpty()) {
            val rangeSummary = proximityRanges.joinToString("; ") { range ->
                "дистанция≈${range.distanceMeters.toInt()} м " +
                    "(диапазон ${range.minimumDistanceMeters.toInt()}–${range.maximumDistanceMeters.toInt()} м)"
            }
            DiagnosticLogStore.log(
                appContext, "RADIO_BLE_PROXIMITY",
                "Известные маяки: ${proximityRanges.size}; режим близости активен; $rangeSummary"
            )
        }
        // One/two anchors provide proximity annuli only. A 2-D coordinate fix still
        // requires at least three calibrated, geometrically useful beacon locations.
        if (anchors.size < 3) return null

        val estimate = BleBeaconCentroidProfile.estimate(anchors) ?: return null
        return RadioEstimate(
            latitude = estimate.latitude,
            longitude = estimate.longitude,
            accuracyMeters = estimate.accuracyMeters,
            updatedAt = now,
            fingerprint = radioSignalHash(
                eligible.filter { canonicalIdentifier(it.identifier) in estimate.matchedIdentifiers }
            ),
            fallbackUsed = true,
            matchedCount = estimate.anchorCount,
            matchedRadioTypes = setOf("ble"),
            matchedRadioIdentifiers = estimate.matchedIdentifiers.map {
                "ble|" + canonicalIdentifier(it)
            }.toSet(),
            contributingSources = setOf(BleBeaconCentroidProfile.PROFILE_ID)
        )
    }

    fun estimatePosition(
        signals: List<RadioSignal>, useWifi: Boolean, useCells: Boolean, useBle: Boolean,
        excludeCoordinate: ((Double, Double, Double?) -> Boolean)? = null
    ): RadioEstimate? {
        val current = prepareCurrentRadioSignals(
            signals, useWifi, useCells, useBle, canonicalizeIdentifiers = false
        )
        return estimatePositionForCurrent(
            current = current,
            now = System.currentTimeMillis(),
            excludeCoordinate = excludeCoordinate,
            preloadedPointMatches = null
        ).estimate
    }

    private fun prepareCurrentRadioSignals(
        signals: List<RadioSignal>,
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean,
        canonicalizeIdentifiers: Boolean
    ): List<RadioSignal> {
        val enabledTypes = buildSet {
            if (useWifi) add("wifi")
            if (useCells) add("cell")
            if (useBle) add("ble")
        }
        return applyWifiSsidFilter(signals).asSequence()
            .filter { it.type in enabledTypes && it.identifier.isNotBlank() }
            .distinctBy {
                val identifier = if (canonicalizeIdentifiers) {
                    canonicalIdentifier(it.identifier)
                } else {
                    it.identifier
                }
                it.type + "|" + identifier
            }
            .groupBy { it.type }
            .flatMap { (type, values) ->
                val limit = when (type) {
                    "wifi" -> 32
                    "cell" -> 16
                    else -> 32
                }
                values.sortedByDescending { it.rssi }.take(limit)
            }
    }

    private fun countMatchingPointsForCurrent(
        current: List<RadioSignal>,
        matches: Map<String, CurrentPointMatch>,
        now: Long,
        excludeCoordinate: ((Double, Double, Double?) -> Boolean)?
    ): RadioMatchCounts {
        var known = 0
        var located = 0
        current.forEach { signal ->
            val pointMatch = matches[radioPointLookupKey(signal.type, signal.identifier)] ?: return@forEach
            val point = pointMatch.point
            val pointLatitude = point.latitude
            val pointLongitude = point.longitude
            if (pointLatitude != null && pointLongitude != null &&
                excludeCoordinate?.invoke(pointLatitude, pointLongitude, point.accuracyMeters) == true
            ) return@forEach
            known++
            val age = now - point.lastSeen
            val hasCoordinates = point.latitude?.let { it.isFinite() && it in -90.0..90.0 } == true &&
                point.longitude?.let { it.isFinite() && it in -180.0..180.0 } == true
            val trustworthySource = !point.positionSource.equals("local-radio-estimate", ignoreCase = true) &&
                !point.positionSource.equals("radio-estimate", ignoreCase = true)
            if (hasCoordinates && trustworthySource && pointMatch.sourceTrustWeight > 0.0 &&
                age in 0..radioAnchorMaxAgeMillis(signal.type)
            ) {
                located++
            }
        }
        return RadioMatchCounts(known, located)
    }

    private data class FingerprintSampleLoadResult(
        val samples: List<RadioFingerprintSample> = emptyList(),
        val candidateQueryDurationMillis: Long = 0L,
        val expansionQueryDurationMillis: Long = 0L,
        val stageTimings: String = "не измерено",
        val candidateTimestampCount: Int = 0,
        val macKeyCount: Int = 0,
        val exactKeyCount: Int = 0,
        val databaseVersion: Int = 0,
        val compactMacIndexAvailable: Boolean = false,
        val candidatePlanUsesCompactMacIndex: Boolean? = null,
        val cacheHit: Boolean = false
    )

    private data class PositionEstimateCalculation(
        val estimate: RadioEstimate?,
        val fingerprintQueryDurationMillis: Long,
        val fingerprintScoringDurationMillis: Long,
        val fallbackEstimateDurationMillis: Long,
        val fingerprintSampleCount: Int,
        val fingerprintCandidateQueryDurationMillis: Long = 0L,
        val fingerprintExpansionQueryDurationMillis: Long = 0L,
        val fingerprintLoadStageTimings: String = "не измерено",
        val fingerprintCandidateTimestampCount: Int = 0,
        val fingerprintMacKeyCount: Int = 0,
        val fingerprintExactKeyCount: Int = 0,
        val fingerprintDatabaseVersion: Int = 0,
        val compactMacIndexAvailable: Boolean = false,
        val candidatePlanUsesCompactMacIndex: Boolean? = null,
        val fingerprintCacheHit: Boolean = false
    )

    private fun estimatePositionForCurrent(
        current: List<RadioSignal>,
        now: Long,
        excludeCoordinate: ((Double, Double, Double?) -> Boolean)?,
        preloadedPointMatches: Map<String, CurrentPointMatch>?
    ): PositionEstimateCalculation {
        if (current.isEmpty()) {
            DiagnosticLogStore.log(
                appContext, "RADIO_DB",
                "Расчёт пропущен: нет активных радиосигналов"
            )
            return PositionEstimateCalculation(null, 0L, 0L, 0L, 0)
        }

        // Evaluate beacon proximity before historical fingerprint early-returns as well:
        // a known single beacon remains useful even when Wi-Fi already finds a fingerprint.
        val bleCentroidEstimate = estimateBleBeaconCentroidPosition(current, now)

        // Prefer a past scan fingerprint: its coordinates are where the phone was,
        // not an average of the physical positions of nearby transmitters.
        val fingerprintQueryStartedAtNanos = System.nanoTime()
        val fingerprintLoad = loadFingerprintSamples(current, now)
        val sampleFilterStartedAtNanos = System.nanoTime()
        val usableHistory = fingerprintLoad.samples.filterNot { sample ->
            val latitude = sample.latitude ?: return@filterNot false
            val longitude = sample.longitude ?: return@filterNot false
            excludeCoordinate?.invoke(latitude, longitude, sample.accuracyMeters) == true
        }
        val sampleFilterDurationMillis =
            ((System.nanoTime() - sampleFilterStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        val fingerprintQueryDurationMillis =
            ((System.nanoTime() - fingerprintQueryStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)

        val fingerprintScoringStartedAtNanos = System.nanoTime()
        val fingerprintLookup = lookupRadioFingerprintPosition(current, usableHistory, now)
        val fingerprintScoringDurationMillis =
            ((System.nanoTime() - fingerprintScoringStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        if (fingerprintLookup.ambiguous) {
            DiagnosticLogStore.log(
                appContext, "RADIO_DB",
                "Исторический fingerprint отклонён: похожие отпечатки соответствуют удалённым координатам; проверяем независимые координатные якоря",
                "WARN"
            )
        }
        if (fingerprintLookup.estimate != null) {
            val estimate = fingerprintLookup.estimate
            DiagnosticLogStore.log(
                appContext, "RADIO_DB",
                "Найден исторический радиоснимок: совпадений=${estimate.matchedCount}, " +
                    "погрешность≈${estimate.accuracyMeters.toInt()} м",
                "INFO"
            )
            return PositionEstimateCalculation(
                estimate = estimate,
                fingerprintQueryDurationMillis = fingerprintQueryDurationMillis,
                fingerprintScoringDurationMillis = fingerprintScoringDurationMillis,
                fallbackEstimateDurationMillis = 0L,
                fingerprintSampleCount = usableHistory.size,
                fingerprintCandidateQueryDurationMillis = fingerprintLoad.candidateQueryDurationMillis,
                fingerprintExpansionQueryDurationMillis = fingerprintLoad.expansionQueryDurationMillis,
                fingerprintLoadStageTimings = fingerprintLoad.stageTimings +
                    ", фильтр образцов=" + sampleFilterDurationMillis + " мс",
                fingerprintCandidateTimestampCount = fingerprintLoad.candidateTimestampCount,
                fingerprintMacKeyCount = fingerprintLoad.macKeyCount,
                fingerprintExactKeyCount = fingerprintLoad.exactKeyCount,
                fingerprintDatabaseVersion = fingerprintLoad.databaseVersion,
                compactMacIndexAvailable = fingerprintLoad.compactMacIndexAvailable,
                candidatePlanUsesCompactMacIndex = fingerprintLoad.candidatePlanUsesCompactMacIndex,
                fingerprintCacheHit = fingerprintLoad.cacheHit
            )
        }

        val fallbackStartedAtNanos = System.nanoTime()
        // Fallback for locally imported WiGLE points or manually geolocated radios.
        val matches = ArrayList<Pair<RadioSignal, RadioPointRecord>>()
        val pointMatches = preloadedPointMatches ?: loadCurrentPointMatches(readableDatabase, current)
        current.forEach { signal ->
            val pointMatch = pointMatches[radioPointLookupKey(signal.type, signal.identifier)]
                ?: return@forEach
            val point = pointMatch.point
            if (point.latitude != null && point.longitude != null &&
                point.latitude.isFinite() && point.latitude in -90.0..90.0 &&
                point.longitude.isFinite() && point.longitude in -180.0..180.0 &&
                excludeCoordinate?.invoke(point.latitude, point.longitude, point.accuracyMeters) != true &&
                (now - point.lastSeen) in 0..radioAnchorMaxAgeMillis(signal.type)
            ) {
                val weight = pointMatch.sourceTrustWeight
                if (weight > 0.0) {
                    val rawAccuracy = point.accuracyMeters ?: DEFAULT_IMPORTED_ACCURACY_METERS
                    matches.add(
                        signal to point.copy(
                            accuracyMeters = RadioSourceTrustPolicy.effectiveAccuracy(rawAccuracy, weight)
                        )
                    )
                }
            }
        }
        // Use the calibrated BLE solver only with explicit transmitter ground truth.
        // Ordinary receiver observations/imported coordinates are not beacon locations.
        val wifiAnchorEstimate = estimateWifiBandCentroidPosition(matches, now)
        // The generic anchor estimator handles mapped Wi-Fi/cell points; BLE requires
        // explicit transmitter ground truth in the dedicated solver above.
        val nonWifiMatches = matches.filterNot { it.first.type == "wifi" }
        val nonWifiAnchorEstimate = estimateRadioAnchorPosition(nonWifiMatches, now)
        val anchorEstimate = if (bleCentroidEstimate != null) {
            RadioPositionFusion.combine(
                listOfNotNull(
                    wifiAnchorEstimate?.let {
                        RadioPositionFusion.SourceEstimate("wifi-band-centroid", it, 0.9)
                    },
                    nonWifiAnchorEstimate?.let {
                        RadioPositionFusion.SourceEstimate("radio-anchor", it, 0.8)
                    },
                    RadioPositionFusion.SourceEstimate(
                        BleBeaconCentroidProfile.PROFILE_ID,
                        bleCentroidEstimate,
                        1.0
                    )
                )
            ) ?: bleCentroidEstimate
        } else {
            wifiAnchorEstimate ?: nonWifiAnchorEstimate
        }
        val fallbackEstimateDurationMillis =
            ((System.nanoTime() - fallbackStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        DiagnosticLogStore.log(
            appContext, "RADIO_DB",
            "Сопоставление с координатами базы: услышано сигналов=${current.size}, координатных записей совпало=${matches.size}, " +
                (anchorEstimate?.let {
                    "оценка есть, совпадений в оценке=${it.matchedCount}, погрешность≈${it.accuracyMeters.toInt()} м"
                } ?: "достоверная оценка не построена")
        )
        return PositionEstimateCalculation(
            estimate = anchorEstimate,
            fingerprintQueryDurationMillis = fingerprintQueryDurationMillis,
            fingerprintScoringDurationMillis = fingerprintScoringDurationMillis,
            fallbackEstimateDurationMillis = fallbackEstimateDurationMillis,
            fingerprintSampleCount = usableHistory.size,
            fingerprintCandidateQueryDurationMillis = fingerprintLoad.candidateQueryDurationMillis,
            fingerprintExpansionQueryDurationMillis = fingerprintLoad.expansionQueryDurationMillis,
            fingerprintLoadStageTimings = fingerprintLoad.stageTimings +
                ", фильтр образцов=" + sampleFilterDurationMillis + " мс",
            fingerprintCandidateTimestampCount = fingerprintLoad.candidateTimestampCount,
            fingerprintMacKeyCount = fingerprintLoad.macKeyCount,
            fingerprintExactKeyCount = fingerprintLoad.exactKeyCount,
            fingerprintDatabaseVersion = fingerprintLoad.databaseVersion,
            compactMacIndexAvailable = fingerprintLoad.compactMacIndexAvailable,
            candidatePlanUsesCompactMacIndex = fingerprintLoad.candidatePlanUsesCompactMacIndex,
            fingerprintCacheHit = fingerprintLoad.cacheHit
        )
    }

    /**
     * Only inspect historical scans containing at least one currently visible radio key.
     * The second query expands those scan timestamps to complete fingerprints, so the match
     * score accounts for both shared and missing radios without loading the full history per scan.
     */
    private fun loadFingerprintSamples(
        signals: List<RadioSignal>,
        now: Long
    ): FingerprintSampleLoadResult {
        val loadStartedAtNanos = System.nanoTime()
        fun elapsedMillis(startedAtNanos: Long): Long =
            ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        val keyPreparationStartedAtNanos = System.nanoTime()
        val keys = signals.asSequence()
            .filter { it.type in VALID_TYPES && it.identifier.isNotBlank() }
            .distinctBy { it.type + "|" + it.identifier }
            .toList()
            .take(MAX_FINGERPRINT_KEYS)
        val keyPreparationDurationMillis = elapsedMillis(keyPreparationStartedAtNanos)
        if (keys.size < 2) return FingerprintSampleLoadResult(
            stageTimings = "подготовка ключей=" + keyPreparationDurationMillis + " мс"
        )

        val macKeys = keys.mapNotNull { signal ->
            val compact = if (signal.type == "wifi" || signal.type == "ble") {
                compactRadioMacIdentifier(signal.identifier)
            } else null
            compact?.let { signal.type to it }
        }.distinct()
        val exactKeys = keys.filter { signal ->
            signal.type !in setOf("wifi", "ble") ||
                compactRadioMacIdentifier(signal.identifier) == null
        }
        val databaseOpenStartedAtNanos = System.nanoTime()
        val db = readableDatabase
        val databaseOpenDurationMillis = elapsedMillis(databaseOpenStartedAtNanos)
        val databaseVersionStartedAtNanos = System.nanoTime()
        val databaseVersion = db.version
        val databaseVersionDurationMillis = elapsedMillis(databaseVersionStartedAtNanos)
        val startTime = now - FINGERPRINT_HISTORY_AGE_MS
        val cacheKeyStartedAtNanos = System.nanoTime()
        val cacheKey = fingerprintCacheKey(keys)
        val cacheKeyDurationMillis = elapsedMillis(cacheKeyStartedAtNanos)
        val generationStartedAtNanos = System.nanoTime()
        val cacheGeneration = readFingerprintCacheGeneration(db)
        val generationQueryDurationMillis = elapsedMillis(generationStartedAtNanos)
        val cacheLookupStartedAtNanos = System.nanoTime()
        val cachedSamples = getCachedFingerprintSamples(cacheKey, cacheGeneration, startTime)
        val cacheLookupDurationMillis = elapsedMillis(cacheLookupStartedAtNanos)
        cachedSamples?.let { cached ->
            val totalDuration = elapsedMillis(loadStartedAtNanos)
            val accountedDuration = keyPreparationDurationMillis + databaseOpenDurationMillis +
                databaseVersionDurationMillis + cacheKeyDurationMillis + generationQueryDurationMillis +
                cacheLookupDurationMillis
            return cached.copy(
                stageTimings = "всего загрузка=" + totalDuration + " мс, подготовка ключей=" +
                    keyPreparationDurationMillis + " мс, readableDatabase=" + databaseOpenDurationMillis +
                    " мс, db.version=" + databaseVersionDurationMillis + " мс, cache key=" +
                    cacheKeyDurationMillis + " мс, generation SQL=" + generationQueryDurationMillis +
                    " мс, cache lookup/lock=" + cacheLookupDurationMillis + " мс, неразложенный остаток=" +
                    (totalDuration - accountedDuration).coerceAtLeast(0L) + " мс, cache=HIT",

                databaseVersion = databaseVersion,
                candidateQueryDurationMillis = 0L,
                expansionQueryDurationMillis = 0L,
                cacheHit = true
            )
        }
        val indexMetadataStartedAtNanos = System.nanoTime()
        val compactMacIndexAvailable = if (macKeys.isNotEmpty()) {
            db.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type = 'index' AND name = ? LIMIT 1",
                arrayOf("radio_obs_radio_compact_located_time")
            ).use { it.moveToFirst() }
        } else false
        val indexMetadataDurationMillis = elapsedMillis(indexMetadataStartedAtNanos)

        // A key-value CTE lets SQLite seek the existing radio/time indexes per heard identity.
        // Empty CTEs use a blank sentinel that cannot match VALID_TYPES.
        val requestedMacRows = if (macKeys.isEmpty()) {
            "('', '')"
        } else {
            macKeys.joinToString(", ") { "(?, ?)" }
        }
        val requestedExactRows = if (exactKeys.isEmpty()) {
            "('', '')"
        } else {
            exactKeys.joinToString(", ") { "(?, ?)" }
        }
        val timestampArguments = buildList {
            macKeys.forEach { (type, compact) ->
                add(type)
                add(compact)
            }
            exactKeys.forEach { signal ->
                add(signal.type)
                add(signal.identifier)
            }
            add(startTime.toString())
            add(now.toString())
            add("unlocated")
            add("local-radio-estimate")
            add("radio-estimate")
            add(startTime.toString())
            add(now.toString())
            add("unlocated")
            add("local-radio-estimate")
            add("radio-estimate")
            add(MAX_FINGERPRINT_SCANS.toString())
        }.toTypedArray()
        val candidateSql = """
            WITH requested_mac(radio_type, compact_identifier) AS (VALUES $requestedMacRows),
            requested_exact(radio_type, identifier) AS (VALUES $requestedExactRows),
            candidates AS (
                SELECT o.observed_at, o.radio_type, o.identifier
                FROM requested_mac r
                JOIN radio_observations o INDEXED BY radio_obs_radio_compact_located_time
                  ON o.radio_type = r.radio_type
                  AND replace(replace(replace(lower(o.identifier), ':', ''), '-', ''), '.', '') = r.compact_identifier
                JOIN radio_sources s ON s.id = o.source_id
                LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id
                  AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
                  AND sg.radio_type = o.radio_type
                WHERE s.enabled = 1 AND s.trust_weight > 0
                  AND (sg.enabled IS NULL OR sg.enabled = 1)
                  AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
                  AND o.observed_at >= ? AND o.observed_at <= ?
                  AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
                  AND o.position_source NOT IN (?, ?, ?)
                  AND o.quality_status NOT IN ('suspect', 'outlier')

                UNION ALL

                SELECT o.observed_at, o.radio_type, o.identifier
                FROM requested_exact r
                JOIN radio_observations o INDEXED BY radio_obs_radio_exact_located_time
                  ON o.radio_type = r.radio_type
                  AND o.identifier = r.identifier
                JOIN radio_sources s ON s.id = o.source_id
                LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id
                  AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
                  AND sg.radio_type = o.radio_type
                WHERE s.enabled = 1 AND s.trust_weight > 0
                  AND (sg.enabled IS NULL OR sg.enabled = 1)
                  AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
                  AND o.observed_at >= ? AND o.observed_at <= ?
                  AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
                  AND o.position_source NOT IN (?, ?, ?)
                  AND o.quality_status NOT IN ('suspect', 'outlier')
            )
            SELECT observed_at
            FROM candidates
            GROUP BY observed_at
            ORDER BY COUNT(DISTINCT radio_type || ':' || identifier) DESC, observed_at DESC
            LIMIT ?
        """.trimIndent()

        val candidateQueryStartedAtNanos = System.nanoTime()
        val timestamps = db.rawQuery(candidateSql, timestampArguments).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.getLong(0))
            }
        }
        val candidateQueryDurationMillis =
            ((System.nanoTime() - candidateQueryStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)

        // Only ask SQLite for an execution plan after a slow candidate search; this is diagnostic
        // and keeps EXPLAIN out of the normal scan hot path.
        val queryPlanStartedAtNanos = System.nanoTime()
        val candidatePlanUsesCompactMacIndex = if (
            macKeys.isNotEmpty() && candidateQueryDurationMillis >= SLOW_FINGERPRINT_QUERY_PLAN_THRESHOLD_MS
        ) {
            runCatching {
                db.rawQuery("EXPLAIN QUERY PLAN $candidateSql", timestampArguments).use { cursor ->
                    var used = false
                    while (cursor.moveToNext()) {
                        val detail = cursor.getString(3).orEmpty()
                        if (detail.contains("radio_obs_radio_compact_located_time")) used = true
                    }
                    used
                }
            }.getOrNull()
        } else null
        val queryPlanDurationMillis = elapsedMillis(queryPlanStartedAtNanos)

        if (timestamps.isEmpty()) {
            val emptyResult = FingerprintSampleLoadResult(
                candidateQueryDurationMillis = candidateQueryDurationMillis,
                candidateTimestampCount = 0,
                macKeyCount = macKeys.size,
                exactKeyCount = exactKeys.size,
                databaseVersion = databaseVersion,
                compactMacIndexAvailable = compactMacIndexAvailable,
                candidatePlanUsesCompactMacIndex = candidatePlanUsesCompactMacIndex
            )
            val cacheStoreStartedAtNanos = System.nanoTime()
            cacheFingerprintSamples(cacheKey, cacheGeneration, timestamps, emptyResult)
            val cacheStoreDurationMillis = elapsedMillis(cacheStoreStartedAtNanos)
            val totalDuration = elapsedMillis(loadStartedAtNanos)
            val accountedDuration = keyPreparationDurationMillis + databaseOpenDurationMillis +
                databaseVersionDurationMillis + cacheKeyDurationMillis + generationQueryDurationMillis +
                cacheLookupDurationMillis + indexMetadataDurationMillis + candidateQueryDurationMillis +
                queryPlanDurationMillis + cacheStoreDurationMillis
            return emptyResult.copy(
                stageTimings = "всего загрузка=" + totalDuration + " мс, подготовка ключей=" +
                    keyPreparationDurationMillis + " мс, readableDatabase=" + databaseOpenDurationMillis +
                    " мс, db.version=" + databaseVersionDurationMillis + " мс, cache key=" +
                    cacheKeyDurationMillis + " мс, generation SQL=" + generationQueryDurationMillis +
                    " мс, cache lookup/lock=" + cacheLookupDurationMillis + " мс, index metadata=" +
                    indexMetadataDurationMillis + " мс, candidates=" + candidateQueryDurationMillis +
                    " мс, EXPLAIN=" + queryPlanDurationMillis + " мс, cache store/lock=" +
                    cacheStoreDurationMillis + " мс, неразложенный остаток=" +
                    (totalDuration - accountedDuration).coerceAtLeast(0L) + " мс, cache=MISS"
            )
        }

        val placeholders = timestamps.joinToString(",") { "?" }
        val arguments = (timestamps.map(Long::toString) + listOf(
            "unlocated", "local-radio-estimate", "radio-estimate"
        )).toTypedArray()
        val expansionSql = """
            SELECT o.radio_type, o.identifier, o.latitude, o.longitude,
                   o.accuracy / MAX(s.trust_weight * COALESCE(sg.trust_weight, 1.0), 0.01) AS effective_accuracy,
                   o.rssi, o.observed_at, o.position_source
            FROM radio_observations o INDEXED BY radio_obs_located_time
            JOIN radio_sources s ON s.id = o.source_id
            LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id
              AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
              AND sg.radio_type = o.radio_type
            WHERE s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1) AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.observed_at IN ($placeholders)
              AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
              AND o.position_source NOT IN (?, ?, ?)
              AND o.quality_status NOT IN ('suspect', 'outlier')
            ORDER BY observed_at DESC
            LIMIT 20000
        """.trimIndent()
        val expansionQueryStartedAtNanos = System.nanoTime()
        val samples = db.rawQuery(expansionSql, arguments).use { cursor ->
            val result = ArrayList<RadioFingerprintSample>()
            while (cursor.moveToNext()) {
                val latIndex = cursor.getColumnIndexOrThrow("latitude")
                val lonIndex = cursor.getColumnIndexOrThrow("longitude")
                result.add(
                    RadioFingerprintSample(
                        radioType = cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty(),
                        identifier = canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty()),
                        latitude = if (cursor.isNull(latIndex)) null else cursor.getDouble(latIndex),
                        longitude = if (cursor.isNull(lonIndex)) null else cursor.getDouble(lonIndex),
                        accuracyMeters = cursor.getDouble(cursor.getColumnIndexOrThrow("effective_accuracy"))
                            .takeUnless { cursor.isNull(cursor.getColumnIndexOrThrow("effective_accuracy")) },
                        rssi = cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                        observedAt = cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                        positionSource = cursor.getString(cursor.getColumnIndexOrThrow("position_source")).orEmpty()
                    )
                )
            }
            result
        }
        val expansionQueryDurationMillis =
            ((System.nanoTime() - expansionQueryStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)

        val result = FingerprintSampleLoadResult(
            samples = samples,
            candidateQueryDurationMillis = candidateQueryDurationMillis,
            expansionQueryDurationMillis = expansionQueryDurationMillis,
            candidateTimestampCount = timestamps.size,
            macKeyCount = macKeys.size,
            exactKeyCount = exactKeys.size,
            databaseVersion = databaseVersion,
            compactMacIndexAvailable = compactMacIndexAvailable,
            candidatePlanUsesCompactMacIndex = candidatePlanUsesCompactMacIndex
        )
        val cacheStoreStartedAtNanos = System.nanoTime()
        cacheFingerprintSamples(cacheKey, cacheGeneration, timestamps, result)
        val cacheStoreDurationMillis = elapsedMillis(cacheStoreStartedAtNanos)
        val totalDuration = elapsedMillis(loadStartedAtNanos)
        val accountedDuration = keyPreparationDurationMillis + databaseOpenDurationMillis +
            databaseVersionDurationMillis + cacheKeyDurationMillis + generationQueryDurationMillis +
            cacheLookupDurationMillis + indexMetadataDurationMillis + candidateQueryDurationMillis +
            queryPlanDurationMillis + expansionQueryDurationMillis + cacheStoreDurationMillis
        return result.copy(
            stageTimings = "всего загрузка=" + totalDuration + " мс, подготовка ключей=" +
                keyPreparationDurationMillis + " мс, readableDatabase=" + databaseOpenDurationMillis +
                " мс, db.version=" + databaseVersionDurationMillis + " мс, cache key=" +
                cacheKeyDurationMillis + " мс, generation SQL=" + generationQueryDurationMillis +
                " мс, cache lookup/lock=" + cacheLookupDurationMillis + " мс, index metadata=" +
                indexMetadataDurationMillis + " мс, candidates=" + candidateQueryDurationMillis +
                " мс, EXPLAIN=" + queryPlanDurationMillis + " мс, expansion=" +
                expansionQueryDurationMillis + " мс, cache store/lock=" + cacheStoreDurationMillis +
                " мс, неразложенный остаток=" + (totalDuration - accountedDuration).coerceAtLeast(0L) +
                " мс, cache=MISS"
        )
    }

    private fun fingerprintCacheKey(keys: List<RadioSignal>): String =
        TimeZone.getDefault().id + "|" +
        keys.asSequence().map { signal ->
            val compactMac = if (signal.type == "wifi" || signal.type == "ble") {
                compactRadioMacIdentifier(signal.identifier)
            } else null
            if (compactMac != null) "${signal.type}|mac|$compactMac"
            else "${signal.type}|exact|${signal.identifier}"
        }.distinct().sorted().joinToString("\u001f")

    private fun readFingerprintCacheGeneration(db: SQLiteDatabase): Long =
        db.rawQuery(
            "SELECT generation FROM radio_fingerprint_state WHERE id = 1",
            null
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else 0L }

    private fun getCachedFingerprintSamples(
        key: String,
        generation: Long,
        startTime: Long
    ): FingerprintSampleLoadResult? = synchronized(fingerprintCacheLock) {
        val entry = fingerprintCache.remove(key) ?: return@synchronized null
        val ageNanos = System.nanoTime() - entry.loadedAtNanos
        val oldestCandidateStillEligible = entry.candidateTimestamps.minOrNull()
            ?.let { it >= startTime } ?: true
        if (entry.generation != generation || ageNanos !in 0..FINGERPRINT_CACHE_TTL_NANOS ||
            !oldestCandidateStillEligible
        ) return@synchronized null
        fingerprintCache[key] = entry
        entry.result
    }

    private fun cacheFingerprintSamples(
        key: String,
        generation: Long,
        timestamps: List<Long>,
        result: FingerprintSampleLoadResult
    ) {
        if (result.samples.size > MAX_FINGERPRINT_CACHE_SAMPLES) return
        synchronized(fingerprintCacheLock) {
            fingerprintCache.remove(key)
            fingerprintCache[key] = FingerprintCacheEntry(
                generation = generation,
                loadedAtNanos = System.nanoTime(),
                candidateTimestamps = timestamps.toList(),
                result = result.copy(cacheHit = false)
            )
            while (fingerprintCache.size > MAX_FINGERPRINT_CACHE_ENTRIES ||
                fingerprintCache.values.sumOf { it.result.samples.size } > MAX_FINGERPRINT_CACHE_SAMPLES
            ) {
                val oldest = fingerprintCache.entries.iterator()
                if (!oldest.hasNext()) break
                oldest.next()
                oldest.remove()
            }
        }
    }

    /**
     * Supports the normalized Wi-Fi/BLE MAC expression used by fingerprint candidate lookup.
     * The expression intentionally matches loadFingerprintSamples() byte-for-byte so SQLite
     * can use this index instead of scanning every observation of a radio type.
     */
    private fun createRadioObservationCompactMacIndex(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_obs_radio_compact_time ON radio_observations(" +
                "radio_type, " +
                "replace(replace(replace(lower(identifier), ':', ''), '-', ''), '.', ''), " +
                "observed_at DESC)"
        )
    }

    private fun createRadioFingerprintPerformanceSupport(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_obs_radio_compact_located_time ON radio_observations(" +
                "radio_type, " +
                "replace(replace(replace(lower(identifier), ':', ''), '-', ''), '.', ''), " +
                "observed_at DESC) WHERE latitude IS NOT NULL AND longitude IS NOT NULL"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_obs_radio_exact_located_time ON " +
                "radio_observations(radio_type, identifier, observed_at DESC) " +
                "WHERE latitude IS NOT NULL AND longitude IS NOT NULL"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_obs_located_time ON radio_observations(observed_at DESC) " +
                "WHERE latitude IS NOT NULL AND longitude IS NOT NULL"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_fingerprint_state (" +
                "id INTEGER PRIMARY KEY CHECK(id = 1), generation INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL("INSERT OR IGNORE INTO radio_fingerprint_state(id, generation) VALUES(1, 0)")
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_observation_insert " +
                "AFTER INSERT ON radio_observations " +
                "WHEN NEW.latitude IS NOT NULL AND NEW.longitude IS NOT NULL " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_observation_update " +
                "AFTER UPDATE ON radio_observations " +
                "WHEN (OLD.latitude IS NOT NULL AND OLD.longitude IS NOT NULL) OR " +
                "(NEW.latitude IS NOT NULL AND NEW.longitude IS NOT NULL) " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_observation_delete " +
                "AFTER DELETE ON radio_observations " +
                "WHEN OLD.latitude IS NOT NULL AND OLD.longitude IS NOT NULL " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_source_update " +
                "AFTER UPDATE OF enabled, trust_weight ON radio_sources " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_source_delete " +
                "AFTER DELETE ON radio_sources " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_segment_insert " +
                "AFTER INSERT ON radio_source_segment_settings " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_segment_update " +
                "AFTER UPDATE OF enabled, trust_weight ON radio_source_segment_settings " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
        db.execSQL(
            "CREATE TRIGGER IF NOT EXISTS radio_fingerprint_segment_delete " +
                "AFTER DELETE ON radio_source_segment_settings " +
                "BEGIN UPDATE radio_fingerprint_state SET generation = generation + 1 WHERE id = 1; END"
        )
    }

    private fun createRadioSourcesTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE radio_sources (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "kind TEXT NOT NULL CHECK(kind IN ('local','wigle','beacondb','custom')), " +
                "name TEXT NOT NULL, created_at INTEGER NOT NULL, last_seen INTEGER NOT NULL, " +
                "enabled INTEGER NOT NULL DEFAULT 1 CHECK(enabled IN (0,1)), " +
                "trust_weight REAL NOT NULL DEFAULT 1.0 CHECK(trust_weight >= 0.0 AND trust_weight <= 1.0), " +
                "fingerprint TEXT UNIQUE)"
        )
        db.execSQL("CREATE INDEX radio_sources_created ON radio_sources(created_at DESC, id DESC)")
    }

    private fun createOpenCellIdCellsTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS opencellid_cells (" +
                "radio TEXT NOT NULL CHECK(radio IN ('GSM','UMTS','LTE','NR')), " +
                "mcc INTEGER NOT NULL CHECK(mcc BETWEEN 1 AND 999), " +
                "mnc INTEGER NOT NULL CHECK(mnc BETWEEN 0 AND 999), " +
                "area INTEGER NOT NULL CHECK(area >= 0), " +
                "cell_id INTEGER NOT NULL CHECK(cell_id > 0), " +
                "latitude REAL, longitude REAL, range_m INTEGER, " +
                "samples INTEGER NOT NULL DEFAULT 0 CHECK(samples >= 0), " +
                "changeable INTEGER NOT NULL DEFAULT 0 CHECK(changeable IN (0,1)), " +
                "checked_at INTEGER NOT NULL, " +
                "status TEXT NOT NULL CHECK(status IN ('found','not_found')), " +
                "PRIMARY KEY(radio, mcc, mnc, area, cell_id), " +
                "CHECK((status = 'found' AND latitude IS NOT NULL AND longitude IS NOT NULL) OR " +
                    "(status = 'not_found' AND latitude IS NULL AND longitude IS NULL)))"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS opencellid_checked_at " +
                "ON opencellid_cells(checked_at DESC)"
        )
    }

    private fun createRadioAutoRefinementTables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE radio_auto_refinements (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "source_id INTEGER NOT NULL REFERENCES radio_sources(id) ON DELETE CASCADE, " +
                "provider TEXT NOT NULL CHECK(provider IN ('beacondb','opencellid')), " +
                "radio_type TEXT NOT NULL CHECK(radio_type IN ('wifi','cell','ble')), " +
                "identifier TEXT NOT NULL, latitude REAL NOT NULL, longitude REAL NOT NULL, " +
                "accuracy REAL NOT NULL, observed_at INTEGER NOT NULL, " +
                "UNIQUE(source_id, radio_type, identifier), " +
                "CHECK(latitude BETWEEN -90 AND 90), CHECK(longitude BETWEEN -180 AND 180), " +
                "CHECK(accuracy > 0))"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_auto_refinement_lookup " +
                "ON radio_auto_refinements(radio_type, identifier, observed_at DESC)"
        )
        db.execSQL(
            "CREATE TABLE radio_auto_refinement_attempts (" +
                "provider TEXT NOT NULL CHECK(provider IN ('beacondb','opencellid')), " +
                "fingerprint TEXT NOT NULL, attempts INTEGER NOT NULL DEFAULT 0, " +
                "last_attempt_at INTEGER NOT NULL, next_allowed_at INTEGER NOT NULL, " +
                "status TEXT NOT NULL, PRIMARY KEY(provider, fingerprint))"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS radio_auto_refinement_attempts_next " +
                "ON radio_auto_refinement_attempts(provider, next_allowed_at)"
        )
    }

    private fun createRadioSourceSegmentSettingsTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE radio_source_segment_settings (" +
                "source_id INTEGER NOT NULL REFERENCES radio_sources(id) ON DELETE CASCADE, " +
                "day_key TEXT NOT NULL, " +
                "radio_type TEXT NOT NULL CHECK(radio_type IN ('wifi','cell','ble')), " +
                "enabled INTEGER NOT NULL DEFAULT 1 CHECK(enabled IN (0,1)), " +
                "trust_weight REAL NOT NULL DEFAULT 1.0 CHECK(trust_weight >= 0.0 AND trust_weight <= 1.0), " +
                "PRIMARY KEY(source_id, day_key, radio_type))"
        )
        db.execSQL("CREATE INDEX radio_source_segment_enabled ON radio_source_segment_settings(enabled, source_id, day_key)")
    }

    private fun ensureLocalSource(db: SQLiteDatabase): Long {
        db.rawQuery("SELECT id FROM radio_sources WHERE kind = 'local' ORDER BY id LIMIT 1", null).use {
            if (it.moveToFirst()) return it.getLong(0)
        }
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("kind", "local"); put("name", "Локальная запись")
            put("created_at", now); put("last_seen", now); put("enabled", 1); put("trust_weight", 1.0)
        }
        return db.insertOrThrow("radio_sources", null, values)
    }

    private fun createOrGetImportedSource(
        db: SQLiteDatabase, kind: String, name: String, fingerprint: String, now: Long
    ): Long {
        require(kind == "wigle" || kind == "custom") { "Недопустимый вид источника импорта." }
        val key = fingerprint.take(100)
        db.rawQuery("SELECT id FROM radio_sources WHERE fingerprint = ?", arrayOf(key)).use {
            if (it.moveToFirst()) {
                val id = it.getLong(0)
                db.update("radio_sources", ContentValues().apply { put("last_seen", now) },
                    "id = ?", arrayOf(id.toString()))
                return id
            }
        }
        val values = ContentValues().apply {
            put("kind", kind); put("name", name.take(120))
            put("created_at", now); put("last_seen", now)
            put("enabled", 1); put("trust_weight", 1.0); put("fingerprint", key)
        }
        val inserted = db.insertWithOnConflict("radio_sources", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        if (inserted > 0L) return inserted
        db.rawQuery("SELECT id FROM radio_sources WHERE fingerprint = ?", arrayOf(key)).use {
            if (it.moveToFirst()) return it.getLong(0)
        }
        throw IllegalStateException("Не удалось создать источник импорта.")
    }


    private fun isValidSourceDayKey(dayKey: String): Boolean =
        dayKey.length == 10 &&
            Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(dayKey) &&
            runCatching { java.time.LocalDate.parse(dayKey) }.isSuccess

    /** Groups detailed observations by local calendar day, per source. */
    fun listRadioSourceDays(): List<RadioSourceDayRecord> {
        val result = ArrayList<RadioSourceDayRecord>()
        readableDatabase.rawQuery(
            "SELECT source_id, strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') AS day_key, " +
                "MIN(observed_at) AS first_observed, MAX(observed_at) AS last_observed, COUNT(*) AS observations, " +
                "COUNT(DISTINCT radio_type || ':' || identifier) AS radios, " +
                "SUM(CASE WHEN radio_type = 'wifi' THEN 1 ELSE 0 END) AS wifi_count, " +
                "SUM(CASE WHEN radio_type = 'cell' THEN 1 ELSE 0 END) AS cell_count, " +
                "SUM(CASE WHEN radio_type = 'ble' THEN 1 ELSE 0 END) AS ble_count " +
                "FROM radio_observations GROUP BY source_id, day_key ORDER BY day_key DESC, source_id ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val dayKey = cursor.getString(cursor.getColumnIndexOrThrow("day_key")).orEmpty()
                if (dayKey.isBlank() || !isValidSourceDayKey(dayKey)) continue
                result.add(
                    RadioSourceDayRecord(
                        sourceId = cursor.getLong(cursor.getColumnIndexOrThrow("source_id")),
                        dayKey = dayKey,
                        firstObservedAt = cursor.getLong(cursor.getColumnIndexOrThrow("first_observed")),
                        lastObservedAt = cursor.getLong(cursor.getColumnIndexOrThrow("last_observed")),
                        observationCount = cursor.getInt(cursor.getColumnIndexOrThrow("observations")),
                        radioCount = cursor.getInt(cursor.getColumnIndexOrThrow("radios")),
                        wifiObservations = cursor.getInt(cursor.getColumnIndexOrThrow("wifi_count")),
                        cellObservations = cursor.getInt(cursor.getColumnIndexOrThrow("cell_count")),
                        bleObservations = cursor.getInt(cursor.getColumnIndexOrThrow("ble_count"))
                    )
                )
            }
        }
        return result
    }

    /**
     * Undo payloads are short-lived snapshots. They are scoped to the current process so a
     * process restart cannot leave a previous snackbar capable of restoring deleted data.
     */
    private fun createRadioDeletionUndoTables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo (" +
                "undo_token TEXT PRIMARY KEY, source_id INTEGER NOT NULL, day_key TEXT NOT NULL, " +
                "radio_type TEXT, action TEXT NOT NULL CHECK(action IN ('day','segment')), " +
                "created_at INTEGER NOT NULL, process_session TEXT NOT NULL, source_last_seen INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo_keys (" +
                "undo_token TEXT NOT NULL, radio_type TEXT NOT NULL, identifier TEXT NOT NULL, " +
                "PRIMARY KEY(undo_token, radio_type, identifier))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo_points (" +
                "undo_token TEXT NOT NULL, id INTEGER NOT NULL, radio_type TEXT NOT NULL, identifier TEXT NOT NULL, " +
                "label TEXT NOT NULL, ssid TEXT NOT NULL, notes TEXT NOT NULL, latitude REAL, longitude REAL, accuracy REAL, " +
                "last_rssi INTEGER NOT NULL, peak_rssi INTEGER NOT NULL, frequency INTEGER NOT NULL, " +
                "first_seen INTEGER NOT NULL, last_seen INTEGER NOT NULL, sightings INTEGER NOT NULL, " +
                "position_source TEXT NOT NULL, source_id INTEGER, position_observed_at INTEGER, " +
                "PRIMARY KEY(undo_token, id))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo_observations (" +
                "undo_token TEXT NOT NULL, id INTEGER NOT NULL, radio_type TEXT NOT NULL, identifier TEXT NOT NULL, " +
                "latitude REAL, longitude REAL, accuracy REAL, rssi INTEGER NOT NULL, frequency INTEGER NOT NULL, " +
                "observed_at INTEGER NOT NULL, position_source TEXT NOT NULL, source_id INTEGER NOT NULL, " +
                "PRIMARY KEY(undo_token, id))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo_history (" +
                "undo_token TEXT NOT NULL, id INTEGER NOT NULL, scanned_at INTEGER NOT NULL, " +
                "wifi_count INTEGER NOT NULL, cell_count INTEGER NOT NULL, ble_count INTEGER NOT NULL, " +
                "matched_count INTEGER NOT NULL, latitude REAL, longitude REAL, accuracy REAL, " +
                "mode TEXT NOT NULL, recorded INTEGER NOT NULL, PRIMARY KEY(undo_token, id))"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS radio_deletion_undo_segments (" +
                "undo_token TEXT NOT NULL, source_id INTEGER NOT NULL, day_key TEXT NOT NULL, radio_type TEXT NOT NULL, " +
                "enabled INTEGER NOT NULL, trust_weight REAL NOT NULL, PRIMARY KEY(undo_token, source_id, day_key, radio_type))"
        )
    }

    private fun clearRadioDeletionUndoToken(db: SQLiteDatabase, undoToken: String) {
        db.delete("radio_deletion_undo_keys", "undo_token = ?", arrayOf(undoToken))
        db.delete("radio_deletion_undo_points", "undo_token = ?", arrayOf(undoToken))
        db.delete("radio_deletion_undo_observations", "undo_token = ?", arrayOf(undoToken))
        db.delete("radio_deletion_undo_history", "undo_token = ?", arrayOf(undoToken))
        db.delete("radio_deletion_undo_segments", "undo_token = ?", arrayOf(undoToken))
        db.delete("radio_deletion_undo", "undo_token = ?", arrayOf(undoToken))
    }

    private fun clearAllRadioDeletionUndo(db: SQLiteDatabase) {
        db.delete("radio_deletion_undo_keys", null, null)
        db.delete("radio_deletion_undo_points", null, null)
        db.delete("radio_deletion_undo_observations", null, null)
        db.delete("radio_deletion_undo_history", null, null)
        db.delete("radio_deletion_undo_segments", null, null)
        db.delete("radio_deletion_undo", null, null)
    }

    private fun purgeRadioDeletionUndo(db: SQLiteDatabase) {
        val expiryBefore = System.currentTimeMillis() - RADIO_DELETION_UNDO_TTL_MS
        val staleTokens = ArrayList<String>()
        db.rawQuery(
            "SELECT undo_token FROM radio_deletion_undo WHERE process_session <> ? OR created_at < ?",
            arrayOf(PROCESS_UNDO_SESSION_ID, expiryBefore.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) staleTokens.add(cursor.getString(0).orEmpty())
        }
        staleTokens.forEach { clearRadioDeletionUndoToken(db, it) }
    }

    private fun createRadioDeletionUndoSnapshot(
        db: SQLiteDatabase,
        sourceId: Long,
        dayKey: String,
        radioType: String?,
        action: String,
        affected: Set<Pair<String, String>>,
        includeScanHistory: Boolean
    ): String {
        clearAllRadioDeletionUndo(db)
        val oldLastSeen = db.rawQuery(
            "SELECT last_seen FROM radio_sources WHERE id = ?",
            arrayOf(sourceId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.getLong(0) else System.currentTimeMillis()
        }
        val token = UUID.randomUUID().toString()
        db.insertOrThrow(
            "radio_deletion_undo",
            null,
            ContentValues().apply {
                put("undo_token", token)
                put("source_id", sourceId)
                put("day_key", dayKey)
                if (radioType == null) putNull("radio_type") else put("radio_type", radioType)
                put("action", action)
                put("created_at", System.currentTimeMillis())
                put("process_session", PROCESS_UNDO_SESSION_ID)
                put("source_last_seen", oldLastSeen)
            }
        )
        affected.forEach { (type, identifier) ->
            db.insertOrThrow(
                "radio_deletion_undo_keys",
                null,
                ContentValues().apply {
                    put("undo_token", token)
                    put("radio_type", type)
                    put("identifier", identifier)
                }
            )
        }

        db.execSQL(
            "INSERT INTO radio_deletion_undo_points (" +
                "undo_token, id, radio_type, identifier, label, ssid, notes, latitude, longitude, accuracy, " +
                "last_rssi, peak_rssi, frequency, first_seen, last_seen, sightings, position_source, source_id, position_observed_at) " +
                "SELECT ?, p.id, p.radio_type, p.identifier, p.label, p.ssid, p.notes, p.latitude, p.longitude, p.accuracy, " +
                "p.last_rssi, p.peak_rssi, p.frequency, p.first_seen, p.last_seen, p.sightings, p.position_source, " +
                "p.source_id, p.position_observed_at FROM radio_points p WHERE EXISTS (" +
                "SELECT 1 FROM radio_deletion_undo_keys k WHERE k.undo_token = ? " +
                "AND k.radio_type = p.radio_type AND k.identifier = p.identifier)",
            arrayOf(token, token)
        )

        val observationFilter = buildString {
            append("source_id = ? AND strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') = ?")
            if (radioType != null) append(" AND radio_type = ?")
        }
        val observationArgs = mutableListOf(token, sourceId.toString(), dayKey)
        if (radioType != null) observationArgs.add(radioType)
        db.execSQL(
            "INSERT INTO radio_deletion_undo_observations (" +
                "undo_token, id, radio_type, identifier, latitude, longitude, accuracy, rssi, frequency, observed_at, position_source, source_id) " +
                "SELECT ?, id, radio_type, identifier, latitude, longitude, accuracy, rssi, frequency, observed_at, position_source, source_id " +
                "FROM radio_observations WHERE " + observationFilter,
            observationArgs.toTypedArray()
        )
        if (includeScanHistory) {
            db.execSQL(
                "INSERT INTO radio_deletion_undo_history (" +
                    "undo_token, id, scanned_at, wifi_count, cell_count, ble_count, matched_count, latitude, longitude, accuracy, mode, recorded) " +
                    "SELECT ?, id, scanned_at, wifi_count, cell_count, ble_count, matched_count, latitude, longitude, accuracy, mode, recorded " +
                    "FROM scan_history WHERE strftime('%Y-%m-%d', scanned_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(token, dayKey)
            )
        }
        val segmentSettingsFilter = if (radioType == null) {
            "source_id = ? AND day_key = ?"
        } else {
            "source_id = ? AND day_key = ? AND radio_type = ?"
        }
        val segmentSettingsArgs = mutableListOf(token, sourceId.toString(), dayKey)
        if (radioType != null) segmentSettingsArgs.add(radioType)
        db.execSQL(
            "INSERT INTO radio_deletion_undo_segments (undo_token, source_id, day_key, radio_type, enabled, trust_weight) " +
                "SELECT ?, source_id, day_key, radio_type, enabled, trust_weight FROM radio_source_segment_settings " +
                "WHERE " + segmentSettingsFilter,
            segmentSettingsArgs.toTypedArray()
        )
        return token
    }

    /**
     * Undo the latest source/day or source/day/type deletion during the snackbar window.
     * The original rows are restored transactionally; snapshots are discarded on success.
     */
    fun undoRadioSourceDeletion(undoToken: String): Boolean {
        if (undoToken.isBlank() || undoToken.length > 64) return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            var sourceId: Long? = null
            var createdAt = 0L
            var processSession = ""
            var sourceLastSeen = 0L
            db.rawQuery(
                "SELECT source_id, created_at, process_session, source_last_seen FROM radio_deletion_undo WHERE undo_token = ?",
                arrayOf(undoToken)
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    sourceId = cursor.getLong(0)
                    createdAt = cursor.getLong(1)
                    processSession = cursor.getString(2).orEmpty()
                    sourceLastSeen = cursor.getLong(3)
                }
            }
            val savedSourceId = sourceId
            if (savedSourceId == null) {
                db.setTransactionSuccessful()
                return false
            }
            val age = System.currentTimeMillis() - createdAt
            if (processSession != PROCESS_UNDO_SESSION_ID || age < 0L || age > RADIO_DELETION_UNDO_TTL_MS) {
                clearRadioDeletionUndoToken(db, undoToken)
                db.setTransactionSuccessful()
                return false
            }
            if (readSourceState(db, savedSourceId) == null) {
                clearRadioDeletionUndoToken(db, undoToken)
                db.setTransactionSuccessful()
                return false
            }

            db.execSQL(
                "INSERT OR REPLACE INTO radio_observations (" +
                    "id, radio_type, identifier, latitude, longitude, accuracy, rssi, frequency, observed_at, position_source, source_id) " +
                    "SELECT id, radio_type, identifier, latitude, longitude, accuracy, rssi, frequency, observed_at, position_source, source_id " +
                    "FROM radio_deletion_undo_observations WHERE undo_token = ?",
                arrayOf(undoToken)
            )
            db.execSQL(
                "INSERT OR REPLACE INTO radio_points (" +
                    "id, radio_type, identifier, label, ssid, notes, latitude, longitude, accuracy, last_rssi, peak_rssi, frequency, " +
                    "first_seen, last_seen, sightings, position_source, source_id, position_observed_at) " +
                    "SELECT b.id, b.radio_type, b.identifier, b.label, b.ssid, b.notes, b.latitude, b.longitude, b.accuracy, " +
                    "b.last_rssi, b.peak_rssi, b.frequency, b.first_seen, b.last_seen, b.sightings, b.position_source, " +
                    "b.source_id, b.position_observed_at FROM radio_deletion_undo_points b " +
                    "WHERE b.undo_token = ? AND (b.source_id IS NULL OR EXISTS " +
                    "(SELECT 1 FROM radio_sources s WHERE s.id = b.source_id))",
                arrayOf(undoToken)
            )
            db.execSQL(
                "INSERT OR REPLACE INTO scan_history (" +
                    "id, scanned_at, wifi_count, cell_count, ble_count, matched_count, latitude, longitude, accuracy, mode, recorded) " +
                    "SELECT id, scanned_at, wifi_count, cell_count, ble_count, matched_count, latitude, longitude, accuracy, mode, recorded " +
                    "FROM radio_deletion_undo_history WHERE undo_token = ?",
                arrayOf(undoToken)
            )
            db.execSQL(
                "INSERT OR REPLACE INTO radio_source_segment_settings (source_id, day_key, radio_type, enabled, trust_weight) " +
                    "SELECT b.source_id, b.day_key, b.radio_type, b.enabled, b.trust_weight " +
                    "FROM radio_deletion_undo_segments b WHERE b.undo_token = ? " +
                    "AND EXISTS (SELECT 1 FROM radio_sources s WHERE s.id = b.source_id)",
                arrayOf(undoToken)
            )
            db.update(
                "radio_sources",
                ContentValues().apply { put("last_seen", sourceLastSeen) },
                "id = ?",
                arrayOf(savedSourceId.toString())
            )
            clearRadioDeletionUndoToken(db, undoToken)
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    fun discardRadioSourceDeletionUndo(undoToken: String) {
        if (undoToken.isBlank() || undoToken.length > 64) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearRadioDeletionUndoToken(db, undoToken)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /**
     * Deletes detailed observations for one source/day, then recomputes affected summary positions.
     * The selected-coordinate timestamp prevents a deleted day from becoming a stale position candidate.
     */
    fun deleteRadioSourceDay(sourceId: Long, dayKey: String): RadioSourceDayDeleteResult {
        require(isValidSourceDayKey(dayKey)) { "Неверная дата источника." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val sourceState = readSourceState(db, sourceId) ?: return RadioSourceDayDeleteResult(0, 0, 0)
            val affected = LinkedHashSet<Pair<String, String>>()
            db.rawQuery(
                "SELECT radio_type, identifier FROM radio_points WHERE source_id = ? AND position_observed_at IS NOT NULL " +
                    "AND strftime('%Y-%m-%d', position_observed_at / 1000, 'unixepoch', 'localtime') = ? " +
                    "UNION SELECT radio_type, identifier FROM radio_observations WHERE source_id = ? " +
                    "AND strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(sourceId.toString(), dayKey, sourceId.toString(), dayKey)
            ).use { cursor ->
                while (cursor.moveToNext()) affected.add(cursor.getString(0).orEmpty() to cursor.getString(1).orEmpty())
            }

            val undoToken = createRadioDeletionUndoSnapshot(
                db, sourceId, dayKey, radioType = null, action = "day",
                affected = affected, includeScanHistory = sourceState.first == "local"
            )
            db.update(
                "radio_points",
                ContentValues().apply {
                    putNull("latitude"); putNull("longitude"); putNull("accuracy")
                    putNull("source_id"); putNull("position_observed_at")
                    put("position_source", "unlocated")
                },
                "source_id = ? AND position_observed_at IS NOT NULL " +
                    "AND strftime('%Y-%m-%d', position_observed_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(sourceId.toString(), dayKey)
            )
            val deleted = db.delete(
                "radio_observations",
                "source_id = ? AND strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(sourceId.toString(), dayKey)
            )
            val deletedHistory = if (sourceState.first == "local") {
                db.delete(
                    "scan_history",
                    "strftime('%Y-%m-%d', scanned_at / 1000, 'unixepoch', 'localtime') = ?",
                    arrayOf(dayKey)
                )
            } else 0
            val deletedSegmentSettings = db.delete(
                "radio_source_segment_settings",
                "source_id = ? AND day_key = ?",
                arrayOf(sourceId.toString(), dayKey)
            )

            db.execSQL(
                "UPDATE radio_sources SET last_seen = MAX(created_at, COALESCE(" +
                    "(SELECT MAX(observed_at) FROM radio_observations WHERE source_id = ?), created_at)) WHERE id = ?",
                arrayOf(sourceId.toString(), sourceId.toString())
            )
            affected.forEach { (type, identifier) -> rebuildRadioPointPosition(db, type, identifier) }
            val hasChanges = deleted > 0 || deletedHistory > 0 || deletedSegmentSettings > 0 || affected.isNotEmpty()
            if (!hasChanges) clearRadioDeletionUndoToken(db, undoToken)
            db.setTransactionSuccessful()
            return RadioSourceDayDeleteResult(
                deleted, deletedHistory, affected.size, undoToken.takeIf { hasChanges }
            )
        } finally {
            db.endTransaction()
        }
    }


    fun listRadioSourceSegments(sourceId: Long? = null): List<RadioSourceSegmentRecord> {
        val where = if (sourceId == null) "" else "WHERE o.source_id = ? "
        val args = sourceId?.let { arrayOf(it.toString()) } ?: emptyArray()
        val result = ArrayList<RadioSourceSegmentRecord>()
        readableDatabase.rawQuery(
            "SELECT o.source_id, strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime') AS day_key, " +
                "o.radio_type, MIN(o.observed_at) AS first_observed, MAX(o.observed_at) AS last_observed, " +
                "COUNT(*) AS observations, COUNT(DISTINCT o.identifier) AS radios, " +
                "MIN(o.rssi) AS min_rssi, MAX(o.rssi) AS max_rssi, " +
                "COALESCE(st.enabled, 1) AS segment_enabled, COALESCE(st.trust_weight, 1.0) AS segment_weight " +
                "FROM radio_observations o " +
                "LEFT JOIN radio_source_segment_settings st ON st.source_id = o.source_id " +
                "AND st.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime') " +
                "AND st.radio_type = o.radio_type " +
                where + "GROUP BY o.source_id, day_key, o.radio_type " +
                "ORDER BY day_key DESC, o.source_id ASC, o.radio_type ASC",
            args
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val dayKey = cursor.getString(cursor.getColumnIndexOrThrow("day_key")).orEmpty()
                if (!isValidSourceDayKey(dayKey)) continue
                result.add(
                    RadioSourceSegmentRecord(
                        sourceId = cursor.getLong(cursor.getColumnIndexOrThrow("source_id")),
                        dayKey = dayKey,
                        radioType = cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty(),
                        firstObservedAt = cursor.getLong(cursor.getColumnIndexOrThrow("first_observed")),
                        lastObservedAt = cursor.getLong(cursor.getColumnIndexOrThrow("last_observed")),
                        observationCount = cursor.getInt(cursor.getColumnIndexOrThrow("observations")),
                        radioCount = cursor.getInt(cursor.getColumnIndexOrThrow("radios")),
                        minRssi = cursor.getInt(cursor.getColumnIndexOrThrow("min_rssi")),
                        maxRssi = cursor.getInt(cursor.getColumnIndexOrThrow("max_rssi")),
                        enabled = cursor.getInt(cursor.getColumnIndexOrThrow("segment_enabled")) != 0,
                        trustWeight = RadioSourceTrustPolicy.normalizeWeight(cursor.getDouble(cursor.getColumnIndexOrThrow("segment_weight")))
                    )
                )
            }
        }
        return result
    }

    private fun affectedRadioKeysForSegment(
        db: SQLiteDatabase, sourceId: Long, dayKey: String, radioType: String
    ): Set<Pair<String, String>> {
        val result = LinkedHashSet<Pair<String, String>>()
        db.rawQuery(
            "SELECT radio_type, identifier FROM radio_points WHERE source_id = ? AND radio_type = ? " +
                "AND position_observed_at IS NOT NULL " +
                "AND strftime('%Y-%m-%d', position_observed_at / 1000, 'unixepoch', 'localtime') = ? " +
                "UNION SELECT radio_type, identifier FROM radio_observations WHERE source_id = ? AND radio_type = ? " +
                "AND strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') = ?",
            arrayOf(sourceId.toString(), radioType, dayKey, sourceId.toString(), radioType, dayKey)
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.getString(0).orEmpty() to cursor.getString(1).orEmpty())
        }
        return result
    }

    private fun saveRadioSourceSegmentSetting(
        db: SQLiteDatabase, sourceId: Long, dayKey: String, radioType: String,
        enabled: Boolean, weight: Double
    ) {
        val values = ContentValues().apply {
            put("source_id", sourceId); put("day_key", dayKey); put("radio_type", radioType)
            put("enabled", if (enabled) 1 else 0)
            put("trust_weight", RadioSourceTrustPolicy.normalizeWeight(weight))
        }
        db.insertWithOnConflict("radio_source_segment_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun setRadioSourceSegmentEnabled(sourceId: Long, dayKey: String, radioType: String, enabled: Boolean): Boolean {
        require(isValidSourceDayKey(dayKey)) { "Неверная дата источника." }
        require(radioType in VALID_TYPES) { "Неизвестный тип радиосигнала." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            if (readSourceState(db, sourceId) == null) return false
            var weight = 1.0
            db.rawQuery(
                "SELECT trust_weight FROM radio_source_segment_settings WHERE source_id = ? AND day_key = ? AND radio_type = ?",
                arrayOf(sourceId.toString(), dayKey, radioType)
            ).use { if (it.moveToFirst()) weight = it.getDouble(0) }
            saveRadioSourceSegmentSetting(db, sourceId, dayKey, radioType, enabled, weight)
            affectedRadioKeysForSegment(db, sourceId, dayKey, radioType).forEach { (type, identifier) ->
                rebuildRadioPointPosition(db, type, identifier)
            }
            db.setTransactionSuccessful()
            return true
        } finally { db.endTransaction() }
    }

    fun setRadioSourceSegmentTrustWeight(
        sourceId: Long, dayKey: String, radioType: String, requestedWeight: Double
    ): Boolean {
        require(isValidSourceDayKey(dayKey)) { "Неверная дата источника." }
        require(radioType in VALID_TYPES) { "Неизвестный тип радиосигнала." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            if (readSourceState(db, sourceId) == null) return false
            var enabled = true
            db.rawQuery(
                "SELECT enabled FROM radio_source_segment_settings WHERE source_id = ? AND day_key = ? AND radio_type = ?",
                arrayOf(sourceId.toString(), dayKey, radioType)
            ).use { if (it.moveToFirst()) enabled = it.getInt(0) != 0 }
            saveRadioSourceSegmentSetting(db, sourceId, dayKey, radioType, enabled, requestedWeight)
            affectedRadioKeysForSegment(db, sourceId, dayKey, radioType).forEach { (type, identifier) ->
                rebuildRadioPointPosition(db, type, identifier)
            }
            db.setTransactionSuccessful()
            return true
        } finally { db.endTransaction() }
    }

    fun deleteRadioSourceSegment(sourceId: Long, dayKey: String, radioType: String): RadioSourceSegmentDeleteResult {
        require(isValidSourceDayKey(dayKey)) { "Неверная дата источника." }
        require(radioType in VALID_TYPES) { "Неизвестный тип радиосигнала." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            if (readSourceState(db, sourceId) == null) return RadioSourceSegmentDeleteResult(0, 0)
            val affected = affectedRadioKeysForSegment(db, sourceId, dayKey, radioType)
            val undoToken = createRadioDeletionUndoSnapshot(
                db, sourceId, dayKey, radioType = radioType, action = "segment",
                affected = affected, includeScanHistory = false
            )
            db.update(
                "radio_points",
                ContentValues().apply {
                    putNull("latitude"); putNull("longitude"); putNull("accuracy")
                    putNull("source_id"); putNull("position_observed_at")
                    put("position_source", "unlocated")
                },
                "source_id = ? AND radio_type = ? AND position_observed_at IS NOT NULL " +
                    "AND strftime('%Y-%m-%d', position_observed_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(sourceId.toString(), radioType, dayKey)
            )
            val deleted = db.delete(
                "radio_observations",
                "source_id = ? AND radio_type = ? AND strftime('%Y-%m-%d', observed_at / 1000, 'unixepoch', 'localtime') = ?",
                arrayOf(sourceId.toString(), radioType, dayKey)
            )
            val deletedSettings = db.delete(
                "radio_source_segment_settings",
                "source_id = ? AND day_key = ? AND radio_type = ?",
                arrayOf(sourceId.toString(), dayKey, radioType)
            )
            db.execSQL(
                "UPDATE radio_sources SET last_seen = MAX(created_at, COALESCE(" +
                    "(SELECT MAX(observed_at) FROM radio_observations WHERE source_id = ?), created_at)) WHERE id = ?",
                arrayOf(sourceId.toString(), sourceId.toString())
            )
            affected.forEach { (type, identifier) -> rebuildRadioPointPosition(db, type, identifier) }
            val hasChanges = deleted > 0 || deletedSettings > 0 || affected.isNotEmpty()
            if (!hasChanges) clearRadioDeletionUndoToken(db, undoToken)
            db.setTransactionSuccessful()
            return RadioSourceSegmentDeleteResult(
                deleted, affected.size, undoToken.takeIf { hasChanges }
            )
        } finally { db.endTransaction() }
    }

    fun listOpenCellIdCells(limit: Int = 300): List<OpenCellIdCellRecord> {
        val result = ArrayList<OpenCellIdCellRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM opencellid_cells WHERE status = 'found' " +
                "ORDER BY samples DESC, checked_at DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 1_000).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.toOpenCellIdCellRecord())
        }
        return result
    }

    fun getOpenCellIdCell(key: OpenCellIdCellKey): OpenCellIdCellRecord? =
        readableDatabase.rawQuery(
            "SELECT * FROM opencellid_cells WHERE radio = ? AND mcc = ? AND mnc = ? AND area = ? AND cell_id = ?",
            arrayOf(key.radio, key.mcc.toString(), key.mnc.toString(), key.area.toString(), key.cellId.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.toOpenCellIdCellRecord() else null }

    fun saveOpenCellIdCell(record: OpenCellIdCellRecord): Boolean {
        require(record.key.radio in setOf("GSM", "UMTS", "LTE", "NR"))
        require(record.status == "found" || record.status == "not_found")
        require(
            if (record.status == "found") validCoordinates(record.latitude, record.longitude)
            else record.latitude == null && record.longitude == null
        )
        val values = ContentValues().apply {
            put("radio", record.key.radio)
            put("mcc", record.key.mcc)
            put("mnc", record.key.mnc)
            put("area", record.key.area)
            put("cell_id", record.key.cellId)
            put("latitude", record.latitude)
            put("longitude", record.longitude)
            put("range_m", record.rangeMeters)
            put("samples", record.samples.coerceAtLeast(0))
            put("changeable", if (record.changeable) 1 else 0)
            put("checked_at", record.checkedAtMillis.coerceAtLeast(0L))
            put("status", record.status)
        }
        return writableDatabase.insertWithOnConflict(
            "opencellid_cells", null, values, SQLiteDatabase.CONFLICT_REPLACE
        ) != -1L
    }

    /**
     * Select a single coherent, recently recorded local Wi-Fi scan for BeaconDB geolocation.
     * The result estimates where the handset saw the BSSIDs; it is never interpreted as AP
     * coordinates and is persisted only in the separate, deletable auto-refinement table.
     */
    /**
     * Select several coherent, recent local Wi-Fi scans for manual BeaconDB refinement.
     * Each group represents one scan timestamp; APs from different places are never mixed.
     */
    fun loadBeaconDbRefinementSnapshots(
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = 7L * 24L * 60L * 60L * 1_000L,
        maxGroups: Int = 100,
        limitPerGroup: Int = 32
    ): List<List<BeaconDbRefinementCandidate>> {
        val db = readableDatabase
        val oldest = (nowMillis - maxAgeMillis.coerceAtLeast(0L)).coerceAtLeast(0L)
        val scanTimes = ArrayList<Long>()
        db.rawQuery(
            """
            SELECT o.observed_at
            FROM radio_observations o
            JOIN radio_sources s ON s.id = o.source_id
            JOIN radio_points p ON p.radio_type = o.radio_type AND p.identifier = o.identifier
            LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id
              AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
              AND sg.radio_type = o.radio_type
            WHERE s.kind = 'local' AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.radio_type = 'wifi'
              AND o.observed_at BETWEEN ? AND ?
              AND p.position_source NOT IN ('manual-edit', 'imported-manual-edit')
            GROUP BY o.observed_at
            HAVING COUNT(DISTINCT o.identifier) >= 2
            ORDER BY MIN(p.sightings) ASC, MAX(COALESCE(p.accuracy, 0)) DESC, o.observed_at DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(oldest.toString(), nowMillis.toString(), maxGroups.coerceIn(1, 100).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) scanTimes.add(cursor.getLong(0))
        }
        return scanTimes.mapNotNull { scanAt ->
            loadBeaconDbRefinementSnapshotAt(
                scanAtMillis = scanAt,
                nowMillis = nowMillis,
                oldestAllowedMillis = oldest,
                limit = limitPerGroup
            ).takeIf { it.size >= 2 }
        }
    }

    /**
     * Manual refinement can use either a coherent recent scan or a spatial cluster of Wi-Fi
     * points already stored in the database. This fallback is manual-only; background refinement
     * still requires a fresh simultaneous scan.
     *
     * Stored points are eligible only when their coordinates are recent, have a known trusted
     * origin and form a compact cluster. Arbitrary BSSIDs from unrelated places are never mixed.
     */
    fun loadBeaconDbManualRefinementSelection(
        nowMillis: Long = System.currentTimeMillis(),
        recentScanMaxAgeMillis: Long = 7L * 24L * 60L * 60L * 1_000L,
        storedPointMaxAgeMillis: Long = 30L * 24L * 60L * 60L * 1_000L,
        maxGroups: Int = 100,
        limitPerGroup: Int = 32
    ): BeaconDbRefinementSelection {
        val recentGroups = loadBeaconDbRefinementSnapshots(
            nowMillis = nowMillis,
            maxAgeMillis = recentScanMaxAgeMillis,
            maxGroups = maxGroups,
            limitPerGroup = limitPerGroup
        )
        val storedPointGroups = loadBeaconDbStoredPointSnapshots(
            nowMillis = nowMillis,
            maxAgeMillis = recentScanMaxAgeMillis,
            maxGroups = maxGroups,
            limitPerGroup = limitPerGroup
        )
        val db = readableDatabase
        val totalWifiPoints = db.rawQuery(
            "SELECT COUNT(*) FROM radio_points WHERE radio_type = 'wifi'",
            null
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        val oldest = (nowMillis - storedPointMaxAgeMillis.coerceAtLeast(0L)).coerceAtLeast(0L)
        val locatedRows = ArrayList<BeaconDbRefinementCandidate>()
        var freshLocatedCandidateCount = 0
        db.rawQuery(
            """
            SELECT p.identifier, p.last_rssi, p.frequency,
                   COALESCE(NULLIF(p.ssid, ''), NULLIF(p.label, ''), '') AS wifi_ssid,
                   p.last_seen, p.sightings, p.accuracy, p.latitude, p.longitude
            FROM radio_points p
            LEFT JOIN radio_sources s ON s.id = p.source_id
            LEFT JOIN radio_source_segment_settings sg ON sg.source_id = p.source_id
              AND sg.day_key = strftime(
                  '%Y-%m-%d', COALESCE(p.position_observed_at, p.last_seen) / 1000,
                  'unixepoch', 'localtime'
              )
              AND sg.radio_type = p.radio_type
            WHERE p.radio_type = 'wifi'
              AND p.last_seen BETWEEN ? AND ?
              AND COALESCE(p.position_observed_at, p.last_seen) BETWEEN CAST(? AS INTEGER) AND CAST(? AS INTEGER)
              AND p.latitude BETWEEN -90.0 AND 90.0
              AND p.longitude BETWEEN -180.0 AND 180.0
              AND p.accuracy BETWEEN 1.0 AND 1000.0
              AND p.position_source IN (
                  'android-location', 'passive-gps', 'wigle-import',
                  'neostumbler-import', 'strongest-signal-sample'
              )
              AND (s.id IS NULL OR (
                  s.kind IN ('local', 'wigle', 'custom')
                  AND s.enabled = 1 AND s.trust_weight > 0
              ))
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
            ORDER BY p.sightings ASC, p.accuracy DESC, p.last_seen DESC, p.last_rssi DESC
            LIMIT 1000
            """.trimIndent(),
            arrayOf(
                oldest.toString(), nowMillis.toString(),
                oldest.toString(), nowMillis.toString()
            )
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val identifier = cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty()
                val ssid = cursor.getString(cursor.getColumnIndexOrThrow("wifi_ssid")).orEmpty()
                val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("last_rssi"))
                val latitudeIndex = cursor.getColumnIndexOrThrow("latitude")
                val longitudeIndex = cursor.getColumnIndexOrThrow("longitude")
                val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
                if (cursor.isNull(latitudeIndex) || cursor.isNull(longitudeIndex) || cursor.isNull(accuracyIndex)) continue
                freshLocatedCandidateCount++
                if (!BeaconDbProtocol.isMacAddress(identifier) ||
                    !BeaconDbProtocol.isUsableWifiSsid(ssid) ||
                    rssi !in -128..-10
                ) continue
                locatedRows.add(
                    BeaconDbRefinementCandidate(
                        identifier = identifier,
                        rssi = rssi,
                        frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                        ssid = ssid,
                        observedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("last_seen")),
                        sightings = cursor.getInt(cursor.getColumnIndexOrThrow("sightings")),
                        accuracyMeters = cursor.getDouble(accuracyIndex),
                        latitude = cursor.getDouble(latitudeIndex),
                        longitude = cursor.getDouble(longitudeIndex),
                        selectionKind = "nearby-database"
                    )
                )
            }
        }
        val distinctLocatedRows = locatedRows.distinctBy { it.identifier.lowercase(Locale.ROOT) }
        val nearby = groupNearbyBeaconDbPoints(
            candidates = distinctLocatedRows,
            maxGroups = maxGroups,
            limitPerGroup = limitPerGroup
        )
        val knownGroupKeys = recentGroups.mapTo(mutableSetOf()) { group ->
            group.map { it.identifier.lowercase(Locale.ROOT) }.sorted().joinToString("|")
        }
        val distinctStoredPointGroups = storedPointGroups.filter { group ->
            knownGroupKeys.add(group.map { it.identifier.lowercase(Locale.ROOT) }.sorted().joinToString("|"))
        }
        val distinctNearbyGroups = nearby.groups.filter { group ->
            knownGroupKeys.add(group.map { it.identifier.lowercase(Locale.ROOT) }.sorted().joinToString("|"))
        }
        val selectedGroups = (recentGroups + distinctStoredPointGroups + distinctNearbyGroups)
            .take(maxGroups.coerceIn(1, 100))
        return BeaconDbRefinementSelection(
            groups = selectedGroups,
            totalWifiPoints = totalWifiPoints,
            freshLocatedWifiPoints = freshLocatedCandidateCount,
            usableStoredWifiPoints = distinctLocatedRows.size,
            recentScanGroupCount = recentGroups.size,
            storedPointGroupCount = distinctStoredPointGroups.size,
            nearbyGroupCount = distinctNearbyGroups.size,
            largestNearbyGroupSize = nearby.largestGroupSize
        )
    }

    /**
     * Rebuild scan-like groups from radio_points when detailed radio_observations have already
     * been pruned. recordScan writes one identical last_seen timestamp for all radios in a scan,
     * so a shared timestamp is a conservative, local-only indication that those BSSIDs were
     * captured together. This also supports imported records that preserve the sample timestamp.
     */
    private fun loadBeaconDbStoredPointSnapshots(
        nowMillis: Long,
        maxAgeMillis: Long,
        maxGroups: Int,
        limitPerGroup: Int
    ): List<List<BeaconDbRefinementCandidate>> {
        val oldest = (nowMillis - maxAgeMillis.coerceAtLeast(0L)).coerceAtLeast(0L)
        val db = readableDatabase
        data class StoredPointScanKey(val sourceId: Long?, val lastSeen: Long)
        val scanGroups = ArrayList<StoredPointScanKey>()
        db.rawQuery(
            """
            SELECT p.source_id, p.last_seen
            FROM radio_points p
            LEFT JOIN radio_sources s ON s.id = p.source_id
            LEFT JOIN radio_source_segment_settings sg ON sg.source_id = p.source_id
              AND sg.day_key = strftime('%Y-%m-%d', p.last_seen / 1000, 'unixepoch', 'localtime')
              AND sg.radio_type = p.radio_type
            WHERE p.radio_type = 'wifi'
              AND p.last_seen BETWEEN ? AND ?
              AND p.position_source NOT IN ('manual-edit', 'imported-manual-edit')
              AND (s.id IS NULL OR (
                  s.kind IN ('local', 'wigle', 'custom')
                  AND s.enabled = 1 AND s.trust_weight > 0
              ))
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
            GROUP BY p.source_id, p.last_seen
            HAVING COUNT(DISTINCT p.identifier) >= 2
            ORDER BY p.last_seen DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(oldest.toString(), nowMillis.toString(), maxGroups.coerceIn(1, 100).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val sourceId = if (cursor.isNull(0)) null else cursor.getLong(0)
                scanGroups.add(StoredPointScanKey(sourceId, cursor.getLong(1)))
            }
        }

        return scanGroups.mapNotNull { scanGroup ->
            val candidates = ArrayList<BeaconDbRefinementCandidate>()
            val sourcePredicate = if (scanGroup.sourceId == null) {
                "p.source_id IS NULL"
            } else {
                "p.source_id = ?"
            }
            val queryArgs = if (scanGroup.sourceId == null) {
                arrayOf(scanGroup.lastSeen.toString(), limitPerGroup.coerceIn(2, 64).toString())
            } else {
                arrayOf(
                    scanGroup.lastSeen.toString(),
                    scanGroup.sourceId.toString(),
                    limitPerGroup.coerceIn(2, 64).toString()
                )
            }
            db.rawQuery(
                """
                SELECT p.identifier, p.last_rssi, p.frequency,
                       COALESCE(NULLIF(p.ssid, ''), NULLIF(p.label, ''), '') AS wifi_ssid,
                       p.last_seen, p.sightings, p.accuracy
                FROM radio_points p
                LEFT JOIN radio_sources s ON s.id = p.source_id
                LEFT JOIN radio_source_segment_settings sg ON sg.source_id = p.source_id
                  AND sg.day_key = strftime('%Y-%m-%d', p.last_seen / 1000, 'unixepoch', 'localtime')
                  AND sg.radio_type = p.radio_type
                WHERE p.radio_type = 'wifi'
                  AND p.last_seen = ?
                  AND $sourcePredicate
                  AND p.position_source NOT IN ('manual-edit', 'imported-manual-edit')
                  AND (s.id IS NULL OR (
                      s.kind IN ('local', 'wigle', 'custom')
                      AND s.enabled = 1 AND s.trust_weight > 0
                  ))
                  AND (sg.enabled IS NULL OR sg.enabled = 1)
                  AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
                ORDER BY p.sightings ASC, COALESCE(p.accuracy, 0) DESC, p.last_rssi DESC
                LIMIT ?
                """.trimIndent(),
                queryArgs
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val identifier = cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty()
                    val ssid = cursor.getString(cursor.getColumnIndexOrThrow("wifi_ssid")).orEmpty()
                    val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("last_rssi"))
                    if (!BeaconDbProtocol.isMacAddress(identifier) ||
                        !BeaconDbProtocol.isUsableWifiSsid(ssid) ||
                        rssi !in -128..-10
                    ) continue
                    val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
                    candidates.add(
                        BeaconDbRefinementCandidate(
                            identifier = identifier,
                            rssi = rssi,
                            frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                            ssid = ssid,
                            observedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("last_seen")),
                            sightings = cursor.getInt(cursor.getColumnIndexOrThrow("sightings")),
                            accuracyMeters = if (cursor.isNull(accuracyIndex)) null else cursor.getDouble(accuracyIndex),
                            selectionKind = "stored-snapshot"
                        )
                    )
                }
            }
            candidates.distinctBy { it.identifier.lowercase(Locale.ROOT) }
                .take(limitPerGroup.coerceIn(2, 64))
                .takeIf { it.size >= 2 }
        }
    }

    private data class NearbyBeaconDbGroups(
        val groups: List<List<BeaconDbRefinementCandidate>>,
        val largestGroupSize: Int
    )

    private fun groupNearbyBeaconDbPoints(
        candidates: List<BeaconDbRefinementCandidate>,
        maxGroups: Int,
        limitPerGroup: Int
    ): NearbyBeaconDbGroups {
        val remaining = candidates.toMutableList()
        val groups = ArrayList<List<BeaconDbRefinementCandidate>>()
        var largestGroupSize = 0
        val maxDistanceMeters = 500.0
        val boundedLimit = limitPerGroup.coerceIn(2, 64)

        while (remaining.size >= 2 && groups.size < maxGroups.coerceIn(1, 100)) {
            var bestCluster: List<BeaconDbRefinementCandidate> = emptyList()
            remaining.forEach { anchor ->
                val latitude = anchor.latitude ?: return@forEach
                val longitude = anchor.longitude ?: return@forEach
                val cluster = remaining.filter { candidate ->
                    val candidateLatitude = candidate.latitude ?: return@filter false
                    val candidateLongitude = candidate.longitude ?: return@filter false
                    radioDistanceMeters(latitude, longitude, candidateLatitude, candidateLongitude) <= maxDistanceMeters
                }
                if (cluster.size > largestGroupSize) largestGroupSize = cluster.size
                if (cluster.size > bestCluster.size) bestCluster = cluster
            }
            if (bestCluster.size < 2) break

            val ordered = bestCluster.distinctBy { it.identifier.lowercase(Locale.ROOT) }
                .sortedWith(
                    compareBy<BeaconDbRefinementCandidate> { it.sightings }
                        .thenByDescending { it.accuracyMeters ?: 0.0 }
                        .thenByDescending { it.observedAtMillis }
                        .thenByDescending { it.rssi }
                )
            if (ordered.size < 2) break
            val selected = ordered.take(boundedLimit)
            groups.add(selected)
            val selectedIdentifiers = selected.mapTo(HashSet()) {
                it.identifier.lowercase(Locale.ROOT)
            }
            remaining.removeAll { it.identifier.lowercase(Locale.ROOT) in selectedIdentifiers }
        }
        return NearbyBeaconDbGroups(groups, largestGroupSize)
    }

    /** Compatibility wrapper used by the existing background path: choose one best scan. */
    fun loadBeaconDbRefinementSnapshot(
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = 7L * 24L * 60L * 60L * 1_000L,
        limit: Int = 32
    ): List<BeaconDbRefinementCandidate> =
        loadBeaconDbRefinementSnapshots(
            nowMillis = nowMillis,
            maxAgeMillis = maxAgeMillis,
            maxGroups = 100,
            limitPerGroup = limit
        ).firstOrNull().orEmpty()

    private fun loadBeaconDbRefinementSnapshotAt(
        scanAtMillis: Long,
        nowMillis: Long,
        oldestAllowedMillis: Long,
        limit: Int
    ): List<BeaconDbRefinementCandidate> {
        if (scanAtMillis !in oldestAllowedMillis..nowMillis) return emptyList()
        val result = ArrayList<BeaconDbRefinementCandidate>()
        readableDatabase.rawQuery(
            """
            SELECT o.identifier, o.rssi, o.frequency, p.ssid, p.sightings, p.accuracy, o.observed_at
            FROM radio_observations o
            JOIN radio_sources s ON s.id = o.source_id
            JOIN radio_points p ON p.radio_type = o.radio_type AND p.identifier = o.identifier
            LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id
              AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
              AND sg.radio_type = o.radio_type
            WHERE s.kind = 'local' AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.radio_type = 'wifi' AND o.observed_at = ?
              AND p.position_source NOT IN ('manual-edit', 'imported-manual-edit')
            ORDER BY p.sightings ASC, COALESCE(p.accuracy, 0) DESC, o.rssi DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(scanAtMillis.toString(), limit.coerceIn(2, 64).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val identifier = cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty()
                val ssid = cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty()
                val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("rssi"))
                if (!BeaconDbProtocol.isMacAddress(identifier) ||
                    !BeaconDbProtocol.isUsableWifiSsid(ssid) ||
                    rssi !in -128..-10
                ) continue
                val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
                result.add(BeaconDbRefinementCandidate(
                    identifier = identifier,
                    rssi = rssi,
                    frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                    ssid = ssid,
                    observedAtMillis = cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    sightings = cursor.getInt(cursor.getColumnIndexOrThrow("sightings")),
                    accuracyMeters = if (cursor.isNull(accuracyIndex)) null else cursor.getDouble(accuracyIndex)
                ))
            }
        }
        return result.distinctBy { it.identifier }.take(limit.coerceIn(2, 64))
    }

    fun listOpenCellIdRefinementCandidates(limit: Int = 100): List<RadioPointRecord> {
        val result = ArrayList<RadioPointRecord>()
        readableDatabase.rawQuery(
            "SELECT p.* FROM radio_points p WHERE p.radio_type = 'cell' " +
                "AND p.position_source NOT IN ('manual-edit', 'imported-manual-edit') " +
                "AND EXISTS (SELECT 1 FROM radio_observations o " +
                "JOIN radio_sources s ON s.id = o.source_id " +
                "LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id " +
                "AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime') " +
                "AND sg.radio_type = o.radio_type " +
                "WHERE o.radio_type = p.radio_type AND o.identifier = p.identifier " +
                "AND s.kind = 'local' AND s.enabled = 1 AND s.trust_weight > 0 " +
                "AND (sg.enabled IS NULL OR sg.enabled = 1) " +
                "AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)) " +
                "ORDER BY p.sightings ASC, COALESCE(p.accuracy, 0) DESC, p.last_seen DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 500).toString())
        ).use { cursor -> while (cursor.moveToNext()) result.add(cursor.toRadioPoint()) }
        return result
    }

    fun getAutoRefinementAttempt(provider: String, fingerprint: String): RadioAutoRefinementAttempt? {
        require(provider == "beacondb" || provider == "opencellid")
        return readableDatabase.rawQuery(
            "SELECT attempts, last_attempt_at, next_allowed_at, status " +
                "FROM radio_auto_refinement_attempts WHERE provider = ? AND fingerprint = ?",
            arrayOf(provider, fingerprint.take(160))
        ).use { cursor ->
            if (!cursor.moveToFirst()) null else RadioAutoRefinementAttempt(
                attempts = cursor.getInt(0),
                lastAttemptAtMillis = cursor.getLong(1),
                nextAllowedAtMillis = cursor.getLong(2),
                status = cursor.getString(3).orEmpty()
            )
        }
    }

    fun recordAutoRefinementAttempt(
        provider: String,
        fingerprint: String,
        nowMillis: Long,
        nextAllowedAtMillis: Long,
        status: String
    ) {
        require(provider == "beacondb" || provider == "opencellid")
        require(fingerprint.isNotBlank() && nowMillis >= 0L && nextAllowedAtMillis >= nowMillis)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val key = fingerprint.take(160)
            val previous = db.rawQuery(
                "SELECT attempts FROM radio_auto_refinement_attempts WHERE provider = ? AND fingerprint = ?",
                arrayOf(provider, key)
            ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            val values = ContentValues().apply {
                put("provider", provider)
                put("fingerprint", key)
                put("attempts", previous + 1)
                put("last_attempt_at", nowMillis)
                put("next_allowed_at", nextAllowedAtMillis)
                put("status", status.take(40))
            }
            db.insertWithOnConflict(
                "radio_auto_refinement_attempts", null, values, SQLiteDatabase.CONFLICT_REPLACE
            )
            db.execSQL(
                "DELETE FROM radio_auto_refinement_attempts WHERE rowid NOT IN " +
                    "(SELECT rowid FROM radio_auto_refinement_attempts ORDER BY last_attempt_at DESC LIMIT 2000)"
            )
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    /**
     * Stores an independently deletable result batch. These rows are not observations and
     * never enter the fingerprint-learning history. Manual coordinates are immutable.
     */
    fun saveAutoRefinementBatch(
        provider: String,
        sourceName: String,
        fingerprint: String,
        trustWeight: Double,
        records: List<RadioAutoRefinementRecord>
    ): Int {
        require(provider == "beacondb" || provider == "opencellid")
        require(sourceName.isNotBlank() && fingerprint.isNotBlank())
        val normalized = records.asSequence()
            .filter { it.provider == provider && it.radioType in VALID_TYPES }
            .filter {
                it.latitude.isFinite() && it.latitude in -90.0..90.0 &&
                    it.longitude.isFinite() && it.longitude in -180.0..180.0 &&
                    it.accuracyMeters.isFinite() && it.accuracyMeters in 1.0..100_000.0 &&
                    it.observedAtMillis > 0L
            }
            .distinctBy { it.radioType + "|" + it.identifier }
            .toList()
        if (normalized.isEmpty()) return 0

        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            val candidates = normalized.filter { record ->
                val point = findPoint(db, record.radioType, record.identifier)
                point != null &&
                    !point.positionSource.equals("manual-edit", ignoreCase = true) &&
                    !point.positionSource.equals("imported-manual-edit", ignoreCase = true)
            }
            if (candidates.isEmpty()) return 0

            val batchKey = fingerprint.take(100)
            val sourceId = db.rawQuery(
                "SELECT id FROM radio_sources WHERE fingerprint = ?",
                arrayOf(batchKey)
            ).use { if (it.moveToFirst()) it.getLong(0) else null } ?: run {
                val now = System.currentTimeMillis()
                val values = ContentValues().apply {
                    put("kind", if (provider == "beacondb") "beacondb" else "custom")
                    put("name", sourceName.take(120))
                    put("created_at", now)
                    put("last_seen", now)
                    put("enabled", 1)
                    put("trust_weight", RadioSourceTrustPolicy.normalizeWeight(trustWeight))
                    put("fingerprint", batchKey)
                }
                db.insertOrThrow("radio_sources", null, values)
            }
            var inserted = 0
            val affected = LinkedHashSet<Pair<String, String>>()
            candidates.forEach { record ->
                val canonical = canonicalIdentifier(record.identifier)
                val values = ContentValues().apply {
                    put("source_id", sourceId)
                    put("provider", provider)
                    put("radio_type", record.radioType)
                    put("identifier", canonical)
                    put("latitude", record.latitude)
                    put("longitude", record.longitude)
                    put("accuracy", record.accuracyMeters)
                    put("observed_at", record.observedAtMillis)
                }
                if (db.insertWithOnConflict(
                        "radio_auto_refinements", null, values, SQLiteDatabase.CONFLICT_IGNORE
                    ) != -1L
                ) {
                    inserted++
                    affected.add(record.radioType to canonical)
                }
            }
            if (inserted > 0) {
                db.update(
                    "radio_sources", ContentValues().apply { put("last_seen", System.currentTimeMillis()) },
                    "id = ?", arrayOf(sourceId.toString())
                )
                affected.forEach { (type, identifier) -> rebuildRadioPointPosition(db, type, identifier) }
            }
            db.setTransactionSuccessful()
            return inserted
        } finally { db.endTransaction() }
    }

    /** One source record per UTC day makes passive observations removable as a single batch. */
    fun getOrCreatePassiveCaptureSource(dayKey: String): Long {
        require(dayKey.matches(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}")))
        val fingerprint = "clear-gps-passive-v1:$dayKey"
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existing = db.rawQuery(
                "SELECT id FROM radio_sources WHERE fingerprint = ?",
                arrayOf(fingerprint)
            ).use { if (it.moveToFirst()) it.getLong(0) else null }
            val id = existing ?: run {
                val now = System.currentTimeMillis()
                db.insertOrThrow("radio_sources", null, ContentValues().apply {
                    put("kind", "custom")
                    put("name", "Clear GPS · пассивная запись · $dayKey")
                    put("created_at", now)
                    put("last_seen", now)
                    put("enabled", 1)
                    put("trust_weight", 1.0)
                    put("fingerprint", fingerprint)
                })
            }
            db.setTransactionSuccessful()
            return id
        } finally { db.endTransaction() }
    }

    fun deleteAutoRefinementBatches(provider: String): Int {
        require(provider == "beacondb" || provider == "opencellid")
        val prefix = if (provider == "beacondb") "beacondb-auto-refined-v1:%"
            else "opencellid-auto-refined-v1:%"
        val ids = ArrayList<Long>()
        readableDatabase.rawQuery(
            "SELECT id FROM radio_sources WHERE fingerprint LIKE ?",
            arrayOf(prefix)
        ).use { cursor -> while (cursor.moveToNext()) ids.add(cursor.getLong(0)) }
        return ids.count { deleteRadioSource(it) }
    }

    /**
     * Removes only external auto-refinement rows for one radio identifier, then recomputes
     * its selected coordinate from all remaining enabled sources. Radio observations and
     * user-edited coordinates are never deleted by this operation.
     */
    fun deleteAutoRefinementForPoint(radioType: String, identifier: String): Int {
        require(radioType in VALID_TYPES)
        require(identifier.isNotBlank())
        val canonical = canonicalIdentifier(identifier)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val sourceIds = ArrayList<Long>()
            db.rawQuery(
                "SELECT DISTINCT source_id FROM radio_auto_refinements " +
                    "WHERE radio_type = ? AND identifier = ?",
                arrayOf(radioType, canonical)
            ).use { cursor ->
                while (cursor.moveToNext()) sourceIds.add(cursor.getLong(0))
            }
            val deleted = db.delete(
                "radio_auto_refinements",
                "radio_type = ? AND identifier = ?",
                arrayOf(radioType, canonical)
            )
            if (deleted > 0) {
                val currentPoint = findPoint(db, radioType, canonical)
                if (currentPoint?.positionSource == "beacondb-auto-refined" ||
                    currentPoint?.positionSource == "opencellid-auto-refined"
                ) {
                    // The selected auto-refined coordinate is also cached on radio_points.
                    // Clear only that derived selection before rebuilding so it cannot
                    // re-enter the candidate set after its refinement row has been removed.
                    db.update(
                        "radio_points",
                        ContentValues().apply {
                            putNull("latitude")
                            putNull("longitude")
                            putNull("accuracy")
                            putNull("source_id")
                            putNull("position_observed_at")
                            put("position_source", "unlocated")
                        },
                        "id = ?",
                        arrayOf(currentPoint.id.toString())
                    )
                }
                rebuildRadioPointPosition(db, radioType, canonical)
                sourceIds.forEach { sourceId ->
                    db.delete(
                        "radio_sources",
                        "id = ? " +
                            "AND NOT EXISTS (SELECT 1 FROM radio_auto_refinements a WHERE a.source_id = radio_sources.id) " +
                            "AND NOT EXISTS (SELECT 1 FROM radio_observations o WHERE o.source_id = radio_sources.id) " +
                            "AND NOT EXISTS (SELECT 1 FROM radio_points p WHERE p.source_id = radio_sources.id)",
                        arrayOf(sourceId.toString())
                    )
                }
            }
            db.setTransactionSuccessful()
            return deleted
        } finally {
            db.endTransaction()
        }
    }

    fun listRadioSources(): List<RadioSourceRecord> {
        val result = ArrayList<RadioSourceRecord>()
        readableDatabase.rawQuery(
            "SELECT s.id, s.kind, s.name, s.created_at, s.last_seen, s.enabled, s.trust_weight, " +
                "((SELECT COUNT(*) FROM radio_observations o WHERE o.source_id = s.id) + " +
                "(SELECT COUNT(*) FROM radio_auto_refinements a WHERE a.source_id = s.id)) AS observations, " +
                "((SELECT COUNT(DISTINCT o.radio_type || ':' || o.identifier) FROM radio_observations o WHERE o.source_id = s.id) + " +
                "(SELECT COUNT(DISTINCT a.radio_type || ':' || a.identifier) FROM radio_auto_refinements a WHERE a.source_id = s.id) + " +
                "(SELECT COUNT(*) FROM radio_points p WHERE p.source_id = s.id AND NOT EXISTS " +
                "(SELECT 1 FROM radio_observations o WHERE o.source_id = s.id AND o.radio_type = p.radio_type AND o.identifier = p.identifier) " +
                "AND NOT EXISTS (SELECT 1 FROM radio_auto_refinements a WHERE a.source_id = s.id AND a.radio_type = p.radio_type AND a.identifier = p.identifier))) AS radios " +
                "FROM radio_sources s ORDER BY CASE WHEN s.kind = 'local' THEN 0 ELSE 1 END, s.created_at DESC, s.id DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(
                RadioSourceRecord(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    kind = cursor.getString(cursor.getColumnIndexOrThrow("kind")).orEmpty(),
                    name = cursor.getString(cursor.getColumnIndexOrThrow("name")).orEmpty(),
                    createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
                    lastSeen = cursor.getLong(cursor.getColumnIndexOrThrow("last_seen")),
                    enabled = cursor.getInt(cursor.getColumnIndexOrThrow("enabled")) != 0,
                    trustWeight = RadioSourceTrustPolicy.normalizeWeight(cursor.getDouble(cursor.getColumnIndexOrThrow("trust_weight"))),
                    observationCount = cursor.getInt(cursor.getColumnIndexOrThrow("observations")),
                    radioCount = cursor.getInt(cursor.getColumnIndexOrThrow("radios"))
                )
            )
        }
        return result
    }

    fun setRadioSourceEnabled(sourceId: Long, enabled: Boolean): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            val source = readSourceState(db, sourceId) ?: return false
            if (source.first == "local" && !enabled) return false
            val changed = db.update("radio_sources", ContentValues().apply { put("enabled", if (enabled) 1 else 0) },
                "id = ?", arrayOf(sourceId.toString())) > 0
            if (changed) rebuildPositionsForSource(db, sourceId)
            db.setTransactionSuccessful()
            return changed
        } finally { db.endTransaction() }
    }

    fun setRadioSourceTrustWeight(sourceId: Long, requestedWeight: Double): Boolean {
        val weight = RadioSourceTrustPolicy.normalizeWeight(requestedWeight)
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            val source = readSourceState(db, sourceId) ?: return false
            if (source.first == "local") return false
            val changed = db.update("radio_sources", ContentValues().apply { put("trust_weight", weight) },
                "id = ?", arrayOf(sourceId.toString())) > 0
            if (changed) rebuildPositionsForSource(db, sourceId)
            db.setTransactionSuccessful()
            return changed
        } finally { db.endTransaction() }
    }

    fun deleteRadioSource(sourceId: Long): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            val source = readSourceState(db, sourceId) ?: return false
            if (source.first == "local") return false
            val affected = affectedRadioKeys(db, sourceId)
            if (db.delete("radio_sources", "id = ?", arrayOf(sourceId.toString())) == 0) return false
            affected.forEach { (type, identifier) -> rebuildRadioPointPosition(db, type, identifier) }
            db.setTransactionSuccessful()
            return true
        } finally { db.endTransaction() }
    }

    private fun readSourceState(db: SQLiteDatabase, sourceId: Long): Pair<String, Pair<Boolean, Double>>? =
        db.rawQuery("SELECT kind, enabled, trust_weight FROM radio_sources WHERE id = ?", arrayOf(sourceId.toString())).use {
            if (!it.moveToFirst()) null else it.getString(0).orEmpty() to
                ((it.getInt(1) != 0) to RadioSourceTrustPolicy.normalizeWeight(it.getDouble(2)))
        }

    private fun sourceTrust(
        db: SQLiteDatabase,
        sourceId: Long,
        radioType: String? = null,
        observedAt: Long? = null
    ): Double? {
        val sourceWeight = db.rawQuery(
            "SELECT trust_weight FROM radio_sources WHERE id = ? AND enabled = 1",
            arrayOf(sourceId.toString())
        ).use {
            if (!it.moveToFirst()) return null
            RadioSourceTrustPolicy.normalizeWeight(it.getDouble(0))
        }
        if (radioType == null || observedAt == null || radioType !in VALID_TYPES) return sourceWeight
        val dayKey = db.rawQuery(
            "SELECT strftime('%Y-%m-%d', ? / 1000, 'unixepoch', 'localtime')",
            arrayOf(observedAt.toString())
        ).use { if (it.moveToFirst()) it.getString(0).orEmpty() else "" }
        if (!isValidSourceDayKey(dayKey)) return sourceWeight
        return db.rawQuery(
            "SELECT enabled, trust_weight FROM radio_source_segment_settings " +
                "WHERE source_id = ? AND day_key = ? AND radio_type = ?",
            arrayOf(sourceId.toString(), dayKey, radioType)
        ).use { cursor ->
            if (!cursor.moveToFirst()) sourceWeight
            else if (cursor.getInt(0) == 0) null
            else sourceWeight * RadioSourceTrustPolicy.normalizeWeight(cursor.getDouble(1))
        }
    }

    private fun affectedRadioKeys(db: SQLiteDatabase, sourceId: Long): Set<Pair<String, String>> {
        val result = LinkedHashSet<Pair<String, String>>()
        db.rawQuery(
            "SELECT radio_type, identifier FROM radio_points WHERE source_id = ? " +
                "UNION SELECT radio_type, identifier FROM radio_observations WHERE source_id = ? " +
                "UNION SELECT radio_type, identifier FROM radio_auto_refinements WHERE source_id = ?",
            arrayOf(sourceId.toString(), sourceId.toString(), sourceId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.getString(0).orEmpty() to cursor.getString(1).orEmpty())
        }
        return result
    }

    private data class PositionCandidate(
        val latitude: Double, val longitude: Double, val accuracy: Double?,
        val positionSource: String, val sourceId: Long, val observedAt: Long, val effectiveAccuracy: Double
    )

    private fun rebuildPositionsForSource(db: SQLiteDatabase, sourceId: Long) {
        affectedRadioKeys(db, sourceId).forEach { (type, identifier) -> rebuildRadioPointPosition(db, type, identifier) }
    }

    private fun rebuildRadioPointPosition(db: SQLiteDatabase, type: String, identifier: String) {
        val point = findPoint(db, type, identifier) ?: return
        if (point.positionSource == "manual-edit") return
        val candidates = ArrayList<PositionCandidate>()
        fun addCandidate(lat: Double?, lon: Double?, accuracy: Double?, sourceId: Long?, source: String, at: Long) {
            if (sourceId == null || !validCoordinates(lat, lon)) return
            val weight = sourceTrust(db, sourceId, type, at) ?: return
            if (weight <= 0.0) return
            val rawAccuracy = accuracy?.takeIf { it.isFinite() && it > 0.0 } ?: DEFAULT_IMPORTED_ACCURACY_METERS
            candidates.add(PositionCandidate(lat!!, lon!!, rawAccuracy, source, sourceId, at,
                RadioSourceTrustPolicy.effectiveAccuracy(rawAccuracy, weight)))
        }
        addCandidate(point.latitude, point.longitude, point.accuracyMeters, point.sourceId, point.positionSource, point.positionObservedAt ?: point.lastSeen)
        db.rawQuery(
            "SELECT o.latitude, o.longitude, o.accuracy, o.position_source, o.source_id, o.observed_at " +
                "FROM radio_observations o JOIN radio_sources s ON s.id = o.source_id " +
                "LEFT JOIN radio_source_segment_settings sg ON sg.source_id = o.source_id " +
                "AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime') " +
                "AND sg.radio_type = o.radio_type " +
                "WHERE o.radio_type = ? AND o.identifier = ? AND s.enabled = 1 AND s.trust_weight > 0 " +
                "AND (sg.enabled IS NULL OR sg.enabled = 1) AND (sg.trust_weight IS NULL OR sg.trust_weight > 0) " +
                "AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL " +
                "AND o.latitude BETWEEN -90 AND 90 AND o.longitude BETWEEN -180 AND 180 " +
                "AND o.position_source NOT IN ('unlocated','local-radio-estimate','radio-estimate')",
            arrayOf(type, identifier)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ai = cursor.getColumnIndexOrThrow("accuracy")
                addCandidate(cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")),
                    cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")),
                    if (cursor.isNull(ai)) null else cursor.getDouble(ai),
                    cursor.getLong(cursor.getColumnIndexOrThrow("source_id")),
                    cursor.getString(cursor.getColumnIndexOrThrow("position_source")).orEmpty(),
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")))
            }
        }
        db.rawQuery(
            "SELECT a.latitude, a.longitude, a.accuracy, a.provider, a.source_id, a.observed_at " +
                "FROM radio_auto_refinements a JOIN radio_sources s ON s.id = a.source_id " +
                "WHERE a.radio_type = ? AND a.identifier = ? AND s.enabled = 1 AND s.trust_weight > 0 " +
                "AND a.observed_at <= ?",
            arrayOf(type, identifier, System.currentTimeMillis().toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val ai = cursor.getColumnIndexOrThrow("accuracy")
                val provider = cursor.getString(cursor.getColumnIndexOrThrow("provider")).orEmpty()
                addCandidate(
                    cursor.getDouble(cursor.getColumnIndexOrThrow("latitude")),
                    cursor.getDouble(cursor.getColumnIndexOrThrow("longitude")),
                    if (cursor.isNull(ai)) null else cursor.getDouble(ai),
                    cursor.getLong(cursor.getColumnIndexOrThrow("source_id")),
                    if (provider == "beacondb") "beacondb-auto-refined" else "opencellid-auto-refined",
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at"))
                )
            }
        }
        val best = candidates.minWithOrNull(
            compareBy<PositionCandidate> { it.effectiveAccuracy }.thenByDescending { it.observedAt }
        )
        if (best != null) {
            db.update("radio_points", ContentValues().apply {
                put("latitude", best.latitude); put("longitude", best.longitude)
                put("accuracy", best.accuracy ?: DEFAULT_IMPORTED_ACCURACY_METERS)
                put("position_source", best.positionSource); put("source_id", best.sourceId)
                put("position_observed_at", best.observedAt)
            }, "id = ?", arrayOf(point.id.toString()))
            return
        }
        val retained = db.rawQuery(
            "SELECT COUNT(*) FROM radio_observations WHERE radio_type = ? AND identifier = ?",
            arrayOf(type, identifier)
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        if (retained == 0) db.delete("radio_points", "id = ?", arrayOf(point.id.toString()))
        else db.update("radio_points", ContentValues().apply {
            putNull("latitude"); putNull("longitude"); putNull("accuracy"); putNull("source_id"); putNull("position_observed_at")
            put("position_source", "unlocated")
        }, "id = ?", arrayOf(point.id.toString()))
    }

    internal fun listPoints(
        limit: Int = 2_000,
        sort: RadioPointSort = RadioPointSort(),
        minimumSightings: Int = 1
    ): List<RadioPointRecord> {
        val result = ArrayList<RadioPointRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM radio_points WHERE sightings >= ? ORDER BY " +
                sort.orderBySql + " LIMIT ?",
            arrayOf(
                minimumSightings.coerceAtLeast(1).toString(),
                limit.coerceIn(1, 5_000).toString()
            )
        ).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.toRadioPoint())
        }
        return result
    }

    /**
     * Adds a user-confirmed receiver-location sample for radios seen recently.
     * Coordinates are stored on radio_observations only; transmitter coordinates in
     * radio_points are deliberately left untouched.
     */
    fun confirmCurrentLocationForRecentRadios(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double,
        lookbackMillis: Long = 5 * 60 * 1_000L
    ): Int {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..10_000.0
        ) return 0
        val db = writableDatabase
        val now = System.currentTimeMillis()
        val cutoff = now - lookbackMillis.coerceIn(30_000L, 15 * 60 * 1_000L)
        var inserted = 0
        db.beginTransaction()
        try {
            val sourceId = ensureLocalSource(db)
            data class RecentRadio(
                val type: String,
                val identifier: String,
                val rssi: Int,
                val frequency: Int
            )
            val recent = ArrayList<RecentRadio>()
            db.rawQuery(
                "SELECT radio_type, identifier, last_rssi, frequency FROM radio_points " +
                    "WHERE last_seen >= ? AND radio_type IN ('wifi', 'cell', 'ble') " +
                    "ORDER BY last_seen DESC LIMIT 1000",
                arrayOf(cutoff.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    recent.add(
                        RecentRadio(
                            cursor.getString(0),
                            cursor.getString(1),
                            cursor.getInt(2),
                            cursor.getInt(3)
                        )
                    )
                }
            }
            recent.forEach { radio ->
                val alreadyConfirmed = db.rawQuery(
                    "SELECT 1 FROM radio_observations WHERE radio_type = ? AND identifier = ? " +
                        "AND position_source = 'user-confirmed' AND observed_at >= ? LIMIT 1",
                    arrayOf(radio.type, radio.identifier, (now - 2 * 60 * 1_000L).toString())
                ).use { it.moveToFirst() }
                if (!alreadyConfirmed && insertObservationIfAbsent(
                        db, radio.type, radio.identifier, now, latitude, longitude, accuracyMeters,
                        radio.rssi, radio.frequency, "user-confirmed", sourceId
                    )
                ) inserted++
            }
            if (inserted > 0) {
                pruneObservations(db, observationRetentionLimit())
                prunePassiveObservations(db)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    /** Adds a confirmed "this Wi-Fi network was visible here" sample, not a router location. */
    fun confirmWifiObservation(
        pointId: Long,
        latitude: Double,
        longitude: Double,
        accuracyMeters: Double
    ): Boolean {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..10_000.0
        ) return false
        val db = writableDatabase
        val now = System.currentTimeMillis()
        var inserted = false
        db.beginTransaction()
        try {
            val point = findPoint(db, "wifi", db.rawQuery(
                "SELECT identifier FROM radio_points WHERE id = ? AND radio_type = 'wifi'",
                arrayOf(pointId.toString())
            ).use { if (it.moveToFirst()) it.getString(0) else null } ?: return false)
                ?: return false
            val alreadyConfirmed = db.rawQuery(
                "SELECT 1 FROM radio_observations WHERE radio_type = 'wifi' AND identifier = ? " +
                    "AND position_source = 'user-confirmed' AND observed_at >= ? LIMIT 1",
                arrayOf(point.identifier, (now - 2 * 60 * 1_000L).toString())
            ).use { it.moveToFirst() }
            if (!alreadyConfirmed) {
                val sourceId = ensureLocalSource(db)
                inserted = insertObservationIfAbsent(
                    db, "wifi", point.identifier, now, latitude, longitude, accuracyMeters,
                    point.rssi, point.frequency, "user-confirmed", sourceId
                )
                if (inserted) {
                    pruneObservations(db, observationRetentionLimit())
                    prunePassiveObservations(db)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun findPoint(id: Long): RadioPointRecord? = readableDatabase.rawQuery(
        "SELECT * FROM radio_points WHERE id = ?", arrayOf(id.toString())
    ).use { if (it.moveToFirst()) it.toRadioPoint() else null }

    fun findPoint(type: String, identifier: String): RadioPointRecord? =
        findPoint(readableDatabase, type, identifier)

    internal fun findWifiPointByIdentifier(identifier: String): RadioPointRecord? =
        readableDatabase.rawQuery(
            "SELECT * FROM radio_points WHERE radio_type = 'wifi' AND identifier = ? LIMIT 1",
            arrayOf(identifier.lowercase(Locale.ROOT))
        ).use { if (it.moveToFirst()) it.toRadioPoint() else null }

    /** All retained observations for one radio point (the DB keeps at most 20,000). */
    fun listObservations(point: RadioPointRecord, limit: Int = 20_000): List<RadioPointObservation> {
        val result = ArrayList<RadioPointObservation>()
        readableDatabase.rawQuery(
            "SELECT o.id, o.observed_at, o.latitude, o.longitude, o.accuracy, o.rssi, o.frequency, o.position_source, o.source_id, s.name AS source_name " +
                "FROM radio_observations o LEFT JOIN radio_sources s ON s.id = o.source_id " +
                "WHERE o.radio_type = ? AND o.identifier = ? " +
                "ORDER BY o.observed_at DESC, o.id DESC LIMIT ?",
            arrayOf(point.type, point.identifier, limit.coerceIn(1, 20_000).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val latIndex = cursor.getColumnIndexOrThrow("latitude")
                val lonIndex = cursor.getColumnIndexOrThrow("longitude")
                val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
                result.add(RadioPointObservation(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                    observedAt = cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    latitude = if (cursor.isNull(latIndex)) null else cursor.getDouble(latIndex),
                    longitude = if (cursor.isNull(lonIndex)) null else cursor.getDouble(lonIndex),
                    accuracyMeters = if (cursor.isNull(accuracyIndex)) null else cursor.getDouble(accuracyIndex),
                    rssi = cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                    frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                    positionSource = cursor.getString(cursor.getColumnIndexOrThrow("position_source")).orEmpty(),
                    sourceId = if (cursor.isNull(cursor.getColumnIndexOrThrow("source_id"))) null else cursor.getLong(cursor.getColumnIndexOrThrow("source_id")),
                    sourceName = cursor.getString(cursor.getColumnIndexOrThrow("source_name"))
                ))
            }
        }
        return result
    }

    /**
     * Loads the scan snapshot that produced a radio point's currently saved coordinate.
     * recordScan writes the scan and its signal observations with one shared timestamp.
     */
    fun getRadioScanEvidence(observedAtMillis: Long?): RadioScanEvidence? {
        val timestamp = observedAtMillis?.takeIf { it > 0L } ?: return null
        val scan = readableDatabase.rawQuery(
            "SELECT scanned_at, wifi_count, cell_count, ble_count, matched_count, accuracy, reference_accuracy, mode, recorded, " +
                "fingerprint, fallback_used, matched_radio_types, contributing_sources, reference_source, source_conflict, ambiguous_fingerprint " +
                "FROM scan_history WHERE scanned_at = ? ORDER BY id DESC LIMIT 1",
            arrayOf(timestamp.toString())
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            RadioScanEvidence(
                scannedAt = cursor.getLong(0), wifiCount = cursor.getInt(1),
                cellCount = cursor.getInt(2), bleCount = cursor.getInt(3),
                matchedCount = cursor.getInt(4),
                estimateAccuracyMeters = if (cursor.isNull(5)) null else cursor.getDouble(5),
                referenceAccuracyMeters = if (cursor.isNull(6)) null else cursor.getDouble(6),
                mode = cursor.getString(7).orEmpty(), recorded = cursor.getInt(8) != 0,
                fingerprint = cursor.getString(9).orEmpty(), fallbackUsed = cursor.getInt(10) != 0,
                matchedRadioTypes = cursor.getString(11).orEmpty().split(',').filter(String::isNotBlank).toSet(),
                contributingSources = cursor.getString(12).orEmpty().split(',').filter(String::isNotBlank).toSet(),
                referenceSource = cursor.getString(13).orEmpty(),
                sourceConflictDetected = cursor.getInt(14) != 0,
                ambiguousFingerprint = cursor.getInt(15) != 0,
                signals = emptyList()
            )
        }
        val signals = ArrayList<RadioScanSignalEvidence>()
        readableDatabase.rawQuery(
            "SELECT o.radio_type, o.identifier, o.rssi, o.frequency, o.quality_status, o.quality_reason, " +
                "o.position_source, s.name FROM radio_observations o " +
                "LEFT JOIN radio_sources s ON s.id = o.source_id " +
                "WHERE o.observed_at = ? ORDER BY o.radio_type, o.rssi DESC, o.identifier LIMIT 256",
            arrayOf(timestamp.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                signals += RadioScanSignalEvidence(
                    type = cursor.getString(0).orEmpty(), identifier = cursor.getString(1).orEmpty(),
                    rssi = cursor.getInt(2), frequency = cursor.getInt(3),
                    qualityStatus = cursor.getString(4).orEmpty(), qualityReason = cursor.getString(5).orEmpty(),
                    positionSource = cursor.getString(6).orEmpty(), sourceName = cursor.getString(7)
                )
            }
        }
        return scan.copy(signals = signals)
    }

    /**
     * Lists exact and legacy-width-unknown identities present in trusted local history.
     * Legacy identities are retained so catalogue adapters can detect numeric MNC aliases
     * instead of accidentally assigning a cached OpenCellID row to the wrong network.
     */
    fun listCellIdentitiesWithObservationHistory(limit: Int = 20_000): List<CellIdentity> {
        val boundedLimit = limit.coerceIn(1, 50_000)
        val result = LinkedHashMap<String, CellIdentity>()
        readableDatabase.rawQuery(
            """
            SELECT DISTINCT d.rat, d.mcc, d.mnc, d.mnc_length_known, d.area_code, d.cell_id
            FROM cell_observation_details d
            INNER JOIN radio_observations o ON o.id = d.observation_id
            INNER JOIN radio_sources s ON s.id = o.source_id
            LEFT JOIN radio_source_segment_settings sg
              ON sg.source_id = o.source_id
             AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
             AND sg.radio_type = o.radio_type
            WHERE o.radio_type = 'cell'
              AND s.kind IN ('local', 'wigle', 'custom')
              AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
            ORDER BY d.rat, d.mcc, d.mnc, d.mnc_length_known, d.area_code, d.cell_id
            LIMIT ?
            """.trimIndent(),
            arrayOf(boundedLimit.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val technology = CellTechnology.fromToken(cursor.getString(0)) ?: continue
                val identity = runCatching {
                    CellIdentity(
                        technology = technology,
                        mcc = cursor.getString(1),
                        mnc = cursor.getString(2),
                        mncLengthKnown = cursor.getInt(3) != 0,
                        areaCode = cursor.getLong(4),
                        cellId = cursor.getLong(5)
                    )
                }.getOrNull() ?: continue
                result[identity.stableKey] = identity
            }
        }
        return result.values.sortedBy { it.stableKey }
    }

    /**
     * Loads synchronized local LTE TA samples in one bounded query for the site estimator.
     */
    fun listCellTimingAdvanceSamples(
        limit: Int = 100_000,
        maximumCoordinateAccuracyMeters: Double = 50.0,
        maximumPositionDeltaMillis: Long = 1_000L
    ): List<CellObservationSample> {
        require(maximumCoordinateAccuracyMeters.isFinite() && maximumCoordinateAccuracyMeters > 0.0)
        require(maximumPositionDeltaMillis >= 0L)
        val boundedLimit = limit.coerceIn(1, 100_000)
        val result = ArrayList<CellObservationSample>(boundedLimit)
        readableDatabase.rawQuery(
            """
            SELECT d.rat, d.mcc, d.mnc, d.area_code, d.cell_id,
                   o.latitude, o.longitude, o.accuracy, o.rssi, o.observed_at,
                   o.source_id, s.trust_weight AS source_weight,
                   COALESCE(sg.trust_weight, 1.0) AS segment_weight,
                   d.channel_number, d.timing_advance_value, d.timing_advance_unit,
                   d.timing_advance_position_delta_ms
            FROM radio_observations o
            JOIN radio_sources s ON s.id = o.source_id
            JOIN cell_observation_details d ON d.observation_id = o.id
            LEFT JOIN radio_source_segment_settings sg
              ON sg.source_id = o.source_id
             AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
             AND sg.radio_type = o.radio_type
            WHERE o.radio_type = 'cell'
              AND d.rat = 'lte' AND d.mnc_length_known = 1
              AND d.timing_advance_value IS NOT NULL
              AND d.timing_advance_unit = 'lte-command-index'
              AND d.timing_advance_position_delta_ms BETWEEN 0 AND ?
              AND s.kind = 'local' AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
              AND o.latitude BETWEEN -90 AND 90 AND o.longitude BETWEEN -180 AND 180
              AND o.accuracy IS NOT NULL AND o.accuracy BETWEEN 1 AND ?
              AND o.rssi BETWEEN -160 AND 0
              AND o.observed_at >= 0
              AND LOWER(o.position_source) NOT LIKE '%estimate%'
              AND LOWER(o.position_source) NOT LIKE '%lookup%'
              AND LOWER(o.position_source) NOT LIKE '%manual%'
              AND LOWER(o.position_source) NOT LIKE '%auto%'
              AND LOWER(o.position_source) NOT LIKE '%opencellid%'
              AND LOWER(o.position_source) NOT LIKE '%beacondb%'
            ORDER BY o.observed_at DESC, o.id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(
                maximumPositionDeltaMillis.toString(),
                maximumCoordinateAccuracyMeters.toString(),
                boundedLimit.toString()
            )
        ).use { cursor ->
            val mccIndex = cursor.getColumnIndexOrThrow("mcc")
            val mncIndex = cursor.getColumnIndexOrThrow("mnc")
            val areaIndex = cursor.getColumnIndexOrThrow("area_code")
            val cellIdIndex = cursor.getColumnIndexOrThrow("cell_id")
            val sourceIdIndex = cursor.getColumnIndexOrThrow("source_id")
            val sourceWeightIndex = cursor.getColumnIndexOrThrow("source_weight")
            val segmentWeightIndex = cursor.getColumnIndexOrThrow("segment_weight")
            val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
            val latitudeIndex = cursor.getColumnIndexOrThrow("latitude")
            val longitudeIndex = cursor.getColumnIndexOrThrow("longitude")
            val rssiIndex = cursor.getColumnIndexOrThrow("rssi")
            val channelIndex = cursor.getColumnIndexOrThrow("channel_number")
            val observedAtIndex = cursor.getColumnIndexOrThrow("observed_at")
            val timingValueIndex = cursor.getColumnIndexOrThrow("timing_advance_value")
            val timingUnitIndex = cursor.getColumnIndexOrThrow("timing_advance_unit")
            val timingDeltaIndex = cursor.getColumnIndexOrThrow("timing_advance_position_delta_ms")
            while (cursor.moveToNext()) {
                val identity = runCatching {
                    CellIdentity(
                        technology = CellTechnology.LTE,
                        mcc = cursor.getString(mccIndex),
                        mnc = cursor.getString(mncIndex),
                        areaCode = cursor.getLong(areaIndex),
                        cellId = cursor.getLong(cellIdIndex),
                        mncLengthKnown = true
                    )
                }.getOrNull() ?: continue
                val sourceId = cursor.getLong(sourceIdIndex)
                val sourceWeight = RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(sourceWeightIndex)
                )
                val segmentWeight = RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(segmentWeightIndex)
                )
                val combinedWeight = sourceWeight * segmentWeight
                if (combinedWeight <= 0.0) continue
                val rawAccuracy = cursor.getDouble(accuracyIndex)
                val effectiveAccuracy = RadioSourceTrustPolicy.effectiveAccuracy(rawAccuracy, combinedWeight)
                if (!effectiveAccuracy.isFinite() || effectiveAccuracy > maximumCoordinateAccuracyMeters) continue

                result += CellObservationSample(
                    identity = identity,
                    latitude = cursor.getDouble(latitudeIndex),
                    longitude = cursor.getDouble(longitudeIndex),
                    coordinateAccuracyMeters = effectiveAccuracy,
                    rssiDbm = cursor.getInt(rssiIndex).toDouble(),
                    frequencyKey = cursor.getInt(channelIndex).coerceAtLeast(0),
                    observedAtMillis = cursor.getLong(observedAtIndex),
                    locationOrigin = ObservationLocationOrigin.OBSERVED,
                    receiverProfileId = "local-device",
                    sourceGroupId = "local:$sourceId",
                    timingAdvanceValue = cursor.getInt(timingValueIndex),
                    timingAdvanceUnit = cursor.getString(timingUnitIndex),
                    timingAdvancePositionDeltaMillis = cursor.getLong(timingDeltaIndex)
                )
            }
        }
        return result
    }

    /**
     * Returns historical handset observations for one exact cell identity.
     * Only trusted local/import sources and original located observations are eligible.
     */
    /**
     * Loads only original local receiver measurements suitable for sector inference.
     */
    fun listCellSectorObservationSamples(
        limit: Int = 100_000,
        maximumCoordinateAccuracyMeters: Double = 1_000.0
    ): List<CellObservationSample> {
        require(maximumCoordinateAccuracyMeters.isFinite() && maximumCoordinateAccuracyMeters > 0.0)
        val boundedLimit = limit.coerceIn(1, 100_000)
        val result = ArrayList<CellObservationSample>(boundedLimit)
        readableDatabase.rawQuery(
            """
            SELECT d.rat, d.mcc, d.mnc, d.area_code, d.cell_id,
                   o.latitude, o.longitude, o.accuracy, o.rssi,
                   d.channel_number, o.observed_at, o.source_id,
                   s.trust_weight AS source_weight,
                   COALESCE(sg.trust_weight, 1.0) AS segment_weight
            FROM radio_observations o
            JOIN radio_sources s ON s.id = o.source_id
            JOIN cell_observation_details d ON d.observation_id = o.id
            LEFT JOIN radio_source_segment_settings sg
              ON sg.source_id = o.source_id
             AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
             AND sg.radio_type = o.radio_type
            WHERE o.radio_type = 'cell'
              AND d.mnc_length_known = 1
              AND d.channel_number > 0
              AND s.kind = 'local' AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
              AND o.latitude BETWEEN -90 AND 90 AND o.longitude BETWEEN -180 AND 180
              AND o.accuracy IS NOT NULL AND o.accuracy BETWEEN 1 AND ?
              AND o.rssi BETWEEN -160 AND 0
              AND o.observed_at >= 0
              AND LOWER(o.position_source) NOT LIKE '%estimate%'
              AND LOWER(o.position_source) NOT LIKE '%lookup%'
              AND LOWER(o.position_source) NOT LIKE '%manual%'
              AND LOWER(o.position_source) NOT LIKE '%auto%'
              AND LOWER(o.position_source) NOT LIKE '%opencellid%'
              AND LOWER(o.position_source) NOT LIKE '%beacondb%'
            ORDER BY o.observed_at DESC, o.id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(
                maximumCoordinateAccuracyMeters.toString(),
                boundedLimit.toString()
            )
        ).use { cursor ->
            val ratIndex = cursor.getColumnIndexOrThrow("rat")
            val mccIndex = cursor.getColumnIndexOrThrow("mcc")
            val mncIndex = cursor.getColumnIndexOrThrow("mnc")
            val areaIndex = cursor.getColumnIndexOrThrow("area_code")
            val cellIdIndex = cursor.getColumnIndexOrThrow("cell_id")
            val sourceIdIndex = cursor.getColumnIndexOrThrow("source_id")
            val sourceWeightIndex = cursor.getColumnIndexOrThrow("source_weight")
            val segmentWeightIndex = cursor.getColumnIndexOrThrow("segment_weight")
            val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
            val latitudeIndex = cursor.getColumnIndexOrThrow("latitude")
            val longitudeIndex = cursor.getColumnIndexOrThrow("longitude")
            val rssiIndex = cursor.getColumnIndexOrThrow("rssi")
            val channelIndex = cursor.getColumnIndexOrThrow("channel_number")
            val observedAtIndex = cursor.getColumnIndexOrThrow("observed_at")
            while (cursor.moveToNext()) {
                val technology = CellTechnology.fromToken(
                    cursor.getString(ratIndex)
                ) ?: continue
                val identity = runCatching {
                    CellIdentity(
                        technology = technology,
                        mcc = cursor.getString(mccIndex),
                        mnc = cursor.getString(mncIndex),
                        mncLengthKnown = true,
                        areaCode = cursor.getLong(areaIndex),
                        cellId = cursor.getLong(cellIdIndex)
                    )
                }.getOrNull() ?: continue
                val sourceId = cursor.getLong(sourceIdIndex)
                val trust = RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(sourceWeightIndex)
                ) * RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(segmentWeightIndex)
                )
                if (trust <= 0.0) continue
                val rawAccuracy = cursor.getDouble(accuracyIndex)
                val effectiveAccuracy = RadioSourceTrustPolicy.effectiveAccuracy(rawAccuracy, trust)
                if (!effectiveAccuracy.isFinite() ||
                    effectiveAccuracy > maximumCoordinateAccuracyMeters
                ) continue

                result += CellObservationSample(
                    identity = identity,
                    latitude = cursor.getDouble(latitudeIndex),
                    longitude = cursor.getDouble(longitudeIndex),
                    coordinateAccuracyMeters = effectiveAccuracy,
                    rssiDbm = cursor.getInt(rssiIndex).toDouble(),
                    frequencyKey = cursor.getInt(channelIndex),
                    observedAtMillis = cursor.getLong(observedAtIndex),
                    locationOrigin = ObservationLocationOrigin.OBSERVED,
                    receiverProfileId = "local-device",
                    sourceGroupId = "local:$sourceId"
                )
            }
        }
        return result
    }

    /** Replaces derived sector estimates; weak models are never persisted for map display. */
    fun saveCellSiteSectors(
        sectors: List<CellSiteSectorRecord>,
        calculatedAtMillis: Long = System.currentTimeMillis()
    ): Int {
        require(calculatedAtMillis >= 0L)
        sectors.forEach { sector ->
            require(sector.siteId > 0L)
            require(sector.identity.mncLengthKnown)
            require(sector.azimuthDegrees.isFinite() && sector.azimuthDegrees in 0.0..<360.0)
            require(sector.widthDegrees.isFinite() && sector.widthDegrees in 1.0..360.0)
            require(sector.confidenceScore.isFinite() && sector.confidenceScore in 0.60..1.0)
            require(sector.sampleCount >= 18 && sector.occupiedBearingBins >= 3)
            require(sector.signalContrastDb.isFinite() && sector.signalContrastDb >= 0.0)
            require(sector.modelDirectionSpreadDegrees.isFinite() &&
                sector.modelDirectionSpreadDegrees in 0.0..30.0
            )
            require(sector.receiverProfileId.isNotBlank())
            require(sector.frequencyKeys.isNotEmpty() && sector.frequencyKeys.all { it > 0 })
            require(sector.algorithmVersion.isNotBlank())
            require(sector.batchId.isNotBlank())
        }

        val db = writableDatabase
        var inserted = 0
        db.beginTransaction()
        try {
            db.delete("cell_site_sectors", null, null)
            sectors.distinctBy { it.identity.stableKey }.forEach { sector ->
                val values = ContentValues().apply {
                    put("identity_key", sector.identity.stableKey)
                    put("site_id", sector.siteId)
                    put("rat", sector.identity.technology.token)
                    put("mcc", sector.identity.mcc)
                    put("mnc", sector.identity.mnc)
                    put("area_code", sector.identity.areaCode)
                    put("cell_id", sector.identity.cellId)
                    put("azimuth_degrees", sector.azimuthDegrees)
                    put("width_degrees", sector.widthDegrees)
                    put("confidence", sector.confidenceScore)
                    put("sample_count", sector.sampleCount)
                    put("occupied_bearing_bins", sector.occupiedBearingBins)
                    put("signal_contrast_db", sector.signalContrastDb)
                    put("model_direction_spread_degrees", sector.modelDirectionSpreadDegrees)
                    put("receiver_profile_id", sector.receiverProfileId)
                    put("frequency_keys", sector.frequencyKeys.distinct().sorted().joinToString(","))
                    put("algorithm_version", sector.algorithmVersion)
                    put("calculated_at", calculatedAtMillis)
                    put("batch_id", sector.batchId)
                }
                if (db.insertOrThrow("cell_site_sectors", null, values) > 0L) inserted++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return inserted
    }

    fun listCellSiteSectors(limit: Int = 2_000): List<CellSiteSectorRecord> {
        val result = ArrayList<CellSiteSectorRecord>()
        readableDatabase.rawQuery(
            """
            SELECT id, site_id, rat, mcc, mnc, area_code, cell_id,
                   azimuth_degrees, width_degrees, confidence, sample_count,
                   occupied_bearing_bins, signal_contrast_db, model_direction_spread_degrees,
                   receiver_profile_id, frequency_keys, algorithm_version, calculated_at, batch_id
            FROM cell_site_sectors
            ORDER BY confidence DESC, sample_count DESC, id
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.coerceIn(1, 5_000).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val technology = CellTechnology.fromToken(cursor.getString(2)) ?: continue
                val identity = runCatching {
                    CellIdentity(
                        technology = technology,
                        mcc = cursor.getString(3),
                        mnc = cursor.getString(4),
                        areaCode = cursor.getLong(5),
                        cellId = cursor.getLong(6),
                        mncLengthKnown = true
                    )
                }.getOrNull() ?: continue
                val frequencyKeys = cursor.getString(15).orEmpty()
                    .split(',')
                    .mapNotNull { it.toIntOrNull()?.takeIf { value -> value > 0 } }
                    .distinct().sorted()
                result += CellSiteSectorRecord(
                    id = cursor.getLong(0),
                    siteId = cursor.getLong(1),
                    identity = identity,
                    azimuthDegrees = cursor.getDouble(7),
                    widthDegrees = cursor.getDouble(8),
                    confidenceScore = cursor.getDouble(9),
                    sampleCount = cursor.getInt(10),
                    occupiedBearingBins = cursor.getInt(11),
                    signalContrastDb = cursor.getDouble(12),
                    modelDirectionSpreadDegrees = cursor.getDouble(13),
                    receiverProfileId = cursor.getString(14),
                    frequencyKeys = frequencyKeys,
                    algorithmVersion = cursor.getString(16),
                    calculatedAtMillis = cursor.getLong(17),
                    batchId = cursor.getString(18)
                )
            }
        }
        return result
    }

    fun listCellObservationSamples(
        identity: CellIdentity,
        limit: Int = 20_000,
        maximumCoordinateAccuracyMeters: Double = 10_000.0
    ): List<CellObservationSample> {
        require(maximumCoordinateAccuracyMeters.isFinite() && maximumCoordinateAccuracyMeters > 0.0)
        val boundedLimit = limit.coerceIn(1, 20_000)
        val identifier = listOf(
            identity.technology.token, identity.mcc, identity.mnc,
            identity.areaCode.toString(), identity.cellId.toString()
        ).joinToString(":")
        val result = ArrayList<CellObservationSample>(boundedLimit)
        readableDatabase.rawQuery(
            """
            SELECT o.latitude, o.longitude, o.accuracy, o.rssi, o.observed_at, o.source_id,
                   s.kind AS source_kind, s.trust_weight AS source_weight,
                   COALESCE(sg.trust_weight, 1.0) AS segment_weight,
                   d.channel_number, d.timing_advance_value, d.timing_advance_unit,
                   d.timing_advance_position_delta_ms
            FROM radio_observations o
            JOIN radio_sources s ON s.id = o.source_id
            JOIN cell_observation_details d ON d.observation_id = o.id
            LEFT JOIN radio_source_segment_settings sg
              ON sg.source_id = o.source_id
             AND sg.day_key = strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime')
             AND sg.radio_type = o.radio_type
            WHERE o.radio_type = 'cell'
              AND o.identifier = ?
              AND d.rat = ? AND d.mcc = ? AND d.mnc = ?
              AND d.mnc_length_known = 1
              AND d.area_code = ? AND d.cell_id = ?
              AND s.kind IN ('local', 'wigle', 'custom')
              AND s.enabled = 1 AND s.trust_weight > 0
              AND (sg.enabled IS NULL OR sg.enabled = 1)
              AND (sg.trust_weight IS NULL OR sg.trust_weight > 0)
              AND o.latitude IS NOT NULL AND o.longitude IS NOT NULL
              AND o.latitude BETWEEN -90 AND 90 AND o.longitude BETWEEN -180 AND 180
              AND o.accuracy IS NOT NULL AND o.accuracy BETWEEN 1 AND ?
              AND o.rssi BETWEEN -160 AND 0
              AND o.observed_at >= 0
              AND LOWER(o.position_source) NOT LIKE '%estimate%'
              AND LOWER(o.position_source) NOT LIKE '%lookup%'
              AND LOWER(o.position_source) NOT LIKE '%manual%'
              AND LOWER(o.position_source) NOT LIKE '%auto%'
              AND LOWER(o.position_source) NOT LIKE '%opencellid%'
              AND LOWER(o.position_source) NOT LIKE '%beacondb%'
            ORDER BY o.observed_at DESC, o.id DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(
                identifier, identity.technology.token, identity.mcc, identity.mnc,
                identity.areaCode.toString(), identity.cellId.toString(),
                maximumCoordinateAccuracyMeters.toString(), boundedLimit.toString()
            )
        ).use { cursor ->
            val latIndex = cursor.getColumnIndexOrThrow("latitude")
            val lonIndex = cursor.getColumnIndexOrThrow("longitude")
            val accuracyIndex = cursor.getColumnIndexOrThrow("accuracy")
            val sourceIdIndex = cursor.getColumnIndexOrThrow("source_id")
            val sourceKindIndex = cursor.getColumnIndexOrThrow("source_kind")
            val sourceWeightIndex = cursor.getColumnIndexOrThrow("source_weight")
            val segmentWeightIndex = cursor.getColumnIndexOrThrow("segment_weight")
            val rssiIndex = cursor.getColumnIndexOrThrow("rssi")
            val observedAtIndex = cursor.getColumnIndexOrThrow("observed_at")
            val channelIndex = cursor.getColumnIndexOrThrow("channel_number")
            val timingValueIndex = cursor.getColumnIndexOrThrow("timing_advance_value")
            val timingUnitIndex = cursor.getColumnIndexOrThrow("timing_advance_unit")
            val timingDeltaIndex = cursor.getColumnIndexOrThrow("timing_advance_position_delta_ms")
            while (cursor.moveToNext()) {
                val sourceId = cursor.getLong(sourceIdIndex)
                val sourceKind = cursor.getString(sourceKindIndex).orEmpty()
                val sourceWeight = RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(sourceWeightIndex)
                )
                val segmentWeight = RadioSourceTrustPolicy.normalizeWeight(
                    cursor.getDouble(segmentWeightIndex)
                )
                val combinedWeight = sourceWeight * segmentWeight
                if (combinedWeight <= 0.0) continue

                val rawAccuracy = cursor.getDouble(accuracyIndex)
                val effectiveAccuracy = RadioSourceTrustPolicy.effectiveAccuracy(rawAccuracy, combinedWeight)
                if (!effectiveAccuracy.isFinite() || effectiveAccuracy > maximumCoordinateAccuracyMeters) continue

                val origin = when (sourceKind) {
                    "local" -> ObservationLocationOrigin.OBSERVED
                    "wigle", "custom" -> ObservationLocationOrigin.IMPORTED
                    else -> continue
                }
                result.add(
                    CellObservationSample(
                        identity = identity,
                        latitude = cursor.getDouble(latIndex),
                        longitude = cursor.getDouble(lonIndex),
                        coordinateAccuracyMeters = effectiveAccuracy,
                        rssiDbm = cursor.getInt(rssiIndex).toDouble(),
                        frequencyKey = if (cursor.isNull(channelIndex)) 0 else {
                            cursor.getInt(channelIndex).coerceAtLeast(0)
                        },
                        observedAtMillis = cursor.getLong(observedAtIndex),
                        locationOrigin = origin,
                        receiverProfileId = if (sourceKind == "local") "local-device" else null,
                        sourceGroupId = "$sourceKind:$sourceId",
                        timingAdvanceValue = cursor.getInt(timingValueIndex)
                            .takeUnless { cursor.isNull(timingValueIndex) },
                        timingAdvanceUnit = cursor.getString(timingUnitIndex),
                        timingAdvancePositionDeltaMillis = timingDeltaIndex
                            .takeIf { it >= 0 && !cursor.isNull(it) }
                            ?.let(cursor::getLong)
                    )
                )
            }
        }
        return result
    }

    /**
     * Atomically replaces the latest automatic cell-site calculation.
     *
     * Existing user-locked sites and their links survive every recalculation. Automatic rows
     * retain their database IDs when the stable membership key is unchanged. A group that
     * overlaps a locked site is ignored unless the incoming group itself carries that lock;
     * in that case new identities may be attached while the manual centre remains unchanged.
     *
     * Derived site data is stored separately from radio_observations.
     */
    fun saveCellSiteGroups(
        groups: List<CellSiteGroup>,
        calculatedAtMillis: Long = System.currentTimeMillis()
    ): CellSitePersistenceResult {
        require(calculatedAtMillis >= 0L)
        val stableKeys = HashSet<String>()
        val identityKeys = HashSet<String>()
        groups.forEach { group ->
            require(group.stableKey.isNotBlank())
            require(group.algorithmVersion.isNotBlank())
            require(group.latitude.isFinite() && group.latitude in -90.0..90.0)
            require(group.longitude.isFinite() && group.longitude in -180.0..180.0)
            require(group.uncertaintyRadiusMeters.isFinite() && group.uncertaintyRadiusMeters > 0.0)
            require(group.confidenceScore.isFinite() && group.confidenceScore in 0.0..1.0)
            require(group.members.isNotEmpty())
            require(stableKeys.add(group.stableKey)) { "Повторяется ключ физической площадки." }
            val sortedMembers = group.members.sortedBy { it.stableKey }
            val expectedKey = cellSiteStableKey(sortedMembers)
            require(group.stableKey == expectedKey) { "Ключ площадки не соответствует её составу." }
            sortedMembers.forEach { identity ->
                require(identity.mncLengthKnown) { "Нельзя сохранять площадку с неоднозначной длиной MNC." }
                require(identityKeys.add(identity.stableKey)) {
                    "Одна и та же сота входит в несколько физических площадок."
                }
            }
        }

        val batchId = UUID.randomUUID().toString()
        val db = writableDatabase
        var inserted = 0
        var updated = 0
        var removed = 0
        var preservedLockedGroups = 0
        val keptSiteIds = LinkedHashSet<Long>()
        val osmLookupCandidates = LinkedHashMap<String, CellSiteGroup>()
        val algorithmVersions = groups.map { it.algorithmVersion }.distinct()
        val batchAlgorithmVersion = when (algorithmVersions.size) {
            0 -> "no-candidate-groups"
            1 -> algorithmVersions.single()
            else -> "mixed:" + algorithmVersions.sorted().joinToString("+")
        }

        db.beginTransaction()
        try {
            if (groups.isNotEmpty()) {
                // Rebuild only generated memberships. Manual links remain immutable here.
                db.delete(
                    "cell_site_links",
                    "site_id IN (SELECT id FROM cell_sites WHERE locked_by_user = 0)",
                    null
                )
            } else {
                // An empty/temporarily incomplete calculation is not proof that every tower vanished.
                db.rawQuery("SELECT COUNT(*) FROM cell_sites WHERE locked_by_user = 1", null).use {
                    if (it.moveToFirst()) preservedLockedGroups = it.getInt(0)
                }
            }

            val lockedOwners = LinkedHashMap<String, Long>()
            db.rawQuery(
                "SELECT l.identity_key, l.site_id FROM cell_site_links l " +
                    "INNER JOIN cell_sites s ON s.id = l.site_id WHERE s.locked_by_user = 1",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) lockedOwners[cursor.getString(0)] = cursor.getLong(1)
            }

            groups.sortedBy { it.stableKey }.forEach { group ->
                val owners = group.members.mapNotNull { lockedOwners[it.stableKey] }.distinct()
                if (owners.size > 1) {
                    keptSiteIds.addAll(owners)
                    preservedLockedGroups++
                    return@forEach
                }

                if (owners.size == 1) {
                    val lockedSiteId = owners.single()
                    keptSiteIds += lockedSiteId
                    if (!group.lockedByUser) {
                        preservedLockedGroups++
                        return@forEach
                    }

                    // Carry forward existing manually attached identities; recalculation only adds.
                    val mergedMembers = (readCellSiteMembers(db, lockedSiteId) + group.members)
                        .distinctBy { it.stableKey }
                        .sortedBy { it.stableKey }
                    val mergedStableKey = cellSiteStableKey(mergedMembers)
                    val otherLockedKeyExists = db.rawQuery(
                        "SELECT 1 FROM cell_sites WHERE stable_key = ? AND id <> ? AND locked_by_user = 1 LIMIT 1",
                        arrayOf(mergedStableKey, lockedSiteId.toString())
                    ).use { it.moveToFirst() }
                    if (otherLockedKeyExists) {
                        preservedLockedGroups++
                        return@forEach
                    }

                    val lockedPosition = db.rawQuery(
                        "SELECT latitude, longitude, uncertainty_m FROM cell_sites " +
                            "WHERE id = ? AND locked_by_user = 1",
                        arrayOf(lockedSiteId.toString())
                    ).use { cursor ->
                        if (cursor.moveToFirst()) Triple(cursor.getDouble(0), cursor.getDouble(1), cursor.getDouble(2))
                        else null
                    }
                    if (lockedPosition == null) {
                        preservedLockedGroups++
                        return@forEach
                    }
                    val offset = org.cleargps.cell.CellSiteCoordinateEstimator.distanceMeters(
                        lockedPosition.first, lockedPosition.second, group.latitude, group.longitude
                    )
                    val enclosingUncertainty = maxOf(
                        lockedPosition.third,
                        group.uncertaintyRadiusMeters + offset
                    )
                    removed += db.delete(
                        "cell_sites",
                        "stable_key = ? AND id <> ? AND locked_by_user = 0",
                        arrayOf(mergedStableKey, lockedSiteId.toString())
                    )
                    db.update(
                        "cell_sites",
                        ContentValues().apply {
                            put("stable_key", mergedStableKey)
                            put("uncertainty_m", enclosingUncertainty)
                            put("algorithm_version", group.algorithmVersion)
                            put("calculated_at", calculatedAtMillis)
                            put("batch_id", batchId)
                        },
                        "id = ? AND locked_by_user = 1",
                        arrayOf(lockedSiteId.toString())
                    )
                    mergedMembers.forEach { identity ->
                        insertCellSiteLink(db, lockedSiteId, identity)
                        lockedOwners[identity.stableKey] = lockedSiteId
                    }
                    updated++
                    return@forEach
                }

                val existing = db.rawQuery(
                    "SELECT id, locked_by_user FROM cell_sites WHERE stable_key = ? LIMIT 1",
                    arrayOf(group.stableKey)
                ).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getLong(0) to (cursor.getInt(1) != 0) else null
                }

                val siteId = when {
                    existing == null -> {
                        db.insertOrThrow(
                            "cell_sites", null, cellSiteValues(group, calculatedAtMillis, batchId)
                        ).also { inserted++ }
                    }
                    existing.second -> {
                        keptSiteIds += existing.first
                        preservedLockedGroups++
                        return@forEach
                    }
                    else -> {
                        val changed = db.update(
                            "cell_sites",
                            cellSiteValues(group, calculatedAtMillis, batchId),
                            "id = ? AND locked_by_user = 0",
                            arrayOf(existing.first.toString())
                        )
                        if (changed == 0) {
                            keptSiteIds += existing.first
                            preservedLockedGroups++
                            return@forEach
                        }
                        updated++
                        existing.first
                    }
                }

                keptSiteIds += siteId
                group.members.forEach { identity -> insertCellSiteLink(db, siteId, identity) }
                if (OpenStreetMapCellSiteLookupPolicy.shouldEnqueue(group) ||
                    OpenStreetMapCellSiteLookupPolicy.shouldDiscover(group)
                ) {
                    osmLookupCandidates[group.stableKey] = group
                }
                if (group.lockedByUser) {
                    group.members.forEach { identity -> lockedOwners[identity.stableKey] = siteId }
                }
            }

            if (groups.isNotEmpty()) {
                val automaticSiteIds = ArrayList<Long>()
                db.rawQuery("SELECT id FROM cell_sites WHERE locked_by_user = 0", null).use { cursor ->
                    while (cursor.moveToNext()) automaticSiteIds += cursor.getLong(0)
                }
                automaticSiteIds.filterNot { it in keptSiteIds }.forEach { id ->
                    removed += db.delete("cell_sites", "id = ? AND locked_by_user = 0", arrayOf(id.toString()))
                }
            }

            db.insertOrThrow(
                "cell_site_batches",
                null,
                ContentValues().apply {
                    put("batch_id", batchId)
                    put("calculated_at", calculatedAtMillis)
                    put("algorithm_version", batchAlgorithmVersion)
                    put("candidate_site_count", groups.size)
                    put("inserted_count", inserted)
                    put("updated_count", updated)
                    put("removed_count", removed)
                }
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }

        osmLookupCandidates.values.forEach { group ->
            try {
                enqueueOpenStreetMapCellSiteLookup(
                    siteStableKey = group.stableKey,
                    latitude = group.latitude,
                    longitude = group.longitude,
                    radiusMeters = OpenStreetMapCellSiteLookupPolicy.searchRadiusMeters(
                        group.uncertaintyRadiusMeters
                    ),
                    nowMillis = calculatedAtMillis
                )
            } catch (error: Exception) {
                DiagnosticLogStore.log(
                    appContext, "CELL_OSM",
                    "Could not queue a qualified cell-site lookup: ${error.javaClass.simpleName}", "WARN"
                )
            }
        }
        if (osmLookupCandidates.isNotEmpty()) {
            OpenStreetMapCellSiteWorkScheduler.enqueueNow(appContext)
        }

        return CellSitePersistenceResult(
            inserted = inserted,
            updated = updated,
            removed = removed,
            preservedLockedGroups = preservedLockedGroups,
            batchId = batchId
        )
    }

    private fun cellSiteValues(
        group: CellSiteGroup,
        calculatedAtMillis: Long,
        batchId: String
    ): ContentValues = ContentValues().apply {
        put("stable_key", group.stableKey)
        put("latitude", group.latitude)
        put("longitude", group.longitude)
        put("uncertainty_m", group.uncertaintyRadiusMeters)
        put("confidence", group.confidenceScore)
        put("locked_by_user", if (group.lockedByUser) 1 else 0)
        put("algorithm_version", group.algorithmVersion)
        put("calculated_at", calculatedAtMillis)
        put("batch_id", batchId)
    }

    private fun cellSiteStableKey(members: List<CellIdentity>): String =
        "site:" + members.sortedBy { it.stableKey }.joinToString("~") { it.stableKey }

    private fun readCellSiteMembers(db: SQLiteDatabase, siteId: Long): List<CellIdentity> {
        val result = ArrayList<CellIdentity>()
        db.rawQuery(
            "SELECT rat, mcc, mnc, mnc_length_known, area_code, cell_id " +
                "FROM cell_site_links WHERE site_id = ? ORDER BY identity_key",
            arrayOf(siteId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val technology = CellTechnology.fromToken(cursor.getString(0)) ?: continue
                result += CellIdentity(
                    technology = technology,
                    mcc = cursor.getString(1),
                    mnc = cursor.getString(2),
                    mncLengthKnown = cursor.getInt(3) != 0,
                    areaCode = cursor.getLong(4),
                    cellId = cursor.getLong(5)
                )
            }
        }
        return result
    }

    private fun insertCellSiteLink(
        db: SQLiteDatabase,
        siteId: Long,
        identity: CellIdentity
    ) {
        val owner = db.rawQuery(
            "SELECT site_id FROM cell_site_links WHERE identity_key = ? LIMIT 1",
            arrayOf(identity.stableKey)
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
        check(owner == null || owner == siteId) {
            "Сота уже привязана к другой физической площадке."
        }
        db.insertWithOnConflict(
            "cell_site_links",
            null,
            ContentValues().apply {
                put("identity_key", identity.stableKey)
                put("site_id", siteId)
                put("rat", identity.technology.token)
                put("mcc", identity.mcc)
                put("mnc", identity.mnc)
                put("mnc_length_known", if (identity.mncLengthKnown) 1 else 0)
                put("area_code", identity.areaCode)
                put("cell_id", identity.cellId)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
    }

    /**
     * Schedules one bounded Overpass lookup. Repeated requests for the same site, rounded
     * location and radius share one row. Positive and negative cache entries suppress requests
     * until their expiry time.
     *
     * This method performs no network access.
     */
    fun enqueueOpenStreetMapCellSiteLookup(
        siteStableKey: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): OpenStreetMapCellSiteEnqueueResult {
        require(siteStableKey.isNotBlank() && siteStableKey.length <= 8_192)
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        require(radiusMeters in OPEN_CELL_OSM_MIN_RADIUS_METERS..OPEN_CELL_OSM_MAX_RADIUS_METERS)
        require(nowMillis >= 0L)

        // Four decimal places coalesce minor recalculation drift (~11 m in latitude).
        val keyMaterial = buildString {
            append(siteStableKey)
            append('|')
            append(String.format(Locale.US, "%.4f", latitude))
            append('|')
            append(String.format(Locale.US, "%.4f", longitude))
            append('|')
            append(radiusMeters)
        }
        val requestKey = sha256(keyMaterial.toByteArray(Charsets.UTF_8))
        val db = writableDatabase
        var result: OpenStreetMapCellSiteEnqueueResult? = null
        db.beginTransaction()
        try {
            db.delete(
                "cell_osm_queue",
                "status IN ('completed','not_found','failed') AND updated_at < ?",
                arrayOf((nowMillis - OPEN_CELL_OSM_QUEUE_RETENTION_MILLIS).coerceAtLeast(0L).toString())
            )
            db.delete("cell_osm_objects", "expires_at <= ?", arrayOf(nowMillis.toString()))
            val existing = db.rawQuery(
                "SELECT id, status, next_attempt_at FROM cell_osm_queue WHERE request_key = ? LIMIT 1",
                arrayOf(requestKey)
            ).use { cursor ->
                if (cursor.moveToFirst()) Triple(cursor.getLong(0), cursor.getString(1), cursor.getLong(2))
                else null
            }

            if (existing != null) {
                val (id, status, nextAttemptAt) = existing
                val activeOrWaiting = status == "pending" || status == "in_progress"
                val validCache = (status == "completed" || status == "not_found") &&
                    nowMillis < nextAttemptAt
                val failedCooldown = status == "failed" && nowMillis < nextAttemptAt
                if (!activeOrWaiting && !validCache && !failedCooldown) {
                    db.update(
                        "cell_osm_queue",
                        ContentValues().apply {
                            put("site_stable_key", siteStableKey)
                            put("latitude", latitude)
                            put("longitude", longitude)
                            put("radius_m", radiusMeters)
                            put("status", "pending")
                            put("attempt_count", 0)
                            put("updated_at", nowMillis)
                            put("next_attempt_at", nowMillis)
                            putNull("last_attempt_at")
                            putNull("completed_at")
                            putNull("last_http_status")
                            put("last_message", "")
                        },
                        "id = ?",
                        arrayOf(id.toString())
                    )
                }
                result = OpenStreetMapCellSiteEnqueueResult(
                    taskId = id,
                    created = false,
                    cachedResultAvailable = validCache
                )
            } else {
                val id = db.insertOrThrow(
                    "cell_osm_queue",
                    null,
                    ContentValues().apply {
                        put("request_key", requestKey)
                        put("site_stable_key", siteStableKey)
                        put("latitude", latitude)
                        put("longitude", longitude)
                        put("radius_m", radiusMeters)
                        put("status", "pending")
                        put("attempt_count", 0)
                        put("created_at", nowMillis)
                        put("updated_at", nowMillis)
                        put("next_attempt_at", nowMillis)
                        put("last_message", "")
                    }
                )
                result = OpenStreetMapCellSiteEnqueueResult(id, created = true, cachedResultAvailable = false)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return checkNotNull(result)
    }

    /**
     * Claims at most one due OSM task. Stale in-progress work is released after a process crash.
     * A local daily cap and a single-active-task guard protect shared public Overpass capacity.
     */
    fun claimNextOpenStreetMapCellSiteLookup(
        nowMillis: Long = System.currentTimeMillis()
    ): OpenStreetMapCellSiteQueueTask? {
        require(nowMillis >= 0L)
        val db = writableDatabase
        var claimed: OpenStreetMapCellSiteQueueTask? = null
        db.beginTransaction()
        try {
            val staleBefore = (nowMillis - OPEN_CELL_OSM_STALE_TASK_MILLIS).coerceAtLeast(0L)
            db.execSQL(
                "UPDATE cell_osm_queue SET status = 'pending', updated_at = ?, " +
                    "next_attempt_at = MIN(next_attempt_at, ?), " +
                    "last_message = 'Recovered stale lookup after process interruption' " +
                    "WHERE status = 'in_progress' AND last_attempt_at IS NOT NULL AND last_attempt_at <= ?",
                arrayOf(nowMillis, nowMillis, staleBefore)
            )

            val activeExists = db.rawQuery(
                "SELECT 1 FROM cell_osm_queue WHERE status = 'in_progress' LIMIT 1",
                null
            ).use { it.moveToFirst() }
            if (activeExists) {
                db.setTransactionSuccessful()
                return null
            }

            val attemptsLastDay = db.rawQuery(
                "SELECT COUNT(*) FROM cell_osm_attempts WHERE attempted_at >= ?",
                arrayOf((nowMillis - OPEN_CELL_OSM_DAILY_ATTEMPT_WINDOW_MILLIS).coerceAtLeast(0L).toString())
            ).use { if (it.moveToFirst()) it.getInt(0) else 0 }
            if (attemptsLastDay >= OPEN_CELL_OSM_MAX_ATTEMPTS_PER_DAY) {
                db.setTransactionSuccessful()
                return null
            }

            val id = db.rawQuery(
                "SELECT id FROM cell_osm_queue WHERE status = 'pending' AND next_attempt_at <= ? " +
                    "ORDER BY next_attempt_at, created_at, id LIMIT 1",
                arrayOf(nowMillis.toString())
            ).use { if (it.moveToFirst()) it.getLong(0) else null }

            if (id != null) {
                val attemptsBeforeClaim = readOpenStreetMapCellSiteQueueTask(db, id)?.attemptCount ?: 0
                val changed = db.update(
                    "cell_osm_queue",
                    ContentValues().apply {
                        put("status", "in_progress")
                        put("attempt_count", attemptsBeforeClaim + 1)
                        put("last_attempt_at", nowMillis)
                        put("updated_at", nowMillis)
                    },
                    "id = ? AND status = 'pending' AND next_attempt_at <= ?",
                    arrayOf(id.toString(), nowMillis.toString())
                )
                if (changed == 1) {
                    db.insertOrThrow(
                        "cell_osm_attempts",
                        null,
                        ContentValues().apply {
                            put("task_id", id)
                            put("attempted_at", nowMillis)
                            put("result_status", "started")
                        }
                    )
                    claimed = readOpenStreetMapCellSiteQueueTask(db, id)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return claimed
    }

    /**
     * Stores a parsed Overpass response and advances its durable queue state.
     * HTTP 429/406 and temporary server errors use exponential backoff; a no-result response is
     * negatively cached for a week. Invalid requests/responses are retained as failed diagnostics.
     */
    fun finishOpenStreetMapCellSiteLookup(
        taskId: Long,
        response: OpenStreetMapCellSiteResponse,
        httpStatus: Int?,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        require(taskId > 0L)
        require(nowMillis >= 0L)
        require(httpStatus == null || httpStatus in 100..599)
        val db = writableDatabase
        var finished = false
        db.beginTransaction()
        try {
            val task = db.rawQuery(
                "SELECT request_key, attempt_count, status FROM cell_osm_queue WHERE id = ?",
                arrayOf(taskId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) Triple(cursor.getString(0), cursor.getInt(1), cursor.getString(2))
                else null
            } ?: return false

            if (task.third != "in_progress") return false
            val requestKey = task.first
            val attempts = task.second.coerceAtLeast(1)
            val backoff = openCellOsmRetryDelayMillis(attempts)
            val (status, nextAttemptAt, completedAt) = when (response.status) {
                OpenStreetMapCellSiteLookupStatus.FOUND -> {
                    if (response.objects.isEmpty()) {
                        Triple("failed", nowMillis, nowMillis)
                    } else {
                        response.objects.forEach { osmObject ->
                            validateOpenStreetMapCellSiteObject(osmObject)
                            db.insertWithOnConflict(
                                "cell_osm_objects",
                                null,
                                openStreetMapCellSiteObjectValues(
                                    osmObject,
                                    checkedAtMillis = nowMillis,
                                    expiresAtMillis = nowMillis + OPEN_CELL_OSM_OBJECT_TTL_MILLIS,
                                    requestKey = requestKey
                                ),
                                SQLiteDatabase.CONFLICT_REPLACE
                            )
                        }
                        Triple("completed", nowMillis + OPEN_CELL_OSM_OBJECT_TTL_MILLIS, nowMillis)
                    }
                }
                OpenStreetMapCellSiteLookupStatus.NOT_FOUND ->
                    Triple("not_found", nowMillis + OPEN_CELL_OSM_NEGATIVE_TTL_MILLIS, nowMillis)
                OpenStreetMapCellSiteLookupStatus.RATE_LIMITED,
                OpenStreetMapCellSiteLookupStatus.TEMPORARY_ERROR ->
                    Triple("pending", nowMillis + maxOf(OPEN_CELL_OSM_MIN_RETRY_DELAY_MILLIS, backoff), null)
                OpenStreetMapCellSiteLookupStatus.INVALID_REQUEST,
                OpenStreetMapCellSiteLookupStatus.INVALID_RESPONSE ->
                    Triple("failed", nowMillis + OPEN_CELL_OSM_FAILED_RETRY_DELAY_MILLIS, nowMillis)
            }

            db.update(
                "cell_osm_queue",
                ContentValues().apply {
                    put("status", status)
                    put("updated_at", nowMillis)
                    put("next_attempt_at", nextAttemptAt)
                    if (completedAt == null) putNull("completed_at") else put("completed_at", completedAt)
                    if (httpStatus == null) putNull("last_http_status") else put("last_http_status", httpStatus)
                    put("last_message", response.message.take(300))
                },
                "id = ? AND status = 'in_progress'",
                arrayOf(taskId.toString())
            )
            val attemptResult = response.status.name.lowercase(Locale.ROOT)
            db.execSQL(
                "UPDATE cell_osm_attempts SET result_status = ? WHERE id = (" +
                    "SELECT id FROM cell_osm_attempts WHERE task_id = ? ORDER BY attempted_at DESC, id DESC LIMIT 1)",
                arrayOf<Any?>(attemptResult, taskId)
            )
            db.setTransactionSuccessful()
            finished = true
        } finally {
            db.endTransaction()
        }
        return finished
    }

    /** Returns unexpired OSM communication structures for the evidence-fusion adapter. */
    fun listCachedOpenStreetMapCellSiteObjects(
        nowMillis: Long = System.currentTimeMillis(),
        limit: Int = 2_000
    ): List<OpenStreetMapCellSiteObject> {
        require(nowMillis >= 0L)
        val result = ArrayList<OpenStreetMapCellSiteObject>()
        readableDatabase.rawQuery(
            "SELECT object_key, element_type, osm_id, latitude, longitude, coordinate_uncertainty_m, " +
                "man_made, tower_type, mobile_phone_capable, telecom, operator, name, height_m " +
                "FROM cell_osm_objects WHERE expires_at > ? " +
                "ORDER BY checked_at DESC, element_type, osm_id LIMIT ?",
            arrayOf(nowMillis.toString(), limit.coerceIn(1, 5_000).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val type = OpenStreetMapElementType.parse(cursor.getString(1)) ?: continue
                val capableIndex = cursor.getColumnIndexOrThrow("mobile_phone_capable")
                val heightIndex = cursor.getColumnIndexOrThrow("height_m")
                result += OpenStreetMapCellSiteObject(
                    elementType = type,
                    osmId = cursor.getLong(2),
                    latitude = cursor.getDouble(3),
                    longitude = cursor.getDouble(4),
                    coordinateUncertaintyMeters = cursor.getDouble(5),
                    manMade = cursor.getString(6),
                    towerType = cursor.getString(7),
                    mobilePhoneCapable = if (cursor.isNull(capableIndex)) null else cursor.getInt(capableIndex) != 0,
                    telecom = cursor.getString(9),
                    operator = cursor.getString(10),
                    name = cursor.getString(11),
                    heightMeters = if (cursor.isNull(heightIndex)) null else cursor.getDouble(heightIndex)
                )
            }
        }
        return result
    }

    fun listOpenStreetMapCellSiteQueue(limit: Int = 100): List<OpenStreetMapCellSiteQueueTask> {
        val result = ArrayList<OpenStreetMapCellSiteQueueTask>()
        readableDatabase.rawQuery(
            "SELECT id, request_key, site_stable_key, latitude, longitude, radius_m, status, attempt_count, " +
                "created_at, next_attempt_at, last_attempt_at, last_http_status, last_message " +
                "FROM cell_osm_queue ORDER BY created_at DESC, id DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 1_000).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) result += cursor.toOpenStreetMapCellSiteQueueTask()
        }
        return result
    }

    /** Removes the locally cached OSM objects and pending lookup metadata. */
    fun clearOpenStreetMapCellSiteData(): Int {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val objectCount = db.delete("cell_osm_objects", null, null)
            db.delete("cell_osm_queue", null, null)
            db.setTransactionSuccessful()
            objectCount
        } finally {
            db.endTransaction()
        }
    }

    private fun readOpenStreetMapCellSiteQueueTask(
        db: SQLiteDatabase,
        id: Long
    ): OpenStreetMapCellSiteQueueTask? = db.rawQuery(
        "SELECT id, request_key, site_stable_key, latitude, longitude, radius_m, status, attempt_count, " +
            "created_at, next_attempt_at, last_attempt_at, last_http_status, last_message " +
            "FROM cell_osm_queue WHERE id = ?",
        arrayOf(id.toString())
    ).use { if (it.moveToFirst()) it.toOpenStreetMapCellSiteQueueTask() else null }

    private fun Cursor.toOpenStreetMapCellSiteQueueTask() = OpenStreetMapCellSiteQueueTask(
        id = getLong(0),
        requestKey = getString(1),
        siteStableKey = getString(2),
        latitude = getDouble(3),
        longitude = getDouble(4),
        radiusMeters = getInt(5),
        status = getString(6),
        attemptCount = getInt(7),
        createdAtMillis = getLong(8),
        nextAttemptAtMillis = getLong(9),
        lastAttemptAtMillis = if (isNull(10)) null else getLong(10),
        lastHttpStatus = if (isNull(11)) null else getInt(11),
        lastMessage = getString(12).orEmpty()
    )

    private fun openStreetMapCellSiteObjectValues(
        osmObject: OpenStreetMapCellSiteObject,
        checkedAtMillis: Long,
        expiresAtMillis: Long,
        requestKey: String
    ) = ContentValues().apply {
        put("object_key", osmObject.stableKey)
        put("element_type", osmObject.elementType.name.lowercase(Locale.ROOT))
        put("osm_id", osmObject.osmId)
        put("latitude", osmObject.latitude)
        put("longitude", osmObject.longitude)
        put("coordinate_uncertainty_m", osmObject.coordinateUncertaintyMeters)
        put("man_made", osmObject.manMade)
        put("tower_type", osmObject.towerType)
        if (osmObject.mobilePhoneCapable == null) putNull("mobile_phone_capable")
        else put("mobile_phone_capable", if (osmObject.mobilePhoneCapable) 1 else 0)
        put("telecom", osmObject.telecom)
        put("operator", osmObject.operator)
        put("name", osmObject.name)
        if (osmObject.heightMeters == null) putNull("height_m") else put("height_m", osmObject.heightMeters)
        put("checked_at", checkedAtMillis)
        put("expires_at", expiresAtMillis)
        put("last_request_key", requestKey)
    }

    private fun validateOpenStreetMapCellSiteObject(osmObject: OpenStreetMapCellSiteObject) {
        val expectedKey = "osm:${osmObject.elementType.name.lowercase(Locale.ROOT)}:${osmObject.osmId}"
        require(osmObject.osmId > 0L && osmObject.stableKey == expectedKey)
        require(osmObject.latitude.isFinite() && osmObject.latitude in -90.0..90.0)
        require(osmObject.longitude.isFinite() && osmObject.longitude in -180.0..180.0)
        require(osmObject.coordinateUncertaintyMeters.isFinite() && osmObject.coordinateUncertaintyMeters > 0.0)
        require(osmObject.heightMeters == null ||
            (osmObject.heightMeters.isFinite() && osmObject.heightMeters in 0.1..1_000.0))
    }

    private fun openCellOsmRetryDelayMillis(attemptCount: Int): Long {
        val shift = (attemptCount - 1).coerceIn(0, 10)
        return minOf(
            OPEN_CELL_OSM_MAX_RETRY_DELAY_MILLIS,
            OPEN_CELL_OSM_BASE_RETRY_DELAY_MILLIS * (1L shl shift)
        )
    }

    /** Returns saved physical sites with their exact member identities. */
    fun listCellSites(limit: Int = 2_000): List<CellSiteRecord> {
        val boundedLimit = limit.coerceIn(1, 5_000)
        val records = LinkedHashMap<Long, CellSiteRecord>(boundedLimit)
        val members = LinkedHashMap<Long, MutableList<CellIdentity>>(boundedLimit)
        readableDatabase.rawQuery(
            """
            SELECT s.id, s.stable_key, s.latitude, s.longitude, s.uncertainty_m,
                   s.confidence, s.locked_by_user, s.algorithm_version,
                   s.calculated_at, s.batch_id,
                   l.rat, l.mcc, l.mnc, l.mnc_length_known, l.area_code, l.cell_id
            FROM cell_sites s
            LEFT JOIN cell_site_links l ON l.site_id = s.id
            WHERE s.id IN (
                SELECT id FROM cell_sites ORDER BY calculated_at DESC, id DESC LIMIT ?
            )
            ORDER BY s.calculated_at DESC, s.id DESC, l.identity_key
            """.trimIndent(),
            arrayOf(boundedLimit.toString())
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow("id")
            val stableKeyIndex = cursor.getColumnIndexOrThrow("stable_key")
            val latitudeIndex = cursor.getColumnIndexOrThrow("latitude")
            val longitudeIndex = cursor.getColumnIndexOrThrow("longitude")
            val uncertaintyIndex = cursor.getColumnIndexOrThrow("uncertainty_m")
            val confidenceIndex = cursor.getColumnIndexOrThrow("confidence")
            val lockedIndex = cursor.getColumnIndexOrThrow("locked_by_user")
            val algorithmVersionIndex = cursor.getColumnIndexOrThrow("algorithm_version")
            val calculatedAtIndex = cursor.getColumnIndexOrThrow("calculated_at")
            val batchIdIndex = cursor.getColumnIndexOrThrow("batch_id")
            val ratIndex = cursor.getColumnIndexOrThrow("rat")
            val mccIndex = cursor.getColumnIndexOrThrow("mcc")
            val mncIndex = cursor.getColumnIndexOrThrow("mnc")
            val areaIndex = cursor.getColumnIndexOrThrow("area_code")
            val cellIdIndex = cursor.getColumnIndexOrThrow("cell_id")
            val mncLengthKnownIndex = cursor.getColumnIndexOrThrow("mnc_length_known")
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idIndex)
                if (id !in records) {
                    records[id] = CellSiteRecord(
                        id = id,
                        stableKey = cursor.getString(stableKeyIndex),
                        latitude = cursor.getDouble(latitudeIndex),
                        longitude = cursor.getDouble(longitudeIndex),
                        uncertaintyMeters = cursor.getDouble(uncertaintyIndex),
                        confidenceScore = cursor.getDouble(confidenceIndex),
                        lockedByUser = cursor.getInt(lockedIndex) != 0,
                        algorithmVersion = cursor.getString(algorithmVersionIndex),
                        calculatedAtMillis = cursor.getLong(calculatedAtIndex),
                        batchId = cursor.getString(batchIdIndex),
                        members = emptyList()
                    )
                    members[id] = ArrayList()
                }
                if (!cursor.isNull(ratIndex)) {
                    val technology = CellTechnology.fromToken(cursor.getString(ratIndex)) ?: continue
                    members.getValue(id).add(
                        CellIdentity(
                            technology = technology,
                            mcc = cursor.getString(mccIndex),
                            mnc = cursor.getString(mncIndex),
                            areaCode = cursor.getLong(areaIndex),
                            cellId = cursor.getLong(cellIdIndex),
                            mncLengthKnown = cursor.getInt(mncLengthKnownIndex) != 0
                        )
                    )
                }
            }
        }
        return records.values.map { record ->
            record.copy(members = members[record.id].orEmpty())
        }
    }

    /**
     * Resolves currently observed, exact cell identities against the locally calculated tower
     * catalogue. Unknown MNC width is deliberately excluded: a numeric MNC match alone can
     * alias a different operator identity when leading zeroes were lost by legacy imports.
     */
    fun findCellSitesForIdentities(identities: List<CellIdentity>): Map<String, CellSiteRecord> {
        val requested = identities.asSequence()
            .filter { it.mncLengthKnown }
            .distinctBy { it.stableKey }
            .take(64)
            .toList()
        if (requested.isEmpty()) return emptyMap()

        val result = LinkedHashMap<String, CellSiteRecord>()
        val placeholders = requested.joinToString(",") { "?" }
        val arguments = requested.map { it.stableKey }.toTypedArray()
        readableDatabase.rawQuery(
            """
            SELECT l.identity_key, s.id, s.stable_key, s.latitude, s.longitude,
                   s.uncertainty_m, s.confidence, s.locked_by_user, s.algorithm_version,
                   s.calculated_at, s.batch_id, l.rat, l.mcc, l.mnc, l.area_code, l.cell_id
            FROM cell_site_links l
            INNER JOIN cell_sites s ON s.id = l.site_id
            WHERE l.identity_key IN ($placeholders)
            ORDER BY s.locked_by_user DESC, s.confidence DESC, s.calculated_at DESC, s.id
            """.trimIndent(),
            arguments
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val identityKey = cursor.getString(0)
                if (identityKey in result) continue
                val technology = CellTechnology.fromToken(cursor.getString(11)) ?: continue
                val identity = runCatching {
                    CellIdentity(
                        technology = technology,
                        mcc = cursor.getString(12),
                        mnc = cursor.getString(13),
                        areaCode = cursor.getLong(14),
                        cellId = cursor.getLong(15),
                        mncLengthKnown = true
                    )
                }.getOrNull() ?: continue
                if (identity.stableKey != identityKey) continue
                result[identityKey] = CellSiteRecord(
                    id = cursor.getLong(1),
                    stableKey = cursor.getString(2),
                    latitude = cursor.getDouble(3),
                    longitude = cursor.getDouble(4),
                    uncertaintyMeters = cursor.getDouble(5),
                    confidenceScore = cursor.getDouble(6),
                    lockedByUser = cursor.getInt(7) != 0,
                    algorithmVersion = cursor.getString(8),
                    calculatedAtMillis = cursor.getLong(9),
                    batchId = cursor.getString(10),
                    members = listOf(identity)
                )
            }
        }
        return result
    }

    fun listCellSiteBatches(limit: Int = 50): List<CellSiteBatchRecord> {
        val result = ArrayList<CellSiteBatchRecord>()
        readableDatabase.rawQuery(
            "SELECT batch_id, calculated_at, algorithm_version, candidate_site_count, " +
                "inserted_count, updated_count, removed_count " +
                "FROM cell_site_batches ORDER BY calculated_at DESC, id DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 500).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) result += CellSiteBatchRecord(
                batchId = cursor.getString(0),
                calculatedAtMillis = cursor.getLong(1),
                algorithmVersion = cursor.getString(2),
                candidateSiteCount = cursor.getInt(3),
                insertedCount = cursor.getInt(4),
                updatedCount = cursor.getInt(5),
                removedCount = cursor.getInt(6)
            )
        }
        return result
    }

    /** Manual edits are durable anchors that automatic recalculation cannot move. */
    fun lockCellSiteCoordinate(
        siteId: Long,
        latitude: Double,
        longitude: Double,
        uncertaintyMeters: Double,
        updatedAtMillis: Long = System.currentTimeMillis()
    ): Boolean {
        require(siteId > 0L)
        require(latitude.isFinite() && latitude in -90.0..90.0)
        require(longitude.isFinite() && longitude in -180.0..180.0)
        require(uncertaintyMeters.isFinite() && uncertaintyMeters > 0.0)
        require(updatedAtMillis >= 0L)
        return writableDatabase.update(
            "cell_sites",
            ContentValues().apply {
                put("latitude", latitude)
                put("longitude", longitude)
                put("uncertainty_m", uncertaintyMeters)
                put("confidence", 1.0)
                put("locked_by_user", 1)
                put("algorithm_version", "user-locked")
                put("calculated_at", updatedAtMillis)
                put("batch_id", "user-edit:$updatedAtMillis")
            },
            "id = ?",
            arrayOf(siteId.toString())
        ) > 0
    }

    fun unlockCellSiteCoordinate(
        siteId: Long,
        updatedAtMillis: Long = System.currentTimeMillis()
    ): Boolean {
        require(siteId > 0L)
        require(updatedAtMillis >= 0L)
        return writableDatabase.update(
            "cell_sites",
            ContentValues().apply {
                put("locked_by_user", 0)
                put("algorithm_version", "cell-site-grouping-1")
                put("calculated_at", updatedAtMillis)
                put("batch_id", "user-unlock:$updatedAtMillis")
            },
            "id = ? AND locked_by_user = 1",
            arrayOf(siteId.toString())
        ) > 0
    }

    /** Fetch geolocated points only; unlocated rows cannot consume the map marker limit. */
    fun listMapPoints(limit: Int = RadioMapPointLimitPolicy.DEFAULT_LIMIT): List<RadioPointRecord> {
        val memorySnapshot = RadioDatabaseMemoryController.sample(appContext)
        val safeLimit = RadioMapPointLimitPolicy.adaptiveLimit(
            limit, memorySnapshot.recommendedBatchSize
        )
        val db = readableDatabase
        val counts = LinkedHashMap<String, Int>()
        db.rawQuery(
            "SELECT radio_type, COUNT(*) FROM radio_points WHERE latitude IS NOT NULL AND longitude IS NOT NULL " +
                "AND latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180 GROUP BY radio_type",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) counts[cursor.getString(0)] = cursor.getInt(1)
        }

        // Reserve a fair share for Wi-Fi, cells and BLE before applying the global map cap.
        // Without this, a large burst of recent BLE sightings could hide all older Wi-Fi/cell
        // points even though the map renderer already supports clustering for every type.
        val perTypeLimits = RadioMapPointLimitPolicy.allocatePerTypeLimits(counts, safeLimit)
        val result = ArrayList<RadioPointRecord>(safeLimit)
        for ((type, typeLimit) in perTypeLimits) {
            db.rawQuery(
                "SELECT * FROM radio_points WHERE radio_type = ? AND latitude IS NOT NULL AND longitude IS NOT NULL " +
                    "AND latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180 " +
                    "ORDER BY last_seen DESC, id DESC LIMIT ?",
                arrayOf(type, typeLimit.toString())
            ).use { cursor ->
                while (cursor.moveToNext()) result.add(cursor.toRadioPoint())
            }
        }
        result.sortWith(compareByDescending<RadioPointRecord> { it.lastSeen }.thenByDescending { it.id })
        return result
    }

    /** Count rows with usable coordinates, which are the only records eligible for map markers. */
    fun mapPointCount(): Int = readableDatabase.rawQuery(
        "SELECT COUNT(*) FROM radio_points WHERE latitude IS NOT NULL AND longitude IS NOT NULL " +
            "AND latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180",
        null
    ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

    /** Local search across SSID, BSSID/MAC, labels and notes. */
    internal fun searchPoints(
        query: String,
        limit: Int = 500,
        sort: RadioPointSort = RadioPointSort(),
        minimumSightings: Int = 1
    ): List<RadioPointRecord> {
        val term = query.trim()
        if (term.isBlank()) {
            return listPoints(limit.coerceIn(1, 5_000), sort, minimumSightings)
        }
        val pattern = "%" + term.take(120) + "%"
        val result = ArrayList<RadioPointRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM radio_points WHERE " +
                "(label LIKE ? OR ssid LIKE ? OR identifier LIKE ? OR notes LIKE ?) " +
                "AND sightings >= ? ORDER BY " + sort.orderBySql + " LIMIT ?",
            arrayOf(
                pattern, pattern, pattern, pattern,
                minimumSightings.coerceAtLeast(1).toString(),
                limit.coerceIn(1, 5_000).toString()
            )
        ).use { cursor -> while (cursor.moveToNext()) result.add(cursor.toRadioPoint()) }
        return result
    }

    fun pointCount(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM radio_points", null)
        .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun pointCountsByType(): Map<String, Int> = buildMap {
        readableDatabase.rawQuery(
            "SELECT LOWER(radio_type), COUNT(*) FROM radio_points GROUP BY LOWER(radio_type)",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) put(cursor.getString(0), cursor.getInt(1))
        }
    }

    fun observationCount(): Int = countObservations(readableDatabase)

    fun observationRetentionLimit(): Int {
        val stored = appContext.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
            .getInt(ClearGpsPreferences.KEY_RADIO_OBSERVATION_LIMIT, RadioDatabaseRetentionPolicy.DEFAULT_LIMIT)
        return RadioDatabaseRetentionPolicy.normalizeLimit(stored)
    }

    /** Saves the selected cap and immediately removes the oldest detailed rows if necessary. */
    fun setObservationRetentionLimit(requestedLimit: Int): Int {
        val limit = RadioDatabaseRetentionPolicy.normalizeLimit(requestedLimit)
        appContext.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
            .edit().putInt(ClearGpsPreferences.KEY_RADIO_OBSERVATION_LIMIT, limit).apply()
        // Unlimited mode preserves all rows already stored; it cannot restore rows deleted earlier.
        return if (RadioDatabaseRetentionPolicy.isUnlimited(limit)) 0 else pruneToObservationLimit(limit)
    }

    private fun pruneToObservationLimit(limit: Int): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            val removed = pruneObservations(db, limit)
            db.setTransactionSuccessful()
            return removed
        } finally {
            db.endTransaction()
        }
    }

    private fun pruneObservations(db: SQLiteDatabase, requestedLimit: Int): Int {
        if (RadioDatabaseRetentionPolicy.isUnlimited(requestedLimit)) return 0
        val limit = RadioDatabaseRetentionPolicy.normalizeLimit(requestedLimit)
        val before = countObservations(db)
        if (RadioDatabaseRetentionPolicy.recordsToDelete(before, limit) == 0) return 0
        // The interpolated number is safe because normalizeLimit accepts only fixed choices.
        db.execSQL(
            "DELETE FROM radio_observations WHERE id NOT IN " +
                "(SELECT id FROM radio_observations ORDER BY observed_at DESC, id DESC LIMIT $limit)"
        )
        return (before - countObservations(db)).coerceAtLeast(0)
    }

    private fun prunePassiveObservations(db: SQLiteDatabase) {
        // The passive-capture sub-cap is disabled together with the global history cap.
        if (RadioDatabaseRetentionPolicy.isUnlimited(observationRetentionLimit())) return
        db.execSQL(
            "DELETE FROM radio_observations WHERE source_id IN " +
                "(SELECT id FROM radio_sources WHERE fingerprint LIKE 'clear-gps-passive-v1:%') " +
                "AND id NOT IN (SELECT o.id FROM radio_observations o " +
                "JOIN radio_sources s ON s.id = o.source_id " +
                "WHERE s.fingerprint LIKE 'clear-gps-passive-v1:%' " +
                "ORDER BY o.observed_at DESC, o.id DESC LIMIT $PASSIVE_OBSERVATION_HARD_LIMIT)"
        )
    }

    private fun countObservations(db: SQLiteDatabase): Int =
        db.rawQuery("SELECT COUNT(*) FROM radio_observations", null)
            .use { if (it.moveToFirst()) it.getInt(0) else 0 }

    fun listHistory(limit: Int = 200): List<RadioScanHistoryItem> {
        val result = ArrayList<RadioScanHistoryItem>()
        readableDatabase.rawQuery("SELECT * FROM scan_history ORDER BY scanned_at DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 500).toString())).use { cursor ->
            while (cursor.moveToNext()) result.add(cursor.toHistory())
        }
        return result
    }

    fun updatePoint(
        id: Long, label: String, ssid: String, notes: String,
        latitude: Double?, longitude: Double?, accuracy: Double?
    ): Boolean {
        if ((latitude == null) != (longitude == null)) return false
        if (latitude != null && (!latitude.isFinite() || latitude !in -90.0..90.0 ||
                longitude == null || !longitude.isFinite() || longitude !in -180.0..180.0)) return false
        if (accuracy != null && (!accuracy.isFinite() || accuracy !in 1.0..100_000.0)) return false
        val values = ContentValues().apply {
            put("label", label.trim().take(100)); put("ssid", ssid.trim().take(100))
            put("notes", notes.trim().take(1_000))
            if (latitude == null || longitude == null) {
                putNull("latitude"); putNull("longitude"); putNull("accuracy")
                put("position_source", "unlocated"); putNull("source_id"); putNull("position_observed_at")
            } else {
                put("latitude", latitude); put("longitude", longitude)
                put("accuracy", (accuracy ?: DEFAULT_IMPORTED_ACCURACY_METERS).coerceIn(1.0, 100_000.0))
                put("position_source", "manual-edit"); putNull("source_id"); putNull("position_observed_at")
            }
        }
        val db = writableDatabase
        clearAllRadioDeletionUndo(db)
        return db.update("radio_points", values, "id = ?", arrayOf(id.toString())) > 0
    }

    fun deletePoint(id: Long): Boolean {
        val db = writableDatabase
        clearAllRadioDeletionUndo(db)
        val deleted = db.delete("radio_points", "id = ?", arrayOf(id.toString())) > 0
        if (deleted) {
            // A manual network needs at least two members to remain meaningful.
            db.execSQL(
                "DELETE FROM wifi_network_groups WHERE id NOT IN (" +
                    "SELECT DISTINCT group_id FROM wifi_network_group_members) OR id IN (" +
                    "SELECT group_id FROM wifi_network_group_members GROUP BY group_id HAVING COUNT(*) < 2)"
            )
        }
        return deleted
    }

    /** Deletes multiple radio points atomically and prunes empty Wi-Fi groups once. */
    fun deletePoints(pointIds: Collection<Long>): Int {
        val ids = pointIds.filter { it > 0L }.distinct()
        if (ids.isEmpty()) return 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            var deleted = 0
            ids.chunked(900).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                deleted += db.delete("radio_points", "id IN ($placeholders)", chunk.map(Long::toString).toTypedArray())
            }
            if (deleted > 0) db.execSQL(
                "DELETE FROM wifi_network_groups WHERE id NOT IN (" +
                    "SELECT DISTINCT group_id FROM wifi_network_group_members) OR id IN (" +
                    "SELECT group_id FROM wifi_network_group_members GROUP BY group_id HAVING COUNT(*) < 2)"
            )
            db.setTransactionSuccessful()
            return deleted
        } finally {
            db.endTransaction()
        }
    }

    fun groupWifiPoints(pointIds: List<Long>): Long? {
        val ids = pointIds.filter { it > 0L }.distinct().take(64)
        if (ids.size < 2) return null
        val db = writableDatabase
        db.beginTransaction()
        try {
            val placeholders = ids.joinToString(",") { "?" }
            val wifiCount = db.rawQuery(
                "SELECT COUNT(*) FROM radio_points WHERE radio_type = 'wifi' AND id IN ($placeholders)",
                ids.map(Long::toString).toTypedArray()
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            if (wifiCount != ids.size) return null

            val existingGroupIds = LinkedHashSet<Long>()
            ids.forEach { pointId ->
                db.rawQuery(
                    "SELECT group_id FROM wifi_network_group_members WHERE point_id = ?",
                    arrayOf(pointId.toString())
                ).use { cursor -> while (cursor.moveToNext()) existingGroupIds.add(cursor.getLong(0)) }
            }

            val groupId = existingGroupIds.minOrNull() ?: run {
                val first = findPoint(ids.first()) ?: return null
                val label = first.ssid.ifBlank { first.label }.ifBlank { "Wi-Fi сеть" }.take(100)
                db.insertOrThrow(
                    "wifi_network_groups",
                    null,
                    ContentValues().apply {
                        put("label", label)
                        put("created_at", System.currentTimeMillis())
                    }
                )
            }

            // Joining two existing groups is an explicit user action, so merge their membership.
            existingGroupIds.filter { it != groupId }.forEach { oldGroupId ->
                db.update(
                    "wifi_network_group_members",
                    ContentValues().apply { put("group_id", groupId) },
                    "group_id = ?",
                    arrayOf(oldGroupId.toString())
                )
                db.delete("wifi_network_groups", "id = ?", arrayOf(oldGroupId.toString()))
            }

            ids.forEach { pointId ->
                db.insertWithOnConflict(
                    "wifi_network_group_members",
                    null,
                    ContentValues().apply {
                        put("point_id", pointId)
                        put("group_id", groupId)
                        put("added_at", System.currentTimeMillis())
                    },
                    SQLiteDatabase.CONFLICT_IGNORE
                )
            }
            db.setTransactionSuccessful()
            return groupId
        } finally {
            db.endTransaction()
        }
    }

    fun findWifiNetworkGroup(pointId: Long): WifiNetworkGroupRecord? {
        val db = readableDatabase
        val group = db.rawQuery(
            "SELECT g.id, g.label, g.created_at FROM wifi_network_groups g " +
                "INNER JOIN wifi_network_group_members m ON m.group_id = g.id WHERE m.point_id = ? LIMIT 1",
            arrayOf(pointId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) Triple(cursor.getLong(0), cursor.getString(1).orEmpty(), cursor.getLong(2))
            else null
        } ?: return null

        val memberIds = ArrayList<Long>()
        db.rawQuery(
            "SELECT point_id FROM wifi_network_group_members WHERE group_id = ? ORDER BY added_at, point_id",
            arrayOf(group.first.toString())
        ).use { cursor -> while (cursor.moveToNext()) memberIds.add(cursor.getLong(0)) }
        val members = memberIds.mapNotNull(::findPoint)
        return WifiNetworkGroupRecord(group.first, group.second, group.third, members)
    }

    fun removeWifiPointFromNetworkGroup(pointId: Long): Boolean {
        val db = writableDatabase
        val groupId = db.rawQuery(
            "SELECT group_id FROM wifi_network_group_members WHERE point_id = ? LIMIT 1",
            arrayOf(pointId.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null } ?: return false
        val removed = db.delete("wifi_network_group_members", "point_id = ?", arrayOf(pointId.toString())) > 0
        if (removed) {
            val memberCount = db.rawQuery(
                "SELECT COUNT(*) FROM wifi_network_group_members WHERE group_id = ?",
                arrayOf(groupId.toString())
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
            if (memberCount < 2) db.delete("wifi_network_groups", "id = ?", arrayOf(groupId.toString()))
        }
        return removed
    }

    fun clearAll() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            db.delete("radio_observations", null, null)
            db.delete("radio_points", null, null)
            db.delete("wifi_network_groups", null, null)
            db.delete("scan_history", null, null)
            db.delete("radio_sources", "kind <> 'local'", null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }


    /**
     * Exports native NeoStumbler CSV files in a ZIP archive.
     * Every historical observation is written; legacy points without history get one representative row.
     */
    fun exportNeoStumblerZip(output: OutputStream) {
        val db = readableDatabase
        val zip = java.util.zip.ZipOutputStream(output)
        fun timestamp(millis: Long) = Instant.ofEpochMilli(millis).toString()
        fun coordinate(value: Double?) = value?.takeIf { it.isFinite() }?.toString().orEmpty()

        fun writeFile(
            fileName: String,
            radioType: String,
            header: List<String>,
            rowFor: (String, String, Long, Double?, Double?, Double?, Int, Int) -> List<String>?
        ) {
            zip.putNextEntry(java.util.zip.ZipEntry(fileName))
            val writer = java.io.OutputStreamWriter(zip, Charsets.UTF_8)
            writer.write(header.joinToString(","))
            writer.write("\n")
            fun writeRecord(
                identifier: String, label: String, ssid: String, observedAt: Long,
                latitude: Double?, longitude: Double?, accuracy: Double?, rssi: Int, frequency: Int
            ) {
                val located = latitude != null && longitude != null &&
                    latitude.isFinite() && longitude.isFinite() &&
                    latitude in -90.0..90.0 && longitude in -180.0..180.0
                val values = rowFor(
                    identifier, if (ssid.isNotBlank()) ssid else label, observedAt,
                    if (located) latitude else null, if (located) longitude else null,
                    if (located) accuracy else null, rssi, frequency
                ) ?: return
                writer.write(values.joinToString(",") { csvEscape(it) })
                writer.write("\n")
            }
            db.rawQuery(
                "SELECT o.identifier, COALESCE(p.label, '') AS label, COALESCE(p.ssid, '') AS ssid, " +
                    "o.observed_at, o.latitude, o.longitude, o.accuracy, o.rssi, o.frequency " +
                    "FROM radio_observations o LEFT JOIN radio_points p " +
                    "ON LOWER(p.radio_type) = LOWER(o.radio_type) AND LOWER(p.identifier) = LOWER(o.identifier) " +
                    "WHERE o.radio_type = ? ORDER BY o.observed_at ASC, o.id ASC",
                arrayOf(radioType)
            ).use { cursor ->
                while (cursor.moveToNext()) writeRecord(
                    cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("label")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty(),
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    cursor.doubleOrNull("latitude"), cursor.doubleOrNull("longitude"),
                    cursor.doubleOrNull("accuracy"), cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("frequency"))
                )
            }
            db.rawQuery(
                "SELECT p.identifier, p.label, p.ssid, p.first_seen AS observed_at, " +
                    "p.latitude, p.longitude, p.accuracy, p.last_rssi AS rssi, p.frequency " +
                    "FROM radio_points p WHERE p.radio_type = ? AND NOT EXISTS (" +
                    "SELECT 1 FROM radio_observations o WHERE LOWER(o.radio_type) = LOWER(p.radio_type) " +
                    "AND LOWER(o.identifier) = LOWER(p.identifier)) ORDER BY p.first_seen ASC, p.id ASC",
                arrayOf(radioType)
            ).use { cursor ->
                while (cursor.moveToNext()) writeRecord(
                    cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("label")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty(),
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    cursor.doubleOrNull("latitude"), cursor.doubleOrNull("longitude"),
                    cursor.doubleOrNull("accuracy"), cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("frequency"))
                )
            }
            writer.flush()
            zip.closeEntry()
        }

        writeFile("wifis.csv", "wifi", listOf(
            "timestamp", "latitude", "longitude", "locationAccuracy", "macAddress",
            "frequency", "signalStrength", "ssid", "wifiScanAge"
        )) { identifier, name, observedAt, lat, lon, accuracy, rssi, frequency ->
            val mac = canonicalIdentifier(identifier)
            if (!mac.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$"))) return@writeFile null
            listOf(timestamp(observedAt), coordinate(lat), coordinate(lon), accuracy?.toString().orEmpty(),
                mac, frequency.toString(), rssi.toString(), name, "0")
        }
        writeFile("cells.csv", "cell", listOf(
            "timestamp", "latitude", "longitude", "locationAccuracy", "cellId", "radioType",
            "mcc", "mnc", "lac", "psc", "signalStrength", "asu", "arfcn", "cellScanAge"
        )) { identifier, _, observedAt, lat, lon, accuracy, rssi, _ ->
            val identity = parseCanonicalCellIdentity(identifier) ?: return@writeFile null
            listOf(timestamp(observedAt), coordinate(lat), coordinate(lon), accuracy?.toString().orEmpty(),
                identity.cellId.toString(), identity.rat, identity.plmn.substring(0, 3),
                identity.plmn.substring(3), identity.area.toString(), "", rssi.toString(), "", "", "0")
        }
        writeFile("beacons.csv", "ble", listOf(
            "timestamp", "latitude", "longitude", "locationAccuracy", "macAddress", "beaconType",
            "id1", "id2", "id3", "bluetoothScanAge", "signalStrength"
        )) { identifier, _, observedAt, lat, lon, accuracy, rssi, _ ->
            val mac = canonicalIdentifier(identifier)
            if (!mac.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$"))) return@writeFile null
            listOf(timestamp(observedAt), coordinate(lat), coordinate(lon), accuracy?.toString().orEmpty(),
                mac, "unknown", "", "", "", "0", rssi.toString())
        }
        zip.finish()
        zip.flush()
    }

    fun exportWigleCsv(sourceId: Long? = null, dayKey: String? = null, radioType: String? = null): String {
        require(dayKey == null || sourceId != null) { "Для экспорта по дню нужно выбрать источник." }
        require(dayKey == null || isValidSourceDayKey(dayKey)) { "Неверная дата источника." }
        require(radioType == null || (sourceId != null && dayKey != null && radioType in VALID_TYPES)) {
            "Для экспорта отдельной записи нужны источник, дата и тип радиосигнала."
        }
        val observationClauses = ArrayList<String>()
        val filterArgs = ArrayList<String>()
        if (sourceId != null) { observationClauses.add("o.source_id = ?"); filterArgs.add(sourceId.toString()) }
        if (dayKey != null) {
            observationClauses.add("strftime('%Y-%m-%d', o.observed_at / 1000, 'unixepoch', 'localtime') = ?")
            filterArgs.add(dayKey)
        }
        if (radioType != null) {
            observationClauses.add("o.radio_type = ?")
            filterArgs.add(radioType)
        }
        val observationWhere = if (observationClauses.isEmpty()) "" else "WHERE " + observationClauses.joinToString(" AND ") + " "
        val pointClauses = ArrayList<String>()
        if (sourceId != null) pointClauses.add("p.source_id = ?")
        if (dayKey != null) pointClauses.add("strftime('%Y-%m-%d', p.position_observed_at / 1000, 'unixepoch', 'localtime') = ?")
        if (radioType != null) pointClauses.add("p.radio_type = ?")
        val pointFilters = if (pointClauses.isEmpty()) "" else " AND " + pointClauses.joinToString(" AND ")
        val args = filterArgs.toTypedArray()
        val db = readableDatabase
        val out = StringBuilder()
        out.append("WigleWifi-1.6,appRelease=Clear GPS 0.4,model=Android,device=Clear GPS,brand=Android\n")
        out.append("MAC,SSID,AuthMode,FirstSeen,Channel,Frequency,RSSI,CurrentLatitude,CurrentLongitude,AltitudeMeters,AccuracyMeters,RCOIs,MfgrId,Type\n")

        fun appendRow(
            type: String, identifier: String, ssid: String, time: Long, frequency: Int,
            rssi: Int, latitude: Double?, longitude: Double?, accuracy: Double?
        ) {
            val wigleType = when (type) {
                "ble" -> "BTLE"
                "cell" -> "BTS"
                else -> "WIFI"
            }
            val values = listOf(
                identifier, ssid, "", UTC_FORMAT.format(Date(time)),
                frequencyToChannel(frequency).toString(), frequency.toString(), rssi.toString(),
                latitude?.toString().orEmpty(), longitude?.toString().orEmpty(), "",
                accuracy?.toString().orEmpty(), "", "", wigleType
            )
            out.append(values.joinToString(",") { csvEscape(it) }).append('\n')
        }

        // WiGLE CSV is an observation interchange format: preserve every sighting.
        db.rawQuery(
            "SELECT o.radio_type, o.identifier, COALESCE(NULLIF(p.ssid, ''), p.label, '') AS ssid, " +
                "o.observed_at, o.frequency, o.rssi, o.latitude, o.longitude, o.accuracy " +
                "FROM radio_observations o LEFT JOIN radio_points p " +
                "ON LOWER(p.radio_type) = LOWER(o.radio_type) AND LOWER(p.identifier) = LOWER(o.identifier) " +
                observationWhere + "ORDER BY o.observed_at ASC, o.id ASC",
            args
        ).use { cursor ->
            while (cursor.moveToNext()) {
                appendRow(
                    cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty(),
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                    cursor.doubleOrNull("latitude"), cursor.doubleOrNull("longitude"), cursor.doubleOrNull("accuracy")
                )
            }
        }

        // Legacy/manual records without detailed history still get one representative row.
        db.rawQuery(
            "SELECT p.radio_type, p.identifier, COALESCE(NULLIF(p.ssid, ''), p.label, '') AS ssid, " +
                "p.first_seen AS observed_at, p.frequency, p.last_rssi AS rssi, p.latitude, p.longitude, p.accuracy " +
                "FROM radio_points p WHERE NOT EXISTS (" +
                "SELECT 1 FROM radio_observations o WHERE LOWER(o.radio_type) = LOWER(p.radio_type) " +
                "AND LOWER(o.identifier) = LOWER(p.identifier)) " +
                pointFilters + " ORDER BY p.first_seen ASC, p.id ASC",
            args
        ).use { cursor ->
            while (cursor.moveToNext()) {
                appendRow(
                    cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty(),
                    cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty(),
                    cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("frequency")),
                    cursor.getInt(cursor.getColumnIndexOrThrow("rssi")),
                    cursor.doubleOrNull("latitude"), cursor.doubleOrNull("longitude"), cursor.doubleOrNull("accuracy")
                )
            }
        }
        return out.toString()
    }

    fun importWigleCsv(input: InputStream): RadioImportResult {
        val raw = input.use { readBounded(it, MAX_IMPORT_BYTES) }
        val decoded = if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(raw)).use { readBounded(it, MAX_IMPORT_BYTES) }
        } else raw
        val rows = parseCsv(String(decoded, Charsets.UTF_8).removePrefix("\uFEFF"))
        val headerIndex = rows.indexOfFirst { row ->
            val header = row.map { it.trim().removePrefix("\uFEFF").uppercase(Locale.ROOT) }
            "MAC" in header && "CURRENTLATITUDE" in header && "CURRENTLONGITUDE" in header
        }
        if (headerIndex < 0) throw IllegalArgumentException(
            "Не найден формат WiGLE CSV: нужны столбцы MAC, CurrentLatitude и CurrentLongitude."
        )
        val headers = rows[headerIndex].mapIndexed { i, value ->
            value.trim().removePrefix("\uFEFF").uppercase(Locale.ROOT) to i
        }.toMap()
        fun field(row: List<String>, key: String) =
            headers[key]?.let { row.getOrNull(it).orEmpty().trim() }.orEmpty()

        var importedObservations = 0
        var newRadios = 0
        var validRows = 0
        val touched = LinkedHashSet<String>()
        val db = writableDatabase
        val sourceFingerprint = "wigle-csv:" + sha256(decoded)
        val importTime = System.currentTimeMillis()
        var sourceId = 0L
        db.beginTransaction()
        try {
            // Failed imports roll back this invalidation together with source/row changes.
            clearAllRadioDeletionUndo(db)
            sourceId = createOrGetImportedSource(db, "wigle", "WiGLE CSV", sourceFingerprint, importTime)
            rows.drop(headerIndex + 1).forEach { row ->
                val rawIdentifier = field(row, "MAC")
                if (rawIdentifier.isBlank()) return@forEach
                val rawType = field(row, "TYPE")
                val authMode = field(row, "AUTHMODE")
                val type = wigleTypeToRadioType((rawType + " " + authMode).uppercase(Locale.ROOT))
                val canonicalCellId = if (type == "cell") {
                    canonicalWigleCellIdentifier(rawIdentifier, rawType, authMode)
                } else null
                val identifier = canonicalCellId ?: canonicalIdentifier(rawIdentifier)
                if (identifier.isBlank() || identifier.length > 256) return@forEach

                val latText = field(row, "CURRENTLATITUDE")
                val lonText = field(row, "CURRENTLONGITUDE")
                val lat = latText.toDoubleOrNull()
                val lon = lonText.toDoubleOrNull()
                val hasNoCoordinate = latText.isBlank() && lonText.isBlank()
                if (!hasNoCoordinate && !validCoordinates(lat, lon)) return@forEach

                val rssi = field(row, "RSSI").toIntOrNull()?.coerceIn(-120, 0) ?: -100
                val frequency = field(row, "FREQUENCY").toIntOrNull()?.coerceAtLeast(0) ?: 0
                val accuracy = field(row, "ACCURACYMETERS").toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it > 0.0 }?.coerceAtMost(100_000.0)
                    ?: DEFAULT_IMPORTED_ACCURACY_METERS
                val ssid = field(row, "SSID").take(100)
                val now = System.currentTimeMillis()
                val observedAt = parseWigleTimestamp(field(row, "FIRSTSEEN")) ?: now
                val coordinateLat = if (hasNoCoordinate) null else lat
                val coordinateLon = if (hasNoCoordinate) null else lon
                validRows++
                touched.add(type + "|" + identifier)
                if (canonicalCellId != null) {
                    mergeImportedCellAliases(db, type, identifier, includeLegacyWigleAlias = true)
                }

                val newObservation = insertObservationIfAbsent(
                    db, type, identifier, observedAt, coordinateLat, coordinateLon,
                    if (coordinateLat != null) accuracy else null, rssi, frequency, "wigle-import", sourceId
                )
                // A stale/manual deletion may have removed the summary row while leaving history.
                // Re-create that summary on a duplicate import, but don't increment sightings twice.
                // A duplicate observation can outlive its summary row after manual deletion.
                // Only check the summary separately when the observation itself was already present;
                // upsertImportedPoint performs its own lookup for newly inserted observations.
                val needsSummary = newObservation || findPoint(db, type, identifier) == null
                if (needsSummary && upsertImportedPoint(
                        db, type, identifier, ssid, coordinateLat, coordinateLon,
                        if (coordinateLat != null) accuracy else null, rssi, frequency, observedAt, "wigle-import", sourceId
                    )
                ) newRadios++
                if (newObservation) importedObservations++
            }
            if (validRows == 0) throw IllegalArgumentException("В CSV нет корректных строк с MAC/BSSID.")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        pruneToObservationLimit(observationRetentionLimit())
        return RadioImportResult(importedObservations, touched.size, newRadios, "WiGLE CSV", sourceId)
    }


    /**
     * Imports WiGLE CSV and native NeoStumbler CSV/ZIP.
     * Imported records are merged into the local database; they never replace existing records.
     */
    fun importRadioCsv(input: InputStream): RadioImportResult {
        val raw = input.use { readBounded(it, MAX_IMPORT_BYTES) }
        if (raw.size >= 4 && raw[0] == 0x50.toByte() && raw[1] == 0x4b.toByte() &&
            (raw[2] == 0x03.toByte() || raw[2] == 0x05.toByte() || raw[2] == 0x07.toByte())) {
            val entries = readNeoStumblerZip(raw)
            return importNeoStumblerCsvFiles(entries, "neostumbler-zip:" + sha256(raw))
        }

        val decoded = if (raw.size >= 2 && raw[0] == 0x1f.toByte() && raw[1] == 0x8b.toByte()) {
            GZIPInputStream(ByteArrayInputStream(raw)).use { readBounded(it, MAX_IMPORT_BYTES) }
        } else raw
        val text = String(decoded, Charsets.UTF_8).removePrefix("\uFEFF").trimStart()
        val rows = parseCsv(text)
        val header = rows.firstOrNull().orEmpty().map { it.trim().removePrefix("\uFEFF").lowercase(Locale.ROOT) }
        val neoFileName = when {
            "macaddress" in header && "beacontype" in header -> "beacons.csv"
            "cellid" in header && "radiotype" in header && "mcc" in header -> "cells.csv"
            "macaddress" in header && "ssid" in header -> "wifis.csv"
            else -> null
        }
        return if (neoFileName != null) {
            importNeoStumblerCsvFiles(mapOf(neoFileName to decoded), "neostumbler-csv:" + sha256(decoded))
        } else {
            importWigleCsv(ByteArrayInputStream(raw))
        }
    }

    private fun readNeoStumblerZip(raw: ByteArray): Map<String, ByteArray> {
        val supported = setOf("wifis.csv", "cells.csv", "beacons.csv")
        val entries = LinkedHashMap<String, ByteArray>()
        var totalBytes = 0
        ZipInputStream(ByteArrayInputStream(raw)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val name = entry.name.substringAfterLast('/').lowercase(Locale.ROOT)
                    val bytes = readBounded(zip, (MAX_IMPORT_BYTES - totalBytes).coerceAtLeast(0))
                    totalBytes += bytes.size
                    if (totalBytes > MAX_IMPORT_BYTES) {
                        throw IllegalArgumentException("Распакованный NeoStumbler CSV больше 32 МБ.")
                    }
                    if (name in supported) {
                        if (entries.put(name, bytes) != null) {
                            throw IllegalArgumentException("В NeoStumbler ZIP повторяется файл $name.")
                        }
                    }
                }
                zip.closeEntry()
            }
        }
        if (entries.isEmpty()) {
            throw IllegalArgumentException("В архиве NeoStumbler не найдены wifis.csv, cells.csv или beacons.csv.")
        }
        return entries
    }

    private data class NeoStumblerImportRow(
        val type: String,
        val identifier: String,
        val label: String,
        val latitude: Double?,
        val longitude: Double?,
        val accuracy: Double?,
        val rssi: Int,
        val frequency: Int,
        val observedAt: Long
    )

    private fun importNeoStumblerCsvFiles(
        files: Map<String, ByteArray>,
        fingerprint: String,
        sourceName: String = "NeoStumbler CSV",
        positionSource: String = "neostumbler-import",
        formatLabel: String? = null
    ): RadioImportResult {
        val parsed = ArrayList<NeoStumblerImportRow>()
        files.forEach { (fileName, bytes) ->
            val rows = parseCsv(String(bytes, Charsets.UTF_8).removePrefix("\uFEFF"))
            val header = rows.firstOrNull()?.mapIndexed { index, value ->
                value.trim().removePrefix("\uFEFF").lowercase(Locale.ROOT) to index
            }?.toMap() ?: emptyMap()
            fun field(row: List<String>, key: String): String =
                header[key]?.let { row.getOrNull(it).orEmpty().trim() }.orEmpty()
            val required = when (fileName) {
                "wifis.csv" -> setOf("timestamp", "macaddress", "ssid", "latitude", "longitude")
                "beacons.csv" -> setOf("timestamp", "macaddress", "beacontype", "latitude", "longitude")
                "cells.csv" -> setOf("timestamp", "cellid", "radiotype", "mcc", "mnc", "lac", "latitude", "longitude")
                else -> emptySet()
            }
            if (required.isEmpty() || !header.keys.containsAll(required)) {
                throw IllegalArgumentException("Файл $fileName не соответствует формату NeoStumbler CSV.")
            }
            rows.drop(1).forEach { row ->
                val reportTime = parseNeoStumblerTimestamp(field(row, "timestamp")) ?: return@forEach
                val latitudeText = field(row, "latitude")
                val longitudeText = field(row, "longitude")
                val hasNoCoordinates = latitudeText.isBlank() && longitudeText.isBlank()
                val latitude = latitudeText.toDoubleOrNull()
                val longitude = longitudeText.toDoubleOrNull()
                if (!hasNoCoordinates && !validCoordinates(latitude, longitude)) return@forEach
                val accuracy = field(row, "locationaccuracy").toDoubleOrNull()
                    ?.takeIf { it.isFinite() && it > 0.0 }?.coerceAtMost(100_000.0)
                    ?: DEFAULT_IMPORTED_ACCURACY_METERS
                val rssi = field(row, "signalstrength").toIntOrNull()?.coerceIn(-120, 0) ?: -100
                val ageKey = when (fileName) {
                    "wifis.csv" -> "wifiscanage"
                    "beacons.csv" -> "bluetoothscanage"
                    else -> "cellscanage"
                }
                val age = field(row, ageKey).toLongOrNull()?.coerceIn(0L, MAX_IMPORTED_RADIO_AGE_MS) ?: 0L
                val observedAt = (reportTime - age).coerceAtLeast(0L)
                val (type, identifier, label, frequency) = when (fileName) {
                    "wifis.csv" -> {
                        val mac = canonicalIdentifier(field(row, "macaddress"))
                        if (!mac.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$"))) return@forEach
                        Quadruple("wifi", mac, field(row, "ssid").take(100), field(row, "frequency").toIntOrNull()?.coerceIn(0, 100_000) ?: 0)
                    }
                    "beacons.csv" -> {
                        val mac = canonicalIdentifier(field(row, "macaddress"))
                        if (!mac.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$"))) return@forEach
                        Quadruple("ble", mac, "NeoStumbler BLE beacon", 0)
                    }
                    else -> {
                        val radio = field(row, "radiotype").lowercase(Locale.ROOT).let {
                            when (it) { "umts" -> "wcdma"; else -> it }
                        }
                        val mccText = field(row, "mcc")
                        val mncText = field(row, "mnc")
                        val mcc = mccText.toIntOrNull()
                        val mnc = mncText.toIntOrNull()
                        val area = field(row, "lac").toIntOrNull()
                        val cellId = field(row, "cellid").toLongOrNull()
                        if (radio !in setOf("gsm", "wcdma", "lte", "nr") ||
                            mcc == null || mcc !in 1..999 || mnc == null || mnc !in 0..999 ||
                            area == null || area < 0 || cellId == null || cellId <= 0L ||
                            (radio != "nr" && cellId > Int.MAX_VALUE.toLong())) return@forEach
                        val cellIdentity = cellularRadioIdentity(
                            radio, mccText, mncText, area.toLong(), cellId
                        ) ?: return@forEach
                        Quadruple("cell", cellIdentity.identifier, "NeoStumbler " + radio + " cell", 0)
                    }
                }
                parsed.add(
                    NeoStumblerImportRow(
                        type, identifier, label,
                        if (hasNoCoordinates) null else latitude,
                        if (hasNoCoordinates) null else longitude,
                        if (hasNoCoordinates) null else accuracy,
                        rssi, frequency, observedAt
                    )
                )
            }
        }
        if (parsed.isEmpty()) {
            throw IllegalArgumentException("В NeoStumbler CSV нет корректных наблюдений с идентификаторами радио.")
        }

        val db = writableDatabase
        val importTime = System.currentTimeMillis()
        var sourceId = 0L
        var importedObservations = 0
        var newRadios = 0
        val touched = LinkedHashSet<String>()
        db.beginTransaction()
        try {
            clearAllRadioDeletionUndo(db)
            sourceId = createOrGetImportedSource(
                db, "custom", sourceName, fingerprint, importTime
            )
            parsed.forEach { item ->
                touched.add(item.type + "|" + item.identifier)
                if (item.type == "cell") {
                    mergeImportedCellAliases(db, item.type, item.identifier, includeLegacyWigleAlias = false)
                }
                val inserted = insertObservationIfAbsent(
                    db, item.type, item.identifier, item.observedAt,
                    item.latitude, item.longitude, item.accuracy,
                    item.rssi, item.frequency, positionSource, sourceId
                )
                val needsSummary = inserted || findPoint(db, item.type, item.identifier) == null
                if (needsSummary && upsertImportedPoint(
                        db, item.type, item.identifier, item.label,
                        item.latitude, item.longitude, item.accuracy,
                        item.rssi, item.frequency, item.observedAt,
                        positionSource, sourceId
                    )
                ) newRadios++
                if (inserted) importedObservations++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        pruneToObservationLimit(observationRetentionLimit())
        val format = formatLabel ?: if (files.size > 1 || fingerprint.startsWith("neostumbler-zip:")) {
            "NeoStumbler CSV (ZIP)"
        } else {
            "NeoStumbler CSV"
        }
        return RadioImportResult(importedObservations, touched.size, newRadios, format, sourceId)
    }

    private fun parseNeoStumblerTimestamp(value: String): Long? {
        if (value.isBlank()) return null
        value.toLongOrNull()?.let { raw ->
            return if (raw in 1_000_000_000L..99_999_999_999L) raw * 1_000L else raw
        }
        return try {
            Instant.parse(value).toEpochMilli()
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(value).toInstant().toEpochMilli()
            } catch (_: Exception) {
                null
            }
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A, val second: B, val third: C, val fourth: D
    )

    /**
     * Accepts a Clear GPS backup or a native WiGLE SQLite database (network/location).
     * Source content is only read; importing merges records and never replaces local data.
     */
    fun importSqliteDatabase(input: InputStream): RadioImportResult {
        val tempFile = File.createTempFile("clear-gps-import-", ".sqlite", appContext.cacheDir)
        try {
            input.use { source ->
                FileOutputStream(tempFile).use { target -> copyBounded(appContext, source, target, MAX_SQLITE_IMPORT_BYTES) }
            }
            val sourceFingerprint = "sqlite:" + sha256File(tempFile)
            val sourceDb = try {
                SQLiteDatabase.openDatabase(
                    tempFile.absolutePath, null,
                    SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
                )
            } catch (error: Exception) {
                throw IllegalArgumentException("Файл не является корректной SQLite-базой.", error)
            }
            try {
                val integrity = try {
                    sourceDb.rawQuery("PRAGMA quick_check", null).use {
                        if (it.moveToFirst()) it.getString(0) else "no result"
                    }
                } catch (error: Exception) {
                    throw IllegalArgumentException("SQLite-база повреждена или не читается.", error)
                }
                if (!integrity.equals("ok", ignoreCase = true)) {
                    throw IllegalArgumentException("SQLite-база повреждена: " + integrity)
                }
                val tables = tableNames(sourceDb)
                val imported = when {
                    setOf("radio_points", "radio_observations", "scan_history").all { it in tables } ->
                        importClearGpsSqlite(sourceDb, sourceFingerprint)
                    "network" in tables && "location" in tables ->
                        importWigleSqlite(sourceDb, sourceFingerprint)
                    else -> throw IllegalArgumentException(
                        "Неизвестная SQLite-схема. Поддерживаются Clear GPS и WiGLE (таблицы network/location)."
                    )
                }
                pruneToObservationLimit(observationRetentionLimit())
                return imported
            } finally {
                sourceDb.close()
            }
        } finally {
            tempFile.delete()
        }
    }

    /**
     * Exports a WiGLE-shaped SQLite database: one network summary per radio and
     * one location row per geolocated historical sighting. This is separate from
     * exportSqliteBackup(), which preserves Clear GPS-only metadata and all history.
     */
    fun exportWigleSqlite(output: OutputStream) {
        val tempFile = File.createTempFile("clear-gps-wigle-", ".sqlite", appContext.cacheDir)
        var exportDb: SQLiteDatabase? = null
        try {
            exportDb = SQLiteDatabase.openOrCreateDatabase(tempFile.absolutePath, null)
            exportDb.execSQL(
                "CREATE TABLE network (" +
                    "bssid TEXT NOT NULL, ssid TEXT NOT NULL DEFAULT '', " +
                    "frequency INTEGER NOT NULL DEFAULT 0, capabilities TEXT NOT NULL DEFAULT '', " +
                    "lasttime INTEGER NOT NULL DEFAULT 0, lastlat REAL NOT NULL DEFAULT 0, " +
                    "lastlon REAL NOT NULL DEFAULT 0, type TEXT NOT NULL DEFAULT 'WIFI', " +
                    "bestlevel INTEGER NOT NULL DEFAULT -100, bestlat REAL NOT NULL DEFAULT 0, " +
                    "bestlon REAL NOT NULL DEFAULT 0, PRIMARY KEY(bssid, type))"
            )
            exportDb.execSQL(
                "CREATE TABLE location (" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT, bssid TEXT NOT NULL, level INTEGER NOT NULL, " +
                    "lat REAL NOT NULL, lon REAL NOT NULL, altitude REAL NOT NULL DEFAULT 0, " +
                    "accuracy REAL NOT NULL DEFAULT 250, time INTEGER NOT NULL)"
            )
            exportDb.execSQL("CREATE INDEX network_bssid ON network(bssid)")
            exportDb.execSQL("CREATE INDEX location_bssid_time ON location(bssid, time)")

            val source = readableDatabase
            exportDb.beginTransaction()
            try {
                source.rawQuery("SELECT * FROM radio_points ORDER BY radio_type, identifier", null).use { cursor ->
                    while (cursor.moveToNext()) {
                        val point = cursor.toRadioPoint()
                        val type = when (point.type) {
                            "ble" -> "BTLE"
                            "cell" -> "BTS"
                            else -> "WIFI"
                        }
                        val lat = point.latitude?.takeIf { it.isFinite() && it in -90.0..90.0 }
                        val lon = point.longitude?.takeIf { it.isFinite() && it in -180.0..180.0 }
                        val located = lat != null && lon != null
                        val values = ContentValues().apply {
                            put("bssid", canonicalIdentifier(point.identifier))
                            put("ssid", point.ssid.ifBlank { point.label }.take(100))
                            put("frequency", point.frequency.coerceAtLeast(0))
                            put("capabilities", "")
                            put("lasttime", point.lastSeen)
                            put("lastlat", if (located) lat else 0.0)
                            put("lastlon", if (located) lon else 0.0)
                            put("type", type)
                            put("bestlevel", point.peakRssi.coerceIn(-120, 0))
                            put("bestlat", if (located) lat else 0.0)
                            put("bestlon", if (located) lon else 0.0)
                        }
                        exportDb.insertOrThrow("network", null, values)
                    }
                }

                source.rawQuery(
                    "SELECT radio_type, identifier, latitude, longitude, accuracy, rssi, frequency, observed_at " +
                        "FROM radio_observations ORDER BY observed_at, id",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val lat = cursor.doubleOrNull("latitude")
                        val lon = cursor.doubleOrNull("longitude")
                        if (!validCoordinates(lat, lon)) continue
                        val values = ContentValues().apply {
                            put("bssid", canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty()))
                            put("level", cursor.getInt(cursor.getColumnIndexOrThrow("rssi")).coerceIn(-120, 0))
                            put("lat", lat!!)
                            put("lon", lon!!)
                            put("altitude", 0.0)
                            put("accuracy", cursor.doubleOrNull("accuracy")?.takeIf { it > 0.0 } ?: DEFAULT_IMPORTED_ACCURACY_METERS)
                            put("time", cursor.getLong(cursor.getColumnIndexOrThrow("observed_at")))
                        }
                        exportDb.insertOrThrow("location", null, values)
                    }
                }
                exportDb.setTransactionSuccessful()
            } finally {
                exportDb.endTransaction()
            }

            exportDb.close()
            exportDb = null
            FileInputStream(tempFile).use { sourceFile -> sourceFile.copyTo(output) }
            output.flush()
        } finally {
            try { exportDb?.close() } catch (_: Exception) { }
            tempFile.delete()
        }
    }

    /** Creates a standalone Clear GPS database backup using SQLite's own schema and data. */
    fun exportSqliteBackup(output: OutputStream) {
        val tempFile = File.createTempFile("clear-gps-export-", ".sqlite", appContext.cacheDir)
        var exportDb: SQLiteDatabase? = null
        try {
            exportDb = SQLiteDatabase.openOrCreateDatabase(tempFile.absolutePath, null)
            exportDb.execSQL("ATTACH DATABASE ? AS source", arrayOf(appContext.getDatabasePath(DB_NAME).absolutePath))
            val schema = exportDb.rawQuery(
                "SELECT type, name, sql FROM source.sqlite_master " +
                    "WHERE sql IS NOT NULL AND type IN ('table','index') " +
                    "AND name NOT LIKE 'sqlite_%' AND name <> 'android_metadata' " +
                    "ORDER BY CASE WHEN type = 'table' THEN 0 ELSE 1 END, name",
                null
            ).use { cursor ->
                val result = ArrayList<Triple<String, String, String>>()
                while (cursor.moveToNext()) result.add(Triple(cursor.getString(0), cursor.getString(1), cursor.getString(2)))
                result
            }
            exportDb.beginTransaction()
            try {
                schema.filter { it.first == "table" }.forEach { (_, _, sql) -> exportDb.execSQL(sql) }
                schema.filter { it.first == "table" }.forEach { (_, name, _) ->
                    require(name.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) { "Недопустимое имя таблицы SQLite." }
                    exportDb.execSQL("INSERT INTO \"" + name + "\" SELECT * FROM source.\"" + name + "\"")
                }
                schema.filter { it.first == "index" }.forEach { (_, _, sql) -> exportDb.execSQL(sql) }
                exportDb.version = readableDatabase.version
                exportDb.setTransactionSuccessful()
            } finally {
                exportDb.endTransaction()
            }
            exportDb.execSQL("DETACH DATABASE source")
            exportDb.close()
            exportDb = null
            FileInputStream(tempFile).use { source -> source.copyTo(output) }
            output.flush()
        } finally {
            try { exportDb?.close() } catch (_: Exception) { }
            tempFile.delete()
        }
    }

    private data class CellularRadioIdentity(
        val rat: String,
        val plmn: String,
        val area: Long,
        val cellId: Long
    ) {
        val identifier: String
            get() = rat + ":" + plmn + ":" + area + ":" + cellId

        // Previous NeoStumbler imports stored MCC and numeric MNC as separate fields.
        val legacyNeoIdentifier: String
            get() = rat + ":" + plmn.substring(0, 3).toInt() + ":" +
                plmn.substring(3).toInt() + ":" + area + ":" + cellId

        // Kismet WiGLE exports store PLMN_TAC_CID in MAC; RAT is in TYPE/AUTHMODE.
        val legacyWigleIdentifier: String
            get() = plmn + "_" + area + "_" + cellId
    }

    private fun canonicalCellRat(value: String): String? = when (value.trim().lowercase(Locale.ROOT)) {
        "gsm" -> "gsm"
        "wcdma", "umts" -> "wcdma"
        "lte" -> "lte"
        "nr" -> "nr"
        "cdma" -> "cdma"
        else -> null
    }

    private fun cellularRadioIdentity(
        ratValue: String,
        mccValue: String,
        mncValue: String,
        area: Long,
        cellId: Long
    ): CellularRadioIdentity? {
        val rat = canonicalCellRat(ratValue) ?: return null
        val mccDigits = mccValue.trim()
        val mncDigits = mncValue.trim()
        if (!mccDigits.matches(Regex("^[0-9]{1,3}$")) ||
            !mncDigits.matches(Regex("^[0-9]{1,3}$"))) return null

        val mcc = mccDigits.toIntOrNull() ?: return null
        val mnc = mncDigits.toIntOrNull() ?: return null
        if (mcc !in 1..999 || mnc !in 0..999 || area < 0L || cellId <= 0L) return null

        // Preserve two/three MNC digits; one-digit exports are padded to the two-digit form.
        val plmn = mcc.toString().padStart(3, '0') + mncDigits.padStart(2, '0')
        if (plmn.length !in 5..6) return null
        return CellularRadioIdentity(rat, plmn, area, cellId)
    }

    private fun canonicalWigleCellIdentifier(
        rawIdentifier: String,
        rawType: String,
        authMode: String
    ): String? {
        val ratTokens = authMode.split(Regex("[;,\\s]+")) + rawType.split(Regex("[;,\\s]+"))
        var rat: String? = null
        for (token in ratTokens) {
            rat = canonicalCellRat(token)
            if (rat != null) break
        }
        val resolvedRat = rat ?: return null

        val parts = rawIdentifier.trim().split(Regex("[_\\s:]+")).filter { it.isNotEmpty() }
        if (parts.size != 3 || !parts[0].matches(Regex("^[0-9]{5,6}$"))) return null
        val area = parts[1].toLongOrNull() ?: return null
        val cellId = parts[2].toLongOrNull() ?: return null

        // Kismet writes the broadcast PLMN next to the RAT in WiGLE AUTHMODE.
        val authPlmn = authMode.split(';').getOrNull(1)?.trim().orEmpty()
        if (authPlmn.isNotEmpty() && authPlmn != parts[0]) return null

        return cellularRadioIdentity(
            resolvedRat, parts[0].substring(0, 3), parts[0].substring(3), area, cellId
        )?.identifier
    }

    private fun parseCanonicalCellIdentity(identifier: String): CellularRadioIdentity? {
        val parts = identifier.split(':')
        if (parts.size != 4 || !parts[1].matches(Regex("^[0-9]{5,6}$"))) return null
        val area = parts[2].toLongOrNull() ?: return null
        val cellId = parts[3].toLongOrNull() ?: return null
        return cellularRadioIdentity(
            parts[0], parts[1].substring(0, 3), parts[1].substring(3), area, cellId
        )
    }

    /**
     * Re-key old imported aliases after a source supplies the RAT.
     * Observation/source provenance and auto-refinement rows are retained.
     */
    private fun mergeImportedCellAliases(
        db: SQLiteDatabase,
        radioType: String,
        identifier: String,
        includeLegacyWigleAlias: Boolean
    ) {
        if (radioType != "cell") return
        val identity = parseCanonicalCellIdentity(identifier) ?: return
        val aliases = linkedSetOf(identity.legacyNeoIdentifier)
        if (includeLegacyWigleAlias) {
            aliases.add(identity.legacyWigleIdentifier)
            aliases.add(identity.plmn + " " + identity.area + " " + identity.cellId)
        }
        aliases.remove(identity.identifier)
        if (aliases.isEmpty()) return

        val aliasList = aliases.toList()
        val placeholders = List(aliasList.size) { "?" }.joinToString(",")
        val aliasArgs = arrayOf(radioType) + aliasList.toTypedArray()

        db.update(
            "radio_observations",
            ContentValues().apply { put("identifier", identity.identifier) },
            "radio_type = ? AND identifier IN (" + placeholders + ")",
            aliasArgs
        )

        // Keep the newest result per source/provider when old keys collapse together.
        db.execSQL(
            "INSERT OR IGNORE INTO radio_auto_refinements " +
                "(source_id, provider, radio_type, identifier, latitude, longitude, accuracy, observed_at) " +
                "SELECT source_id, provider, radio_type, ?, latitude, longitude, accuracy, observed_at " +
                "FROM radio_auto_refinements WHERE radio_type = ? AND identifier IN (" + placeholders + ")",
            arrayOf(identity.identifier, radioType) + aliasList.toTypedArray()
        )
        db.delete(
            "radio_auto_refinements",
            "radio_type = ? AND identifier IN (" + placeholders + ")",
            aliasArgs
        )

        val pointPlaceholders = List(aliasList.size + 1) { "?" }.joinToString(",")
        val pointArgs = arrayOf(radioType, identity.identifier) + aliasList.toTypedArray()
        val records = ArrayList<RadioPointRecord>()
        db.rawQuery(
            "SELECT * FROM radio_points WHERE radio_type = ? AND identifier IN (" + pointPlaceholders + ")",
            pointArgs
        ).use { cursor ->
            while (cursor.moveToNext()) records.add(cursor.toRadioPoint())
        }
        if (records.isEmpty()) return

        val keeper = records.firstOrNull { it.identifier == identity.identifier }
            ?: records.minByOrNull { it.id } ?: return
        val newest = records.maxByOrNull { it.lastSeen } ?: keeper
        val selectedPosition = records.asSequence()
            .filter { validCoordinates(it.latitude, it.longitude) }
            .minWithOrNull(
                compareBy<RadioPointRecord>(
                    {
                        if (it.positionSource.equals("manual-edit", ignoreCase = true) ||
                            it.positionSource.equals("imported-manual-edit", ignoreCase = true)) 0 else 1
                    },
                    { it.accuracyMeters ?: DEFAULT_IMPORTED_ACCURACY_METERS },
                    { -it.peakRssi },
                    { -(it.positionObservedAt ?: it.lastSeen) }
                )
            )
        val positionOwner = selectedPosition ?: newest
        val merged = ContentValues().apply {
            put("identifier", identity.identifier)
            put("label", records.firstOrNull { it.label.isNotBlank() }?.label.orEmpty())
            put("ssid", records.firstOrNull { it.ssid.isNotBlank() }?.ssid.orEmpty())
            put("notes", records.firstOrNull { it.notes.isNotBlank() }?.notes.orEmpty())
            put("last_rssi", newest.rssi)
            put("peak_rssi", records.maxOf { it.peakRssi })
            put("frequency", newest.frequency.takeIf { it > 0 }
                ?: records.firstOrNull { it.frequency > 0 }?.frequency ?: 0)
            put("first_seen", records.minOf { it.firstSeen })
            put("last_seen", records.maxOf { it.lastSeen })
            put("sightings", records.sumOf { it.sightings.toLong() }
                .coerceAtMost(Int.MAX_VALUE.toLong()).toInt().coerceAtLeast(1))
            put("position_source", positionOwner.positionSource)
            if (selectedPosition == null) {
                putNull("latitude")
                putNull("longitude")
                putNull("accuracy")
                if (positionOwner.sourceId == null) putNull("source_id")
                else put("source_id", positionOwner.sourceId)
                if (positionOwner.positionObservedAt == null) putNull("position_observed_at")
                else put("position_observed_at", positionOwner.positionObservedAt)
            } else {
                put("latitude", selectedPosition.latitude!!)
                put("longitude", selectedPosition.longitude!!)
                if (selectedPosition.accuracyMeters == null) putNull("accuracy")
                else put("accuracy", selectedPosition.accuracyMeters)
                if (selectedPosition.sourceId == null) putNull("source_id")
                else put("source_id", selectedPosition.sourceId)
                if (selectedPosition.positionObservedAt == null) putNull("position_observed_at")
                else put("position_observed_at", selectedPosition.positionObservedAt)
            }
        }

        // Delete only duplicate summaries; all observations/refinements were re-keyed above.
        records.filter { it.id != keeper.id }.forEach { duplicate ->
            db.delete("radio_points", "id = ?", arrayOf(duplicate.id.toString()))
        }
        db.update("radio_points", merged, "id = ?", arrayOf(keeper.id.toString()))
    }

    private data class WigleNetworkSummary(
        val type: String, val identifier: String, val rawIdentifier: String,
        val ssid: String, val frequency: Int, val time: Long, val rssi: Int,
        val latitude: Double?, val longitude: Double?
    )

    private fun importClearGpsSqlite(sourceDb: SQLiteDatabase, fingerprint: String): RadioImportResult {
        val pointColumns = tableColumns(sourceDb, "radio_points")
        val observationColumns = tableColumns(sourceDb, "radio_observations")
        val historyColumns = tableColumns(sourceDb, "scan_history")
        val hasCellObservationDetails = "cell_observation_details" in tableNames(sourceDb)
        val pointRequired = setOf(
            "radio_type", "identifier", "label", "latitude", "longitude", "accuracy",
            "last_rssi", "frequency", "first_seen", "last_seen", "sightings", "position_source"
        )
        val observationRequired = setOf(
            "radio_type", "identifier", "latitude", "longitude", "accuracy",
            "rssi", "frequency", "observed_at", "position_source"
        )
        if (!pointColumns.containsAll(pointRequired) || !observationColumns.containsAll(observationRequired) ||
            !historyColumns.containsAll(setOf("scanned_at", "wifi_count", "cell_count", "ble_count", "matched_count", "mode", "recorded"))) {
            throw IllegalArgumentException("SQLite-файл похож на Clear GPS, но структура таблиц неполная.")
        }

        // Read imported Wi-Fi groups after the row merge, one group at a time. Holding every
        // group/member in a map scales RAM with the entire backup size.
        val sourceGroupMemberColumns = tableColumns(sourceDb, "wifi_network_group_members")

        val target = writableDatabase
        var observationsImported = 0
        var newRadios = 0
        var sourceId = 0L
        target.beginTransaction()
        try {
            clearAllRadioDeletionUndo(target)
            sourceId = createOrGetImportedSource(target, "custom", "Clear GPS SQLite", "clear-gps:" + fingerprint, System.currentTimeMillis())
            sourceDb.rawQuery("SELECT * FROM radio_points", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val type = cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty().lowercase(Locale.ROOT)
                    val identifier = canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty())
                    if (type !in VALID_TYPES || identifier.isBlank() || identifier.length > 256) continue
                    val label = cursor.getString(cursor.getColumnIndexOrThrow("label")).orEmpty()
                    val ssid = cursor.getColumnIndex("ssid").takeIf { it >= 0 }?.let { cursor.getString(it).orEmpty() }.orEmpty()
                    val notes = cursor.getColumnIndex("notes").takeIf { it >= 0 }?.let { cursor.getString(it).orEmpty() }.orEmpty()
                    val lat = cursor.doubleOrNull("latitude")
                    val lon = cursor.doubleOrNull("longitude")
                    val accuracy = cursor.doubleOrNull("accuracy")?.takeIf { it in 1.0..100_000.0 }
                    val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("last_rssi")).coerceIn(-120, 0)
                    val peak = (cursor.getColumnIndex("peak_rssi").takeIf { it >= 0 }
                        ?.let { cursor.getInt(it) } ?: rssi).coerceIn(-120, 0)
                    val frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")).coerceAtLeast(0)
                    val firstSeen = cursor.getLong(cursor.getColumnIndexOrThrow("first_seen")).coerceAtLeast(0L)
                    val lastSeen = cursor.getLong(cursor.getColumnIndexOrThrow("last_seen")).coerceAtLeast(firstSeen)
                    val sightings = cursor.getInt(cursor.getColumnIndexOrThrow("sightings")).coerceAtLeast(1)
                    val originalPositionSource = cursor.getString(cursor.getColumnIndexOrThrow("position_source")).orEmpty()
                    val positionSource = if (originalPositionSource == "manual-edit") "imported-manual-edit" else originalPositionSource
                    if (upsertNativePoint(
                            target, type, identifier, label, ssid, notes, lat, lon, accuracy,
                            rssi, peak, frequency, firstSeen, lastSeen, sightings, positionSource, sourceId
                        )
                    ) newRadios++
                    val mldColumn = cursor.getColumnIndex("wifi_mld_mac")
                    val mldMac = if (type == "wifi" && mldColumn >= 0 && !cursor.isNull(mldColumn)) {
                        cursor.getString(mldColumn).orEmpty().trim().lowercase(Locale.ROOT)
                            .takeIf { it.matches(Regex("^[0-9a-f]{2}(:[0-9a-f]{2}){5}$")) }
                    } else null
                    if (mldMac != null) {
                        target.update(
                            "radio_points",
                            ContentValues().apply { put("wifi_mld_mac", mldMac) },
                            "radio_type = ? AND identifier = ?",
                            arrayOf("wifi", identifier)
                        )
                    }
                }
            }

            val observationImportQuery = if (hasCellObservationDetails) {
                "SELECT o.*, d.channel_number AS cell_channel_number " +
                    "FROM radio_observations o " +
                    "LEFT JOIN cell_observation_details d ON d.observation_id = o.id " +
                    "ORDER BY o.observed_at, o.id"
            } else {
                "SELECT * FROM radio_observations ORDER BY observed_at, id"
            }
            sourceDb.rawQuery(observationImportQuery, null).use { cursor ->
                while (cursor.moveToNext()) {
                    val type = cursor.getString(cursor.getColumnIndexOrThrow("radio_type")).orEmpty().lowercase(Locale.ROOT)
                    val identifier = canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("identifier")).orEmpty())
                    if (type !in VALID_TYPES || identifier.isBlank() || identifier.length > 256) continue
                    val lat = cursor.doubleOrNull("latitude")
                    val lon = cursor.doubleOrNull("longitude")
                    if ((lat == null) != (lon == null) || (lat != null && !validCoordinates(lat, lon))) continue
                    val observedAt = cursor.getLong(cursor.getColumnIndexOrThrow("observed_at"))
                    if (observedAt <= 0L) continue
                    val accuracy = cursor.doubleOrNull("accuracy")?.takeIf { it in 1.0..100_000.0 }
                    val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("rssi")).coerceIn(-120, 0)
                    val frequency = cursor.getInt(cursor.getColumnIndexOrThrow("frequency")).coerceAtLeast(0)
                    val source = cursor.getString(cursor.getColumnIndexOrThrow("position_source")).orEmpty().take(100)
                    val sourceObservationIdIndex = cursor.getColumnIndex("id")
                    val sourceObservationId = sourceObservationIdIndex.takeIf {
                        type == "cell" && hasCellObservationDetails && it >= 0
                    }?.let { cursor.getLong(it) }
                    val sourceChannelIndex = cursor.getColumnIndex("cell_channel_number")
                    val sourceChannelNumber = if (
                        sourceObservationId != null && sourceChannelIndex >= 0 && !cursor.isNull(sourceChannelIndex)
                    ) cursor.getInt(sourceChannelIndex) else null
                    val preserveCellChannel = sourceObservationId != null
                    if (insertObservationIfAbsent(
                            target, type, identifier, observedAt, lat, lon, accuracy, rssi,
                            frequency, source, sourceId, sourceChannelNumber, preserveCellChannel
                        )
                    ) {
                        observationsImported++
                    }
                    if (sourceObservationId != null) {
                        val targetObservationId = target.rawQuery(
                            "SELECT o.id FROM radio_observations o " +
                                "LEFT JOIN cell_observation_details d ON d.observation_id = o.id " +
                                "WHERE o.source_id = ? AND o.radio_type = ? AND o.identifier = ? " +
                                "AND o.observed_at = ? AND o.rssi = ? AND o.frequency = ? " +
                                "AND (d.channel_number IS NULL OR COALESCE(d.channel_number, -1) = CAST(? AS INTEGER)) " +
                                "ORDER BY CASE WHEN d.channel_number = CAST(? AS INTEGER) THEN 0 ELSE 1 END, o.id DESC LIMIT 1",
                            arrayOf(
                                sourceId.toString(), type, identifier, observedAt.toString(),
                                rssi.toString(), frequency.toString(), (sourceChannelNumber ?: -1).toString(),
                                (sourceChannelNumber ?: -1).toString()
                            )
                        ).use { rows -> if (rows.moveToFirst()) rows.getLong(0) else null }
                        if (targetObservationId != null) {
                            copyCellObservationDetails(sourceDb, sourceObservationId, target, targetObservationId)
                        }
                    }
                }
            }

            sourceDb.rawQuery("SELECT * FROM scan_history ORDER BY scanned_at, id", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val scannedAt = cursor.getLong(cursor.getColumnIndexOrThrow("scanned_at"))
                    val wifiCount = cursor.getInt(cursor.getColumnIndexOrThrow("wifi_count"))
                    val cellCount = cursor.getInt(cursor.getColumnIndexOrThrow("cell_count"))
                    val bleCount = cursor.getInt(cursor.getColumnIndexOrThrow("ble_count"))
                    val matchedCount = cursor.getInt(cursor.getColumnIndexOrThrow("matched_count"))
                    val lat = cursor.doubleOrNull("latitude")
                    val lon = cursor.doubleOrNull("longitude")
                    val accuracy = cursor.doubleOrNull("accuracy")
                    val mode = cursor.getString(cursor.getColumnIndexOrThrow("mode")).orEmpty()
                    val recorded = cursor.getInt(cursor.getColumnIndexOrThrow("recorded"))
                    val exists = target.rawQuery(
                        "SELECT 1 FROM scan_history WHERE scanned_at = ? AND wifi_count = ? AND cell_count = ? " +
                            "AND ble_count = ? AND matched_count = ? AND mode = ? AND recorded = ? LIMIT 1",
                        arrayOf(scannedAt.toString(), wifiCount.toString(), cellCount.toString(), bleCount.toString(),
                            matchedCount.toString(), mode, recorded.toString())
                    ).use { it.moveToFirst() }
                    if (!exists) {
                        val values = ContentValues().apply {
                            put("scanned_at", scannedAt); put("wifi_count", wifiCount); put("cell_count", cellCount)
                            put("ble_count", bleCount); put("matched_count", matchedCount)
                            put("latitude", lat); put("longitude", lon); put("accuracy", accuracy)
                            put("mode", mode); put("recorded", recorded)
                        }
                        target.insert("scan_history", null, values)
                    }
                }
            }
            importCellSitesFromBackup(sourceDb, target, fingerprint)
            target.execSQL("DELETE FROM scan_history WHERE id NOT IN (SELECT id FROM scan_history ORDER BY scanned_at DESC LIMIT 500)")
            target.setTransactionSuccessful()
        } finally {
            target.endTransaction()
        }

        // Restore confirmed groups with bounded temporary memory.
        if (sourceGroupMemberColumns.containsAll(setOf("group_id", "point_id"))) {
            var currentGroupId: Long? = null
            val identifiers = LinkedHashSet<String>()
            fun flushGroup() {
                val targetIds = identifiers.mapNotNull { identifier ->
                    findWifiPointByIdentifier(identifier)?.id
                }.distinct()
                if (targetIds.size >= 2) groupWifiPoints(targetIds)
                identifiers.clear()
            }
            sourceDb.rawQuery(
                "SELECT m.group_id, p.identifier FROM wifi_network_group_members m " +
                    "INNER JOIN radio_points p ON p.id = m.point_id WHERE p.radio_type = 'wifi' " +
                    "ORDER BY m.group_id, m.added_at, m.point_id",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    val groupId = cursor.getLong(0)
                    if (currentGroupId != null && groupId != currentGroupId) flushGroup()
                    currentGroupId = groupId
                    val identifier = canonicalIdentifier(cursor.getString(1).orEmpty())
                    if (identifier.isNotBlank()) identifiers.add(identifier)
                }
            }
            flushGroup()
        }
        val uniqueRadioCount = sourceDb.rawQuery(
            "SELECT COUNT(*) FROM (SELECT radio_type, identifier FROM radio_points " +
                "UNION SELECT radio_type, identifier FROM radio_observations)",
            null
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        return RadioImportResult(observationsImported, uniqueRadioCount, newRadios, "SQLite Clear GPS", sourceId)
    }

    /**
     * Merges saved cell-site snapshots from a Clear GPS backup without replacing local sites.
     * A lock authored in the imported database is retained as imported provenance, not as a
     * local user lock. Local locked sites and already-owned cell identities always win.
     */
    private fun importCellSitesFromBackup(
        sourceDb: SQLiteDatabase,
        targetDb: SQLiteDatabase,
        fingerprint: String
    ): Int {
        val sourceTables = tableNames(sourceDb)
        if (!sourceTables.containsAll(setOf("cell_sites", "cell_site_links"))) return 0

        data class ImportedSite(
            val group: CellSiteGroup,
            val calculatedAt: Long
        )

        val importedBatchId = "sqlite-import:$fingerprint"
        val candidates = ArrayList<ImportedSite>()
        sourceDb.rawQuery(
            "SELECT id, stable_key, latitude, longitude, uncertainty_m, confidence, " +
                "locked_by_user, algorithm_version, calculated_at FROM cell_sites ORDER BY id",
            null
        ).use { sites ->
            while (sites.moveToNext()) {
                val sourceSiteId = sites.getLong(0)
                val sourceStableKey = sites.getString(1).orEmpty()
                val latitude = sites.getDouble(2)
                val longitude = sites.getDouble(3)
                val uncertainty = sites.getDouble(4)
                val confidence = sites.getDouble(5)
                val wasLocked = sites.getInt(6) != 0
                val sourceAlgorithm = sites.getString(7).orEmpty().ifBlank { "unknown" }.take(160)
                val calculatedAt = sites.getLong(8).coerceAtLeast(0L)
                if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
                    !longitude.isFinite() || longitude !in -180.0..180.0 ||
                    !uncertainty.isFinite() || uncertainty <= 0.0 ||
                    !confidence.isFinite() || confidence !in 0.0..1.0
                ) continue

                val members = ArrayList<CellIdentity>()
                sourceDb.rawQuery(
                    "SELECT rat, mcc, mnc, mnc_length_known, area_code, cell_id " +
                        "FROM cell_site_links WHERE site_id = ? ORDER BY identity_key",
                    arrayOf(sourceSiteId.toString())
                ).use { links ->
                    while (links.moveToNext()) {
                        val technology = CellTechnology.fromToken(links.getString(0)) ?: continue
                        val knownMncWidth = links.getInt(3) != 0
                        if (!knownMncWidth) continue
                        val identity = runCatching {
                            CellIdentity(
                                technology = technology,
                                mcc = links.getString(1),
                                mnc = links.getString(2),
                                areaCode = links.getLong(4),
                                cellId = links.getLong(5),
                                mncLengthKnown = true
                            )
                        }.getOrNull() ?: continue
                        members += identity
                    }
                }
                val uniqueMembers = members.distinctBy { it.stableKey }.sortedBy { it.stableKey }
                if (uniqueMembers.isEmpty()) continue
                val stableKey = cellSiteStableKey(uniqueMembers)
                if (sourceStableKey != stableKey) continue

                val importedAlgorithm = if (wasLocked) {
                    "imported-user-lock:$sourceAlgorithm"
                } else {
                    "imported:$sourceAlgorithm"
                }
                candidates += ImportedSite(
                    group = CellSiteGroup(
                        stableKey = stableKey,
                        members = uniqueMembers,
                        latitude = latitude,
                        longitude = longitude,
                        uncertaintyRadiusMeters = uncertainty,
                        confidenceScore = confidence,
                        lockedByUser = false,
                        algorithmVersion = importedAlgorithm
                    ),
                    calculatedAt = calculatedAt
                )
            }
        }

        if (candidates.isEmpty()) return 0

        var inserted = 0
        candidates.forEach { imported ->
                val group = imported.group
                val existingStableKey = targetDb.rawQuery(
                    "SELECT 1 FROM cell_sites WHERE stable_key = ? LIMIT 1",
                    arrayOf(group.stableKey)
                ).use { it.moveToFirst() }
                if (existingStableKey) return@forEach

                val identityAlreadyOwned = group.members.any { identity ->
                    targetDb.rawQuery(
                        "SELECT 1 FROM cell_site_links WHERE identity_key = ? LIMIT 1",
                        arrayOf(identity.stableKey)
                    ).use { it.moveToFirst() }
                }
                if (identityAlreadyOwned) return@forEach

                val siteId = targetDb.insertOrThrow(
                    "cell_sites",
                    null,
                    cellSiteValues(group, imported.calculatedAt, importedBatchId)
                )
                group.members.forEach { identity ->
                    insertCellSiteLink(targetDb, siteId, identity)
                }
                inserted++
            }

        targetDb.insertWithOnConflict(
            "cell_site_batches",
            null,
            ContentValues().apply {
                put("batch_id", importedBatchId)
                put("calculated_at", System.currentTimeMillis())
                put("algorithm_version", "sqlite-backup-import")
                put("candidate_site_count", candidates.size)
                put("inserted_count", inserted)
                put("updated_count", 0)
                put("removed_count", 0)
            },
            SQLiteDatabase.CONFLICT_IGNORE
        )
        return inserted
    }

    private fun importWigleSqlite(sourceDb: SQLiteDatabase, fingerprint: String): RadioImportResult {
        val networkColumns = tableColumns(sourceDb, "network")
        val locationColumns = tableColumns(sourceDb, "location")
        if (!networkColumns.containsAll(setOf("bssid", "ssid", "frequency")) ||
            !locationColumns.containsAll(setOf("_id", "bssid", "level", "lat", "lon", "accuracy", "time"))) {
            throw IllegalArgumentException("SQLite-файл WiGLE не содержит ожидаемые поля network/location.")
        }

        val summaries = LinkedHashMap<String, WigleNetworkSummary>()
        sourceDb.rawQuery("SELECT * FROM network", null).use { cursor ->
            while (cursor.moveToNext()) {
                val rawIdentifier = canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("bssid")).orEmpty())
                if (rawIdentifier.isBlank() || rawIdentifier.length > 256) continue
                val rawType = cursor.getColumnIndex("type").takeIf { it >= 0 }?.let { cursor.getString(it).orEmpty() }.orEmpty()
                val authMode = cursor.getColumnIndex("authmode").takeIf { it >= 0 }
                    ?.let { cursor.getString(it).orEmpty() }.orEmpty()
                val type = wigleDatabaseTypeToRadioType(rawType)
                val identifier = if (type == "cell") {
                    canonicalWigleCellIdentifier(rawIdentifier, rawType, authMode) ?: rawIdentifier
                } else rawIdentifier
                fun value(name: String): Double? = cursor.doubleOrNull(name)
                val bestLat = value("bestlat")
                val bestLon = value("bestlon")
                val lastLat = value("lastlat")
                val lastLon = value("lastlon")
                val pair = if (validCoordinates(bestLat, bestLon) && !(bestLat == 0.0 && bestLon == 0.0)) {
                    bestLat to bestLon
                } else if (validCoordinates(lastLat, lastLon) && !(lastLat == 0.0 && lastLon == 0.0)) {
                    lastLat to lastLon
                } else null
                val info = WigleNetworkSummary(
                    type, identifier, rawIdentifier, cursor.getString(cursor.getColumnIndexOrThrow("ssid")).orEmpty(),
                    cursor.getInt(cursor.getColumnIndexOrThrow("frequency")).coerceAtLeast(0),
                    cursor.getColumnIndex("lasttime").takeIf { it >= 0 }?.let { cursor.getLong(it) }?.takeIf { it > 0L }
                        ?: System.currentTimeMillis(),
                    cursor.getColumnIndex("bestlevel").takeIf { it >= 0 }?.let { cursor.getInt(it) }
                        ?.takeIf { it in -120..-1 } ?: -100,
                    pair?.first, pair?.second
                )
                summaries[type + "|" + identifier] = info
            }
        }

        val target = writableDatabase
        var observationsImported = 0
        var newRadios = 0
        var sourceId = 0L
        val touched = LinkedHashSet<String>()
        val seenKeys = HashSet<String>()
        target.beginTransaction()
        try {
            clearAllRadioDeletionUndo(target)
            sourceId = createOrGetImportedSource(target, "wigle", "WiGLE SQLite", "wigle-sqlite:" + fingerprint, System.currentTimeMillis())
            sourceDb.rawQuery("SELECT * FROM location ORDER BY time, _id", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val rawIdentifier = canonicalIdentifier(cursor.getString(cursor.getColumnIndexOrThrow("bssid")).orEmpty())
                    if (rawIdentifier.isBlank() || rawIdentifier.length > 256) continue
                    val info = summaries.values.firstOrNull { it.rawIdentifier == rawIdentifier }
                    val type = info?.type ?: "wifi"
                    val identifier = info?.identifier ?: rawIdentifier
                    val lat = cursor.doubleOrNull("lat")
                    val lon = cursor.doubleOrNull("lon")
                    if ((lat == null) != (lon == null) || (lat != null && !validCoordinates(lat, lon))) continue
                    val time = cursor.getLong(cursor.getColumnIndexOrThrow("time"))
                    if (time <= 0L) continue
                    val rssi = cursor.getInt(cursor.getColumnIndexOrThrow("level")).coerceIn(-120, 0)
                    val accuracy = cursor.doubleOrNull("accuracy")?.takeIf { it > 0.0 }
                        ?.coerceAtMost(100_000.0) ?: DEFAULT_IMPORTED_ACCURACY_METERS
                    val frequency = (info?.frequency ?: 0).coerceIn(0, 100_000)
                    val key = type + "|" + identifier
                    seenKeys.add(key)
                    touched.add(key)
                    if (type == "cell" && parseCanonicalCellIdentity(identifier) != null) {
                        mergeImportedCellAliases(target, type, identifier, includeLegacyWigleAlias = true)
                    }
                    val newObservation = insertObservationIfAbsent(
                        target, type, identifier, time, lat, lon, if (lat != null) accuracy else null,
                        rssi, frequency, "wigle-import", sourceId
                    )
                    val summaryMissing = findPoint(target, type, identifier) == null
                    if (newObservation || summaryMissing) {
                        if (upsertImportedPoint(
                                target, type, identifier, info?.ssid.orEmpty(), lat, lon,
                                if (lat != null) accuracy else null, rssi, frequency, time, "wigle-import", sourceId
                            )
                        ) newRadios++
                    }
                    if (newObservation) observationsImported++
                }
            }

            summaries.forEach { (key, info) ->
                if (key in seenKeys) return@forEach
                if (info.type == "cell" && parseCanonicalCellIdentity(info.identifier) != null) {
                    mergeImportedCellAliases(target, info.type, info.identifier, includeLegacyWigleAlias = true)
                }
                if (upsertImportedPoint(
                        target, info.type, info.identifier, info.ssid, info.latitude, info.longitude,
                        DEFAULT_IMPORTED_ACCURACY_METERS, info.rssi, info.frequency, info.time, "wigle-import", sourceId,
                        incrementSightings = false
                    )
                ) newRadios++
                touched.add(key)
            }
            target.setTransactionSuccessful()
        } finally {
            target.endTransaction()
        }
        return RadioImportResult(observationsImported, touched.size, newRadios, "SQLite WiGLE", sourceId)
    }

    private fun upsertImportedPoint(
        db: SQLiteDatabase, type: String, identifier: String, label: String,
        latitude: Double?, longitude: Double?, accuracy: Double?,
        rssi: Int, frequency: Int, observedAt: Long, source: String, sourceId: Long,
        incrementSightings: Boolean = true
    ): Boolean {
        val validPosition = validCoordinates(latitude, longitude)
        val old = findPoint(db, type, identifier)
        if (old == null) {
            val values = ContentValues().apply {
                put("radio_type", type); put("identifier", identifier)
                put("label", label.take(100)); put("ssid", label.take(100))
                put("latitude", if (validPosition) latitude else null)
                put("longitude", if (validPosition) longitude else null)
                put("accuracy", if (validPosition) accuracy else null)
                put("last_rssi", rssi); put("peak_rssi", rssi); put("frequency", frequency)
                put("first_seen", observedAt); put("last_seen", observedAt)
                put("sightings", 1); put("position_source", if (validPosition) source else "unlocated")
                if (validPosition) {
                    put("source_id", sourceId)
                    put("position_observed_at", observedAt)
                }
            }
            val inserted = db.insertWithOnConflict("radio_points", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            if (inserted != -1L) return true
            return upsertImportedPoint(db, type, identifier, label, latitude, longitude, accuracy, rssi, frequency, observedAt, source, sourceId)
        }

        val update = ContentValues().apply {
            put("last_rssi", if (observedAt >= old.lastSeen) rssi else old.rssi)
            put("peak_rssi", maxOf(old.peakRssi, rssi))
            if (observedAt >= old.lastSeen && frequency > 0) put("frequency", frequency)
            put("first_seen", minOf(old.firstSeen, observedAt))
            put("last_seen", maxOf(old.lastSeen, observedAt))
            put(
                "sightings",
                if (!incrementSightings || old.sightings == Int.MAX_VALUE) old.sightings
                else old.sightings + 1
            )
            if (old.ssid.isBlank() && label.isNotBlank()) put("ssid", label.take(100))
            if (old.label.isBlank() && label.isNotBlank()) put("label", label.take(100))
            val oldAccuracy = old.accuracyMeters
            val improvesPosition = validPosition && old.positionSource != "manual-edit" &&
                (old.latitude == null || old.longitude == null ||
                    ( (source.startsWith("wigle") || source == "neostumbler-import") &&
                        (rssi > old.peakRssi || (accuracy != null && (oldAccuracy == null || accuracy < oldAccuracy)))))
            if (improvesPosition) {
                put("latitude", latitude); put("longitude", longitude); put("accuracy", accuracy)
                put("position_source", source); put("source_id", sourceId)
                put("position_observed_at", observedAt)
            }
        }
        db.update("radio_points", update, "id = ?", arrayOf(old.id.toString()))
        return false
    }

    private fun upsertNativePoint(
        db: SQLiteDatabase, type: String, identifier: String,
        label: String, ssid: String, notes: String,
        latitude: Double?, longitude: Double?, accuracy: Double?,
        rssi: Int, peakRssi: Int, frequency: Int, firstSeen: Long, lastSeen: Long,
        sightings: Int, positionSource: String, sourceId: Long
    ): Boolean {
        val old = findPoint(db, type, identifier)
        val validPosition = validCoordinates(latitude, longitude)
        if (old == null) {
            val values = ContentValues().apply {
                put("radio_type", type); put("identifier", identifier)
                put("label", label.take(100)); put("ssid", ssid.take(100)); put("notes", notes.take(4_000))
                put("latitude", if (validPosition) latitude else null)
                put("longitude", if (validPosition) longitude else null)
                put("accuracy", if (validPosition) accuracy else null)
                put("last_rssi", rssi); put("peak_rssi", peakRssi); put("frequency", frequency)
                put("first_seen", firstSeen); put("last_seen", lastSeen)
                put("sightings", sightings.coerceAtLeast(1)); put("position_source", positionSource)
                if (validPosition && positionSource != "manual-edit") {
                    put("source_id", sourceId)
                    put("position_observed_at", lastSeen)
                }
            }
            val inserted = db.insertWithOnConflict("radio_points", null, values, SQLiteDatabase.CONFLICT_IGNORE)
            if (inserted != -1L) return true
            return upsertNativePoint(db, type, identifier, label, ssid, notes, latitude, longitude, accuracy,
                rssi, peakRssi, frequency, firstSeen, lastSeen, sightings, positionSource, sourceId)
        }

        val sourceHasManualFix = positionSource == "manual-edit"
        val shouldReplaceCoordinate = validPosition && old.positionSource != "manual-edit" &&
            (old.latitude == null || old.longitude == null || sourceHasManualFix ||
                (accuracy != null && (old.accuracyMeters == null || accuracy < old.accuracyMeters!!)))
        val values = ContentValues().apply {
            if (old.label.isBlank() && label.isNotBlank()) put("label", label.take(100))
            if (old.ssid.isBlank() && ssid.isNotBlank()) put("ssid", ssid.take(100))
            if (old.notes.isBlank() && notes.isNotBlank()) put("notes", notes.take(4_000))
            if (shouldReplaceCoordinate) {
                put("latitude", latitude); put("longitude", longitude); put("accuracy", accuracy)
                put("position_source", positionSource)
                if (positionSource != "manual-edit") {
                    put("source_id", sourceId)
                    put("position_observed_at", lastSeen)
                } else {
                    putNull("source_id"); putNull("position_observed_at")
                }
            }
            if (lastSeen >= old.lastSeen) {
                put("last_rssi", rssi); if (frequency > 0) put("frequency", frequency)
            }
            put("peak_rssi", maxOf(old.peakRssi, peakRssi))
            put("first_seen", minOf(old.firstSeen, firstSeen))
            put("last_seen", maxOf(old.lastSeen, lastSeen))
            put("sightings", maxOf(old.sightings, sightings))
        }
        db.update("radio_points", values, "id = ?", arrayOf(old.id.toString()))
        return false
    }

    private fun insertObservationIfAbsent(
        db: SQLiteDatabase, type: String, identifier: String, observedAt: Long,
        latitude: Double?, longitude: Double?, accuracy: Double?, rssi: Int, frequency: Int, positionSource: String,
        sourceId: Long,
        cellChannelNumber: Int? = null,
        includeCellDetailsInDedupe: Boolean = false
    ): Boolean {
        val commonArguments = arrayOf(
            sourceId.toString(), type, identifier, observedAt.toString(), rssi.toString(), frequency.toString(),
            latitude?.toString() ?: "999.0", longitude?.toString() ?: "999.0"
        )
        val exists = if (type == "cell" && includeCellDetailsInDedupe) {
            db.rawQuery(
                "SELECT 1 FROM radio_observations o " +
                    "LEFT JOIN cell_observation_details d ON d.observation_id = o.id " +
                    "WHERE o.source_id = ? AND o.radio_type = ? AND o.identifier = ? AND o.observed_at = ? " +
                    "AND o.rssi = ? AND o.frequency = ? " +
                    "AND COALESCE(o.latitude, 999.0) = CAST(? AS REAL) " +
                    "AND COALESCE(o.longitude, 999.0) = CAST(? AS REAL) " +
                    "AND COALESCE(d.channel_number, -1) = CAST(? AS INTEGER) LIMIT 1",
                commonArguments + arrayOf((cellChannelNumber ?: -1).toString())
            ).use { it.moveToFirst() }
        } else {
            db.rawQuery(
                "SELECT 1 FROM radio_observations WHERE source_id = ? AND radio_type = ? AND identifier = ? AND observed_at = ? " +
                    "AND rssi = ? AND frequency = ? " +
                    "AND COALESCE(latitude, 999.0) = CAST(? AS REAL) " +
                    "AND COALESCE(longitude, 999.0) = CAST(? AS REAL) LIMIT 1",
                commonArguments
            ).use { it.moveToFirst() }
        }
        if (exists) return false
        val values = ContentValues().apply {
            put("radio_type", type); put("identifier", identifier)
            put("latitude", latitude); put("longitude", longitude); put("accuracy", accuracy)
            put("rssi", rssi); put("frequency", frequency); put("observed_at", observedAt)
            put("position_source", positionSource)
            put("source_id", sourceId)
        }
        return db.insert("radio_observations", null, values) != -1L
    }

    private fun canonicalIdentifier(value: String) = canonicalRadioIdentifier(value)

    private fun validCoordinates(latitude: Double?, longitude: Double?): Boolean =
        latitude != null && longitude != null && latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0

    private fun wigleTypeToRadioType(value: String): String {
        val normalized = value.uppercase(Locale.ROOT)
        return when {
            normalized.contains("BTS") || normalized.contains("GSM") || normalized.contains("CELL") ||
                normalized.contains("CDMA") || normalized.contains("LTE") || normalized.contains("WCDMA") ||
                normalized.contains("UMTS") || normalized.contains("NR") -> "cell"
            normalized.contains("BTLE") || normalized.contains("BLUETOOTH") ||
                normalized.trim() == "BT" || normalized.trim() == "BLE" -> "ble"
            else -> "wifi"
        }
    }

    private fun wigleDatabaseTypeToRadioType(value: String): String {
        val normalized = value.trim().uppercase(Locale.ROOT)
        return when (normalized) {
            "B", "BT", "BLE", "BTLE", "BLUETOOTH" -> "ble"
            "C", "G", "CELL", "BTS", "GSM", "CDMA", "LTE", "NR", "UMTS", "WCDMA" -> "cell"
            else -> if (normalized.contains("BT") || normalized.contains("BLE")) "ble" else "wifi"
        }
    }

    private fun parseWigleTimestamp(value: String): Long? {
        if (value.isBlank()) return null
        return try { UTC_FORMAT.parse(value)?.time } catch (_: Exception) { null }
    }

    private fun tableNames(db: SQLiteDatabase): Set<String> {
        val names = LinkedHashSet<String>()
        db.rawQuery("SELECT name FROM sqlite_master WHERE type = 'table'", null).use { cursor ->
            while (cursor.moveToNext()) names.add(cursor.getString(0))
        }
        return names
    }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        require(table.matches(Regex("[A-Za-z_][A-Za-z0-9_]*"))) { "Недопустимое имя таблицы SQLite." }
        val columns = LinkedHashSet<String>()
        db.rawQuery("PRAGMA table_info(\"" + table + "\")", null).use { cursor ->
            while (cursor.moveToNext()) {
                columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")).lowercase(Locale.ROOT))
            }
        }
        return columns
    }

    private fun Cursor.doubleOrNull(column: String): Double? {
        val index = getColumnIndex(column)
        if (index < 0 || isNull(index)) return null
        return getDouble(index).takeIf { it.isFinite() }
    }

    private fun copyBounded(context: Context, input: InputStream, output: OutputStream, maxBytes: Long) {
        val appContext = context.applicationContext
        var snapshot = RadioDatabaseMemoryController.sample(appContext)
        var buffer = ByteArray(
            (snapshot.recommendedBatchSize * 16).coerceIn(8 * 1024, 64 * 1024)
        )
        var total = 0L
        var nextMemoryCheckAt = 16L * 1024L * 1024L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) throw IllegalArgumentException(
                "SQLite-файл превышает лимит импорта 2 ГБ."
            )
            if (appContext.cacheDir.usableSpace < read.toLong()) {
                throw IllegalStateException("Недостаточно свободного места для временного файла импорта.")
            }
            output.write(buffer, 0, read)
            if (total >= nextMemoryCheckAt) {
                snapshot = RadioDatabaseMemoryController.sample(appContext)
                buffer = ByteArray(
                    when (snapshot.pressure) {
                        RadioDatabaseMemoryController.Pressure.NORMAL -> 64 * 1024
                        RadioDatabaseMemoryController.Pressure.ELEVATED -> 16 * 1024
                        RadioDatabaseMemoryController.Pressure.CRITICAL -> 8 * 1024
                    }
                )
                if (snapshot.pressure == RadioDatabaseMemoryController.Pressure.CRITICAL) Thread.yield()
                nextMemoryCheckAt = total + 16L * 1024L * 1024L
            }
        }
        output.flush()
    }

    private data class CurrentPointLookupRequest(
        val type: String,
        val identifier: String,
        val compactMac: String?,
        val key: String
    )

    private data class CurrentPointMatch(
        val point: RadioPointRecord,
        val sourceTrustWeight: Double
    )

    private fun radioPointLookupKey(type: String, identifier: String): String =
        type + "|" + canonicalIdentifier(identifier)

    /**
     * Load the active scan's points in two bounded queries instead of querying each radio
     * and its source/segment trust separately.
     */
    private fun loadCurrentPointMatches(
        db: SQLiteDatabase,
        signals: List<RadioSignal>
    ): Map<String, CurrentPointMatch> {
        val requests = signals.asSequence()
            .filter { it.type in VALID_TYPES && it.identifier.isNotBlank() }
            .map { signal ->
                val identifier = canonicalIdentifier(signal.identifier)
                CurrentPointLookupRequest(
                    type = signal.type,
                    identifier = identifier,
                    compactMac = if (signal.type == "wifi" || signal.type == "ble") {
                        compactRadioMacIdentifier(signal.identifier)
                    } else null,
                    key = radioPointLookupKey(signal.type, identifier)
                )
            }
            .distinctBy { it.key }
            .toList()
        if (requests.isEmpty()) return emptyMap()

        val result = LinkedHashMap<String, CurrentPointMatch>()

        fun readMatches(
            pending: List<CurrentPointLookupRequest>,
            includeCompactMac: Boolean
        ) {
            val argumentMultiplier = if (includeCompactMac) 3 else 2
            val arguments = ArrayList<String>(pending.size * argumentMultiplier)
            val values = pending.joinToString(",") { request ->
                arguments.add(request.type)
                arguments.add(request.identifier)
                if (includeCompactMac) arguments.add(request.compactMac.orEmpty())
                if (includeCompactMac) "(?, ?, ?)" else "(?, ?)"
            }
            val requestColumns = if (includeCompactMac) {
                "radio_type, identifier, compact_identifier"
            } else {
                "radio_type, identifier"
            }
            val pointPredicate = if (includeCompactMac) {
                "p.radio_type = requested.radio_type AND " +
                    "replace(replace(replace(lower(p.identifier), ':', ''), '-', ''), '.', '') = requested.compact_identifier"
            } else {
                "p.radio_type = requested.radio_type AND p.identifier = requested.identifier"
            }
            val sql = """
                WITH requested($requestColumns) AS (VALUES $values)
                SELECT requested.radio_type AS lookup_request_type,
                       requested.identifier AS lookup_request_identifier,
                       p.*,
                       s.trust_weight AS lookup_source_weight,
                       sg.enabled AS lookup_segment_enabled,
                       sg.trust_weight AS lookup_segment_weight
                FROM requested
                JOIN radio_points p ON $pointPredicate
                LEFT JOIN radio_sources s ON s.id = p.source_id AND s.enabled = 1
                LEFT JOIN radio_source_segment_settings sg ON sg.source_id = p.source_id
                  AND sg.day_key = strftime(
                    '%Y-%m-%d',
                    COALESCE(p.position_observed_at, p.last_seen) / 1000,
                    'unixepoch',
                    'localtime'
                  )
                  AND sg.radio_type = p.radio_type
                ORDER BY requested.radio_type, requested.identifier, p.id
            """.trimIndent()

            db.rawQuery(sql, arguments.toTypedArray()).use { cursor ->
                val typeIndex = cursor.getColumnIndexOrThrow("lookup_request_type")
                val identifierIndex = cursor.getColumnIndexOrThrow("lookup_request_identifier")
                while (cursor.moveToNext()) {
                    val key = radioPointLookupKey(
                        cursor.getString(typeIndex).orEmpty(),
                        cursor.getString(identifierIndex).orEmpty()
                    )
                    if (key !in result) {
                        val point = cursor.toRadioPoint()
                        result[key] = CurrentPointMatch(
                            point = point,
                            sourceTrustWeight = cursor.currentPointSourceTrustWeight(point)
                        )
                    }
                }
            }
        }

        // The composite UNIQUE index handles normal identifiers. Only unresolved MACs need fallback.
        // Stay below SQLite's bind-parameter limit even on unusually dense radio scans.
        requests.chunked(450).forEach { readMatches(it, includeCompactMac = false) }
        val missingLegacyMacs = requests.filter {
            it.compactMac != null && it.key !in result
        }
        if (missingLegacyMacs.isNotEmpty()) {
            missingLegacyMacs.chunked(300).forEach { readMatches(it, includeCompactMac = true) }
        }
        return result
    }

    private fun Cursor.currentPointSourceTrustWeight(point: RadioPointRecord): Double {
        if (point.sourceId == null) return 1.0
        val sourceWeightIndex = getColumnIndexOrThrow("lookup_source_weight")
        if (isNull(sourceWeightIndex)) return 0.0
        var weight = RadioSourceTrustPolicy.normalizeWeight(getDouble(sourceWeightIndex))
        val segmentEnabledIndex = getColumnIndexOrThrow("lookup_segment_enabled")
        if (!isNull(segmentEnabledIndex)) {
            if (getInt(segmentEnabledIndex) == 0) return 0.0
            val segmentWeightIndex = getColumnIndexOrThrow("lookup_segment_weight")
            if (!isNull(segmentWeightIndex)) {
                weight *= RadioSourceTrustPolicy.normalizeWeight(getDouble(segmentWeightIndex))
            }
        }
        return weight
    }

    private fun findPoint(db: SQLiteDatabase, type: String, identifier: String): RadioPointRecord? {
        val canonical = canonicalIdentifier(identifier)
        val exact = db.rawQuery(
            "SELECT * FROM radio_points WHERE radio_type = ? AND identifier = ? LIMIT 1",
            arrayOf(type, canonical)
        ).use { if (it.moveToFirst()) it.toRadioPoint() else null }
        if (exact != null) return exact

        // Older imported databases may contain the same MAC in a compact/hyphen/dotted form.
        // Try a normalized MAC lookup before treating a known radio as unmatched.
        if (type != "wifi" && type != "ble") return null
        val compact = compactRadioMacIdentifier(identifier) ?: return null
        return db.rawQuery(
            "SELECT * FROM radio_points WHERE radio_type = ? " +
                "AND replace(replace(replace(lower(identifier), ':', ''), '-', ''), '.', '') = ? LIMIT 1",
            arrayOf(type, compact)
        ).use { if (it.moveToFirst()) it.toRadioPoint() else null }
    }

    private fun shouldReplacePosition(old: RadioPointRecord, reference: RadioReference, signal: RadioSignal): Boolean {
        // Do not move manually pinned coordinates or trusted imported WiGLE coordinates.
        if (old.positionSource == "manual-edit" || old.positionSource == "wigle-import" ||
            old.positionSource == "neostumbler-import") return false
        if (reference.accuracyMeters !in 1.0..MAX_SIGNAL_SAMPLE_ACCURACY_METERS) return false
        if (old.latitude == null || old.longitude == null) return true
        val accuracy = old.accuracyMeters
        if (accuracy != null && reference.accuracyMeters < accuracy * 0.8) return true
        return isBetterSignalSample(signal.rssi, old.peakRssi, reference.accuracyMeters)
    }

    private fun validReference(r: RadioReference) =
        r.latitude.isFinite() && r.latitude in -90.0..90.0 &&
            r.longitude.isFinite() && r.longitude in -180.0..180.0 &&
            r.accuracyMeters.isFinite() && r.accuracyMeters in 1.0..100_000.0

    private fun Cursor.toOpenCellIdCellRecord() = OpenCellIdCellRecord(
        key = OpenCellIdCellKey(
            radio = getString(getColumnIndexOrThrow("radio")).orEmpty(),
            mcc = getInt(getColumnIndexOrThrow("mcc")),
            mnc = getInt(getColumnIndexOrThrow("mnc")),
            area = getInt(getColumnIndexOrThrow("area")),
            cellId = getLong(getColumnIndexOrThrow("cell_id"))
        ),
        latitude = if (isNull(getColumnIndexOrThrow("latitude"))) null else getDouble(getColumnIndexOrThrow("latitude")),
        longitude = if (isNull(getColumnIndexOrThrow("longitude"))) null else getDouble(getColumnIndexOrThrow("longitude")),
        rangeMeters = if (isNull(getColumnIndexOrThrow("range_m"))) null else getInt(getColumnIndexOrThrow("range_m")),
        samples = getInt(getColumnIndexOrThrow("samples")),
        changeable = getInt(getColumnIndexOrThrow("changeable")) != 0,
        checkedAtMillis = getLong(getColumnIndexOrThrow("checked_at")),
        status = getString(getColumnIndexOrThrow("status")).orEmpty()
    )

    private fun Cursor.toRadioPoint() = RadioPointRecord(
        getLong(getColumnIndexOrThrow("id")),
        getString(getColumnIndexOrThrow("radio_type")),
        getString(getColumnIndexOrThrow("identifier")),
        getString(getColumnIndexOrThrow("label")).orEmpty(),
        getString(getColumnIndexOrThrow("ssid")).orEmpty(),
        getString(getColumnIndexOrThrow("notes")).orEmpty(),
        if (isNull(getColumnIndexOrThrow("latitude"))) null else getDouble(getColumnIndexOrThrow("latitude")),
        if (isNull(getColumnIndexOrThrow("longitude"))) null else getDouble(getColumnIndexOrThrow("longitude")),
        if (isNull(getColumnIndexOrThrow("accuracy"))) null else getDouble(getColumnIndexOrThrow("accuracy")),
        getInt(getColumnIndexOrThrow("last_rssi")),
        getInt(getColumnIndexOrThrow("peak_rssi")),
        getInt(getColumnIndexOrThrow("frequency")),
        getLong(getColumnIndexOrThrow("first_seen")),
        getLong(getColumnIndexOrThrow("last_seen")),
        getInt(getColumnIndexOrThrow("sightings")),
        getString(getColumnIndexOrThrow("position_source")).orEmpty(),
        if (getColumnIndex("source_id") >= 0 && !isNull(getColumnIndexOrThrow("source_id"))) getLong(getColumnIndexOrThrow("source_id")) else null,
        if (getColumnIndex("position_observed_at") >= 0 && !isNull(getColumnIndexOrThrow("position_observed_at"))) getLong(getColumnIndexOrThrow("position_observed_at")) else null,
        if (getColumnIndex("wifi_mld_mac") >= 0 && !isNull(getColumnIndexOrThrow("wifi_mld_mac"))) {
            getString(getColumnIndexOrThrow("wifi_mld_mac"))
        } else null
    )

    private fun Cursor.toHistory() = RadioScanHistoryItem(
        getLong(getColumnIndexOrThrow("id")),
        getLong(getColumnIndexOrThrow("scanned_at")),
        getInt(getColumnIndexOrThrow("wifi_count")),
        getInt(getColumnIndexOrThrow("cell_count")),
        getInt(getColumnIndexOrThrow("ble_count")),
        getInt(getColumnIndexOrThrow("matched_count")),
        if (isNull(getColumnIndexOrThrow("latitude"))) null else getDouble(getColumnIndexOrThrow("latitude")),
        if (isNull(getColumnIndexOrThrow("longitude"))) null else getDouble(getColumnIndexOrThrow("longitude")),
        if (isNull(getColumnIndexOrThrow("accuracy"))) null else getDouble(getColumnIndexOrThrow("accuracy")),
        getString(getColumnIndexOrThrow("mode")).orEmpty(),
        getInt(getColumnIndexOrThrow("recorded")) != 0
    )

    companion object {
        private const val RADIO_HISTORY_MAINTENANCE_INTERVAL = 20L
        private const val DB_NAME = "clear_gps_radio.sqlite"
        private const val DB_VERSION = 27
        private const val OPEN_CELL_OSM_MIN_RADIUS_METERS = 100
        private const val OPEN_CELL_OSM_MAX_RADIUS_METERS = 5_000
        private const val OPEN_CELL_OSM_MAX_ATTEMPTS_PER_DAY = 2
        private const val OPEN_CELL_OSM_STALE_TASK_MILLIS = 15L * 60 * 1_000
        private const val OPEN_CELL_OSM_DAILY_ATTEMPT_WINDOW_MILLIS = 24L * 60 * 60 * 1_000
        private const val OPEN_CELL_OSM_BASE_RETRY_DELAY_MILLIS = 60L * 1_000
        private const val OPEN_CELL_OSM_MIN_RETRY_DELAY_MILLIS = 30L * 1_000
        private const val OPEN_CELL_OSM_MAX_RETRY_DELAY_MILLIS = 6L * 60 * 60 * 1_000
        private const val OPEN_CELL_OSM_NEGATIVE_TTL_MILLIS = 7L * 24 * 60 * 60 * 1_000
        private const val OPEN_CELL_OSM_OBJECT_TTL_MILLIS = 30L * 24 * 60 * 60 * 1_000
        private const val OPEN_CELL_OSM_FAILED_RETRY_DELAY_MILLIS = 24L * 60 * 60 * 1_000
        private const val OPEN_CELL_OSM_QUEUE_RETENTION_MILLIS = 90L * 24 * 60 * 60 * 1_000
        private const val PASSIVE_OBSERVATION_HARD_LIMIT = 500_000
        private const val RADIO_DELETION_UNDO_TTL_MS = 120_000L
        private val PROCESS_UNDO_SESSION_ID = UUID.randomUUID().toString()
        private const val DEFAULT_IMPORTED_ACCURACY_METERS = 250.0
        private const val MAX_SIGNAL_SAMPLE_ACCURACY_METERS = 50.0
        private const val MIN_SIGNAL_POINT_ACCURACY_METERS = 20.0
        private const val FINGERPRINT_HISTORY_AGE_MS = 90L * 24 * 60 * 60 * 1_000L
        private const val SLOW_FINGERPRINT_QUERY_PLAN_THRESHOLD_MS = 500L
        private const val MAX_FINGERPRINT_KEYS = 80
        private const val MAX_FINGERPRINT_SCANS = 250
        private const val FINGERPRINT_CACHE_TTL_NANOS = 5_000_000_000L
        private const val MAX_FINGERPRINT_CACHE_ENTRIES = 4
        private const val MAX_FINGERPRINT_CACHE_SAMPLES = 20_000
        private const val MAX_IMPORT_BYTES = 32 * 1024 * 1024
        private const val MAX_IMPORTED_RADIO_AGE_MS = 365L * 24 * 60 * 60 * 1_000L
        private const val MAX_SQLITE_IMPORT_BYTES = 2L * 1024L * 1024L * 1024L
        private val VALID_TYPES = setOf("wifi", "ble", "cell")
        private val UTC_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        private fun readBounded(input: InputStream, maxBytes: Int): ByteArray {
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxBytes) throw IllegalArgumentException("Файл больше 32 МБ. Разбей WiGLE-экспорт на части и импортируй отдельно.")
                out.write(buffer, 0, count)
            }
            return out.toByteArray()
        }

        private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
            .digest(bytes).joinToString("") { byte -> "%02x".format(Locale.ROOT, byte.toInt() and 0xff) }

        private fun sha256File(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { byte -> "%02x".format(Locale.ROOT, byte.toInt() and 0xff) }
        }

        private fun csvEscape(value: String): String {
            if (value.none { it == ',' || it == '"' || it == '\n' || it == '\r' }) return value
            return "\"" + value.replace("\"", "\"\"") + "\""
        }

        private fun parseCsv(input: String): List<List<String>> {
            val rows = ArrayList<List<String>>()
            var row = ArrayList<String>()
            val field = StringBuilder()
            var quoted = false
            var i = 0
            while (i < input.length) {
                val ch = input[i]
                when {
                    quoted && ch == '"' && i + 1 < input.length && input[i + 1] == '"' -> { field.append('"'); i++ }
                    ch == '"' -> quoted = !quoted
                    ch == ',' && !quoted -> { row.add(field.toString()); field.setLength(0) }
                    (ch == '\n' || ch == '\r') && !quoted -> {
                        if (ch == '\r' && i + 1 < input.length && input[i + 1] == '\n') i++
                        row.add(field.toString()); field.setLength(0)
                        if (row.any { it.isNotBlank() }) rows.add(row)
                        row = ArrayList()
                    }
                    else -> field.append(ch)
                }
                i++
            }
            row.add(field.toString())
            if (row.any { it.isNotBlank() }) rows.add(row)
            return rows
        }

        private fun frequencyToChannel(frequency: Int): Int = when {
            frequency in 2412..2472 -> (frequency - 2407) / 5
            frequency == 2484 -> 14
            frequency in 5000..5895 -> (frequency - 5000) / 5
            frequency in 5955..7115 -> (frequency - 5950) / 5
            else -> 0
        }

    }
}
