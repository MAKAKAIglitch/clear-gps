package org.cleargps

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.net.wifi.ScanResult as WifiScanResult
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthNr
import android.telephony.CellIdentityNr
import android.telephony.TelephonyManager
import org.cleargps.cell.CellSignalMetadata
import org.cleargps.cell.CellTechnology
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

private data class CellObservation(
    val metadata: CellSignalMetadata,
    val rssi: Int
) {
    val type: String get() = metadata.technology.token
    val mcc: String get() = metadata.mcc
    val mnc: String get() = metadata.mnc
    val area: Long get() = metadata.areaCode
    val cellId: Long get() = metadata.cellId

    fun toSignal() = RadioSignal(
        type = "cell",
        identifier = "$type:$mcc:$mnc:$area:$cellId",
        rssi = rssi,
        cellMetadata = metadata
    )
}

private data class TimedRadioSignals(
    val signals: List<RadioSignal>,
    val ageMillis: Long?,
    val bleProtocols: Set<String> = emptySet(),
    val bleDetails: List<String> = emptyList(),
    val wifiScanResults: List<WifiScanResult> = emptyList()
)

private data class BleScanPayload(
    val signals: List<RadioSignal>,
    val protocols: Set<String>,
    val details: List<String>
)

/** Bounded packet window for robust per-beacon RSSI aggregation. */
private class BleRssiAccumulator {
    private val samples = ArrayList<Int>(32)
    private var latestTimestampNanos: Long? = null
    private var referenceRssiAtOneMeterDbm: Int? = null

    fun add(rssi: Int, timestampNanos: Long?, referenceRssi: Int?) {
        if (samples.size < 48) samples += rssi
        if (timestampNanos != null && timestampNanos > 0L) {
            latestTimestampNanos = maxOf(latestTimestampNanos ?: 0L, timestampNanos)
        }
        if (referenceRssi != null && referenceRssi in -100..-20) {
            referenceRssiAtOneMeterDbm = referenceRssi
        }
    }

    fun toSignal(identifier: String): RadioSignal {
        val sorted = samples.sorted()
        val median = if (sorted.isEmpty()) -115.0 else {
            val middle = sorted.size / 2
            if (sorted.size % 2 == 0) (sorted[middle - 1] + sorted[middle]) / 2.0
            else sorted[middle].toDouble()
        }
        val deviations = sorted.map { kotlin.math.abs(it - median) }.sorted()
        val mad = if (deviations.isEmpty()) 6.0 else {
            val middle = deviations.size / 2
            if (deviations.size % 2 == 0) {
                (deviations[middle - 1] + deviations[middle]) / 2.0
            } else deviations[middle].toDouble()
        }
        return RadioSignal(
            type = "ble",
            identifier = identifier,
            rssi = median.roundToInt(),
            observedAtElapsedRealtimeNanos = latestTimestampNanos,
            bleReferenceRssiAtOneMeterDbm = referenceRssiAtOneMeterDbm,
            bleRssiMadDb = mad,
            bleRssiSampleCount = sorted.size
        )
    }
}

private data class ScanSnapshot(
    val signals: List<RadioSignal>,
    val wifiCount: Int,
    val cellCount: Int,
    val bleCount: Int,
    val wifiAgeMillis: Long?,
    val cellAgeMillis: Long?,
    val bleAgeMillis: Long?,
    val bleProtocols: Set<String>,
    val bleDetails: List<String>,
    val collectedAtElapsedRealtimeNanos: Long,
    val wifiRttEstimate: RadioEstimate? = null,
    val wifiRttResponderCount: Int = 0,
    val wifiRttLocatedResponderCount: Int = 0,
    val wifiRttOneSidedMeasurementCount: Int = 0,
    val wifiRttTwoSidedMeasurementCount: Int = 0,
    val wifiRttOneSidedDeviceSupported: Boolean? = null
)

class RadioGeolocationRepository(private val context: Context) {
    private val database = LocalRadioDatabase(context.applicationContext)
    private val prefs = context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
    private val spoofZoneService = SpoofZoneService(context.applicationContext)
    private val applicationContext = context.applicationContext

    /** Releases this repository's SQLite helper when its owning service loop ends. */
    fun close() {
        database.close()
    }

    /**
     * Lets the foreground radio loop sleep until either Android reports fresh Wi-Fi results
     * or its normal scan interval expires. This is passive: it never calls startScan().
     */
    suspend fun waitForWifiScanOrTimeout(
        afterElapsedRealtimeMicros: Long,
        timeoutMillis: Long
    ) {
        require(afterElapsedRealtimeMicros >= 0L)
        require(timeoutMillis >= 0L)
        if (timeoutMillis == 0L) return
        val manager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (manager == null) {
            delay(timeoutMillis)
            return
        }
        val monitor = getWifiScanResultsMonitor(applicationContext)
        if (!monitor.ensureRegistered(manager)) {
            delay(timeoutMillis)
            return
        }
        monitor.awaitSuccessfulResultAfter(afterElapsedRealtimeMicros, timeoutMillis)
    }

    suspend fun scan(
        record: Boolean,
        reference: RadioReference?,
        mode: String,
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean,
        awaitFreshWifiScan: Boolean = true
    ): RadioLookupResult = coroutineScope {
        val scanStartedAtNanos = System.nanoTime()
        DiagnosticLogStore.log(context, "RADIO", "Сканирование начато; mode=$mode, Wi-Fi=$useWifi, соты=$useCells, BLE=$useBle, запись=$record")
        // Only the short hardware-capture phase is serialized. Once a snapshot is captured,
        // database lookups, fusion and persistence can overlap with the next scan.
        val fineLocationGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val precisePermissionHint = if (RadioPermissionPolicy.shouldExplainPreciseLocationRequirement(
                fineLocationGranted = fineLocationGranted,
                useWifi = useWifi,
                useCells = useCells,
                useBle = useBle
            )) {
            " Precise location permission is required for this app to use nearby Wi‑Fi, cellular and Bluetooth identifiers for positioning. Grant Precise location in app permissions. Radio-only mode still does not request GPS fixes."
        } else ""
        val wifiLocationHint = if (useWifi && !isSystemLocationEnabled()) {
            " Wi‑Fi scanning is unavailable because Android system Location is turned off. Turn on Location to allow Android to provide nearby access-point scan results."
        } else ""
        val snapshotStartedAtNanos = System.nanoTime()
        val snapshot = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectSnapshot(
                    useWifi = useWifi,
                    useCells = useCells,
                    useBle = useBle,
                    passiveBleOnly = mode == "radio" || mode == "radio_obd2",
                    awaitFreshWifiScan = awaitFreshWifiScan
                )
            }
        }
        val snapshotDurationMillis = ((System.nanoTime() - snapshotStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        DiagnosticLogStore.log(context, "RADIO_SCAN", "Сбор радиосводки=" + snapshotDurationMillis + " мс; сигналов=" + snapshot.signals.size + " (Wi-Fi=" + snapshot.wifiCount + ", соты=" + snapshot.cellCount + ", BLE=" + snapshot.bleCount + "); ожидание свежего Wi-Fi=" + awaitFreshWifiScan)
        if (snapshot.wifiRttResponderCount > 0 || snapshot.wifiRttEstimate != null) {
            DiagnosticLogStore.log(context, "RADIO_WIFI_RTT", "RTT responders=" + snapshot.wifiRttResponderCount + ", координат LCI=" + snapshot.wifiRttLocatedResponderCount + ", оценка=" + (snapshot.wifiRttEstimate != null) + ", RTT one-sided=" + snapshot.wifiRttOneSidedMeasurementCount + ", two-sided=" + snapshot.wifiRttTwoSidedMeasurementCount + ", one-sided на устройстве=" + (snapshot.wifiRttOneSidedDeviceSupported?.toString() ?: "unknown"))
        }
        val localSourceEnabled = prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_LOCAL_ENABLED, true)
        val beaconSourceEnabled = prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true)
        val openCellIdSourceEnabled = prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true)
        val safeMode = CrashLoopGuard.isSafeModeActive(context)
        spoofZoneService.refreshPolicy()
        val safeReference = if (mode == "radio" || mode == "radio_obd2") null else reference
        val trustedPhysicalFix = spoofZoneService.lastTrustedPhysicalFix()
        val preferredPosition = safeReference?.let {
            Triple(it.latitude, it.longitude, it.accuracyMeters)
        } ?: trustedPhysicalFix?.let {
            Triple(it.latitude, it.longitude, it.accuracyMeters)
        }
        val preferredPositionBlocked = preferredPosition?.let { (latitude, longitude, accuracy) ->
            spoofZoneService.assess(latitude, longitude, accuracy).blocksRadioData
        } == true
        val excludeCoordinate: (Double, Double, Double?) -> Boolean = { latitude, longitude, accuracy ->
            spoofZoneService.assess(latitude, longitude, accuracy).blocksRadioData
        }

        // Independent local catalogues start together. Awaiting one source does not prevent
        // the other from querying SQLite on its own IO worker.
        val localEvaluationTask = async(Dispatchers.IO) {
            val startedAtNanos = System.nanoTime()
            val preferredEvaluation = if (
                localSourceEnabled && !preferredPositionBlocked && (useWifi || useBle)
            ) {
                database.evaluatePosition(
                    signals = snapshot.signals.filter { it.type == "wifi" || it.type == "ble" },
                    useWifi = useWifi,
                    useCells = false,
                    useBle = useBle,
                    excludeCoordinate = excludeCoordinate
                )
            } else null
            // Cell fingerprints are a fallback only. Unknown Wi-Fi/BLE transmitters do not
            // make the preferred pass usable: evaluation needs mapped coordinates or a
            // matching historical fingerprint.
            val cellFallbackEvaluation = if (
                localSourceEnabled && useCells && !preferredPositionBlocked &&
                RadioSourcePriorityPolicy.shouldUseCellFallback(
                    preferredEvaluation?.estimate != null || snapshot.wifiRttEstimate != null
                )
            ) {
                database.evaluatePosition(
                    signals = snapshot.signals.filter { it.type == "cell" },
                    useWifi = false,
                    useCells = true,
                    useBle = false,
                    excludeCoordinate = excludeCoordinate
                )
            } else null
            val selectedEvaluation = preferredEvaluation?.takeIf { it.estimate != null }
                ?: cellFallbackEvaluation
                ?: preferredEvaluation
            Triple(preferredEvaluation, cellFallbackEvaluation, selectedEvaluation) to
                ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        }
        val openCellIdTask = async(Dispatchers.IO) {
            val startedAtNanos = System.nanoTime()
            var matchedRows = 0
            val estimate = if (openCellIdSourceEnabled && useCells && !safeMode && !preferredPositionBlocked) {
                val evidence = snapshot.signals.asSequence()
                    .filter { it.type == "cell" }
                    .mapNotNull { signal ->
                        val key = OpenCellIdCellKey.fromRadioSignal(signal) ?: return@mapNotNull null
                        val record = database.getOpenCellIdCell(key) ?: return@mapNotNull null
                        signal to record
                    }.toList()
                matchedRows = evidence.size
                OpenCellIdPositionEstimator.estimate(evidence)
            } else null
            Triple(
                estimate,
                matchedRows,
                ((System.nanoTime() - startedAtNanos) / 1_000_000L).coerceAtLeast(0L)
            )
        }
        val (localEvaluations, localDbStageDurationMillis) = localEvaluationTask.await()
        val (preferredLocalEvaluation, cellFallbackEvaluation, localEvaluation) = localEvaluations
        val preferredDatabaseEstimateAvailable = preferredLocalEvaluation?.estimate != null
        if (localEvaluation == null) {
            val skipReason = when {
                !localSourceEnabled -> "источник локальной БД выключен"
                preferredPositionBlocked -> "предпочтительная позиция попала в зону исключения"
                else -> "неизвестно"
            }
            DiagnosticLogStore.log(context, "RADIO_DB", "Локальный поиск пропущен: " + skipReason + "; проверка условий=" + localDbStageDurationMillis + " мс")
        }
        fun logLocalPass(label: String, evaluation: RadioPositionEvaluation?) {
            if (evaluation == null) return
            DiagnosticLogStore.log(
                context,
                "RADIO_DB",
                "$label: активных сигналов=${evaluation.candidateSignalCount}, " +
                    "известно=${evaluation.matchCounts.knownRadios}, " +
                    "с координатами=${evaluation.matchCounts.usableCoordinateRadios}, " +
                    "оценка=${evaluation.estimate != null}, SQLite=${evaluation.pointLookupDurationMillis} мс, " +
                    "fingerprint SQL=${evaluation.fingerprintQueryDurationMillis} мс, " +
                    "fallback=${evaluation.fallbackEstimateDurationMillis} мс"
            )
        }
        logLocalPass("Приоритетный проход Wi-Fi/BLE", preferredLocalEvaluation)
        logLocalPass("Резервный проход Cell", cellFallbackEvaluation)
        val localEstimateWithFreshness = localEvaluation?.estimate?.let { candidate ->
            val stalePenalty = RadioFixReliability.contributingAgePenaltyMeters(
                matchedRadioTypes = candidate.matchedRadioTypes,
                matchedRadioIdentifiers = candidate.matchedRadioIdentifiers,
                matchedCount = candidate.matchedCount,
                wifiAgeMillis = snapshot.wifiAgeMillis,
                cellAgeMillis = snapshot.cellAgeMillis,
                bleAgeMillis = snapshot.bleAgeMillis
            )
            val oldestEvidenceAgeMillis = RadioFixReliability.oldestContributingAgeMillis(
                matchedRadioTypes = candidate.matchedRadioTypes,
                wifiAgeMillis = snapshot.wifiAgeMillis,
                cellAgeMillis = snapshot.cellAgeMillis,
                bleAgeMillis = snapshot.bleAgeMillis
            ) ?: 0L
            val evidenceTimestamp = (System.currentTimeMillis() - oldestEvidenceAgeMillis).coerceAtLeast(0L)
            candidate.copy(
                updatedAt = evidenceTimestamp,
                accuracyMeters = (candidate.accuracyMeters + stalePenalty).coerceAtMost(50_000.0),
                measurementElapsedRealtimeNanos =
                    RadioMeasurementTimestampPolicy.oldestMatchingEvidenceTimestampNanos(
                        signals = snapshot.signals,
                        matchedRadioIdentifiers = candidate.matchedRadioIdentifiers,
                        collectedAtElapsedRealtimeNanos = snapshot.collectedAtElapsedRealtimeNanos
                    )
            )
        }

        // Build one normalized radio snapshot for both the short-lived cache and the
        // network fallback. BeaconDB is a geolocation service, not a downloadable database.
        val beaconCellSignals = snapshot.signals.filter { it.type == "cell" }
        val beaconRequest = BeaconDbRequest(
            cells = beaconCellSignals.mapNotNull {
                BeaconDbProtocol.cellFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos)
            },
            wifiAccessPoints = snapshot.signals.mapNotNull {
                BeaconDbProtocol.wifiFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos)
            },
            bluetoothBeacons = snapshot.signals.mapNotNull {
                BeaconDbProtocol.bluetoothFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos)
            }
        ).normalized()
        val beaconUnsupportedCellCount =
            (beaconCellSignals.size - beaconRequest.cells.size).coerceAtLeast(0)
        val beaconCachedResult = if (beaconSourceEnabled && !safeMode && !preferredPositionBlocked) {
            BeaconDbClient.lookupCached(beaconRequest, beaconUnsupportedCellCount)
        } else null

        // OpenCellID's independent lookup has been running alongside the primary SQLite
        // fingerprint query since the snapshot became available.
        val (openCellIdEstimate, openCellIdMatchedRows, openCellIdDurationMillis) = openCellIdTask.await()
        DiagnosticLogStore.log(context, "RADIO_DB", "Локальный каталог OpenCellID: совпавших записей=" + openCellIdMatchedRows + ", оценка=" + (openCellIdEstimate != null) + ", время=" + openCellIdDurationMillis + " мс" + if (openCellIdSourceEnabled && useCells && !safeMode && !preferredPositionBlocked) "" else "; поиск пропущен по условиям")

        // Avoid counting the same live cell identifiers through multiple catalogues.
        val beaconCachedHasPreferredRadioData =
            beaconCachedResult?.wifiAccessPoints?.isNotEmpty() == true ||
                beaconCachedResult?.bluetoothBeacons?.isNotEmpty() == true
        val preferredNonCellEstimateInUse =
            preferredDatabaseEstimateAvailable ||
                beaconCachedHasPreferredRadioData ||
                snapshot.wifiRttEstimate != null
        val primaryEstimateAlreadyUsesCells =
            localEstimateWithFreshness?.matchedRadioTypes?.contains("cell") == true ||
                beaconCachedResult?.cells?.isNotEmpty() == true

        // The locally calculated cell-site catalogue is matched by exact Android cell identity
        // and never triggers a network lookup.
        val localCellSiteStartedAtNanos = System.nanoTime()
        var localCellSiteIdentityCount = 0
        var localCellSiteMatchCount = 0
        val localCellSiteEstimate = if (
            localSourceEnabled && useCells && !safeMode && !preferredPositionBlocked &&
            RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredNonCellEstimateAvailable = preferredDatabaseEstimateAvailable,
                preferredExternalEstimateAvailable =
                    beaconCachedHasPreferredRadioData || snapshot.wifiRttEstimate != null,
                primaryEstimateAlreadyUsesCells = primaryEstimateAlreadyUsesCells
            )
        ) {
            withContext(Dispatchers.IO) {
                val cellSignals = snapshot.signals.filter { it.type == "cell" }
                val identities = cellSignals.mapNotNull { it.cellMetadata?.toIdentity() }
                localCellSiteIdentityCount = identities.size
                val sitesByIdentity = database.findCellSitesForIdentities(identities)
                val evidence = cellSignals.mapNotNull { signal ->
                    val identity = signal.cellMetadata?.toIdentity() ?: return@mapNotNull null
                    sitesByIdentity[identity.stableKey]?.let { signal to it }
                }
                localCellSiteMatchCount = evidence.size
                synchronized(LOCAL_CELL_SITE_ESTIMATOR_LOCK) {
                    LocalCellSitePositionEstimator.estimate(evidence)
                }
            }
        } else {
            synchronized(LOCAL_CELL_SITE_ESTIMATOR_LOCK) {
                LocalCellSitePositionEstimator.reset()
            }
            null
        }
        val localCellSiteDurationMillis = ((System.nanoTime() - localCellSiteStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        DiagnosticLogStore.log(context, "RADIO_DB", "Локальная база вышек: кандидатов-сот=" + localCellSiteIdentityCount + ", совпадений=" + localCellSiteMatchCount + ", оценка=" + (localCellSiteEstimate != null) + ", время=" + localCellSiteDurationMillis + " мс" + if (localSourceEnabled && useCells && !safeMode && !preferredPositionBlocked && RadioSourcePriorityPolicy.shouldUseCellSiteCatalogue(
                preferredDatabaseEstimateAvailable,
                beaconCachedHasPreferredRadioData || snapshot.wifiRttEstimate != null,
                primaryEstimateAlreadyUsesCells
            )) "" else "; поиск пропущен: приоритетная Wi-Fi/BLE-оценка уже доступна, сотовый источник учтён или условия не выполнены")

        // OpenCellID and the local site catalogue may describe the same physical towers.
        // Select one catalogue estimate instead of double-counting correlated cell evidence.
        val selectedCellCatalogueEstimate = when {
            primaryEstimateAlreadyUsesCells -> null
            localCellSiteEstimate != null &&
                (openCellIdEstimate == null ||
                    localCellSiteEstimate.accuracyMeters <= openCellIdEstimate.accuracyMeters) ->
                "cell-sites-local" to localCellSiteEstimate
            openCellIdEstimate != null -> "opencellid" to openCellIdEstimate
            else -> null
        }

        // If local SQLite/fingerprint and local cell catalogues cannot produce a fix,
        // actively ask BeaconDB using the current radio snapshot. A persistent cooldown
        // prevents repeated scans from flooding the service; user consent is rechecked by
        // NetworkGate immediately before the HTTPS request.
        val beaconResultForFusion = beaconCachedResult ?: if (
            beaconSourceEnabled &&
            !safeMode &&
            !preferredPositionBlocked &&
            (preferredPosition == null || mode == "radio" || mode == "radio_obd2") &&
            localEstimateWithFreshness == null &&
            selectedCellCatalogueEstimate == null &&
            beaconRequest.canLookup() &&
            prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
            NetworkAccessPolicy.hasValidatedInternet(context)
        ) {
            lookupBeaconDbFallback(beaconRequest, beaconUnsupportedCellCount)
        } else {
            if (beaconSourceEnabled && localEstimateWithFreshness == null &&
                selectedCellCatalogueEstimate == null && beaconRequest.canLookup() &&
                !NetworkAccessPolicy.hasValidatedInternet(context)
            ) {
                DiagnosticLogStore.log(context, "BEACONDB", "Резервный запрос пропущен: нет проверенного интернет-соединения", "WARN")
            }
            null
        }

        val sourceEstimates = buildList {
            localEstimateWithFreshness
                ?.takeIf { estimate ->
                    !preferredNonCellEstimateInUse ||
                        estimate.matchedRadioTypes.any { it == "wifi" || it == "ble" }
                }
                ?.let { estimate ->
                val classification = RadioSourceTrustPolicy.classifyLocalFingerprint(
                    estimate.matchedRadioTypes
                )
                add(
                    RadioPositionFusion.SourceEstimate(
                        classification.first,
                        estimate,
                        trustWeight = classification.second
                    )
                )
            }
            snapshot.wifiRttEstimate?.let { rttEstimate ->
                val trustWeight = if (rttEstimate.accuracyMeters >= 250.0) 0.4 else 0.85
                add(RadioPositionFusion.SourceEstimate("wifi-rtt-lci", rttEstimate, trustWeight = trustWeight))
            }
            selectedCellCatalogueEstimate?.let { (source, cellEstimate) ->
                add(
                    RadioPositionFusion.SourceEstimate(
                        source,
                        cellEstimate,
                        trustWeight = if (source == "cell-sites-local") 0.20 else 0.30
                    )
                )
            }
            beaconResultForFusion
                ?.takeIf { cachedResult ->
                    cachedResult.wifiAccessPoints.isNotEmpty() ||
                        cachedResult.bluetoothBeacons.isNotEmpty() ||
                        RadioSourcePriorityPolicy.shouldIncludeCellOnlyBeaconDb(
                            preferredNonCellEstimateInUse,
                            anotherCellEstimateAvailable =
                                primaryEstimateAlreadyUsesCells || selectedCellCatalogueEstimate != null
                        )
                }
                ?.let { cachedResult ->
                cachedResult.coordinate?.let { coordinate ->
                    val cacheAgePenalty = (cachedResult.cacheAgeMillis / 60_000.0) * 10.0
                    val beaconEstimate = RadioEstimate(
                        latitude = coordinate.latitude,
                        longitude = coordinate.longitude,
                        accuracyMeters = (coordinate.accuracyMeters + cacheAgePenalty).coerceAtMost(100_000.0),
                        updatedAt = cachedResult.queriedAtMillis,
                        fingerprint = "beacondb-cache",
                        fallbackUsed = true,
                        matchedCount = (
                            cachedResult.cells.size +
                                cachedResult.wifiAccessPoints.size +
                                cachedResult.bluetoothBeacons.size
                        ).coerceAtLeast(1),
                        matchedRadioTypes = buildSet {
                            if (cachedResult.cells.isNotEmpty()) add("cell")
                            if (cachedResult.wifiAccessPoints.isNotEmpty()) add("wifi")
                            if (cachedResult.bluetoothBeacons.isNotEmpty()) add("ble")
                        },
                        contributingSources = setOf("beacondb")
                    )
                    add(
                        RadioPositionFusion.SourceEstimate(
                            "beacondb",
                            beaconEstimate,
                            trustWeight = RadioSourceTrustPolicy.beaconDbTrustWeight(
                                beaconEstimate.matchedRadioTypes
                            )
                        )
                    )
                }
            }
        }
        // Apply provider-specific empirical correction factors learned only from time-aligned,
        // high-quality Android GNSS references. The raw estimates remain available for training.
        val rawCombinedEstimate = if (preferredPositionBlocked) null else RadioPositionFusion.combine(sourceEstimates)
        val calibrationModels = withContext(Dispatchers.IO) {
            sourceEstimates.associate { it.source to database.getAccuracyCalibrationModel(it.source) }
        }
        val calibratedSourceEstimates = sourceEstimates.map { source ->
            source.copy(estimate = source.estimate.copy(
                accuracyMeters = RadioAccuracyCalibration.apply(
                    source.estimate.accuracyMeters, calibrationModels[source.source]
                )
            ))
        }
        val fusionStartedAtNanos = System.nanoTime()
        val calibratedCombinedEstimate = if (preferredPositionBlocked) null
            else RadioPositionFusion.combine(calibratedSourceEstimates)
        val fusionCalibrationModel = withContext(Dispatchers.IO) {
            database.getAccuracyCalibrationModel(RadioAccuracyCalibration.FUSION_PROVIDER)
        }
        val combinedEstimate = calibratedCombinedEstimate?.let { combined ->
            combined.copy(accuracyMeters = RadioAccuracyCalibration.apply(
                combined.accuracyMeters, fusionCalibrationModel
            ))
        }
        val fusionDurationMillis =
            ((System.nanoTime() - fusionStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        val snapshotProcessingAgeMillis =
            ((SystemClock.elapsedRealtimeNanos() - snapshot.collectedAtElapsedRealtimeNanos) / 1_000_000L)
                .coerceAtLeast(0L)
        DiagnosticLogStore.log(
            context,
            "RADIO_FUSION",
            "Источников оценки=${sourceEstimates.size}, локальная БД вышек: совпадений=${localCellSiteEstimate?.matchedCount ?: 0}, " +
                "fusion=${fusionDurationMillis} мс, обработка после сбора сводки=${snapshotProcessingAgeMillis} мс; " +
                "кандидаты=" + sourceEstimates.joinToString("; ") { source ->
                    "${source.source}[типы=${source.estimate.matchedRadioTypes.sorted().joinToString("+")}, " +
                        "погрешность=${source.estimate.accuracyMeters.toInt()}м, доверие=${source.trustWeight}]"
                }
        )
        val combinedEstimateBlocked = combinedEstimate?.let {
            spoofZoneService.assess(it.latitude, it.longitude, it.accuracyMeters).blocksRadioData
        } == true
        val estimate = combinedEstimate?.takeUnless { combinedEstimateBlocked }
        val selectedPositionAvailable = preferredPosition != null || estimate != null
        val radioDataAllowed = !preferredPositionBlocked && !combinedEstimateBlocked &&
            (selectedPositionAvailable || !spoofZoneService.requiresKnownPositionForRadioWrite())
        // Match counts come from the same local SQLite snapshot as the estimate above.
        // Do not issue a second set of point/source-trust queries for this scan.
        val matchCounts = if (localSourceEnabled && radioDataAllowed) {
            RadioMatchCounts(
                knownRadios = (preferredLocalEvaluation?.matchCounts?.knownRadios ?: 0) +
                    (cellFallbackEvaluation?.matchCounts?.knownRadios ?: 0),
                usableCoordinateRadios =
                    (preferredLocalEvaluation?.matchCounts?.usableCoordinateRadios ?: 0) +
                        (cellFallbackEvaluation?.matchCounts?.usableCoordinateRadios ?: 0)
            )
        } else RadioMatchCounts(0, 0)

        // A radio scan inside a manual spoof zone or airport exclusion radius must not
        // contribute to fingerprints, replay capture, local point rows or scan-history fixes.
        if (radioDataAllowed) {
            try {
                GnssReplayRecorder.recordRadioSnapshot(
                    context, SystemClock.elapsedRealtimeNanos(), snapshot.signals
                )
            } catch (_: RuntimeException) {
                // Replay recording must never interrupt live positioning.
            }
        }
        val referenceForRecord = safeReference?.takeUnless {
            spoofZoneService.assess(it.latitude, it.longitude, it.accuracyMeters).blocksRadioData
        }
        // Use only the trust engine's explicitly accepted physical GPS fix as calibration truth.
        // This also works in radio-only mode without promoting GPS into the radio estimate.
        val calibrationReferenceCandidate = trustedPhysicalFix?.let {
            RadioReference(
                latitude = it.latitude,
                longitude = it.longitude,
                accuracyMeters = it.accuracyMeters,
                source = "trusted-gps",
                measurementElapsedRealtimeNanos = it.elapsedRealtimeNanos
            )
        }
        val calibrationReference = calibrationReferenceCandidate?.takeUnless {
            spoofZoneService.assess(it.latitude, it.longitude, it.accuracyMeters).blocksRadioData
        }
        // Manual anchors, cached provider results, stale radio evidence and low-quality GNSS
        // are never used as calibration truth.
        if (radioDataAllowed && calibrationReference != null &&
            RadioAccuracyCalibration.isTrustedReference(calibrationReference)
        ) {
            val fusionTrainingEstimate = rawCombinedEstimate?.takeIf {
                RadioAccuracyCalibration.isFusionTimeAligned(
                    calibrationReference, it, sourceEstimates
                )
            }
            val candidates = sourceEstimates.map { it.source to it.estimate } +
                listOfNotNull(fusionTrainingEstimate?.let {
                    RadioAccuracyCalibration.FUSION_PROVIDER to it
                })
            val accepted = candidates.filter { (_, candidate) ->
                RadioAccuracyCalibration.isTimeAligned(calibrationReference, candidate)
            }
            if (accepted.isNotEmpty()) withContext(Dispatchers.IO) {
                accepted.forEach { (provider, candidate) ->
                    val errorBound = RadioAccuracyCalibration.conservativeErrorBoundMeters(
                        candidate, calibrationReference
                    ) ?: return@forEach
                    database.recordAccuracyCalibrationSample(
                        provider = provider, predictedAccuracyMeters = candidate.accuracyMeters,
                        errorBoundMeters = errorBound,
                        referenceLatitude = calibrationReference.latitude,
                        referenceLongitude = calibrationReference.longitude
                    )
                }
            }
        }
        val recordSignals = snapshot.signals.map { signal ->
            val metadata = signal.cellMetadata ?: return@map signal
            if (metadata.timingAdvanceValue == null) return@map signal
            val modemTime = signal.observedAtElapsedRealtimeNanos
            val coordinateTime = referenceForRecord?.measurementElapsedRealtimeNanos
            val deltaMillis = if (modemTime != null && modemTime > 0L &&
                coordinateTime != null && coordinateTime > 0L
            ) {
                (maxOf(modemTime, coordinateTime) - minOf(modemTime, coordinateTime)) / 1_000_000L
            } else null
            signal.copy(cellMetadata = metadata.copy(timingAdvancePositionDeltaMillis = deltaMillis))
        }
        val recordStartedAtNanos = System.nanoTime()
        val recorded = withContext(Dispatchers.IO) {
            database.recordScan(
                signals = recordSignals,
                reference = referenceForRecord,
                estimate = estimate,
                mode = mode,
                wifiCount = snapshot.wifiCount,
                cellCount = snapshot.cellCount,
                bleCount = snapshot.bleCount,
                shouldRecord = record,
                allowRadioWrite = radioDataAllowed
            )
        }
        val recordDurationMillis = ((System.nanoTime() - recordStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        DiagnosticLogStore.log(context, "RADIO_DB", "Запись результата в SQLite=" + recordDurationMillis + " мс; записано=" + recorded + ", запрошена запись=" + record + ", запись разрешена=" + radioDataAllowed)
        if (record && radioDataAllowed && referenceForRecord != null &&
            snapshot.cellCount > 0 && recorded > 0
        ) {
            CellSiteRecalculationScheduler.enqueue(context)
        }
        prefs.edit()
            .putInt(ClearGpsPreferences.KEY_LAST_WIFI_COUNT, snapshot.wifiCount)
            .putInt(ClearGpsPreferences.KEY_LAST_CELL_COUNT, snapshot.cellCount)
            .putInt(ClearGpsPreferences.KEY_LAST_BLE_COUNT, snapshot.bleCount)
            .putLong(ClearGpsPreferences.KEY_LAST_SCAN_AT, System.currentTimeMillis())
            .putInt(ClearGpsPreferences.KEY_LAST_RECORDED_COUNT, recorded)
            .apply()
        if (estimate != null) saveEstimate(context, estimate)

        val protocolSummary = snapshot.bleProtocols.sorted().joinToString(", ")
        val summary = buildList {
            if (snapshot.wifiCount > 0) add("${snapshot.wifiCount} Wi‑Fi")
            if (snapshot.cellCount > 0) add("${snapshot.cellCount} сот")
            if (snapshot.bleCount > 0) add("${snapshot.bleCount} BLE-идентификаторов")
            if (snapshot.bleProtocols.isNotEmpty()) add("форматы BLE: $protocolSummary")
            snapshot.bleDetails.take(4).forEach { add(it) }
        }.joinToString(", ").ifBlank { "радиосигналы не обнаружены" }
        val message = when {
            snapshot.signals.isEmpty() && snapshot.bleProtocols.isNotEmpty() -> {
                val beaconDetails = snapshot.bleDetails.take(4)
                    .joinToString(prefix = " Данные маяков: ", separator = "; ")
                "Обнаружены BLE-кадры ($protocolSummary), но среди них нет постоянного идентификатора, пригодного для радиопозиционирования." +
                    beaconDetails
            }
            snapshot.signals.isEmpty() ->
                "Сканирование завершено, но Android не вернул доступных радиосигналов. Проверь разрешения, включённые радио, системную геолокацию и ограничения Android."
            estimate != null -> {
                val sourceTitles = estimate.contributingSources.map { source ->
                    when (source) {
                        "local" -> "локальная БД"
                        "local-cell-fingerprint" -> "локальный сотовый fingerprint"
                        "beacondb" -> "BeaconDB (кэш)"
                        "opencellid" -> "OpenCellID (кэш вышек)"
                        "cell-sites-local" -> "локальная база вышек"
                        "wifi-rtt-lci" -> "Wi-Fi RTT (координаты точек доступа)"
                        else -> source
                    }
                }
                val sourcesText = sourceTitles.joinToString(" + ").ifBlank { "доступные радиоданные" }
                val conflictHint = if (estimate.sourceConflictDetected) {
                    " Источники не согласовались; выбран наиболее надёжный вариант, погрешность увеличена."
                } else ""
                "Сканирование завершено: $summary. Комбинированная оценка: $sourcesText. " +
                    "Совпадений: ${estimate.matchedCount}; погрешность ±${estimate.accuracyMeters.toInt()} м.$conflictHint"
            }
            else ->
                "Сканирование завершено: $summary. Совпадений идентификаторов в локальной базе: ${matchCounts.knownRadios}; " +
                    "совпадений локального каталога вышек: ${localCellSiteEstimate?.matchedCount ?: 0}; " +
                    "пригодных координатных записей: ${matchCounts.usableCoordinateRadios}. " +
                    "Координата не построена: может не хватать согласованных координатных точек или совпадения неоднозначны."
        }
        val cacheAgeHints = buildList {
            snapshot.wifiAgeMillis
                ?.takeIf { it > RadioFixReliability.WIFI_FRESH_AGE_MS }
                ?.let { add("Wi‑Fi: кэш ${it / 1_000} с") }
            snapshot.cellAgeMillis
                ?.takeIf { it > RadioFixReliability.CELL_INFO_FRESH_AGE_MS }
                ?.let { add("соты: кэш ${it / 1_000} с") }
            snapshot.bleAgeMillis
                ?.takeIf { it > RadioFixReliability.BLE_FRESH_AGE_MS }
                ?.let { add("Bluetooth: кэш ${it / 1_000} с") }
        }.takeIf { it.isNotEmpty() }
            ?.joinToString(prefix = " Используется кэш радиосигналов (", postfix = "); погрешность увеличена.")
            .orEmpty()
        val fullMessage = message + cacheAgeHints + precisePermissionHint + wifiLocationHint
        val totalScanDurationMillis = ((System.nanoTime() - scanStartedAtNanos) / 1_000_000L).coerceAtLeast(0L)
        DiagnosticLogStore.log(
            context, "RADIO",
            "Сканирование завершено за " + totalScanDurationMillis + " мс: сбор=" + snapshotDurationMillis + " мс, локальная БД=" + localDbStageDurationMillis + " мс, OpenCellID=" + openCellIdDurationMillis + " мс, база вышек=" + localCellSiteDurationMillis + " мс, fusion=" + fusionDurationMillis + " мс, запись SQLite=" + recordDurationMillis + " мс; " +
            "Wi-Fi=${snapshot.wifiCount}, соты=${snapshot.cellCount}, BLE=${snapshot.bleCount}, " +
                "Wi-Fi RTT responders=${snapshot.wifiRttResponderCount}, координат=${snapshot.wifiRttLocatedResponderCount}, " +
                "Wi-Fi age=${snapshot.wifiAgeMillis?.div(1_000) ?: "unknown"}s, cell age=${snapshot.cellAgeMillis?.div(1_000) ?: "unknown"}s, " +
                "BLE age=${snapshot.bleAgeMillis?.div(1_000) ?: "unknown"}s, " +
                (estimate?.let { "оценка есть, источники=${it.contributingSources.joinToString("+")}, совпадений=${it.matchedCount}, точность≈${it.accuracyMeters.toInt()} м, конфликт=${it.sourceConflictDetected}" }
                    ?: "координата не рассчитана")
        )
        prefs.edit()
            .putString(ClearGpsPreferences.KEY_LAST_SCAN_MESSAGE, fullMessage)
            .putBoolean(ClearGpsPreferences.KEY_LAST_SCAN_HAS_ESTIMATE, estimate != null)
            .apply()
        RadioLookupResult(
            estimate, snapshot.wifiCount, snapshot.cellCount, snapshot.bleCount,
            RadioFixReliability.isAllRadioDataCached(
                wifiCount = snapshot.wifiCount,
                wifiAgeMillis = snapshot.wifiAgeMillis,
                cellCount = snapshot.cellCount,
                cellAgeMillis = snapshot.cellAgeMillis,
                bleCount = snapshot.bleCount,
                bleAgeMillis = snapshot.bleAgeMillis
            ),
            fullMessage, estimate?.matchedCount ?: 0, recorded,
            matchCounts.knownRadios, matchCounts.usableCoordinateRadios,
            snapshot.signals
        )
    }

    /**
     * Capture a radio snapshot for an explicitly enabled replay without calculating or persisting
     * a radio-derived position. The snapshot mutex protects only shared Android scan state.
     */
    suspend fun captureReplaySnapshot(
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean
    ): Int {
        if (!GnssReplayRecorder.isRecording(context)) return 0
        spoofZoneService.refreshPolicy()
        val trustedFix = spoofZoneService.lastTrustedPhysicalFix() ?: return 0
        if (spoofZoneService.assess(
                trustedFix.latitude, trustedFix.longitude, trustedFix.accuracyMeters
            ).blocksRadioData
        ) return 0
        val snapshot = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectSnapshot(useWifi = useWifi, useCells = useCells, useBle = useBle)
            }
        }
        if (GnssReplayRecorder.isRecording(context) && snapshot.signals.isNotEmpty()) {
            GnssReplayRecorder.recordRadioSnapshot(
                context, SystemClock.elapsedRealtimeNanos(), snapshot.signals
            )
        }
        return snapshot.signals.size
    }


    /**
     * Updates approved external radio sources while location monitoring is active.
     * BeaconDB returns a geolocation estimate (not a downloadable database) kept in its
     * bounded memory cache. OpenCellID records are persisted in the separate SQLite table.
     * Neither response is written into local training fingerprints.
     */
    suspend fun capturePassiveRadioSnapshot(
        location: android.location.Location,
        sourceId: Long,
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean
    ): Set<String> {
        if (!prefs.getBoolean(ClearGpsPreferences.KEY_PASSIVE_RADIO_CAPTURE_ENABLED, false) ||
            !PowerPolicy.canRunPassiveCapture(context) ||
            CrashLoopGuard.isSafeModeActive(context)
        ) return emptySet()

        spoofZoneService.refreshPolicy()
        if (spoofZoneService.assess(
                location.latitude, location.longitude, location.accuracy.toDouble()
            ).blocksRadioData
        ) return emptySet()

        val snapshot = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectSnapshot(
                    useWifi = useWifi,
                    useCells = useCells,
                    useBle = useBle,
                    refreshCellInfo = false,
                    passiveBleOnly = true
                )
            }
        }
        val filtered = snapshot.signals.filter { signal ->
            when (signal.type) {
                "wifi" -> useWifi && signal.rssi >= PassiveRadioCapturePolicy.WIFI_MIN_RSSI_DBM
                "cell" -> useCells && signal.rssi >= PassiveRadioCapturePolicy.CELL_MIN_RSSI_DBM
                "ble" -> useBle && signal.rssi >= PassiveRadioCapturePolicy.BLE_MIN_RSSI_DBM &&
                    (signal.identifier.startsWith("ibeacon:", true) ||
                        signal.identifier.startsWith("eddystone-uid:", true))
                else -> false
            }
        }.distinctBy { it.type + "|" + it.identifier }
        if (filtered.isEmpty()) return emptySet()

        val reference = RadioReference(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracy.toDouble(),
            source = "passive-gps",
            measurementElapsedRealtimeNanos = location.elapsedRealtimeNanos.takeIf { it > 0L }
        )
        val recorded = withContext(Dispatchers.IO) {
            database.recordScan(
                signals = filtered,
                reference = reference,
                estimate = null,
                mode = "passive",
                wifiCount = filtered.count { it.type == "wifi" },
                cellCount = filtered.count { it.type == "cell" },
                bleCount = filtered.count { it.type == "ble" },
                shouldRecord = true,
                allowRadioWrite = true,
                sourceIdOverride = sourceId
            )
        }
        return if (recorded <= 0) {
            emptySet()
        } else {
            if (filtered.any { it.type == "cell" }) {
                CellSiteRecalculationScheduler.enqueue(context)
            }
            filtered.map { it.type }.toSet()
        }
    }

    /**
     * Updates approved external radio sources while location monitoring is active.
     * BeaconDB returns a geolocation estimate (not a downloadable database) kept in its
     * bounded memory cache. OpenCellID records are persisted in the separate SQLite table.
     * Neither response is written into local training fingerprints.
     */
    suspend fun refreshExternalDatabasesAutomatically(): String? {
        if (!prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) ||
            CrashLoopGuard.isSafeModeActive(context) ||
            !PowerPolicy.canRunOptionalBackground(context)
        ) return null

        spoofZoneService.refreshPolicy()
        val trustedFix = spoofZoneService.lastTrustedPhysicalFix() ?: return null
        val zoneAssessment = spoofZoneService.assess(
            trustedFix.latitude, trustedFix.longitude, trustedFix.accuracyMeters
        )
        if (zoneAssessment.blocksRadioData) {
            return "External radio lookup skipped inside a spoof zone or airport exclusion radius"
        }

        val beaconEnabled =
            prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true) &&
                prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false)
        val openCellIdEnabled =
            prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true) &&
                OpenCellIdKeyStore.isEnabled(context) &&
                OpenCellIdKeyStore.hasKey(context)
        if (!beaconEnabled && !openCellIdEnabled) return null

        val fineLocationGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!fineLocationGranted) return null

        val nowElapsed = SystemClock.elapsedRealtime()
        val shouldCapture = synchronized(AUTO_REFRESH_LOCK) {
            if (!ExternalRadioDatabaseRefreshPolicy.shouldCaptureSnapshot(
                    nowElapsedMillis = nowElapsed,
                    lastSnapshotElapsedMillis = lastAutomaticDatabaseSnapshotElapsedMs
                )
            ) false else {
                lastAutomaticDatabaseSnapshotElapsedMs = nowElapsed
                true
            }
        }
        if (!shouldCapture) return null

        val useCells = prefs.getBoolean(ClearGpsPreferences.KEY_USE_CELLS, true) &&
            (beaconEnabled || openCellIdEnabled)
        val useWifi = beaconEnabled && prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true)
        val useBle = beaconEnabled && prefs.getBoolean(ClearGpsPreferences.KEY_USE_BLE, true)
        if (!useCells && !useWifi && !useBle) return null

        val snapshot = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectSnapshot(
                    useWifi = useWifi,
                    useCells = useCells,
                    useBle = useBle,
                    refreshCellInfo = false
                )
            }
        }
        // Stored database refinement also runs when no fresh radio scan is available.

        var beaconStatus = ""
        if (beaconEnabled) {
            val request = BeaconDbRequest(
                cells = snapshot.signals.filter { it.type == "cell" }
                    .mapNotNull { BeaconDbProtocol.cellFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos) },
                wifiAccessPoints = snapshot.signals.mapNotNull {
                    BeaconDbProtocol.wifiFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos)
                },
                bluetoothBeacons = snapshot.signals.mapNotNull {
                    BeaconDbProtocol.bluetoothFromSignal(it, snapshot.collectedAtElapsedRealtimeNanos)
                }
            ).normalized()
            if (request.canLookup()) {
                val identity = BeaconDbProtocol.identityFingerprint(request)
                val autoPrefs = context.getSharedPreferences(AUTO_REFRESH_PREFS, Context.MODE_PRIVATE)
                val state = BeaconDbAutoRefreshState(
                    identityFingerprint = autoPrefs.getString(KEY_BEACON_IDENTITY, null),
                    lastAttemptAtMillis = autoPrefs.getLong(KEY_BEACON_ATTEMPT_AT, 0L),
                    lastSuccessAtMillis = autoPrefs.getLong(KEY_BEACON_SUCCESS_AT, 0L)
                )
                val now = System.currentTimeMillis()
                if (ExternalRadioDatabaseRefreshPolicy.shouldRequestBeaconDb(state, identity, now) &&
                    PowerPolicy.canRunOptionalBackground(context)
                ) {
                    val savedAttempt = autoPrefs.edit()
                        .putString(KEY_BEACON_IDENTITY, identity)
                        .putLong(KEY_BEACON_ATTEMPT_AT, now)
                        .commit()
                    if (savedAttempt &&
                        prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
                        prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true) &&
                        prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
                        !CrashLoopGuard.isSafeModeActive(context) &&
                        PowerPolicy.canRunOptionalBackground(context)
                    ) {
                        val result = BeaconDbClient.lookup(
                            context, request,
                            (snapshot.cellCount - request.cells.size).coerceAtLeast(0)
                        )
                        if (result.success) {
                            autoPrefs.edit().putLong(KEY_BEACON_SUCCESS_AT, System.currentTimeMillis()).apply()
                            beaconStatus = "BeaconDB estimate refreshed"
                        } else {
                            beaconStatus = "BeaconDB refresh deferred: ${result.message}"
                        }
                    }
                }
            }
        }

        var openCellIdStatus = ""
        if (openCellIdEnabled &&
            prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
            prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true) &&
            OpenCellIdKeyStore.isEnabled(context) &&
            PowerPolicy.canRunOptionalBackground(context)
        ) {
            val apiKey = OpenCellIdKeyStore.read(context)
            if (!apiKey.isNullOrBlank()) {
                val candidates = snapshot.signals.asSequence()
                    .filter { it.type == "cell" }
                    .mapNotNull { signal -> OpenCellIdCellKey.fromRadioSignal(signal)?.let { it to signal.rssi } }
                    .groupBy { it.first }
                    .values.mapNotNull { it.maxByOrNull { candidate -> candidate.second } }
                    .sortedByDescending { it.second }
                    .take(16)

                val staleCells = ArrayList<OpenCellIdCellKey>()
                for ((cell, _) in candidates) {
                    val cached = withContext(Dispatchers.IO) { database.getOpenCellIdCell(cell) }
                    if (OpenCellIdLookupPolicy.shouldLookup(cached, System.currentTimeMillis())) {
                        staleCells.add(cell)
                    }
                }

                if (staleCells.isNotEmpty() &&
                    prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
                    prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true) &&
                    OpenCellIdKeyStore.isEnabled(context) &&
                    PowerPolicy.canRunOptionalBackground(context)
                ) {
                    when (OpenCellIdUsageBudget.tryStartBatch(context)) {
                        OpenCellIdBudgetBlock.NONE -> {
                            val batch = staleCells.take(OpenCellIdLookupPolicy.MAX_LOOKUPS_PER_ACTION)
                            var queried = 0
                            var saved = 0
                            var siteEvidenceSaved = 0
                            var stoppedMessage = ""
                            for (cell in batch) {
                                if (!prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) ||
                                    !prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true) ||
                                    !OpenCellIdKeyStore.isEnabled(context) ||
                                    !PowerPolicy.canRunOptionalBackground(context)
                                ) break
                                if (!OpenCellIdUsageBudget.reserveRequest(context)) {
                                    stoppedMessage = "local daily quota reached"
                                    break
                                }
                                queried++
                                val response = OpenCellIdClient.lookup(context, apiKey, cell)
                                if (response.status == OpenCellIdLookupStatus.RATE_LIMITED) {
                                    OpenCellIdUsageBudget.markServerLimitReached(context)
                                    stoppedMessage = "OpenCellID server quota reached"
                                    break
                                }
                                val record = response.record
                                if (record != null) {
                                    withContext(Dispatchers.IO) { database.saveOpenCellIdCell(record) }
                                    saved++
                                    if (record.status == "found" && record.latitude != null && record.longitude != null) {
                                        siteEvidenceSaved++
                                    }
                                } else {
                                    stoppedMessage = response.message
                                    break
                                }
                                if (queried < batch.size) delay(150L)
                            }
                            if (queried > 0) {
                                openCellIdStatus = "OpenCellID checked ${queried} new cells; ${saved} records saved" +
                                    if (stoppedMessage.isBlank()) "" else " (${stoppedMessage})"
                            }
                            if (siteEvidenceSaved > 0) CellSiteRecalculationScheduler.enqueue(context)
                        }
                        OpenCellIdBudgetBlock.DAILY_BUDGET ->
                            openCellIdStatus = "OpenCellID daily app budget reached"
                        OpenCellIdBudgetBlock.SERVER_LIMIT ->
                            openCellIdStatus = "OpenCellID server quota is blocked"
                        OpenCellIdBudgetBlock.COOLDOWN ->
                            openCellIdStatus = "OpenCellID batch cooldown active"
                    }
                }
            }
        }

        val storedStatus = refreshStoredRadioDatabasesAutomatically(beaconEnabled, openCellIdEnabled)
        return listOf(beaconStatus, openCellIdStatus, storedStatus)
            .filterNotNull()
            .filter { it.isNotBlank() }
            .takeIf { it.isNotEmpty() }
            ?.joinToString("; ")
    }

    private suspend fun refreshStoredRadioDatabasesAutomatically(
        beaconEnabled: Boolean,
        openCellIdEnabled: Boolean
    ): String? {
        if (!prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) ||
            CrashLoopGuard.isSafeModeActive(context) ||
            !PowerPolicy.canRunOptionalBackground(context) ||
            !NetworkAccessPolicy.hasValidatedInternet(context)
        ) return null

        var beaconStatus = ""
        if (beaconEnabled &&
            prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, true) &&
            NetworkAccessPolicy.hasValidatedWifi(context) &&
            BeaconDbAutoRefinementPolicy.canRun(BeaconDbRefinementEnvironmentReader.current(context))
        ) {
            val candidates = withContext(Dispatchers.IO) { database.loadBeaconDbRefinementSnapshot() }
            val now = System.currentTimeMillis()
            val request = BeaconDbRequest(wifiAccessPoints = candidates.map { candidate ->
                BeaconDbWifiAccessPoint(
                    macAddress = candidate.identifier,
                    signalStrength = candidate.rssi,
                    ageMillis = (now - candidate.observedAtMillis).coerceAtLeast(0L),
                    frequencyMhz = candidate.frequency.takeIf { it > 0 },
                    ssid = candidate.ssid
                )
            }).normalized()
            if (request.canLookup() && candidates.size >= 2 &&
                prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
                prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
                prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true) &&
                prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, true) &&
                !CrashLoopGuard.isSafeModeActive(context) &&
                PowerPolicy.canRunOptionalBackground(context) &&
                BeaconDbAutoRefinementPolicy.canRun(BeaconDbRefinementEnvironmentReader.current(context))
            ) {
                val identity = BeaconDbProtocol.identityFingerprint(request)
                val autoPrefs = context.getSharedPreferences(AUTO_REFRESH_PREFS, Context.MODE_PRIVATE)
                val globalLast = autoPrefs.getLong(KEY_BEACON_ATTEMPT_AT, 0L)
                val previous = withContext(Dispatchers.IO) {
                    database.getAutoRefinementAttempt("beacondb", identity)
                }
                if (BeaconDbAutoRefinementPolicy.mayAttempt(now, globalLast, previous?.nextAllowedAtMillis ?: 0L)) {
                    val reserved = autoPrefs.edit().putLong(KEY_BEACON_ATTEMPT_AT, now).commit()
                    if (reserved &&
                        prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
                        prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
                        prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, true) &&
                        !CrashLoopGuard.isSafeModeActive(context) &&
                        PowerPolicy.canRunOptionalBackground(context) &&
                        NetworkAccessPolicy.hasValidatedWifi(context) &&
                        BeaconDbAutoRefinementPolicy.canRun(BeaconDbRefinementEnvironmentReader.current(context))
                    ) {
                        val result = BeaconDbClient.lookup(context, request, 0)
                        val coordinate = result.coordinate
                        val zoneBlocked = coordinate?.let {
                            spoofZoneService.refreshPolicy()
                            spoofZoneService.assess(it.latitude, it.longitude, it.accuracyMeters).blocksRadioData
                        } == true
                        val acceptable = coordinate != null &&
                            coordinate.accuracyMeters in 1.0..BeaconDbAutoRefinementPolicy.MAX_ACCEPTED_ACCURACY_METERS &&
                            !zoneBlocked && !result.fromCache
                        val saved = if (acceptable && coordinate != null) {
                            withContext(Dispatchers.IO) {
                                database.saveAutoRefinementBatch(
                                    provider = "beacondb",
                                    sourceName = "BeaconDB · автоуточнение · " + now,
                                    fingerprint = "beacondb-auto-refined-v1:" + identity.take(32) + ":" + now,
                                    trustWeight = BeaconDbAutoRefinementPolicy.SOURCE_TRUST_WEIGHT,
                                    records = candidates.map { candidate ->
                                        RadioAutoRefinementRecord(
                                            provider = "beacondb", radioType = "wifi",
                                            identifier = candidate.identifier,
                                            latitude = coordinate.latitude,
                                            longitude = coordinate.longitude,
                                            accuracyMeters = coordinate.accuracyMeters,
                                            observedAtMillis = candidate.observedAtMillis
                                        )
                                    }
                                )
                            }
                        } else 0
                        val outcome = when {
                            saved > 0 -> "success"
                            result.message.contains("429") || result.message.contains("огранич", true) -> "rate_limited"
                            else -> "failure"
                        }
                        val next = BeaconDbAutoRefinementPolicy.nextAllowedAt(now, (previous?.attempts ?: 0) + 1, outcome)
                        withContext(Dispatchers.IO) {
                            database.recordAutoRefinementAttempt("beacondb", identity, now, next, outcome)
                        }
                        beaconStatus = when {
                            saved > 0 -> "BeaconDB: обновлено локальных Wi-Fi-точек: " + saved
                            zoneBlocked -> "BeaconDB: результат отклонён зоной исключения"
                            result.fromCache -> "BeaconDB: получен кэш, локальное уточнение не записано"
                            else -> "BeaconDB: " + result.message
                        }
                        if (!result.fromCache) {
                            val eventStatus = when {
                                saved > 0 -> "success"
                                zoneBlocked || result.message.contains("429") -> "warning"
                                else -> "info"
                            }
                            val eventMessage = when {
                                saved > 0 -> "Фоновое уточнение BeaconDB: координатная оценка получена; локальных Wi-Fi-точек уточнено: $saved."
                                zoneBlocked -> "Фоновое уточнение BeaconDB: ответ отклонён из-за зоны исключения."
                                else -> "Фоновое уточнение BeaconDB: ${result.message}"
                            }
                            RadioRefinementEventStore.append(context, "BeaconDB", eventStatus, eventMessage)
                        }
                    }
                }
            }
        }

        var cellStatus = ""
        val cellAuto = prefs.getBoolean(ClearGpsPreferences.KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED, false)
        if (openCellIdEnabled && cellAuto &&
            OpenCellIdKeyStore.hasKey(context) && OpenCellIdKeyStore.isEnabled(context) &&
            prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, true) &&
            !CrashLoopGuard.isSafeModeActive(context) && PowerPolicy.canRunOptionalBackground(context)
        ) {
            val rows = withContext(Dispatchers.IO) { database.listOpenCellIdRefinementCandidates(100) }
            val apiKey = OpenCellIdKeyStore.read(context)
            if (!apiKey.isNullOrBlank() && rows.isNotEmpty()) {
                val now = System.currentTimeMillis()
                var pending: Triple<RadioPointRecord, OpenCellIdCellKey, String>? = null
                for (point in rows) {
                    val cell = OpenCellIdCellKey.fromRadioSignal(
                        RadioSignal("cell", point.identifier, point.rssi)
                    ) ?: continue
                    val fingerprint = cell.radio + ":" + cell.mcc + ":" + cell.mnc + ":" + cell.area + ":" + cell.cellId
                    val attempt = withContext(Dispatchers.IO) {
                        database.getAutoRefinementAttempt("opencellid", fingerprint)
                    }
                    if (attempt != null && now < attempt.nextAllowedAtMillis) continue
                    val cached = withContext(Dispatchers.IO) { database.getOpenCellIdCell(cell) }
                    if (!OpenCellIdLookupPolicy.shouldLookup(cached, now)) continue
                    pending = Triple(point, cell, fingerprint)
                    break
                }
                if (pending != null &&
                    prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false) &&
                    prefs.getBoolean(ClearGpsPreferences.KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED, false) &&
                    OpenCellIdKeyStore.isEnabled(context) && OpenCellIdKeyStore.hasKey(context) &&
                    !CrashLoopGuard.isSafeModeActive(context) &&
                    PowerPolicy.canRunOptionalBackground(context) &&
                    NetworkAccessPolicy.hasValidatedInternet(context)
                ) {
                    when (OpenCellIdUsageBudget.tryStartBatch(context)) {
                        OpenCellIdBudgetBlock.NONE -> {
                            if (OpenCellIdLocalDbAutoLookupBudget.tryReserve(context, now) &&
                                OpenCellIdUsageBudget.reserveRequest(context, now)
                            ) {
                                val (point, cell, fingerprint) = pending
                                val response = OpenCellIdClient.lookup(context, apiKey, cell)
                                if (response.status == OpenCellIdLookupStatus.RATE_LIMITED) {
                                    OpenCellIdUsageBudget.markServerLimitReached(context)
                                }
                                val resultRecord = response.record
                                val outcome = when (response.status) {
                                    OpenCellIdLookupStatus.FOUND -> {
                                        val lat = resultRecord?.latitude
                                        val lon = resultRecord?.longitude
                                        if (lat != null && lon != null) {
                                            spoofZoneService.refreshPolicy()
                                            val accuracy = (resultRecord.rangeMeters ?: 5_000)
                                                .toDouble().coerceIn(1.0, 100_000.0)
                                            if (!spoofZoneService.assess(lat, lon, accuracy).blocksRadioData) {
                                                val count = withContext(Dispatchers.IO) {
                                                    database.saveAutoRefinementBatch(
                                                        provider = "opencellid",
                                                        sourceName = "OpenCellID · автоуточнение · " + now,
                                                        fingerprint = "opencellid-auto-refined-v1:" + fingerprint + ":" + now,
                                                        trustWeight = 0.35,
                                                        records = listOf(RadioAutoRefinementRecord(
                                                            provider = "opencellid", radioType = "cell",
                                                            identifier = point.identifier,
                                                            latitude = lat, longitude = lon,
                                                            accuracyMeters = accuracy,
                                                            observedAtMillis = resultRecord.checkedAtMillis
                                                        ))
                                                    )
                                                }
                                                if (count > 0) "found" else "failure"
                                            } else "zone_blocked"
                                        } else "failure"
                                    }
                                    OpenCellIdLookupStatus.NOT_FOUND -> "not_found"
                                    OpenCellIdLookupStatus.RATE_LIMITED -> "rate_limited"
                                    else -> "failure"
                                }
                                val attempts = withContext(Dispatchers.IO) {
                                    database.getAutoRefinementAttempt("opencellid", fingerprint)?.attempts ?: 0
                                }
                                val next = OpenCellIdLocalDbAutoLookupPolicy.nextAllowedAt(now, attempts + 1, outcome)
                                withContext(Dispatchers.IO) {
                                    database.recordAutoRefinementAttempt("opencellid", fingerprint, now, next, outcome)
                                }
                                cellStatus = when (outcome) {
                                    "found" -> "OpenCellID: уточнена локальная сотовая точка"
                                    "not_found" -> "OpenCellID: эта ячейка не найдена"
                                    "rate_limited" -> "OpenCellID: серверная квота ограничила запрос"
                                    "zone_blocked" -> "OpenCellID: результат исключён по зоне"
                                    else -> response.message
                                }
                                val eventStatus = when (outcome) {
                                    "found" -> "success"
                                    "rate_limited", "zone_blocked" -> "warning"
                                    else -> "info"
                                }
                                val eventMessage = when (outcome) {
                                    "found" -> "Фоновое уточнение OpenCellID: координаты сотовой ячейки найдены и сохранены в отдельной партии."
                                    "not_found" -> "Фоновое уточнение OpenCellID: ячейка не найдена; отрицательный результат сохранён в кэше."
                                    "rate_limited" -> "Фоновое уточнение OpenCellID остановлено серверной квотой."
                                    "zone_blocked" -> "Фоновое уточнение OpenCellID: координата отклонена из-за зоны исключения."
                                    else -> "Фоновое уточнение OpenCellID: ${response.message}"
                                }
                                RadioRefinementEventStore.append(context, "OpenCellID", eventStatus, eventMessage)
                            }
                        }
                        OpenCellIdBudgetBlock.DAILY_BUDGET -> cellStatus = "OpenCellID: дневной лимит исчерпан"
                        OpenCellIdBudgetBlock.SERVER_LIMIT -> cellStatus = "OpenCellID: серверная квота временно закрыта"
                        OpenCellIdBudgetBlock.COOLDOWN -> Unit
                    }
                }
            }
        }
        return listOf(beaconStatus, cellStatus).filter { it.isNotBlank() }
            .takeIf { it.isNotEmpty() }?.joinToString("; ")
    }

    /**
     * Automatic fallback for a radio fix when no local source produced coordinates.
     * The same cooldown policy as the background refresher is used: a changed radio
     * fingerprint can be queried after 2 minutes, successful identical requests refresh
     * after 15 minutes, and failures retry after 5 minutes.
     */
    private suspend fun lookupBeaconDbFallback(
        request: BeaconDbRequest,
        unsupportedCellCount: Int
    ): BeaconDbLookupResult? {
        if (CrashLoopGuard.isSafeModeActive(context) ||
            !prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) ||
            !prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true)
        ) return null

        val identity = BeaconDbProtocol.identityFingerprint(request)
        val autoPrefs = context.getSharedPreferences(AUTO_REFRESH_PREFS, Context.MODE_PRIVATE)
        val state = BeaconDbAutoRefreshState(
            identityFingerprint = autoPrefs.getString(KEY_BEACON_IDENTITY, null),
            lastAttemptAtMillis = autoPrefs.getLong(KEY_BEACON_ATTEMPT_AT, 0L),
            lastSuccessAtMillis = autoPrefs.getLong(KEY_BEACON_SUCCESS_AT, 0L)
        )
        val now = System.currentTimeMillis()
        if (!ExternalRadioDatabaseRefreshPolicy.shouldRequestBeaconDb(state, identity, now)) {
            DiagnosticLogStore.log(context, "BEACONDB", "Резервный запрос пропущен: действует cooldown для текущего набора радиосигналов")
            return null
        }

        val reserved = autoPrefs.edit()
            .putString(KEY_BEACON_IDENTITY, identity)
            .putLong(KEY_BEACON_ATTEMPT_AT, now)
            .commit()
        if (!reserved) {
            DiagnosticLogStore.log(context, "BEACONDB", "Резервный запрос пропущен: не удалось сохранить cooldown", "WARN")
            return null
        }

        val result = BeaconDbClient.lookup(context, request, unsupportedCellCount)
        val responseAt = System.currentTimeMillis()
        autoPrefs.edit()
            .putBoolean(KEY_BEACON_FALLBACK_LAST_SUCCESS, result.success)
            .putLong(KEY_BEACON_FALLBACK_LAST_RESPONSE_AT, responseAt)
            .putString(KEY_BEACON_FALLBACK_LAST_MESSAGE, result.message.take(400))
            .apply()
        if (result.success) {
            autoPrefs.edit().putLong(KEY_BEACON_SUCCESS_AT, responseAt).apply()
        }
        DiagnosticLogStore.log(
            context,
            "BEACONDB",
            if (result.success) {
                "Резервная оценка получена; точность=${result.coordinate?.accuracyMeters?.toInt()} м; радиосигналов=${request.cells.size + request.wifiAccessPoints.size + request.bluetoothBeacons.size}"
            } else {
                "Резервная оценка недоступна: ${result.message}"
            },
            if (result.success) "INFO" else "WARN"
        )
        return result
    }

    /**
     * Requests one read-only estimate using the available Wi-Fi, BLE and supported cell signals.
     * Explicit consent is checked here and again immediately before networking.
     */
    suspend fun lookupBeaconDbAllRadios(): BeaconDbLookupResult {
        if (CrashLoopGuard.isSafeModeActive(context)) {
            return BeaconDbLookupResult(
                cells = emptyList(),
                message = "Безопасный режим после повторных сбоев: запросы BeaconDB заблокированы. Сетевого обращения не было."
            )
        }
        if (!prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false)) {
            return BeaconDbLookupResult(
                cells = emptyList(),
                message = "Запросы BeaconDB выключены в настройках. Сетевого обращения не было."
            )
        }

        val fineLocationGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!fineLocationGranted) {
            return BeaconDbLookupResult(
                cells = emptyList(),
                message = "Для чтения сотовых ячеек нужно разрешение точной геолокации Android. Запрос не отправлялся."
            )
        }

        val snapshot = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectSnapshot(
                    useWifi = true,
                    useCells = true,
                    useBle = true,
                    refreshCellInfo = true
                )
            }
        }
        val nowNanos = snapshot.collectedAtElapsedRealtimeNanos
        val cellSignals = snapshot.signals.filter { it.type == "cell" }
        val request = BeaconDbRequest(
            cells = cellSignals.mapNotNull { BeaconDbProtocol.cellFromSignal(it, nowNanos) },
            wifiAccessPoints = snapshot.signals.mapNotNull { BeaconDbProtocol.wifiFromSignal(it, nowNanos) },
            bluetoothBeacons = snapshot.signals.mapNotNull { BeaconDbProtocol.bluetoothFromSignal(it, nowNanos) }
        ).normalized()
        val unsupportedCount = (cellSignals.size - request.cells.size).coerceAtLeast(0)
        val unsupportedNrCount = cellSignals.count {
            it.identifier.substringBefore(':').equals("nr", ignoreCase = true)
        }
        val cellAvailabilityHint = buildList {
            if (cellSignals.isEmpty()) {
                add(
                    "Android не предоставил актуальных идентификаторов сотовых ячеек в этом запросе. " +
                        "Наличие мобильного интернета не гарантирует, что TelephonyManager раскроет CellInfo приложению."
                )
            }
            if (unsupportedNrCount > 0) {
                add(
                    "Android вернул $unsupportedNrCount ячеек 5G NR, но текущий контракт BeaconDB/Ichnaea " +
                        "документирует GSM/WCDMA/LTE; NR не отправлялись. Если Android также предоставил LTE-якорь, он включён в запрос."
                )
            }
        }.joinToString(separator = " ")

        // Recheck both the crash-loop guard and consent immediately before networking.
        if (CrashLoopGuard.isSafeModeActive(context)) {
            return BeaconDbLookupResult(
                cells = emptyList(),
                unsupportedCellCount = unsupportedCount,
                message = "Безопасный режим после повторных сбоев: запросы BeaconDB заблокированы. Сетевого обращения не было."
            )
        }
        if (!prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false)) {
            return BeaconDbLookupResult(
                cells = emptyList(),
                unsupportedCellCount = unsupportedCount,
                message = "Запросы BeaconDB были выключены до отправки. Сетевого обращения не было."
            )
        }
        if (!request.canLookup()) {
            return BeaconDbLookupResult(
                cells = request.cells,
                unsupportedCellCount = unsupportedCount,
                wifiAccessPoints = request.wifiAccessPoints,
                bluetoothBeacons = request.bluetoothBeacons,
                message = listOf(
                    "Недостаточно поддерживаемых сигналов. BeaconDB нужна поддерживаемая сота либо минимум два допустимых Wi-Fi/BLE-идентификатора. Запрос не отправлялся.",
                    cellAvailabilityHint
                ).filter { it.isNotBlank() }.joinToString(" ")
            )
        }

        val lookup = BeaconDbClient.lookup(context, request, unsupportedCount)
        return if (cellAvailabilityHint.isBlank()) lookup
            else lookup.copy(message = lookup.message + " " + cellAvailabilityHint)
    }

    @Deprecated("Use lookupBeaconDbAllRadios(); all supported radio types are included.")
    suspend fun lookupBeaconDbCellsOnly(): BeaconDbLookupResult = lookupBeaconDbAllRadios()

    /**
     * Captures fresh Android CellInfo for a manual OpenCellID lookup. This path never reads
     * Wi-Fi/BLE identifiers; only normalized cellular identifiers are returned to its caller.
     */
    suspend fun currentCellsForOpenCellId(): List<Pair<OpenCellIdCellKey, Int>> {
        val signals = snapshotMutex.withLock {
            withContext(Dispatchers.Main.immediate) {
                collectCells(forceRefresh = true).signals
            }
        }
        return signals.asSequence()
            .mapNotNull { signal ->
                OpenCellIdCellKey.fromRadioSignal(signal)?.let { it to signal.rssi }
            }
            .groupBy { it.first }
            .values.mapNotNull { values -> values.maxByOrNull { it.second } }
            .sortedByDescending { it.second }
    }

    private suspend fun collectSnapshot(
        useWifi: Boolean,
        useCells: Boolean,
        useBle: Boolean,
        refreshCellInfo: Boolean = false,
        passiveBleOnly: Boolean = false,
        awaitFreshWifiScan: Boolean = true
    ): ScanSnapshot = coroutineScope {
        // The modem query is asynchronous on Android 10+; collect it concurrently with Wi-Fi/BLE.
        val wifiTask = async {
            if (useWifi) collectWifi(awaitFreshResult = awaitFreshWifiScan) else TimedRadioSignals(emptyList(), null)
        }
        val bleTask = async {
            if (useBle) collectBluetooth(passiveBleOnly) else TimedRadioSignals(emptyList(), null)
        }
        val cellsTask = async {
            if (useCells) collectCells(forceRefresh = refreshCellInfo)
            else TimedRadioSignals(emptyList(), null)
        }
        val wifi = wifiTask.await()
        val ble = bleTask.await()
        val cells = cellsTask.await()
        val wifiRtt = if (useWifi) WifiRttPositioning.measure(applicationContext, wifi.wifiScanResults)
            else WifiRttSnapshot(message = "wifi-disabled")
        ScanSnapshot(
            signals = wifi.signals + cells.signals + ble.signals,
            wifiCount = wifi.signals.size,
            cellCount = cells.signals.size,
            bleCount = ble.signals.size,
            wifiAgeMillis = wifi.ageMillis,
            cellAgeMillis = cells.ageMillis,
            bleAgeMillis = ble.ageMillis,
            bleProtocols = ble.bleProtocols,
            bleDetails = ble.bleDetails,
            collectedAtElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos(),
            wifiRttEstimate = wifiRtt.estimate,
            wifiRttResponderCount = wifiRtt.responderCount,
            wifiRttLocatedResponderCount = wifiRtt.locatedResponderCount,
            wifiRttOneSidedMeasurementCount = wifiRtt.oneSidedMeasurementCount,
            wifiRttTwoSidedMeasurementCount = wifiRtt.twoSidedMeasurementCount,
            wifiRttOneSidedDeviceSupported = wifiRtt.oneSidedDeviceSupported
        )
    }

    @Suppress("DEPRECATION")
    private fun isSystemLocationEnabled(): Boolean = try {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            locationManager?.isLocationEnabled == true
        } else {
            Settings.Secure.getInt(
                context.contentResolver,
                Settings.Secure.LOCATION_MODE,
                Settings.Secure.LOCATION_MODE_OFF
            ) != Settings.Secure.LOCATION_MODE_OFF
        }
    } catch (error: RuntimeException) {
        DiagnosticLogStore.log(
            context, "RADIO_WIFI",
            "Не удалось проверить системную геолокацию: ${error.javaClass.simpleName}",
            "WARN"
        )
        false
    }

    private suspend fun collectWifi(awaitFreshResult: Boolean = true): TimedRadioSignals {
        val fineGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!RadioPermissionPolicy.canReadWifiScan(fineGranted)) {
            DiagnosticLogStore.log(context, "RADIO_WIFI", "Wi-Fi пропущен: нет разрешения точной геолокации")
            return TimedRadioSignals(emptyList(), null)
        }
        val locationEnabled = isSystemLocationEnabled()
        if (!locationEnabled) {
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                "Wi-Fi scan results недоступны: системная геолокация выключена. Android требует включённую геолокацию для чтения списка точек доступа.",
                "WARN"
            )
            return TimedRadioSignals(emptyList(), null)
        }
        val manager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            ?: run {
                DiagnosticLogStore.log(context, "RADIO_WIFI", "WifiManager недоступен", "ERROR")
                return TimedRadioSignals(emptyList(), null)
            }
        if (!manager.isWifiEnabled) {
            DiagnosticLogStore.log(context, "RADIO_WIFI", "Wi-Fi выключен системой")
            return TimedRadioSignals(emptyList(), null)
        }

        val wifiMonitor = getWifiScanResultsMonitor(applicationContext)
        val receiverReady = wifiMonitor.ensureRegistered(manager)
        if (!receiverReady) {
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                "Wi-Fi callback/receiver не зарегистрирован; используется доступный системный кэш",
                "WARN"
            )
        }

        val nowElapsedMs = SystemClock.elapsedRealtime()
        val scanThrottlingEnabled = wifiScanThrottlingEnabled(manager)
        val recentRequests = wifiScanRequestTimesElapsedMs.toList()
        val scanRequestedAllowed = RadioFixReliability.shouldRequestWifiScan(
            nowElapsedMs,
            lastWifiScanRequestAtElapsedMs,
            scanThrottlingEnabled,
            recentRequests
        )
        val scanStartedAtMicros = SystemClock.elapsedRealtimeNanos() / 1_000L
        var scanRequested = false
        if (scanRequestedAllowed) {
            // Track every attempt, including requests rejected by Android, to avoid hammering
            // the framework when a device/OEM refuses active scans.
            lastWifiScanRequestAtElapsedMs = nowElapsedMs
            wifiScanRequestTimesElapsedMs.removeAll { requestedAt ->
                nowElapsedMs < requestedAt ||
                    nowElapsedMs - requestedAt >= RadioFixReliability.WIFI_SCAN_THROTTLE_WINDOW_MS
            }
            wifiScanRequestTimesElapsedMs += nowElapsedMs
            scanRequested = try {
                manager.startScan()
            } catch (_: SecurityException) {
                false
            } catch (_: RuntimeException) {
                false
            }
        }

        val minimumInterval = RadioFixReliability.wifiScanMinimumIntervalMillis(scanThrottlingEnabled)
        if (scanRequestedAllowed) {
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                "Запрос Wi-Fi scan: ${if (scanRequested) "принят Android" else "отклонён/ограничен Android"}; " +
                    "throttling=${scanThrottlingEnabled?.toString() ?: "unknown"}, minInterval=${minimumInterval / 1_000}s"
            )
        } else {
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                "Новый Wi-Fi scan пропущен политикой Android: throttling=${scanThrottlingEnabled?.toString() ?: "unknown"}, " +
                    "minInterval=${minimumInterval / 1_000}s; используем последний callback/cache"
            )
        }

        // The callback/broadcast stream owns result updates. Reading its latest snapshot here
        // keeps the location cycle independent from the asynchronous scan completion event.
        var rawResults = wifiMonitor.currentResults(manager)

        if (scanRequested && awaitFreshResult && receiverReady) {
            val completion = wifiMonitor.awaitResultAfter(scanStartedAtMicros, WIFI_SCAN_WAIT_MS)
            when {
                completion == null -> DiagnosticLogStore.log(
                    context, "RADIO_WIFI",
                    "Тайм-аут ожидания обновления Wi-Fi results; оставляем последний snapshot"
                )
                !completion.resultsUpdated -> DiagnosticLogStore.log(
                    context, "RADIO_WIFI",
                    "Android сообщил об окончании Wi-Fi scan без обновления результатов"
                )
                else -> {
                    rawResults = wifiMonitor.currentResults(manager)
                    DiagnosticLogStore.log(
                        context, "RADIO_WIFI",
                        "Получено событие новых Wi-Fi results за ${(completion.receivedAtElapsedRealtimeMicros - scanStartedAtMicros).coerceAtLeast(0L) / 1_000L} мс"
                    )
                }
            }
        } else if (scanRequested) {
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                if (awaitFreshResult) {
                    "Wi-Fi scan принят; используем асинхронный callback/cache без polling"
                } else {
                    "Wi-Fi scan запрошен отдельно от цикла фикса; читаем последний callback/cache с проверкой timestamp"
                }
            )
        }

        val nowMicros = SystemClock.elapsedRealtimeNanos() / 1_000L
        return try {
            var invalidTimestampCount = 0
            var staleCount = 0
            var invalidBssidCount = 0
            var invalidRssiCount = 0
            val validResults = rawResults.filter { result ->
                val validTimestamp = result.timestamp > 0L && nowMicros >= result.timestamp
                val freshTimestamp = validTimestamp &&
                    nowMicros - result.timestamp <= RadioFixReliability.WIFI_MAX_CACHE_AGE_MS * 1_000L
                val validBssid = result.BSSID.isNotBlank() && result.BSSID.matches(MAC_REGEX)
                val validRssi = result.level in -110..0
                if (!validTimestamp) invalidTimestampCount++
                else if (!freshTimestamp) staleCount++
                if (!validBssid) invalidBssidCount++
                if (!validRssi) invalidRssiCount++
                validTimestamp && freshTimestamp && validBssid && validRssi
            }
            // Use the oldest contributing radio result for conservative freshness checks.
            // A single new AP must not make an otherwise stale scan look fresh.
            val ageMillis = validResults.maxOfOrNull { (nowMicros - it.timestamp) / 1_000L }
            DiagnosticLogStore.log(
                context, "RADIO_WIFI",
                "Результаты Wi-Fi: raw=${rawResults.size}, valid BSSID=${validResults.size}, " +
                    "отброшено(timestamp=${invalidTimestampCount}, stale=${staleCount}, BSSID=${invalidBssidCount}, RSSI=${invalidRssiCount}), " +
                    "возраст самого старого сигнала=${ageMillis?.div(1_000) ?: "unknown"}s"
            )
            val signals = validResults.asSequence()
                .distinctBy { it.BSSID.lowercase(Locale.ROOT) + "|" + it.frequency }
                .sortedByDescending { it.level }
                .take(MAX_WIFI)
                .map {
                    val ssid = it.SSID.orEmpty().takeUnless { name ->
                        name == WifiManager.UNKNOWN_SSID || name.equals("<unknown ssid>", ignoreCase = true)
                    }.orEmpty().take(100)
                    val mldMac = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        try {
                            it.getApMldMacAddress()?.toString()?.lowercase(Locale.ROOT)
                                ?.takeIf { address -> address.matches(MAC_REGEX) }
                        } catch (_: RuntimeException) {
                            null
                        }
                    } else null
                    RadioSignal(
                        "wifi", it.BSSID.lowercase(Locale.ROOT), it.level, it.frequency, ssid,
                        observedAtElapsedRealtimeNanos = it.timestamp
                            .takeIf { timestamp -> timestamp > 0L && timestamp <= Long.MAX_VALUE / 1_000L }
                            ?.times(1_000L),
                        wifiMldMac = mldMac
                    )
                }
                .toList()
            TimedRadioSignals(signals, ageMillis, wifiScanResults = validResults)
        } catch (error: SecurityException) {
            DiagnosticLogStore.log(context, "RADIO_WIFI", "Чтение результатов Wi-Fi запрещено: ${error.message ?: "SecurityException"}", "ERROR")
            TimedRadioSignals(emptyList(), null)
        } catch (error: RuntimeException) {
            DiagnosticLogStore.log(context, "RADIO_WIFI", "Ошибка чтения результатов Wi-Fi: ${error.javaClass.simpleName}", "ERROR")
            TimedRadioSignals(emptyList(), null)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun collectCells(forceRefresh: Boolean): TimedRadioSignals {
        val fineGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!RadioPermissionPolicy.canReadCellInfo(fineGranted)) {
            DiagnosticLogStore.log(context, "RADIO_CELL", "Сотовые данные пропущены: нет разрешения точной геолокации")
            return TimedRadioSignals(emptyList(), null)
        }
        val telephony = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager ?: run {
            DiagnosticLogStore.log(context, "RADIO_CELL", "TelephonyManager недоступен", "ERROR")
            return TimedRadioSignals(emptyList(), null)
        }
        return try {
            val nowElapsedMs = SystemClock.elapsedRealtime()
            val radioAccessFeatureAvailable = context.packageManager.hasSystemFeature(
                PackageManager.FEATURE_TELEPHONY_RADIO_ACCESS
            )
            val shouldRefresh = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                radioAccessFeatureAvailable &&
                CellInfoRefreshPolicy.shouldRequestUpdate(
                    nowElapsedMillis = nowElapsedMs,
                    lastRequestElapsedMillis = lastCellInfoRefreshRequestedAtElapsedMs,
                    force = forceRefresh
                )
            val requestedCellInfo = if (shouldRefresh) {
                // Android Q+ getAllCellInfo() only exposes the current cache for apps targeting Q+.
                // requestCellInfoUpdate() asks the modem asynchronously; Android may rate-limit it.
                lastCellInfoRefreshRequestedAtElapsedMs = nowElapsedMs
                requestFreshCellInfo(telephony)
            } else null
            val snapshotSource = when {
                !radioAccessFeatureAvailable -> "cached API only: TELEPHONY_RADIO_ACCESS unavailable"
                Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> "legacy getAllCellInfo"
                !shouldRefresh -> "Android cache (request cooldown)"
                requestedCellInfo == null -> "Android cache (refresh timeout/unavailable)"
                requestedCellInfo.isEmpty() -> "Android cache (refresh returned no cells)"
                else -> "requestCellInfoUpdate"
            }
            val allCellInfo = requestedCellInfo?.takeIf { it.isNotEmpty() }
                ?: telephony.allCellInfo.orEmpty()
            fun timestampMillis(info: CellInfo): Long =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) info.timestampMillis
                else info.timeStamp / 1_000_000L
            fun timestampNanos(info: CellInfo): Long =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    info.timestampMillis.takeIf {
                        it > 0L && it <= Long.MAX_VALUE / 1_000_000L
                    }?.times(1_000_000L) ?: 0L
                } else {
                    info.timeStamp.takeIf { it > 0L } ?: 0L
                }

            val freshCellInfo = allCellInfo.filter { info ->
                RadioFixReliability.isCellInfoFresh(timestampMillis(info), nowElapsedMs)
            }
            val parsed = freshCellInfo.mapNotNull { info ->
                parseCell(info)?.let { observation -> info to observation }
            }
                .distinctBy { (_, observation) ->
                    "${observation.type}:${observation.mcc}:${observation.mnc}:${observation.area}:${observation.cellId}"
                }
                .sortedByDescending { (_, observation) -> observation.rssi }
                .take(MAX_CELLS)
            val ageMillis = parsed.maxOfOrNull { (info, _) ->
                (nowElapsedMs - timestampMillis(info)).coerceAtLeast(0L)
            }
            DiagnosticLogStore.log(
                context, "RADIO_CELL",
                "CellInfo от Android: источник=$snapshotSource, всего=${allCellInfo.size}, " +
                    "актуальных=${freshCellInfo.size}, используется=${parsed.size}, " +
                    "возраст самого старого=${ageMillis?.div(1_000) ?: "unknown"}s, " +
                    "просрочено/некорректно=${allCellInfo.size - freshCellInfo.size}, " +
                    "неподдерживаемых/неполных=${freshCellInfo.size - parsed.size}"
            )
            TimedRadioSignals(parsed.map { (info, observation) ->
                observation.toSignal().copy(
                    observedAtElapsedRealtimeNanos = timestampNanos(info).takeIf { it > 0L }
                )
            }, ageMillis)
        } catch (error: SecurityException) {
            DiagnosticLogStore.log(context, "RADIO_CELL", "Чтение CellInfo запрещено: ${error.message ?: "SecurityException"}", "ERROR")
            TimedRadioSignals(emptyList(), null)
        } catch (error: RuntimeException) {
            DiagnosticLogStore.log(context, "RADIO_CELL", "Ошибка чтения CellInfo: ${error.javaClass.simpleName}", "ERROR")
            TimedRadioSignals(emptyList(), null)
        }
    }

    /**
     * Ask Android/the modem for a fresh CellInfo snapshot. This API is available from Android 10.
     * A timeout, rate limit, empty modem response or missing hardware feature falls back to
     * TelephonyManager.allCellInfo(), whose timestamps are still checked before use.
     */
    private suspend fun requestFreshCellInfo(telephony: TelephonyManager): List<CellInfo>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            withTimeoutOrNull(CellInfoRefreshPolicy.CALLBACK_TIMEOUT_MS) {
                suspendCancellableCoroutine { continuation ->
                    try {
                        telephony.requestCellInfoUpdate(
                            context.mainExecutor,
                            object : TelephonyManager.CellInfoCallback() {
                                override fun onCellInfo(cellInfo: MutableList<CellInfo>) {
                                    if (continuation.isActive) {
                                        continuation.resume(cellInfo.toList())
                                    }
                                }

                                override fun onError(errorCode: Int, detail: Throwable?) {
                                    DiagnosticLogStore.log(
                                        context,
                                        "RADIO_CELL",
                                        "Android не обновил CellInfo: modem error=$errorCode, detail=${detail?.javaClass?.simpleName ?: "none"}",
                                        "WARN"
                                    )
                                    if (continuation.isActive) continuation.resume(emptyList())
                                }
                            }
                        )
                    } catch (error: SecurityException) {
                        DiagnosticLogStore.log(
                            context, "RADIO_CELL",
                            "Запрос свежих CellInfo запрещён Android: ${error.message ?: "SecurityException"}",
                            "WARN"
                        )
                        if (continuation.isActive) continuation.resume(emptyList())
                    } catch (error: UnsupportedOperationException) {
                        DiagnosticLogStore.log(
                            context, "RADIO_CELL",
                            "Модем не поддерживает requestCellInfoUpdate(): ${error.javaClass.simpleName}",
                            "WARN"
                        )
                        if (continuation.isActive) continuation.resume(emptyList())
                    } catch (error: RuntimeException) {
                        DiagnosticLogStore.log(
                            context, "RADIO_CELL",
                            "Не удалось запросить обновление CellInfo: ${error.javaClass.simpleName}",
                            "WARN"
                        )
                        if (continuation.isActive) continuation.resume(emptyList())
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
    }

    @Suppress("DEPRECATION")
    private fun parseCell(info: CellInfo): CellObservation? = try {
        when (info) {
            is CellInfoGsm -> {
                val id = info.cellIdentity
                val plmn = cellPlmn(
                    if (Build.VERSION.SDK_INT >= 28) id.mccString else null,
                    if (Build.VERSION.SDK_INT >= 28) id.mncString else null,
                    id.mcc,
                    id.mnc,
                    stringMncAvailable = Build.VERSION.SDK_INT >= 28
                ) ?: return null
                cell(
                    CellTechnology.GSM, plmn.first, plmn.second, plmn.third,
                    id.lac.toLong(), id.cid.toLong(), info.cellSignalStrength.dbm,
                    channelNumber = id.arfcn.takeIf { it >= 0 },
                    bsic = id.bsic.takeIf { it in 0..63 },
                    timingAdvanceValue = if (Build.VERSION.SDK_INT >= 26) {
                        info.cellSignalStrength.timingAdvance.takeIf { info.isRegistered && it in 0..219 }
                    } else null,
                    timingAdvanceUnit = "gsm-symbols"
                )
            }
            is CellInfoWcdma -> {
                val id = info.cellIdentity
                val plmn = cellPlmn(
                    if (Build.VERSION.SDK_INT >= 28) id.mccString else null,
                    if (Build.VERSION.SDK_INT >= 28) id.mncString else null,
                    id.mcc,
                    id.mnc,
                    stringMncAvailable = Build.VERSION.SDK_INT >= 28
                ) ?: return null
                cell(
                    CellTechnology.WCDMA, plmn.first, plmn.second, plmn.third,
                    id.lac.toLong(), id.cid.toLong(), info.cellSignalStrength.dbm,
                    channelNumber = id.uarfcn.takeIf { it >= 0 },
                    psc = id.psc.takeIf { it in 0..511 },
                    rscpDbm = info.cellSignalStrength.dbm.takeIf { it in -140..0 },
                    ecNoDb = if (Build.VERSION.SDK_INT >= 30) {
                        info.cellSignalStrength.ecNo.takeIf { it in -40..10 }
                    } else null
                )
            }
            is CellInfoLte -> {
                val id = info.cellIdentity
                val plmn = cellPlmn(
                    if (Build.VERSION.SDK_INT >= 28) id.mccString else null,
                    if (Build.VERSION.SDK_INT >= 28) id.mncString else null,
                    id.mcc,
                    id.mnc,
                    stringMncAvailable = Build.VERSION.SDK_INT >= 28
                ) ?: return null
                val strength = info.cellSignalStrength
                cell(
                    CellTechnology.LTE, plmn.first, plmn.second, plmn.third,
                    id.tac.toLong(), id.ci.toLong(), strength.dbm,
                    channelNumber = id.earfcn.takeIf { it >= 0 },
                    pci = id.pci.takeIf { it in 0..503 },
                    rsrpDbm = strength.rsrp.takeIf { it in -160..0 },
                    rsrqDb = strength.rsrq.takeIf { it in -60..30 },
                    sinrDb = strength.rssnr.takeIf { it in -40..60 },
                    timingAdvanceValue = strength.timingAdvance.takeIf { info.isRegistered && it in 0..1282 },
                    timingAdvanceUnit = "lte-command-index"
                )
            }
            is CellInfoNr -> {
                if (Build.VERSION.SDK_INT < 29) null
                else {
                    val id = info.cellIdentity as? CellIdentityNr ?: return null
                    val plmn = cellPlmn(
                        id.mccString,
                        id.mncString,
                        legacyMcc = -1,
                        legacyMnc = -1,
                        stringMncAvailable = true
                    ) ?: return null
                    val strength = info.cellSignalStrength as? CellSignalStrengthNr ?: return null
                    cell(
                        CellTechnology.NR, plmn.first, plmn.second, plmn.third,
                        id.tac.toLong(), id.nci, strength.dbm,
                        channelNumber = id.nrarfcn.takeIf { it >= 0 },
                        pci = id.pci.takeIf { it in 0..1007 },
                        rsrpDbm = strength.ssRsrp.takeIf { it in -160..0 },
                        rsrqDb = strength.ssRsrq.takeIf { it in -60..30 },
                        sinrDb = strength.ssSinr.takeIf { it in -40..60 },
                        timingAdvanceValue = if (Build.VERSION.SDK_INT >= 34) {
                            strength.timingAdvanceMicros.takeIf { info.isRegistered && it in 0..3846 }
                        } else null,
                        timingAdvanceUnit = "nr-command-index"
                    )
                }
            }
            else -> null
        }
    } catch (_: RuntimeException) {
        null
    }

    private fun cellPlmn(
        mccString: String?,
        mncString: String?,
        legacyMcc: Int,
        legacyMnc: Int,
        stringMncAvailable: Boolean
    ): Triple<String, String, Boolean>? {
        val mcc = mccString?.trim()?.takeIf { it.matches(Regex("^[0-9]{3}$")) }
            ?: legacyMcc.takeIf { it in 1..999 }?.toString()
            ?: return null
        val rawMnc = mncString?.trim()?.takeIf { it.matches(Regex("^[0-9]{2,3}$")) }
        val mnc = rawMnc ?: legacyMnc.takeIf { it in 0..999 }?.toString() ?: return null
        return Triple(mcc, mnc, stringMncAvailable && rawMnc != null)
    }

    private fun cell(
        technology: CellTechnology,
        mcc: String,
        mnc: String,
        mncLengthKnown: Boolean,
        area: Long,
        id: Long,
        rssi: Int,
        channelNumber: Int? = null,
        bsic: Int? = null,
        psc: Int? = null,
        pci: Int? = null,
        rsrpDbm: Int? = null,
        rsrqDb: Int? = null,
        sinrDb: Int? = null,
        rscpDbm: Int? = null,
        ecNoDb: Int? = null,
        timingAdvanceValue: Int? = null,
        timingAdvanceUnit: String? = null
    ): CellObservation? {
        if (!mcc.matches(Regex("^[0-9]{3}$")) ||
            !mnc.matches(if (mncLengthKnown) Regex("^[0-9]{2,3}$") else Regex("^[0-9]{1,3}$")) ||
            area < 0L || id <= 0L || rssi !in -160..0
        ) return null
        if (technology != CellTechnology.NR && id > Int.MAX_VALUE.toLong()) return null
        if (technology == CellTechnology.NR && id > 68_719_476_735L) return null
        val metadata = runCatching {
            CellSignalMetadata(
                technology = technology,
                mcc = mcc,
                mnc = mnc,
                mncLengthKnown = mncLengthKnown,
                areaCode = area,
                cellId = id,
                channelNumber = channelNumber,
                bsic = bsic,
                psc = psc,
                pci = pci,
                rsrpDbm = rsrpDbm,
                rsrqDb = rsrqDb,
                sinrDb = sinrDb,
                rscpDbm = rscpDbm,
                ecNoDb = ecNoDb,
                timingAdvanceValue = timingAdvanceValue,
                timingAdvanceUnit = timingAdvanceValue?.let { timingAdvanceUnit }
            )
        }.getOrNull() ?: return null
        return CellObservation(metadata, rssi)
    }

    private suspend fun collectBluetooth(passiveBleOnly: Boolean = false): TimedRadioSignals {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "BLE пропущен: нет разрешения точной геолокации")
            return TimedRadioSignals(emptyList(), null)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "BLE пропущен: нет BLUETOOTH_SCAN")
            return TimedRadioSignals(emptyList(), null)
        }
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: run {
            DiagnosticLogStore.log(context, "RADIO_BLE", "BluetoothManager недоступен", "ERROR")
            return TimedRadioSignals(emptyList(), null)
        }
        val adapter = try { manager.adapter } catch (error: SecurityException) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "Доступ к Bluetooth-адаптеру запрещён: ${error.message ?: "SecurityException"}", "ERROR")
            null
        } catch (error: RuntimeException) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "Не удалось получить Bluetooth-адаптер: ${error.javaClass.simpleName}", "ERROR")
            null
        } ?: return TimedRadioSignals(emptyList(), null)
        val scanner = try { adapter.bluetoothLeScanner } catch (error: SecurityException) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "Доступ к BLE scanner запрещён", "ERROR")
            null
        } catch (error: RuntimeException) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "BLE scanner недоступен: ${error.javaClass.simpleName}", "ERROR")
            null
        } ?: return TimedRadioSignals(emptyList(), null)
        val bluetoothEnabled = try {
            adapter.isEnabled
        } catch (error: SecurityException) {
            DiagnosticLogStore.log(
                context, "RADIO_BLE",
                "Android запретил проверку состояния Bluetooth; проверь BLUETOOTH_CONNECT: ${error.message ?: "SecurityException"}",
                "ERROR"
            )
            false
        } catch (error: RuntimeException) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "Не удалось проверить Bluetooth: ${error.javaClass.simpleName}", "ERROR")
            false
        }
        if (!bluetoothEnabled) {
            DiagnosticLogStore.log(context, "RADIO_BLE", "Bluetooth выключен или состояние адаптера недоступно")
            return TimedRadioSignals(emptyList(), null)
        }

        val nowElapsedMs = SystemClock.elapsedRealtime()
        val cachedAgeMs = if (lastBleScanFinishedAtElapsedMs > 0L &&
            nowElapsedMs >= lastBleScanFinishedAtElapsedMs) {
            nowElapsedMs - lastBleScanFinishedAtElapsedMs
        } else Long.MAX_VALUE

        // Avoid starting/stopping the Bluetooth scanner on every 1-second location tick.
        // If no recent cache exists during the cooldown, return no BLE data instead of bypassing it.
        if (!RadioFixReliability.shouldRequestBleScan(nowElapsedMs, lastBleScanStartedAtElapsedMs)) {
            return if (cachedBleSignals.isNotEmpty() && cachedAgeMs <= RadioFixReliability.BLE_MAX_CACHE_AGE_MS) {
                TimedRadioSignals(cachedBleSignals, cachedAgeMs, cachedBleProtocols, cachedBleDetails)
            } else {
                TimedRadioSignals(emptyList(), null)
            }
        }

        lastBleScanStartedAtElapsedMs = nowElapsedMs
        val freshScan = suspendCancellableCoroutine<BleScanPayload> { continuation ->
            val seen = linkedMapOf<String, BleRssiAccumulator>()
            val seenProtocols = linkedSetOf<String>()
            val seenDetails = linkedSetOf<String>()
            val resultLock = Any()
            val completed = AtomicBoolean(false)
            val handler = Handler(Looper.getMainLooper())
            lateinit var callback: ScanCallback

            fun snapshot(): BleScanPayload = synchronized(resultLock) {
                BleScanPayload(seen.map { (identifier, accumulator) -> accumulator.toSignal(identifier) }, seenProtocols.toSet(), seenDetails.toList())
            }

            // Scan failure and timeout can race. Only the first completion may resume the
            // coroutine, and callbacks cannot mutate results after the scan has completed.
            fun finish(results: BleScanPayload) {
                if (!completed.compareAndSet(false, true)) return
                if (continuation.isActive) continuation.resume(results)
            }

            val stopTask = object : Runnable {
                override fun run() {
                    try { scanner.stopScan(callback) } catch (_: SecurityException) { } catch (_: RuntimeException) { }
                    finish(snapshot())
                }
            }
            callback = object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    if (completed.get() || result.rssi !in -115..0) return

                    val scanRecord = result.scanRecord
                    val manufacturerData = buildMap<Int, ByteArray> {
                        val data = try { scanRecord?.manufacturerSpecificData } catch (_: RuntimeException) { null }
                        if (data != null) {
                            for (index in 0 until data.size()) {
                                val payload = data.valueAt(index) ?: continue
                                put(data.keyAt(index), payload)
                            }
                        }
                    }
                    val serviceData = try {
                        scanRecord?.serviceData?.mapNotNull { (uuid, payload) ->
                            payload?.let { uuid.uuid.toString() to it }
                        }?.toMap().orEmpty()
                    } catch (_: RuntimeException) {
                        emptyMap()
                    }

                    // Decode the supported frames once. Only protocol-defined stable IDs
                    // become position fingerprints; URL, telemetry and rotating EID remain
                    // metadata and never become synthetic beacon coordinates.
                    val frames = BleBeaconAdvertisementParser.parse(manufacturerData, serviceData)
                    val protocolNames = frames.mapNotNull { frame ->
                        when (frame) {
                            is BleBeaconFrame.StableIdentity -> frame.protocol
                            is BleBeaconFrame.EddystoneUrl -> "eddystone-url"
                            is BleBeaconFrame.EddystoneTelemetry -> "eddystone-tlm"
                            is BleBeaconFrame.EddystoneEphemeralId -> "eddystone-eid"
                            is BleBeaconFrame.RuuviTelemetry -> "ruuvi-rawv2"
                        }
                    }.toSet()
                    val protocolIdentities = BleBeaconAdvertisementParser.positionIdentifiers(
                        frames = frames,
                        beaconOnly = passiveBleOnly
                    )

                    val identifiers = if (protocolIdentities.isNotEmpty()) {
                        protocolIdentities
                    } else if (!passiveBleOnly && Build.VERSION.SDK_INT >= 35 &&
                        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
                            PackageManager.PERMISSION_GRANTED
                    ) {
                        // On API 35+ Android explicitly classifies the address. Keep only a
                        // reported public unicast address; RANDOM/ANONYMOUS/UNKNOWN are transient.
                        // BLUETOOTH_CONNECT is checked rather than requested by the scanner.
                        val device = try { result.device } catch (_: SecurityException) { null }
                            catch (_: RuntimeException) { null }
                        val addressType = try { device?.addressType } catch (_: SecurityException) { null }
                            catch (_: RuntimeException) { null }
                        val address = try { device?.address?.lowercase(Locale.ROOT) }
                            catch (_: SecurityException) { null }
                            catch (_: RuntimeException) { null }
                        if (BleAddressPolicy.isStablePublicAddress(
                                addressType = addressType,
                                publicAddressType = BluetoothDevice.ADDRESS_TYPE_PUBLIC,
                                address = address
                            )
                        ) listOf(address!!) else emptyList()
                    } else {
                        // Older Android versions do not expose the advertiser address type.
                        // A MAC-only fallback would misclassify rotating private addresses.
                        emptyList()
                    }

                    val measuredAt = result.timestampNanos.takeIf { it > 0L }
                    val stableIdentities = frames.filterIsInstance<BleBeaconFrame.StableIdentity>()
                    val referenceRssiByIdentifier: Map<String, Int> = stableIdentities
                        .filter { it.protocol in setOf("ibeacon", "altbeacon", "sembeacon") }
                        .mapNotNull { frame ->
                            frame.calibratedTxPowerDbm?.let { txPower ->
                                frame.identifier to txPower
                            }
                        }.toMap()
                    synchronized(resultLock) {
                        if (!completed.get()) {
                            seenProtocols.addAll(protocolNames)
                            if (seenDetails.size < 8) {
                                frames.mapNotNull(BleBeaconAdvertisementParser::summary)
                                    .forEach { if (seenDetails.size < 8) seenDetails.add(it.take(180)) }
                            }
                            identifiers.forEach { identifier ->
                                val accumulator = seen[identifier] ?: run {
                                    if (seen.size >= 128) return@forEach
                                    BleRssiAccumulator().also { seen[identifier] = it }
                                }
                                accumulator.add(
                                    rssi = result.rssi,
                                    timestampNanos = measuredAt,
                                    referenceRssi = referenceRssiByIdentifier[identifier]
                                )
                            }
                        }
                    }
                }
                override fun onBatchScanResults(results: MutableList<ScanResult>) {
                    results.forEach { onScanResult(0, it) }
                }
                override fun onScanFailed(errorCode: Int) {
                    DiagnosticLogStore.log(context, "RADIO_BLE", "BLE scan failed: Android errorCode=$errorCode")
                    handler.removeCallbacks(stopTask)
                    try { scanner.stopScan(this) } catch (_: SecurityException) { } catch (_: RuntimeException) { }
                    finish(snapshot())
                }
            }
            try {
                scanner.startScan(null, ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build(), callback)
                handler.postDelayed(stopTask, BLE_SCAN_MS)
            } catch (error: SecurityException) {
                DiagnosticLogStore.log(context, "RADIO_BLE", "BLE scan запрещён Android: ${error.message ?: "SecurityException"}", "ERROR")
                finish(BleScanPayload(emptyList(), emptySet(), emptyList()))
            } catch (error: RuntimeException) {
                DiagnosticLogStore.log(context, "RADIO_BLE", "Ошибка запуска BLE scan: ${error.javaClass.simpleName}", "ERROR")
                finish(BleScanPayload(emptyList(), emptySet(), emptyList()))
            }
            continuation.invokeOnCancellation {
                completed.set(true)
                handler.removeCallbacks(stopTask)
                try { scanner.stopScan(callback) } catch (_: SecurityException) { } catch (_: RuntimeException) { }
            }
        }

        val finishedAt = SystemClock.elapsedRealtime()
        if (freshScan.signals.isNotEmpty()) {
            cachedBleSignals = freshScan.signals
            cachedBleProtocols = freshScan.protocols
            cachedBleDetails = freshScan.details
            lastBleScanFinishedAtElapsedMs = finishedAt
            return TimedRadioSignals(freshScan.signals, 0L, freshScan.protocols, freshScan.details)
        }
        // If a BLE scan failed or returned nothing, a recent snapshot can bridge this one miss.
        // The age penalty and hard cache limit stop that old data from looking continuously fresh.
        val ageAfterAttempt = if (lastBleScanFinishedAtElapsedMs > 0L &&
            finishedAt >= lastBleScanFinishedAtElapsedMs) {
            finishedAt - lastBleScanFinishedAtElapsedMs
        } else Long.MAX_VALUE
        if (cachedBleSignals.isNotEmpty() && ageAfterAttempt <= RadioFixReliability.BLE_MAX_CACHE_AGE_MS) {
            return TimedRadioSignals(
                cachedBleSignals, ageAfterAttempt,
                cachedBleProtocols + freshScan.protocols,
                (cachedBleDetails + freshScan.details).distinct().take(8)
            )
        }
        cachedBleSignals = emptyList()
        cachedBleProtocols = emptySet()
        cachedBleDetails = emptyList()
        lastBleScanFinishedAtElapsedMs = 0L
        return TimedRadioSignals(emptyList(), null, freshScan.protocols, freshScan.details)
    }

    private fun wifiScanThrottlingEnabled(manager: WifiManager): Boolean? {
        // Prefer the system setting when exposed. On newer Android versions the framework
        // API is the fallback; unknown state is treated conservatively by the pacing policy.
        val globalSetting = try {
            Settings.Global.getInt(applicationContext.contentResolver, "wifi_scan_throttle_enabled", -1)
        } catch (_: RuntimeException) {
            -1
        }
        return when (globalSetting) {
            0 -> false
            1 -> true
            else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                try { manager.isScanThrottleEnabled } catch (_: RuntimeException) { null }
            } else null
        }
    }

    companion object {
        private val snapshotMutex = Mutex()
        private val LOCAL_CELL_SITE_ESTIMATOR_LOCK = Any()
        private val AUTO_REFRESH_LOCK = Any()
        private val WIFI_SCAN_MONITOR_LOCK = Any()
        private var wifiScanResultsMonitor: WifiScanResultsMonitor? = null
        private var lastAutomaticDatabaseSnapshotElapsedMs = 0L
        private const val AUTO_REFRESH_PREFS = "external_radio_database_auto_refresh"
        private const val KEY_BEACON_IDENTITY = "beacondb_identity_sha256"
        private const val KEY_BEACON_ATTEMPT_AT = "beacondb_last_attempt_at"
        private const val KEY_BEACON_SUCCESS_AT = "beacondb_last_success_at"
        private const val KEY_BEACON_FALLBACK_LAST_SUCCESS = "beacondb_fallback_last_success"
        private const val KEY_BEACON_FALLBACK_LAST_RESPONSE_AT = "beacondb_fallback_last_response_at"
        private const val KEY_BEACON_FALLBACK_LAST_MESSAGE = "beacondb_fallback_last_message"
        private var lastWifiScanRequestAtElapsedMs = 0L
        private val wifiScanRequestTimesElapsedMs = ArrayList<Long>(4)
        private var lastCellInfoRefreshRequestedAtElapsedMs = 0L
        private var lastBleScanStartedAtElapsedMs = 0L
        private var lastBleScanFinishedAtElapsedMs = 0L
        private var cachedBleSignals: List<RadioSignal> = emptyList()
        private var cachedBleProtocols: Set<String> = emptySet()
        private var cachedBleDetails: List<String> = emptyList()
        private const val WIFI_SCAN_WAIT_MS = 3_000L
        private const val BLE_SCAN_MS = 2_500L
        private const val MAX_WIFI = 64
        private const val MAX_CELLS = 16
        private val MAC_REGEX = Regex("(?i)^[0-9a-f]{2}(:[0-9a-f]{2}){5}$")

        private fun getWifiScanResultsMonitor(context: Context): WifiScanResultsMonitor =
            synchronized(WIFI_SCAN_MONITOR_LOCK) {
                wifiScanResultsMonitor ?: WifiScanResultsMonitor(context.applicationContext).also {
                    wifiScanResultsMonitor = it
                }
            }


        fun loadLastEstimate(context: Context): RadioEstimate? {
            val p = context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
            val lat = p.getString(ClearGpsPreferences.KEY_LAST_LAT, null)?.toDoubleOrNull() ?: return null
            val lon = p.getString(ClearGpsPreferences.KEY_LAST_LON, null)?.toDoubleOrNull() ?: return null
            val accuracy = p.getString(ClearGpsPreferences.KEY_LAST_ACCURACY, null)?.toDoubleOrNull() ?: return null
            if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 ||
                lon !in -180.0..180.0 || !accuracy.isFinite() || accuracy <= 0.0) return null
            return RadioEstimate(
                latitude = lat,
                longitude = lon,
                accuracyMeters = accuracy,
                updatedAt = p.getLong(ClearGpsPreferences.KEY_LAST_ESTIMATE_AT, 0L),
                fingerprint = p.getString(ClearGpsPreferences.KEY_LAST_FINGERPRINT, "") ?: "",
                fallbackUsed = true,
                matchedCount = p.getInt(ClearGpsPreferences.KEY_LAST_MATCHED_COUNT, 0),
                contributingSources = (p.getString(ClearGpsPreferences.KEY_LAST_CONTRIBUTING_SOURCES, "") ?: "")
                    .split(',').filter { it.isNotBlank() }.toSet(),
                sourceConflictDetected = p.getBoolean(ClearGpsPreferences.KEY_LAST_SOURCE_CONFLICT, false)
            )
        }

        fun saveEstimate(context: Context, estimate: RadioEstimate) {
            context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE).edit()
                .putString(ClearGpsPreferences.KEY_LAST_LAT, estimate.latitude.toString())
                .putString(ClearGpsPreferences.KEY_LAST_LON, estimate.longitude.toString())
                .putString(ClearGpsPreferences.KEY_LAST_ACCURACY, estimate.accuracyMeters.toString())
                .putLong(ClearGpsPreferences.KEY_LAST_ESTIMATE_AT, estimate.updatedAt)
                .putString(ClearGpsPreferences.KEY_LAST_FINGERPRINT, estimate.fingerprint)
                .putInt(ClearGpsPreferences.KEY_LAST_MATCHED_COUNT, estimate.matchedCount)
                .putString(ClearGpsPreferences.KEY_LAST_CONTRIBUTING_SOURCES, estimate.contributingSources.sorted().joinToString(","))
                .putBoolean(ClearGpsPreferences.KEY_LAST_SOURCE_CONFLICT, estimate.sourceConflictDetected)
                .apply()
        }
    }
}
