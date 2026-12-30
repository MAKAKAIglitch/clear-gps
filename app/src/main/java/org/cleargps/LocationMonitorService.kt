package org.cleargps

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.GnssMeasurementsEvent
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.IBinder
import java.io.File
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.cleargps.core.FilterDecision
import org.cleargps.core.FilterState
import org.cleargps.core.GnssRfSnapshot
import org.cleargps.core.LocationFilterEngine
import org.cleargps.core.RiskZoneMembershipTracker
import org.cleargps.core.ZonePoint
import org.cleargps.core.ZoneStore
import org.cleargps.core.GnssDeviceBaselineSnapshot
import org.cleargps.core.GnssReplayMeasurement
import org.cleargps.core.GnssReplaySatellite
import org.cleargps.core.RadioPositionSnapshot
import org.cleargps.core.ObdVehicleSpeedSnapshot
import org.cleargps.fusion.HorizontalAccelerationSample
import org.cleargps.fusion.PositionFusionConfig
import org.cleargps.fusion.PositionFusionMotionModel
import org.cleargps.fusion.PositionFusionTimeline
import org.cleargps.fusion.PositionMeasurement
import org.cleargps.fusion.PositionMotionState

private const val AUTO_RADIO_MAXIMUM_PREDICTION_AGE_NANOS = 30_000_000_000L

private data class LastResortFallback(val source: String, val location: Location)

class LocationMonitorService : Service(), LocationListener {
    private lateinit var manager: LocationManager
    private lateinit var prefs: android.content.SharedPreferences
    private val engine = LocationFilterEngine()
    // Admits trusted GNSS and bounded radio measurements into a chronological replay timeline.
    private val positionFusionEngine = PositionFusionTimeline()
    // Radio updates arrive less frequently than GNSS; keep their history separate and allow
    // the 45-second evidence window without changing normal GNSS fusion semantics.
    private val autoRadioPositionFusionEngine = PositionFusionTimeline(
        config = PositionFusionConfig(
            maximumPredictionAgeNanos = AUTO_RADIO_MAXIMUM_PREDICTION_AGE_NANOS,
            maximumMeasurementGapNanos = 45_000_000_000L
        )
    )
    // Radio-only has its own timeline and never shares state with the physical GNSS filter.
    private val radioOnlyPositionFusionEngine = PositionFusionTimeline(
        config = PositionFusionConfig(
            maximumPredictionAgeNanos = AUTO_RADIO_MAXIMUM_PREDICTION_AGE_NANOS,
            maximumMeasurementGapNanos = 45_000_000_000L
        )
    )
    private var radioOnlyMotionAnchor: PositionMeasurement? = null
    private var radioOnlyLocationTemplate: Location? = null
    private val riskZoneMembership = RiskZoneMembershipTracker()
    private val spoofZoneService by lazy(LazyThreadSafetyMode.NONE) { SpoofZoneService(applicationContext) }
    private var mock: MockLocationOutput? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var radioOnlyJob: Job? = null
    private var vehicleLocationJob: Job? = null
    private var radioFusionJob: Job? = null
    private var autoPositionModeJob: Job? = null
    private var autoRadioDatabaseRefreshJob: Job? = null
    private var replayRadioCaptureJob: Job? = null
    private var obd2FallbackJob: Job? = null
    private var mockFreshnessJob: Job? = null
    private var beaconDbOutputJob: Job? = null
    private var beaconDbOutputGeneration = 0L
    private var beaconDbOutputPositionMode: String? = null
    private var beaconDbOutputUntilElapsed = 0L
    private var lastTrustedGpsFixForObd2: Location? = null
    // Snapshot the last physical GPS velocity before Auto mode switches to radio-only operation.
    private var lastTrustedGpsMotionSeed: Location? = null
    private var obd2FallbackPublished = false
    private var lastRadioMockFix: Location? = null
    private var lastRadioMockFixAtElapsedMs = 0L
    private var activePositionMode: String? = null
    private var gpsAcquisitionJob: Job? = null
    private var gpsAcquisitionStartedAtElapsedMs = 0L
    private var gpsFirstFixReceived = false
    private var lastGpsLocationElapsedRealtimeNanos = 0L
    private var autoPositionModeState = AutoPositionModePolicy.initialState()
    private var autoPositionModeStartedAtElapsedMs = 0L
    private var autoGpsFixEverReceived = false
    private var lastGpsProbeLocation: Location? = null
    private var autoRadioMotionAnchor: PositionMeasurement? = null
    private var gnssStatusRegistered = false
    private var gnssMeasurementsRegistered = false
    private var serviceHeartbeatJob: Job? = null
    private var barometerReader: AndroidBarometerSensorReader? = null
    private var imuMotionReader: AndroidImuMotionReader? = null
    private var motionActivityReader: AndroidMotionActivityReader? = null
    private var demSampleJob: Job? = null
    private var demSampleGeneration = 0L
    private var lastDemSampleRequestElapsedRealtimeNanos = 0L
    private var lastAltitudeDiagnosticKey: String? = null

    // Ephemeral aggregate only; never persisted or exported.
    private var lastStatusMeanCn0DbHz: Double? = null
    private var lastStatusConstellationCount = 0
    private var lastStatusAtNanos = 0L

    private val gnssStatusCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            val count = status.satelliteCount
            val cn0Values = (0 until count).mapNotNull { index ->
                status.getCn0DbHz(index).toDouble().takeIf { it.isFinite() && it > 0.0 }
            }
            val mean = cn0Values.average().takeIf { cn0Values.isNotEmpty() && it.isFinite() }
            val spread = if (cn0Values.size >= 2 && mean != null) {
                kotlin.math.sqrt(cn0Values.sumOf { value -> (value - mean) * (value - mean) } / cn0Values.size)
            } else null
            val constellations = (0 until count).map { status.getConstellationType(it) }
                .filter { it != GnssStatus.CONSTELLATION_UNKNOWN }.distinct().size
            lastStatusMeanCn0DbHz = mean
            lastStatusConstellationCount = constellations
            val nowNanos = SystemClock.elapsedRealtimeNanos()
            lastStatusAtNanos = nowNanos
            val liveSatellites = (0 until count).mapNotNull { index ->
                val svid = status.getSvid(index)
                if (svid !in 1..4096) return@mapNotNull null
                val carrierFrequencyHz = try {
                    if (status.hasCarrierFrequencyHz(index)) {
                        status.getCarrierFrequencyHz(index).toDouble().takeIf { it.isFinite() && it > 0.0 }
                    } else null
                } catch (_: RuntimeException) {
                    null
                }
                val basebandCn0 = if (Build.VERSION.SDK_INT >= 30) {
                    try {
                        if (status.hasBasebandCn0DbHz(index)) {
                            status.getBasebandCn0DbHz(index).toDouble().takeIf { it.isFinite() && it > 0.0 }
                        } else null
                    } catch (_: RuntimeException) {
                        null
                    }
                } else null
                GnssSatelliteReading(
                    constellationType = status.getConstellationType(index),
                    svid = svid,
                    cn0DbHz = status.getCn0DbHz(index).toDouble().takeIf { it.isFinite() && it > 0.0 },
                    elevationDegrees = status.getElevationDegrees(index).toDouble().takeIf { it.isFinite() },
                    azimuthDegrees = status.getAzimuthDegrees(index).toDouble().takeIf { it.isFinite() },
                    usedInFix = status.usedInFix(index),
                    reportedCarrierFrequencyHz = carrierFrequencyHz,
                    basebandCn0DbHz = basebandCn0
                )
            }
            GnssDiagnosticsLiveStore.updateSatelliteStatus(nowNanos, liveSatellites)
            val signalSnapshot = org.cleargps.core.GnssSignalSnapshot(
                elapsedRealtimeNanos = nowNanos,
                satellitesVisible = count,
                satellitesUsedInFix = (0 until count).count { status.usedInFix(it) },
                meanCn0DbHz = mean,
                cn0SpreadDb = spread,
                constellationCount = constellations,
                strongSignalCount = cn0Values.count { it >= 32.0 }
            )
            try {
                GnssReplayRecorder.recordSignal(this@LocationMonitorService, nowNanos, signalSnapshot,
                    liveSatellites.map { r -> GnssReplaySatellite(
                        r.constellationType, r.svid, r.cn0DbHz, r.elevationDegrees, r.azimuthDegrees,
                        r.usedInFix, r.reportedCarrierFrequencyHz, r.basebandCn0DbHz
                    ) })
            } catch (_: RuntimeException) {
                // Replay capture must never interrupt live GNSS callbacks.
            }
            val assessment = engine.observeGnssSignal(signalSnapshot)
            persistGnssReceptionDiagnostics()
            assessment?.let(::publishSignalDecision)
        }
    }

    private val gnssMeasurementsCallback = object : GnssMeasurementsEvent.Callback() {
        @Suppress("DEPRECATION")
        override fun onGnssMeasurementsReceived(event: GnssMeasurementsEvent) {
            try {
                val measurements = event.measurements
                val cn0Values = measurements.mapNotNull { measurement ->
                    measurement.cn0DbHz.toDouble().takeIf { it.isFinite() && it > 0.0 }
                }
                // API 33+ exposes AGC separately, including when per-satellite measurements
                // are temporarily absent. Older APIs use the AGC field on GnssMeasurement.
                val agcValues = if (Build.VERSION.SDK_INT >= 33) {
                    event.gnssAutomaticGainControls.mapNotNull { it.levelDb.takeIf(Double::isFinite) }
                } else {
                    measurements.mapNotNull { measurement ->
                        try {
                            if (measurement.hasAutomaticGainControlLevelDb()) {
                                measurement.getAutomaticGainControlLevelDb().takeIf(Double::isFinite)
                            } else {
                                null
                            }
                        } catch (_: RuntimeException) {
                            null
                        }
                    }
                }
                val nowNanos = SystemClock.elapsedRealtimeNanos()
                val liveMeasurements = measurements.mapNotNull { measurement ->
                    try {
                        val frequencyHz = measurement.carrierFrequencyHz.toDouble()
                            .takeIf { it.isFinite() && it > 0.0 }
                        val satelliteAgcDb = if (Build.VERSION.SDK_INT < 33) {
                            try {
                                if (measurement.hasAutomaticGainControlLevelDb()) {
                                    measurement.getAutomaticGainControlLevelDb().takeIf(Double::isFinite)
                                } else null
                            } catch (_: RuntimeException) {
                                null
                            }
                        } else null
                        if (frequencyHz == null && satelliteAgcDb == null) null
                        else GnssSatelliteMeasurement(
                            constellationType = measurement.constellationType,
                            svid = measurement.svid,
                            carrierFrequencyHz = frequencyHz,
                            agcDb = satelliteAgcDb
                        )
                    } catch (_: RuntimeException) {
                        null
                    }
                }
                val agcBands = if (Build.VERSION.SDK_INT >= 33) {
                    event.gnssAutomaticGainControls.mapNotNull { reading ->
                        val frequencyHz = reading.carrierFrequencyHz.toDouble()
                            .takeIf { it.isFinite() && it > 0.0 }
                        val levelDb = reading.levelDb.takeIf(Double::isFinite)
                        if (frequencyHz == null || levelDb == null) null
                        else GnssAgcBandReading(
                            constellationType = reading.constellationType,
                            carrierFrequencyHz = frequencyHz,
                            levelDb = levelDb
                        )
                    }
                } else emptyList()
                GnssDiagnosticsLiveStore.updateMeasurements(nowNanos, liveMeasurements, agcBands)
                val meanCn0FromMeasurements =
                    cn0Values.average().takeIf { cn0Values.isNotEmpty() && it.isFinite() }
                val statusFresh = lastStatusAtNanos > 0L &&
                    nowNanos >= lastStatusAtNanos &&
                    nowNanos - lastStatusAtNanos <= 3_000_000_000L
                val meanCn0 = meanCn0FromMeasurements
                    ?: lastStatusMeanCn0DbHz.takeIf { statusFresh }
                val meanAgc = agcValues.average().takeIf { agcValues.isNotEmpty() && it.isFinite() }
                val measurementConstellations = measurements.map { it.constellationType }
                    .filter { it != GnssStatus.CONSTELLATION_UNKNOWN }.distinct().size
                val constellationCount = if (measurementConstellations > 0) measurementConstellations
                    else lastStatusConstellationCount.takeIf { statusFresh } ?: 0
                val signalCount = maxOf(cn0Values.size, agcValues.size)
                val rfSnapshot = GnssRfSnapshot(
                    elapsedRealtimeNanos = nowNanos,
                    signalCount = signalCount,
                    constellationCount = constellationCount,
                    meanCn0DbHz = meanCn0,
                    meanAgcDb = meanAgc,
                    agcSampleCount = agcValues.size
                )
                try {
                    val replayMeasurements = measurements.mapNotNull { m ->
                        try {
                            val frequency = m.carrierFrequencyHz.toDouble().takeIf { it.isFinite() && it > 0.0 }
                            val agc = if (Build.VERSION.SDK_INT < 33) {
                                try { if (m.hasAutomaticGainControlLevelDb()) m.getAutomaticGainControlLevelDb().takeIf(Double::isFinite) else null }
                                catch (_: RuntimeException) { null }
                            } else null
                            GnssReplayMeasurement(
                                m.constellationType, m.svid,
                                m.cn0DbHz.toDouble().takeIf { it.isFinite() && it > 0.0 }, frequency, agc,
                                m.pseudorangeRateMetersPerSecond.takeIf(Double::isFinite),
                                m.pseudorangeRateUncertaintyMetersPerSecond.takeIf { it.isFinite() && it >= 0.0 },
                                m.receivedSvTimeNanos.takeIf { it >= 0L },
                                m.receivedSvTimeUncertaintyNanos.takeIf { it >= 0L }, m.state
                            )
                        } catch (_: RuntimeException) { null }
                    }
                    GnssReplayRecorder.recordRf(this@LocationMonitorService, nowNanos, rfSnapshot, replayMeasurements)
                } catch (_: RuntimeException) {
                    // Replay capture must never interrupt live measurements processing.
                }
                val assessment = engine.observeGnssMeasurements(rfSnapshot, nowNanos)
                persistGnssReceptionDiagnostics()
                assessment?.let(::publishSignalDecision)
            } catch (_: RuntimeException) {
                // Some receiver implementations provide incomplete measurements; keep monitoring.
            }
        }
    }

    private fun registerGnssStatus() {
        if (!gnssStatusRegistered) {
            try {
                gnssStatusRegistered = if (Build.VERSION.SDK_INT >= 30) {
                    manager.registerGnssStatusCallback(mainExecutor, gnssStatusCallback)
                } else {
                    manager.registerGnssStatusCallback(gnssStatusCallback, Handler(Looper.getMainLooper()))
                }
            } catch (_: SecurityException) {
                gnssStatusRegistered = false
            } catch (_: RuntimeException) {
                gnssStatusRegistered = false
            }
        }
        registerGnssMeasurements()
    }

    @Suppress("DEPRECATION")
    private fun registerGnssMeasurements() {
        if (gnssMeasurementsRegistered) return
        try {
            gnssMeasurementsRegistered = when {
                Build.VERSION.SDK_INT >= 31 ->
                    manager.registerGnssMeasurementsCallback(mainExecutor, gnssMeasurementsCallback)
                Build.VERSION.SDK_INT <= 29 ->
                    manager.registerGnssMeasurementsCallback(
                        gnssMeasurementsCallback,
                        Handler(Looper.getMainLooper())
                    )
                else -> false // Android 11's legacy measurement-delivery regression; signal status still works.
            }
        } catch (_: SecurityException) {
            gnssMeasurementsRegistered = false
        } catch (_: RuntimeException) {
            gnssMeasurementsRegistered = false
        }
    }

    private fun unregisterGnssMeasurements() {
        if (!gnssMeasurementsRegistered) return
        try {
            manager.unregisterGnssMeasurementsCallback(gnssMeasurementsCallback)
        } catch (_: RuntimeException) {
        } finally {
            gnssMeasurementsRegistered = false
        }
    }

    private fun unregisterGnssStatus() {
        if (gnssStatusRegistered) {
            try {
                manager.unregisterGnssStatusCallback(gnssStatusCallback)
            } catch (_: RuntimeException) {
            } finally {
                gnssStatusRegistered = false
            }
        }
        unregisterGnssMeasurements()
    }

    override fun onCreate() {
        super.onCreate()
        manager = getSystemService(LOCATION_SERVICE) as LocationManager
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
        GnssReplayRecorder.reconcileInterruptedSession(this)
        GnssDeviceBaselineStore.load(this)?.let { savedBaseline ->
            if (!engine.restoreDeviceBaseline(savedBaseline)) GnssDeviceBaselineStore.clear(this)
        }
        mock = MockLocationOutput(this)
        barometerReader = AndroidBarometerSensorReader(this)
        imuMotionReader = AndroidImuMotionReader(this)
        motionActivityReader = AndroidMotionActivityReader(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.notification_monitor_channel), NotificationManager.IMPORTANCE_LOW))
        }
        startServiceHeartbeatLoop()
    }

    private fun startServiceHeartbeatLoop() {
        serviceHeartbeatJob?.cancel()
        serviceHeartbeatJob = serviceScope.launch {
            while (isActive) {
                if (prefs.getBoolean(KEY_MONITORING, false)) {
                    prefs.edit()
                        .putLong(ServiceRecoveryWatchdog.KEY_SERVICE_HEARTBEAT_ELAPSED_MS, SystemClock.elapsedRealtime())
                        .apply()
                }
                delay(SERVICE_HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                prefs.edit().putBoolean(KEY_MONITORING, false).apply()
                ServiceRecoveryWatchdog.cancel(this)
                stopTracking()
                prefs.edit()
                    .putBoolean(KEY_HAS_OUTPUT, false)
                    .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                    .putString(KEY_SOURCE, "NONE")
                    .putString(KEY_STATE, FilterState.WAITING.name)
                    .putInt(KEY_SCORE, 0)
                    .putBoolean(KEY_IN_ZONE, false)
                    .putString(KEY_REASONS, "")
                    .remove(KEY_LAT)
                    .remove(KEY_LON)
                    .remove(KEY_ACCURACY)
                    .apply()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PUBLISH_BEACONDB_FIX -> {
                startForeground(NOTIFICATION_ID, notification(getString(R.string.notification_start_beacon)))
                val request = intent ?: return START_NOT_STICKY
                val latitude = request.getDoubleExtra(EXTRA_BEACONDB_LATITUDE, Double.NaN)
                val longitude = request.getDoubleExtra(EXTRA_BEACONDB_LONGITUDE, Double.NaN)
                val accuracy = request.getDoubleExtra(EXTRA_BEACONDB_ACCURACY, Double.NaN)
                val safeMode = CrashLoopGuard.isSafeModeActive(this)
                val mayPublish = !safeMode &&
                    prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
                    prefs.getBoolean(KEY_MONITORING, false) &&
                    prefs.getBoolean(KEY_MOCK_ENABLED, false)
                if (!mayPublish) {
                    val reason = if (safeMode) {
                        "BeaconDB mock output blocked by crash-loop safe mode. Re-enable the source explicitly after safe mode expires."
                    } else {
                        "BeaconDB mock output not started: keep BeaconDB access enabled and turn on «Включить фикс» + Mock GPS."
                    }
                    saveServiceStatus(reason)
                    DiagnosticLogStore.log(
                        this, "MOCK",
                        if (safeMode) "BeaconDB output refused by crash-loop safe mode"
                        else "BeaconDB output refused because its opt-in/monitor/mock switch is off",
                        "WARN"
                    )
                    if (prefs.getBoolean(KEY_MONITORING, false)) {
                        startTracking()
                        return START_STICKY
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                startBeaconDbMockOutput(latitude, longitude, accuracy)
                return START_STICKY
            }
            ACTION_INERTIAL_SETTING_CHANGED -> {
                if (!prefs.getBoolean(KEY_MONITORING, false)) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, notification(getString(R.string.notification_update_inertial)))
                val enabled = prefs.getBoolean(KEY_INERTIAL_NAV_ENABLED, false)
                if (enabled) {
                    val available = imuMotionReader?.start() == true
                    saveServiceStatus(if (available) {
                        getString(R.string.service_inertial_wait_fix)
                    } else {
                        getString(R.string.service_inertial_sensors_missing)
                    })
                } else {
                    imuMotionReader?.stop()
                    InertialNavigationTrailStore.clear()
                    saveServiceStatus(getString(R.string.service_inertial_disabled))
                }
                // Re-anchor on the next accepted absolute fix; samples collected before the toggle
                // must never be integrated across the setting boundary.
                positionFusionEngine.reset()
                autoRadioPositionFusionEngine.reset()
                radioOnlyPositionFusionEngine.reset()
                autoRadioMotionAnchor = null
                radioOnlyMotionAnchor = null
                radioOnlyLocationTemplate = null
                lastTrustedGpsMotionSeed = null
                return START_STICKY
            }
            ACTION_REPLAY_CAPTURE_CHANGED -> {
                if (!prefs.getBoolean(KEY_MONITORING, false)) {
                    stopReplayRadioCapture()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                val status = prefs.getString(KEY_SERVICE_STATUS, "Monitoring") ?: "Monitoring"
                startForeground(NOTIFICATION_ID, notification(status))
                configureReplayRadioCapture()
                return START_STICKY
            }
            ACTION_DISABLE_MOCK -> {
                cancelBeaconDbMockOutput()
                prefs.edit()
                    .putBoolean(KEY_MOCK_ENABLED, false)
                    .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                    .apply()
                mock?.disable()
                saveServiceStatus("Mock output disabled")
                if (!prefs.getBoolean(KEY_MONITORING, false)) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return START_NOT_STICKY
                }
                startTracking()
                return START_STICKY
            }
            ACTION_RECOVER -> {
                // A recovery request may race with the user turning monitoring off.
                // Re-check the persisted intent when the service receives the request.
                if (!prefs.getBoolean(KEY_MONITORING, false)) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, notification(getString(R.string.notification_restore_monitor)))
                prefs.edit()
                    .putLong(ServiceRecoveryWatchdog.KEY_SERVICE_HEARTBEAT_ELAPSED_MS, SystemClock.elapsedRealtime())
                    .apply()
                ServiceRecoveryWatchdog.ensureScheduled(this)
                startTracking()
                return START_STICKY
            }
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, notification(getString(R.string.notification_start_monitor)))
                prefs.edit()
                    .putBoolean(KEY_MONITORING, true)
                    .putLong(ServiceRecoveryWatchdog.KEY_SERVICE_HEARTBEAT_ELAPSED_MS, SystemClock.elapsedRealtime())
                    .apply()
                ServiceRecoveryWatchdog.ensureScheduled(this)
                startTracking()
                return START_STICKY
            }
            null -> {
                // START_STICKY can redeliver a null intent after process death. Restore only
                // a monitor that was explicitly enabled before the process disappeared.
                if (!prefs.getBoolean(KEY_MONITORING, false)) {
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                startForeground(NOTIFICATION_ID, notification(getString(R.string.notification_restore_monitor)))
                ServiceRecoveryWatchdog.ensureScheduled(this)
                startTracking()
                return START_STICKY
            }
            else -> {
                DiagnosticLogStore.log(this, "SERVICE", "Ignored unsupported service action", "WARN")
                stopSelf(startId)
                return START_NOT_STICKY
            }
        }
    }

    private fun configuredUpdateIntervalMillis(): Long {
        val configured = prefs.getInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, 3)
        val profile = BatteryProfile.fromKey(prefs.getString(ClearGpsPreferences.KEY_BATTERY_PROFILE, BatteryProfile.NORMAL.key))
        return BatteryProfilePolicy.profiledIntervalSeconds(configured, profile) * 1_000L
    }

    private fun configuredRadioScanIntervalMillis(): Long {
        val baseInterval = prefs.getInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, 3).coerceIn(1, 30)
        val adaptive = prefs.getBoolean(ClearGpsPreferences.KEY_ADAPTIVE_SCAN, true)
        val speedKmh = if (adaptive) Obd2SharedState.freshSpeedKmh(prefs)?.toFloat() else null
        val profile = BatteryProfile.fromKey(
            prefs.getString(ClearGpsPreferences.KEY_BATTERY_PROFILE, BatteryProfile.NORMAL.key)
        )
        return BatteryProfilePolicy.intervalSeconds(baseInterval, speedKmh, adaptive, profile) * 1_000L
    }

    /**
     * Broadcast one explicitly requested BeaconDB cell-only estimate for a short, bounded window.
     * No additional BeaconDB request is made here. Both mock providers are updated while all
     * physical input listeners are paused, then removed before the selected source resumes.
     */
    private fun startBeaconDbMockOutput(latitude: Double, longitude: Double, accuracyMeters: Double) {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !accuracyMeters.isFinite() || accuracyMeters !in 1.0..10_000_000.0) {
            saveServiceStatus(getString(R.string.service_beacon_invalid))
            DiagnosticLogStore.log(this, "MOCK", "BeaconDB output refused because estimate was invalid", "ERROR")
            return
        }
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            saveServiceStatus(getString(R.string.service_beacon_permission_missing))
            return
        }

        // stopTracking cancels old output loops and removes previously registered test providers.
        stopTracking()
        val safeMode = CrashLoopGuard.isSafeModeActive(this)
        if (safeMode ||
            !prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) ||
            !prefs.getBoolean(KEY_MONITORING, false) ||
            !prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
            val reason = if (safeMode) {
                "BeaconDB mock output cancelled by crash-loop safe mode."
            } else {
                "BeaconDB mock output cancelled because a required setting was turned off."
            }
            saveServiceStatus(reason)
            if (safeMode) DiagnosticLogStore.log(this, "MOCK", reason, "WARN")
            return
        }

        val generation = beaconDbOutputGeneration
        val selectedMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
        beaconDbOutputPositionMode = selectedMode
        val startedAtElapsed = SystemClock.elapsedRealtime()
        val deadlineElapsed = startedAtElapsed + BeaconDbMockPublicationPolicy.OUTPUT_WINDOW_MS
        beaconDbOutputUntilElapsed = deadlineElapsed
        startMockFreshnessWatchdog()
        beaconDbOutputJob = serviceScope.launch {
            var publicationFailure: String? = null
            try {
                while (isActive && generation == beaconDbOutputGeneration &&
                    prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
                    prefs.getBoolean(KEY_MONITORING, false) &&
                    prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
                    val nowElapsed = SystemClock.elapsedRealtime()
                    if (BeaconDbMockPublicationPolicy.hasExpired(nowElapsed, deadlineElapsed)) break

                    // The queried cell set is a snapshot, not continuous tracking. Grow the
                    // reported uncertainty while the same estimate is held for external apps.
                    val effectiveAccuracy = BeaconDbMockPublicationPolicy.effectiveAccuracyMeters(
                        accuracyMeters, nowElapsed - startedAtElapsed
                    )
                    val location = Location(LocationManager.GPS_PROVIDER).apply {
                        this.latitude = latitude
                        this.longitude = longitude
                        this.accuracy = effectiveAccuracy.toFloat()
                        time = System.currentTimeMillis()
                        elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    }

                    if (mock?.publish(
                            location, alsoPublishNetworkProvider = true, publishGpsProvider = true
                        ) != true) {
                        publicationFailure = mock?.lastError ?: "Android rejected the BeaconDB mock location."
                        saveServiceStatus("BeaconDB result was calculated, but mock output failed: $publicationFailure")
                        break
                    }

                    prefs.edit()
                        .putBoolean(KEY_HAS_OUTPUT, true)
                        .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, true)
                        .putString(KEY_SOURCE, "BEACONDB")
                        .putString(KEY_STATE, FilterState.CORRECTING.name)
                        .putInt(KEY_SCORE, 0)
                        .putBoolean(KEY_IN_ZONE, false)
                        .putString(KEY_REASONS, "Manual BeaconDB estimate from cellular identifiers; position is held, not continuously re-queried.")
                        .putString(KEY_LAT, latitude.toString())
                        .putString(KEY_LON, longitude.toString())
                        .putFloat(KEY_ACCURACY, effectiveAccuracy.toFloat())
                        .apply()

                    val remainingSeconds = ((deadlineElapsed - nowElapsed).coerceAtLeast(0L) + 999L) / 1_000L
                    val status = radioMockProviderStatus() + " · BeaconDB cell estimate · expires in " +
                        remainingSeconds + " s · uncertainty ±" + effectiveAccuracy.toInt() + " m"
                    saveServiceStatus(status)
                    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(status))

                    delay(
                        BeaconDbMockPublicationPolicy.nextDelayMillis(
                            SystemClock.elapsedRealtime(), deadlineElapsed
                        )
                    )
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } finally {
                // A user stop/source switch invalidates the generation, so this block must not
                // restart tracking over a newer service action.
                if (generation == beaconDbOutputGeneration) {
                    beaconDbOutputJob = null
                    beaconDbOutputPositionMode = null
                    beaconDbOutputUntilElapsed = 0L
                    mock?.disable()
                    prefs.edit()
                        .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                        .putBoolean(KEY_HAS_OUTPUT, false)
                        .putString(KEY_SOURCE, "NONE")
                        .remove(KEY_LAT)
                        .remove(KEY_LON)
                        .remove(KEY_ACCURACY)
                        .apply()
                    val reason = publicationFailure
                        ?: "BeaconDB mock estimate expired after 2 minutes; resuming the selected position source."
                    saveServiceStatus(reason)
                    DiagnosticLogStore.log(this@LocationMonitorService, "MOCK", reason,
                        if (publicationFailure == null) "INFO" else "ERROR")
                    if (prefs.getBoolean(KEY_MONITORING, false)) {
                        activePositionMode = null
                        startTracking()
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
    }

    private fun cancelBeaconDbMockOutput() {
        beaconDbOutputGeneration += 1L
        beaconDbOutputUntilElapsed = 0L
        beaconDbOutputPositionMode = null
        beaconDbOutputJob?.cancel()
        beaconDbOutputJob = null
    }


    /**
     * Refreshes external radio sources while the user has explicitly enabled monitoring.
     * The loop checks every 5 seconds; the repository throttles actual hardware snapshots
     * and remote requests independently to avoid battery and API quota waste.
     */
    private fun startAutoRadioDatabaseRefreshLoop() {
        val selectedMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
        // "auto" is the combined GPS + radio mode; pure GPS must not scan or send radio IDs.
        if (selectedMode !in setOf("auto", "auto_all", "radio", "radio_obd2", "android_auto_radio") ||
            !prefs.getBoolean(KEY_MONITORING, false)
        ) {
            autoRadioDatabaseRefreshJob?.cancel()
            autoRadioDatabaseRefreshJob = null
            return
        }
        if (autoRadioDatabaseRefreshJob?.isActive == true) return
        val repository = RadioGeolocationRepository(applicationContext)
        autoRadioDatabaseRefreshJob = serviceScope.launch {
            while (isActive && prefs.getBoolean(KEY_MONITORING, false)) {
                val optionalWorkAllowed = PowerPolicy.canRunOptionalBackground(this@LocationMonitorService)
                if (optionalWorkAllowed) {
                    try {
                        repository.refreshExternalDatabasesAutomatically()?.let { summary ->
                            DiagnosticLogStore.log(this@LocationMonitorService, "RADIO_DATABASE_AUTO", summary)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "RADIO_DATABASE_AUTO",
                            "Automatic database refresh skipped: ${error.javaClass.simpleName}", "WARN"
                        )
                    }
                }
                if (!prefs.getBoolean(KEY_MONITORING, false)) break
                delay(
                    if (optionalWorkAllowed) ExternalRadioDatabaseRefreshPolicy.CHECK_INTERVAL_MILLIS
                    else PowerPolicy.PAUSED_OPTIONAL_WORK_RECHECK_INTERVAL_MILLIS
                )
            }
            autoRadioDatabaseRefreshJob = null
        }
    }

    private fun startVehicleLocationPublisher(positionMode: String) {
        vehicleLocationJob?.cancel()
        vehicleLocationJob = null
        if (positionMode !in setOf("android_auto", "android_auto_radio", "android_auto_gps", "auto_all")) return
        vehicleLocationJob = serviceScope.launch {
            var lastPublishedSignature: String? = null
            while (isActive && prefs.getBoolean(KEY_MONITORING, false) &&
                prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") == positionMode
            ) {
                val nowWall = System.currentTimeMillis()
                val nowElapsed = SystemClock.elapsedRealtimeNanos()
                val candidates = mutableListOf<Pair<String, Location>>()
                val vehicle = VehicleLocationRepository.state.value.fix
                val vehicleCandidate = vehicle?.takeIf {
                    nowWall - it.receivedAtMillis in 0..10_000L &&
                        nowElapsed >= it.receivedAtElapsedRealtimeNanos &&
                        nowElapsed - it.receivedAtElapsedRealtimeNanos <= 10_000_000_000L
                }?.let { fix ->
                    Location(LocationManager.NETWORK_PROVIDER).apply {
                        latitude = fix.latitude
                        longitude = fix.longitude
                        time = fix.receivedAtMillis
                        elapsedRealtimeNanos = fix.receivedAtElapsedRealtimeNanos
                        fix.accuracyMeters?.let { accuracy = it.toFloat() }
                    }
                }
                if (positionMode != "auto_all") vehicleCandidate?.let { candidates += "ANDROID_AUTO" to it }
                if (positionMode in setOf("android_auto_gps", "auto_all")) {
                    val gps = lastTrustedGpsFixForObd2
                    if (gps != null && nowElapsed >= gps.elapsedRealtimeNanos &&
                        nowElapsed - gps.elapsedRealtimeNanos <= 15_000_000_000L
                    ) candidates += "GPS" to Location(gps)
                }
                if (positionMode == "auto_all") vehicleCandidate?.let { candidates += "ANDROID_AUTO" to it }
                if (positionMode in setOf("android_auto_radio", "auto_all")) {
                    val radio = lastRadioMockFix
                    val age = if (lastRadioMockFixAtElapsedMs > 0L) SystemClock.elapsedRealtime() - lastRadioMockFixAtElapsedMs else Long.MAX_VALUE
                    if (radio != null && age in 0..30_000L) candidates += "LOCAL_RADIO" to Location(radio)
                }
                val selected = candidates.minByOrNull { (_, location) ->
                    if (location.hasAccuracy() && location.accuracy.isFinite() && location.accuracy > 0f) location.accuracy.toDouble()
                    else Double.MAX_VALUE
                }
                if (selected != null) {
                    val (source, output) = selected
                    val mockRequested = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                    val signature = "$source:${output.latitude}:${output.longitude}:${if (output.hasAccuracy()) output.accuracy else "unknown"}:${output.elapsedRealtimeNanos}:$mockRequested"
                    if (signature == lastPublishedSignature) {
                        delay(1_000L)
                        continue
                    }
                    val published = !mockRequested || mock?.publish(
                        output, alsoPublishNetworkProvider = true, publishGpsProvider = false
                    ) == true
                    if (published) {
                        lastPublishedSignature = signature
                        val edit = prefs.edit()
                            .putBoolean(KEY_HAS_OUTPUT, true)
                            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, mockRequested)
                            .putString(KEY_SOURCE, source)
                            .putString(KEY_LAT, output.latitude.toString())
                            .putString(KEY_LON, output.longitude.toString())
                        if (output.hasAccuracy()) edit.putFloat(KEY_ACCURACY, output.accuracy) else edit.remove(KEY_ACCURACY)
                        edit.apply()
                        saveServiceStatus("$source · Android Auto source selection" +
                            (if (output.hasAccuracy()) " · ±${output.accuracy.toInt()} m" else " · accuracy unavailable"))
                    } else {
                        prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
                        saveServiceStatus("Android Auto source selected, but mock location publication failed")
                    }
                } else if (prefs.getString(KEY_SOURCE, "") == "ANDROID_AUTO") {
                    lastPublishedSignature = null
                    mock?.disable()
                    prefs.edit().putBoolean(KEY_HAS_OUTPUT, false)
                        .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                        .putString(KEY_SOURCE, "NONE")
                        .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY).apply()
                    saveServiceStatus("Android Auto fix expired; waiting for a fresh vehicle location")
                }
                delay(1_000L)
            }
        }
    }

    private fun startTracking() {
        if (beaconDbOutputJob?.isActive == true &&
            prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false) &&
            prefs.getBoolean(KEY_MONITORING, false) &&
            prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
            val requestedMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
            if (requestedMode == beaconDbOutputPositionMode) {
                // Same-mode refreshes (for example an interval change) must not replace the
                // user-requested BeaconDB result before its bounded expiry.
                return
            }
            // A real source-mode change immediately cancels the one-shot override.
            cancelBeaconDbMockOutput()
        }
        val nextPositionMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
        val hasFineLocationPermission =
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarseLocationPermission =
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFineLocationPermission && !hasCoarseLocationPermission) {
            prefs.edit().putBoolean(KEY_MONITORING, false).putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            ServiceRecoveryWatchdog.cancel(this)
            gpsAcquisitionJob?.cancel()
            gpsAcquisitionJob = null
            mock?.disable()
            saveServiceStatus(getString(R.string.service_location_permission_missing))
            DiagnosticLogStore.log(this, "SERVICE", "Мониторинг не запущен: отсутствует разрешение геолокации", "ERROR")
            stopSelf()
            return
        }
        if (GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(nextPositionMode) &&
            !hasFineLocationPermission
        ) {
            prefs.edit().putBoolean(KEY_MONITORING, false).putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            ServiceRecoveryWatchdog.cancel(this)
            gpsAcquisitionJob?.cancel()
            gpsAcquisitionJob = null
            mock?.disable()
            saveServiceStatus(getString(R.string.service_gps_precise_permission))
            DiagnosticLogStore.log(
                this, "SERVICE",
                "GPS-only monitoring refused: ACCESS_FINE_LOCATION is not granted.",
                "WARN"
            )
            stopSelf()
            return
        }

        prefs.edit()
            .putLong(ServiceRecoveryWatchdog.KEY_SERVICE_HEARTBEAT_ELAPSED_MS, SystemClock.elapsedRealtime())
            .apply()

        try {
            manager.removeUpdates(this)
            gpsAcquisitionJob?.cancel()
            gpsAcquisitionJob = null
            unregisterGnssStatus()
            radioOnlyJob?.cancel()
            radioOnlyJob = null
            radioFusionJob?.cancel()
            radioFusionJob = null
            autoPositionModeJob?.cancel()
            autoPositionModeJob = null
            obd2FallbackJob?.cancel()
            obd2FallbackJob = null
            if (obd2FallbackPublished) clearObd2FallbackOutput("OBD-II fallback cleared while restarting location monitoring")

            if (nextPositionMode in setOf("radio", "radio_obd2", "android_auto_radio")) GnssReplayRecorder.stop(this, "SERVICE_STOP")
            val modeChanged = activePositionMode != nextPositionMode
            if (modeChanged) {
                gpsFirstFixReceived = false
                lastGpsLocationElapsedRealtimeNanos = 0L
                gpsAcquisitionStartedAtElapsedMs = SystemClock.elapsedRealtime()
                if (nextPositionMode in setOf("auto", "auto_all")) {
                    autoPositionModeState = AutoPositionModePolicy.initialState()
                    autoPositionModeStartedAtElapsedMs = SystemClock.elapsedRealtime()
                    autoGpsFixEverReceived = false
                    lastGpsProbeLocation = null
                    autoRadioMotionAnchor = null
                    lastRadioMockFix = null
                    lastRadioMockFixAtElapsedMs = 0L
                    autoRadioPositionFusionEngine.reset()
                }
                prefs.edit().putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, false).apply()
            } else if (gpsAcquisitionStartedAtElapsedMs <= 0L) {
                gpsAcquisitionStartedAtElapsedMs = SystemClock.elapsedRealtime()
            }
            // Don't unregister a working mock provider every time the user changes the refresh
            // interval. Unregister only for a real source change or when mock output was turned off.
            if (modeChanged || !prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
                mock?.disable()
                prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
                lastRadioMockFix = null
                lastRadioMockFixAtElapsedMs = 0L
            }
            if (modeChanged) {
                InertialNavigationTrailStore.clear()
                positionFusionEngine.reset()
                demSampleGeneration += 1L
                demSampleJob?.cancel()
                demSampleJob = null
                lastDemSampleRequestElapsedRealtimeNanos = 0L
                SrtmElevationDiagnosticsLiveStore.clear()
                AltitudeDiagnosticsLiveStore.clear()
                lastAltitudeDiagnosticKey = null
                prefs.edit()
                    .putBoolean(KEY_HAS_OUTPUT, false)
                    .putString(KEY_SOURCE, "NONE")
                    .remove(KEY_LAT)
                    .remove(KEY_LON)
                    .remove(KEY_ACCURACY)
                    .apply()
            }
            activePositionMode = nextPositionMode
            prefs.edit()
                .putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, isAutoRadioFallbackActive())
                .apply()
            startAutoRadioDatabaseRefreshLoop()
            // IMU is opt-in. It may adjust a bounded prediction, but never creates an absolute anchor.
            barometerReader?.start()
            // Low-power activity sensors run independently of optional inertial dead reckoning.
            // They only classify motion; they never create coordinates or trust GNSS speed.
            motionActivityReader?.start()
            if (prefs.getBoolean(KEY_INERTIAL_NAV_ENABLED, false)) imuMotionReader?.start()
            else imuMotionReader?.stop()
            configureReplayRadioCapture(nextPositionMode)
            lastTrustedGpsFixForObd2 = null
            startVehicleLocationPublisher(nextPositionMode)
            if (mockFreshnessJob?.isActive != true) startMockFreshnessWatchdog()
            DiagnosticLogStore.log(
                this, "SERVICE",
                "Запуск трекинга: mode=$nextPositionMode, interval=${configuredUpdateIntervalMillis() / 1_000}s, " +
                    "monitoring=true, mockRequested=${prefs.getBoolean(KEY_MOCK_ENABLED, false)}, modeChanged=$modeChanged"
            )

            when (nextPositionMode) {
                "android_auto" -> {
                    saveServiceStatus(getString(R.string.service_android_auto_waiting))
                    return
                }
                "android_auto_radio" -> {
                    saveServiceStatus(getString(R.string.service_android_auto_radio_selecting))
                    startRadioOnlyLoop()
                    return
                }
                "radio", "radio_obd2" -> {
                    // Radio-based modes never request Android GPS for their coordinates.
                    // A same-mode ACTION_START is often just a refresh-setting update: preserve
                    // the registered mock provider and last known output in that case.
                    val radioObdMode = Obd2SharedState.freshSpeedKmh(prefs) != null
                    val mockRequested = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                    saveServiceStatus(
                        when {
                            radioObdMode && mockRequested ->
                                getString(R.string.service_radio_obd_mock_wait)
                            radioObdMode ->
                                getString(R.string.service_radio_obd_mock_off)
                            mockRequested ->
                                getString(R.string.service_radio_mock_wait)
                            else ->
                                getString(R.string.service_radio_mock_off)
                        }
                    )
                    DiagnosticLogStore.log(
                        this, "RADIO_FIX",
                        "Radio positioning started: mockRequested=$mockRequested; Android physical GPS input intentionally disabled"
                    )
                    startRadioOnlyLoop()
                    return
                }
                "gps", "gps_obd2", "android_auto_gps" -> {
                    val gpsAvailable = manager.allProviders.contains(LocationManager.GPS_PROVIDER)
                    val gpsEnabled = gpsAvailable && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    if (hasFineLocationPermission && gpsEnabled) {
                        manager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER, configuredUpdateIntervalMillis(), 0f, this
                        )
                        registerGnssStatus()
                        seedFreshLastKnownGpsFix()
                    }
                    startObd2FallbackLoop()
                }
                else -> {
                    val autoRadioFallback = nextPositionMode in setOf("auto", "auto_all") &&
                        autoPositionModeState.mode == AutoPositionMode.GPS_RADIO
                    val autoGpsProbe = autoRadioFallback && autoPositionModeState.isGpsProbeActive
                    val gpsAvailable = manager.allProviders.contains(LocationManager.GPS_PROVIDER)
                    val gpsEnabled = gpsAvailable && hasFineLocationPermission &&
                        manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    if (gpsEnabled && (!autoRadioFallback || autoGpsProbe)) {
                        manager.requestLocationUpdates(
                            LocationManager.GPS_PROVIDER,
                            if (autoGpsProbe) AutoPositionModePolicy.STATE_CHECK_INTERVAL_MS
                            else configuredUpdateIntervalMillis(),
                            0f,
                            this
                        )
                        registerGnssStatus()
                    }
                    val networkAvailable = manager.allProviders.contains(LocationManager.NETWORK_PROVIDER)
                    if (!autoRadioFallback && networkAvailable &&
                        manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ) {
                        manager.requestLocationUpdates(
                            LocationManager.NETWORK_PROVIDER, configuredUpdateIntervalMillis(), 0f, this
                        )
                    }
                    if (autoRadioFallback) {
                        startRadioOnlyLoop()
                        if (autoGpsProbe) startAutoGpsProbe()
                    } else {
                        startObd2FallbackLoop()
                    }
                }
            }
            startRadioFusionLoop(nextPositionMode)
            if (nextPositionMode in setOf("auto", "auto_all")) startAutoPositionModeLoop()
            if (GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(nextPositionMode)) {
                startGpsAcquisitionWatchdog()
            } else {
                gpsAcquisitionJob?.cancel()
                gpsAcquisitionJob = null
                saveServiceStatus("Monitoring")
            }
        } catch (error: SecurityException) {
            prefs.edit().putBoolean(KEY_MONITORING, false).putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            ServiceRecoveryWatchdog.cancel(this)
            mock?.disable()
            saveServiceStatus(getString(R.string.service_location_permission_denied))
            DiagnosticLogStore.log(this, "SERVICE", "Android отказал в разрешении геолокации: ${error.message ?: "SecurityException"}", "ERROR")
            stopSelf()
        } catch (error: IllegalArgumentException) {
            prefs.edit().putBoolean(KEY_MONITORING, false).putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            ServiceRecoveryWatchdog.cancel(this)
            mock?.disable()
            saveServiceStatus(getString(R.string.service_provider_unavailable, error.message ?: "unknown"))
            DiagnosticLogStore.log(this, "SERVICE", "GPS provider недоступен: ${error.message ?: error.javaClass.simpleName}", "ERROR")
            stopSelf()
        }
    }

    /**
     * Bounded dead-reckoning fallback for GPS + OBD-II.
     *
     * It is only allowed after a recently accepted NORMAL GPS fix, and is stopped as soon as
     * the GNSS filter raises a warning, a required input becomes stale, or the prediction cap
     * is reached. This is a fallback, not an extra input to the GNSS spoofing detector.
     */
    private fun startObd2FallbackLoop() {
        obd2FallbackJob?.cancel()
        obd2FallbackJob = serviceScope.launch {
            while (isActive &&
                prefs.getBoolean(KEY_MONITORING, false) &&
                prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") in setOf("auto", "gps", "gps_obd2", "android_auto_gps")) {
                delay(configuredUpdateIntervalMillis())

                val filterState = prefs.getString(KEY_STATE, FilterState.WAITING.name)
                val lastSource = prefs.getString(KEY_SOURCE, "NONE")
                val filterAllowsFallback = filterState == FilterState.NORMAL.name &&
                    lastSource in setOf("GPS", "OBD2_DEAD_RECKONING") &&
                    !prefs.getBoolean(KEY_IN_ZONE, false)
                val lastFix = lastTrustedGpsFixForObd2
                val now = System.currentTimeMillis()
                val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                val speedSamples = lastFix?.let {
                    Obd2SharedState.speedSamplesSince(it.elapsedRealtimeNanos, nowElapsedRealtimeNanos)
                }.orEmpty()
                val prediction = if (filterAllowsFallback && lastFix != null && lastFix.hasBearing()) {
                    Obd2LocationFusion.predictFromGps(
                        lastFix = MapCoordinate(lastFix.latitude, lastFix.longitude),
                        baseAccuracyMeters = lastFix.takeIf { it.hasAccuracy() }?.accuracy?.toDouble(),
                        bearingDegrees = lastFix.bearing.toDouble(),
                        fixElapsedRealtimeNanos = lastFix.elapsedRealtimeNanos,
                        speedSamples = speedSamples,
                        nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                    )
                } else null

                if (prediction != null && speedSamples.isNotEmpty() && lastFix != null) {
                    val projected = Location(LocationManager.GPS_PROVIDER).apply {
                        latitude = prediction.coordinate.latitude
                        longitude = prediction.coordinate.longitude
                        accuracy = prediction.accuracyMeters.toFloat().coerceAtLeast(1f)
                        time = now
                        elapsedRealtimeNanos = nowElapsedRealtimeNanos
                        speed = speedSamples.last().speedKmh / 3.6f
                        bearing = lastFix.bearing
                    }
                    val mockEnabled = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                    val canPublish = !mockEnabled || mock?.publish(
                        projected, publishGpsProvider = false
                    ) == true
                    if (canPublish) {
                        val wasAlreadyPublished = obd2FallbackPublished
                        prefs.edit()
                            .putString(KEY_SOURCE, "OBD2_DEAD_RECKONING")
                            .putBoolean(KEY_HAS_OUTPUT, true)
                            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, mockEnabled)
                            .putString(KEY_LAT, projected.latitude.toString())
                            .putString(KEY_LON, projected.longitude.toString())
                            .putFloat(KEY_ACCURACY, projected.accuracy)
                            .apply()
                        obd2FallbackPublished = true
                        if (!wasAlreadyPublished) {
                            val status = "GPS + OBD-II short fallback · about ±" +
                                projected.accuracy.toInt() + " m; " +
                                prediction.travelledMeters.toInt() + " m projected"
                            saveServiceStatus(status)
                            getSystemService(NotificationManager::class.java)
                                .notify(NOTIFICATION_ID, notification(status))
                        }
                    } else {
                        if (obd2FallbackPublished) {
                            clearObd2FallbackOutput("OBD-II fallback stopped; mock-location output is unavailable")
                        } else {
                            saveServiceStatus(getString(R.string.service_obd_speed_no_mock))
                        }
                    }
                } else if (obd2FallbackPublished) {
                    val reason = when {
                        !filterAllowsFallback -> "OBD-II fallback stopped by GNSS filter state"
                        lastFix == null -> "OBD-II fallback stopped; waiting for an accepted GPS fix"
                        speedSamples.isEmpty() -> "OBD-II fallback expired; waiting for fresh vehicle speed"
                        else -> "OBD-II fallback reached its time/distance limit; waiting for GPS"
                    }
                    clearObd2FallbackOutput(reason)
                }
            }
            if (obd2FallbackPublished) {
                clearObd2FallbackOutput("OBD-II fallback stopped with location monitoring")
            }
        }
    }

    private fun clearObd2FallbackOutput(reason: String) {
        if (!obd2FallbackPublished) return
        if (prefs.getBoolean(KEY_MOCK_ENABLED, false)) mock?.disable()
        prefs.edit()
            .putBoolean(KEY_HAS_OUTPUT, false)
            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
            .putString(KEY_SOURCE, "NONE")
            .remove(KEY_LAT)
            .remove(KEY_LON)
            .remove(KEY_ACCURACY)
            .apply()
        obd2FallbackPublished = false
        saveServiceStatus(reason)
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID, notification(reason))
    }

    /**
     * At service startup a scan can take several seconds and Android may throttle Wi-Fi/BLE.
     * Re-publish only a still-credible, very recent radio estimate during that first scan.
     * Its age continues from the original evidence timestamp; publishing it does not make it fresh.
     */
    /**
     * A persisted radio estimate has a wall-clock timestamp but deliberately no monotonic source
     * timestamp. Do not reconstruct elapsed realtime from wall time across service/process restarts:
     * a stored estimate without that timestamp cannot safely seed mock GPS.
     */
    private fun restoreRecentRadioMockFixWhileScanning() {
        if (!prefs.getBoolean(KEY_MOCK_ENABLED, false) || lastRadioMockFix != null) return

        val estimate = RadioGeolocationRepository.loadLastEstimate(applicationContext) ?: return
        val measurementElapsedRealtimeNanos = estimate.measurementElapsedRealtimeNanos ?: return
        val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        if (!RadioFixReliability.hasUsableRadioMeasurementTimestamp(
                measurementElapsedRealtimeNanos, nowElapsedRealtimeNanos
            )) return

        val nowWall = System.currentTimeMillis()
        val ageMs = (nowElapsedRealtimeNanos - measurementElapsedRealtimeNanos) / 1_000_000L
        val intervalMs = configuredUpdateIntervalMillis()
        if (!RadioFixReliability.canRetainLastEstimate(
                estimate.updatedAt, nowWall, estimate.matchedCount, estimate.accuracyMeters
            ) || ageMs > RadioFixReliability.mockHoldWindowMillis(intervalMs)) {
            return
        }

        val nowElapsedMillis = nowElapsedRealtimeNanos / 1_000_000L
        val confirmedAt = measurementElapsedRealtimeNanos / 1_000_000L
        if (!RadioFixReliability.shouldHoldLastRadioMockFix(confirmedAt, nowElapsedMillis, intervalMs)) return

        val confirmed = Location(LocationManager.NETWORK_PROVIDER).apply {
            latitude = estimate.latitude
            longitude = estimate.longitude
            accuracy = estimate.accuracyMeters.toFloat().coerceIn(1f, 100_000f)
            time = nowWall - ageMs
            elapsedRealtimeNanos = measurementElapsedRealtimeNanos
        }
        val held = Location(confirmed).apply {
            accuracy = RadioFixReliability.mockAccuracyWithAge(confirmed.accuracy, ageMs)
            // Preserve measurement timestamps; only the uncertainty radius grows while holding.
        }

        if (mock?.publish(
                held, alsoPublishNetworkProvider = true, publishGpsProvider = true
            ) != true) {
            prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            val reason = mock?.lastError ?: getString(R.string.service_mock_dev_options)
            saveServiceStatus(getString(R.string.service_mock_not_published_reason, reason))
            DiagnosticLogStore.log(this, "MOCK", "Не удалось восстановить недавнюю радиопозицию: $reason", "ERROR")
            return
        }

        lastRadioMockFix = confirmed
        lastRadioMockFixAtElapsedMs = confirmedAt
        prefs.edit()
            .putString(KEY_SOURCE, "LOCAL_RADIO_STALE")
            .putString(KEY_STATE, FilterState.CORRECTING.name)
            .putInt(KEY_SCORE, 0)
            .putString(KEY_REASONS, getString(R.string.service_recent_radio_hold))
            .putBoolean(KEY_HAS_OUTPUT, true)
            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, true)
            .putString(KEY_LAT, held.latitude.toString())
            .putString(KEY_LON, held.longitude.toString())
            .putFloat(KEY_ACCURACY, held.accuracy)
            .apply()
        val status = radioMockProviderStatus() + " · refreshing recent radio fix · cached age " +
            (ageMs / 1_000L) + " s · uncertainty ±" + held.accuracy.toInt() + " m"
        saveServiceStatus(status)
        DiagnosticLogStore.log(this, "MOCK", "Недавняя радиопозиция опубликована до завершения нового сканирования; age=" + (ageMs / 1_000L) + "s")
    }

    private fun radioMockProviderStatus(): String {
        val networkProviderPublished =
            mock?.lastPublishedProviders?.contains(LocationManager.NETWORK_PROVIDER) == true
        val base = if (networkProviderPublished) {
            "Mock GPS + network published"
        } else {
            "Mock GPS published · network provider unavailable"
        }
        val warning = mock?.lastWarning
        return if (warning.isNullOrBlank()) base else "$base · $warning"
    }

    private fun configureReplayRadioCapture(positionMode: String? =
        prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
    ) {
        val shouldCapture = GnssReplayRadioCapturePolicy.shouldCapture(
            monitoring = prefs.getBoolean(KEY_MONITORING, false),
            recording = GnssReplayRecorder.isRecording(this),
            positionMode = positionMode
        )
        if (!shouldCapture) {
            stopReplayRadioCapture()
            return
        }
        if (replayRadioCaptureJob?.isActive == true) return

        val repository = RadioGeolocationRepository(applicationContext)
        replayRadioCaptureJob = serviceScope.launch {
            while (isActive && GnssReplayRadioCapturePolicy.shouldCapture(
                monitoring = prefs.getBoolean(KEY_MONITORING, false),
                recording = GnssReplayRecorder.isRecording(this@LocationMonitorService),
                positionMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
            )) {
                val optionalWorkAllowed = PowerPolicy.canRunOptionalBackground(this@LocationMonitorService)
                if (optionalWorkAllowed) {
                    try {
                        val observations = repository.captureReplaySnapshot(
                            useWifi = prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true),
                            useCells = prefs.getBoolean(ClearGpsPreferences.KEY_USE_CELLS, true),
                            useBle = prefs.getBoolean(ClearGpsPreferences.KEY_USE_BLE, true)
                        )
                        if (observations > 0) {
                            DiagnosticLogStore.log(
                                this@LocationMonitorService, "REPLAY_RADIO",
                                "Captured $observations radio observations for local replay"
                            )
                        }
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "REPLAY_RADIO",
                            "Radio replay sample skipped: ${error.javaClass.simpleName}", "WARN"
                        )
                    }
                }
                if (!GnssReplayRadioCapturePolicy.shouldCapture(
                    monitoring = prefs.getBoolean(KEY_MONITORING, false),
                    recording = GnssReplayRecorder.isRecording(this@LocationMonitorService),
                    positionMode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
                )) break
                val replayIntervalMillis = if (optionalWorkAllowed) {
                    GnssReplayRadioCapturePolicy.intervalMillis(
                        BatteryProfilePolicy.profiledIntervalSeconds(
                            prefs.getInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, 3),
                            BatteryProfile.fromKey(prefs.getString(ClearGpsPreferences.KEY_BATTERY_PROFILE, BatteryProfile.NORMAL.key))
                        )
                    )
                } else PowerPolicy.PAUSED_OPTIONAL_WORK_RECHECK_INTERVAL_MILLIS
                delay(replayIntervalMillis)
            }
        }
    }

    private fun stopReplayRadioCapture() {
        replayRadioCaptureJob?.cancel()
        replayRadioCaptureJob = null
    }

    private fun startRadioOnlyLoop() {
        radioOnlyJob?.cancel()
        radioOnlyPositionFusionEngine.reset()
        radioOnlyMotionAnchor = null
        radioOnlyLocationTemplate = null
        radioOnlyJob = serviceScope.launch {
            val repository = RadioGeolocationRepository(applicationContext)
            try {
            // Auto fallback must not resurrect a radio fix from before the GNSS outage.
            if (!isAutoRadioFallbackActive()) restoreRecentRadioMockFixWhileScanning()
            while (isActive && prefs.getBoolean(KEY_MONITORING, false) &&
                (prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") in setOf("radio", "radio_obd2", "android_auto_radio") ||
                    isAutoRadioFallbackActive())) {
                val cycleStartedAtElapsedMillis = SystemClock.elapsedRealtime()
                try {
                    val result = repository.scan(
                        // Persist the same observations the UI recording toggle requests, but
                        // never attach a self-derived radio estimate as a trusted coordinate.
                        record = prefs.getBoolean(ClearGpsPreferences.KEY_RECORDING, false),
                        reference = null,
                        mode = "radio",
                        useWifi = prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true),
                        useCells = prefs.getBoolean(ClearGpsPreferences.KEY_USE_CELLS, true),
                        useBle = prefs.getBoolean(ClearGpsPreferences.KEY_USE_BLE, true),
                        awaitFreshWifiScan = false
                    )
                    val estimate = result.estimate
                    val currentSignalCount = result.wifiCount + result.cellCount + result.beaconCount
                    val mockRequested = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                    val nowWallMillis = System.currentTimeMillis()
                    val nowElapsedMillis = SystemClock.elapsedRealtime()
                    val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    val estimateAgeMillis = estimate?.let { nowWallMillis - it.updatedAt } ?: Long.MAX_VALUE
                    val estimateEvidenceRecent = estimateAgeMillis in 0..RadioFixReliability.WIFI_MAX_CACHE_AGE_MS
                    // Radio-only output must retain the timestamp of the actual matched observations.
                    // Wall-clock freshness alone cannot reconstruct Android elapsed realtime safely.
                    val measurementElapsedRealtimeNanos = estimate?.measurementElapsedRealtimeNanos
                    val measurementTimestampUsable = RadioFixReliability.hasUsableRadioMeasurementTimestamp(
                        measurementElapsedRealtimeNanos = measurementElapsedRealtimeNanos,
                        nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                    )
                    val cachedEstimateAllowed = estimate != null && RadioFixReliability.canPublishRadioEstimate(
                        estimateUpdatedAtMillis = estimate.updatedAt,
                        nowWallMillis = nowWallMillis,
                        fromCache = result.fromCache,
                        lastConfirmedAtElapsedMillis = lastRadioMockFixAtElapsedMs,
                        nowElapsedMillis = nowElapsedMillis,
                        updateIntervalMillis = configuredUpdateIntervalMillis()
                    )
                    val estimateAllowedForOutput = estimateEvidenceRecent &&
                        measurementTimestampUsable &&
                        (!mockRequested || cachedEstimateAllowed)
                    var rejectionReason = when {
                        estimate == null && currentSignalCount < 2 ->
                            getString(R.string.service_radio_insufficient_signals, currentSignalCount, result.knownRadioCount, result.coordinateRadioCount)
                        estimate == null ->
                            getString(R.string.service_radio_no_estimate, currentSignalCount, result.knownRadioCount, result.coordinateRadioCount)
                        !estimateEvidenceRecent ->
                            getString(R.string.service_radio_data_stale, estimateAgeMillis.coerceAtLeast(0L) / 1_000L, RadioFixReliability.WIFI_MAX_CACHE_AGE_MS / 1_000L)
                        measurementElapsedRealtimeNanos == null ->
                            getString(R.string.service_radio_timestamp_missing)
                        !measurementTimestampUsable ->
                            getString(R.string.service_radio_timestamp_invalid, RadioFixReliability.WIFI_MAX_CACHE_AGE_MS / 1_000L)
                        mockRequested && !cachedEstimateAllowed ->
                            getString(R.string.service_radio_cache_expired)
                        estimate.matchedCount < RADIO_MIN_MATCHES ->
                            getString(R.string.service_radio_match_count_low, estimate.matchedCount, RADIO_MIN_MATCHES)
                        estimate.accuracyMeters > RADIO_FALLBACK_MAX_ACCURACY_METERS &&
                            !prefs.getBoolean(KEY_PUBLISH_LOW_ACCURACY, false) ->
                            getString(R.string.service_radio_accuracy_high, estimate.accuracyMeters.toInt(), RADIO_FALLBACK_MAX_ACCURACY_METERS.toInt())
                        else -> ""
                    }
                    val autoRadioFallback = isAutoRadioFallbackActive()
                    val baseRadioAllowed = estimate != null && estimateEvidenceRecent &&
                        measurementTimestampUsable && estimate.matchedCount >= RADIO_MIN_MATCHES &&
                        (!mockRequested || cachedEstimateAllowed) &&
                        (estimate.accuracyMeters <= RADIO_FALLBACK_MAX_ACCURACY_METERS ||
                            prefs.getBoolean(KEY_PUBLISH_LOW_ACCURACY, false))
                    val filteredAutoRadioOutput = if (autoRadioFallback && baseRadioAllowed) {
                        autoRadioFallbackLocation(requireNotNull(estimate), nowWallMillis, nowElapsedRealtimeNanos)
                    } else null
                    val filteredRadioOnlyOutput = if (!autoRadioFallback && baseRadioAllowed) {
                        radioOnlyFusedLocation(requireNotNull(estimate), nowWallMillis, nowElapsedRealtimeNanos)
                    } else null
                    val radioOnlyFusionRequired = !autoRadioFallback && baseRadioAllowed &&
                        estimate?.let {
                            PositionFusionLocationAdapter.radioMeasurement(it, nowElapsedRealtimeNanos) != null
                        } == true
                    if (radioOnlyFusionRequired && filteredRadioOnlyOutput == null) {
                        rejectionReason = "Radio-only fusion rejected the new anchor; using only the previous bounded prediction."
                    }
                    if (autoRadioFallback && baseRadioAllowed && filteredAutoRadioOutput == null) {
                        rejectionReason = "Auto RADIO: measurement rejected by timestamp, zone, continuity or position filter; waiting for next scan."
                    }
                    DiagnosticLogStore.log(
                        this@LocationMonitorService, "RADIO_FIX",
                        "Служба: сигналы Wi-Fi=${result.wifiCount}, соты=${result.cellCount}, BLE=${result.beaconCount}; " +
                            "estimate=${estimate != null}, estimateMatches=${estimate?.matchedCount ?: 0}, " +
                            "dbKnown=${result.knownRadioCount}, dbLocated=${result.coordinateRadioCount}, " +
                            "accuracy=${estimate?.accuracyMeters?.toInt() ?: -1}m, cached=${result.fromCache}, " +
                            (rejectionReason.ifBlank { "оценка прошла пороги" })
                    )
                    if (estimate != null && estimateAllowedForOutput &&
                        estimate.matchedCount >= RADIO_MIN_MATCHES &&
                        (estimate.accuracyMeters <= RADIO_FALLBACK_MAX_ACCURACY_METERS ||
                            prefs.getBoolean(KEY_PUBLISH_LOW_ACCURACY, false)) &&
                        (!autoRadioFallback || filteredAutoRadioOutput != null) &&
                        (!radioOnlyFusionRequired || filteredRadioOnlyOutput != null)
                    ) {
                        val output = filteredAutoRadioOutput ?: filteredRadioOnlyOutput ?: Location(LocationManager.NETWORK_PROVIDER).apply {
                            latitude = estimate.latitude
                            longitude = estimate.longitude
                            accuracy = estimate.accuracyMeters.toFloat().coerceAtLeast(1f)
                            // Map the same elapsed-realtime measurement instant onto wall time.
                            // Do not pair an old monotonic timestamp with the publication's wall clock.
                            time = nowWallMillis -
                                ((nowElapsedRealtimeNanos - requireNotNull(measurementElapsedRealtimeNanos)) / 1_000_000L)
                            elapsedRealtimeNanos = requireNotNull(measurementElapsedRealtimeNanos)
                        }
                        val mockPublished = !mockRequested || mock?.publish(
                            output, alsoPublishNetworkProvider = true, publishGpsProvider = true
                        ) == true
                        if (mockPublished) {
                            if (mockRequested) {
                                // Anchor the hold timer to the oldest contributing evidence, not
                                // to the moment we read the Android cache or finished calculation.
                                lastRadioMockFix = Location(output)
                                // Hold-window age is measured on the same monotonic clock as the evidence.
                                lastRadioMockFixAtElapsedMs =
                                    requireNotNull(measurementElapsedRealtimeNanos) / 1_000_000L
                            } else {
                                lastRadioMockFix = null
                                lastRadioMockFixAtElapsedMs = 0L
                            }
                            prefs.edit().putString(KEY_STATE, FilterState.CORRECTING.name)
                                .putInt(KEY_SCORE, 0).putString(KEY_REASONS, "").putString(KEY_SOURCE, "LOCAL_RADIO")
                                .putBoolean(KEY_HAS_OUTPUT, true)
                                .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, mockRequested)
                                .putString(KEY_LAT, output.latitude.toString())
                                .putString(KEY_LON, output.longitude.toString()).putFloat(KEY_ACCURACY, output.accuracy).apply()
                            saveServiceStatus(
                                (if (mockRequested) radioMockProviderStatus() else "Radio estimate only") +
                                    (if (result.fromCache) " · cached radio data" else "") +
                                    " · " + estimate.matchedCount + " local matches · ±" + estimate.accuracyMeters.toInt() + " m"
                            )
                        } else {
                            lastRadioMockFix = null
                            lastRadioMockFixAtElapsedMs = 0L
                            mock?.disable()
                            // Keep the map's estimate separate from the system mock-provider state.
                            prefs.edit().putBoolean(KEY_HAS_OUTPUT, false)
                                .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                                .putString(KEY_SOURCE, "NONE")
                                .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY).apply()
                            val reason = mock?.lastError ?: getString(R.string.service_mock_dev_options)
                            saveServiceStatus(getString(R.string.service_radio_match_mock_failed, reason))
                            DiagnosticLogStore.log(this@LocationMonitorService, "MOCK", "Публикация радиопозиции не удалась: $reason", "ERROR")
                        }
                    } else {
                        val mockRequested = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                        val nowElapsedMs = SystemClock.elapsedRealtime()
                        val confirmed = lastRadioMockFix
                        val confirmedAt = lastRadioMockFixAtElapsedMs
                        val ageMs = if (confirmedAt > 0L && nowElapsedMs >= confirmedAt) nowElapsedMs - confirmedAt else Long.MAX_VALUE
                        val intervalMs = configuredUpdateIntervalMillis()
                        val hasBoundedFusionPrediction = if (autoRadioFallback) {
                            autoRadioPositionFusionEngine.estimate(nowElapsedRealtimeNanos) != null
                        } else {
                            radioOnlyPositionFusionEngine.estimate(nowElapsedRealtimeNanos) != null
                        }
                        val canHold = mockRequested && confirmed != null &&
                            (hasBoundedFusionPrediction ||
                                RadioFixReliability.shouldHoldLastRadioMockFix(confirmedAt, nowElapsedMs, intervalMs))
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "RADIO_FIX",
                            "Резерв radio fix: $canHold; возраст подтверждённой позиции=${if (ageMs == Long.MAX_VALUE) "unknown" else ageMs / 1_000} s; причина=$rejectionReason"
                        )
                        if (canHold) {
                            // In Auto RADIO mode, continue the fused trajectory from the last
                            // absolute anchor while its bounded prediction window remains valid.
                            // Other radio-only modes retain the existing static, uncertainty-grown hold.
                            val inertialPrediction = if (autoRadioFallback) {
                                autoRadioPositionFusionEngine.estimate(nowElapsedRealtimeNanos)
                                    ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) }
                                    ?.let {
                                        PositionFusionLocationAdapter.toLocation(
                                            estimate = it,
                                            template = confirmed,
                                            wallTimeMillis = nowWallMillis,
                                            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                                        )
                                    }
                            } else {
                                val template = radioOnlyLocationTemplate ?: confirmed
                                radioOnlyPositionFusionEngine.estimate(nowElapsedRealtimeNanos)
                                    ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) }
                                    ?.let {
                                        PositionFusionLocationAdapter.toLocation(
                                            estimate = it,
                                            template = template,
                                            wallTimeMillis = nowWallMillis,
                                            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                                        )
                                    }
                            }
                            val held = inertialPrediction ?: Location(confirmed).apply {
                                accuracy = RadioFixReliability.mockAccuracyWithAge(confirmed.accuracy, ageMs)
                                // A repeated static publication doesn't create a new radio measurement.
                            }
                            if (mock?.publish(
                                    held, alsoPublishNetworkProvider = true, publishGpsProvider = true
                                ) == true) {
                                if (inertialPrediction != null) lastRadioMockFix = Location(held)
                                val inertialStatus = inertialPrediction != null
                                prefs.edit()
                                    .putString(KEY_SOURCE, if (inertialStatus) "LOCAL_RADIO_INERTIAL" else "LOCAL_RADIO_STALE")
                                    .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, true)
                                    .putString(KEY_STATE, FilterState.CORRECTING.name)
                                    .putInt(KEY_SCORE, 0)
                                    .putString(
                                        KEY_REASONS,
                                        if (inertialStatus) getString(R.string.service_radio_inertial_continuation)
                                        else getString(R.string.service_radio_scan_gap)
                                    )
                                    .putBoolean(KEY_HAS_OUTPUT, true)
                                    .putString(KEY_LAT, held.latitude.toString())
                                    .putString(KEY_LON, held.longitude.toString())
                                    .putFloat(KEY_ACCURACY, held.accuracy)
                                    .apply()
                                saveServiceStatus(
                                    if (inertialStatus) {
                                        radioMockProviderStatus() + " · inertial prediction · anchor age " +
                                            (ageMs / 1_000L) + " s · uncertainty ±" + held.accuracy.toInt() + " m"
                                    } else {
                                        radioMockProviderStatus() + " · scan missed · holding last fix for " +
                                            (ageMs / 1_000L) + " s · uncertainty ±" + held.accuracy.toInt() + " m. " +
                                            rejectionReason
                                    }
                                )
                            } else {
                                lastRadioMockFix = null
                                lastRadioMockFixAtElapsedMs = 0L
                                mock?.disable()
                                prefs.edit()
                                    .putBoolean(KEY_HAS_OUTPUT, false)
                                    .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                                    .putString(KEY_SOURCE, "NONE")
                                    .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY)
                                    .apply()
                                val reason = mock?.lastError ?: "Проверь выбор Clear GPS в настройках разработчика."
                            saveServiceStatus("Mock GPS не опубликован: $reason")
                            DiagnosticLogStore.log(this@LocationMonitorService, "MOCK", "Не удалось удержать последнюю mock-позицию: $reason", "ERROR")
                            }
                        } else {
                            // A previous position is retained for at most a bounded grace
                            // period. When it expires, remove the provider rather than silently
                            // presenting an old coordinate as current forever.
                            if (mockRequested) mock?.disable()
                            lastRadioMockFix = null
                            lastRadioMockFixAtElapsedMs = 0L
                            prefs.edit()
                                .putBoolean(KEY_HAS_OUTPUT, false)
                                .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                                .putString(KEY_SOURCE, "NONE")
                                .putString(KEY_STATE, FilterState.NO_FALLBACK.name)
                                .putInt(KEY_SCORE, 0).putString(KEY_REASONS, rejectionReason)
                                .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY)
                                .apply()
                            saveServiceStatus(getString(R.string.service_radio_only_no_match, rejectionReason))
                        }
                    }
                    getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID,
                        notification(prefs.getString(KEY_SERVICE_STATUS, "Radio-only") ?: "Radio-only"))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    DiagnosticLogStore.log(
                        this@LocationMonitorService, "RADIO_FIX",
                        "Исключение во время радиообновления: ${error.javaClass.simpleName}: ${error.message ?: "без описания"}",
                        "ERROR"
                    )
                    // Exceptions can happen while querying radio hardware or the SQLite database.
                    // Do not leave an old mock fix active indefinitely if all future scans fail.
                    val nowElapsedMs = SystemClock.elapsedRealtime()
                    val confirmed = lastRadioMockFix
                    val confirmedAt = lastRadioMockFixAtElapsedMs
                    val intervalMs = configuredUpdateIntervalMillis()
                    val ageMs = if (confirmedAt > 0L && nowElapsedMs >= confirmedAt) nowElapsedMs - confirmedAt else Long.MAX_VALUE
                    val canHold = prefs.getBoolean(KEY_MOCK_ENABLED, false) && confirmed != null &&
                        RadioFixReliability.shouldHoldLastRadioMockFix(confirmedAt, nowElapsedMs, intervalMs)
                    if (canHold) {
                        val held = Location(confirmed).apply {
                            accuracy = RadioFixReliability.mockAccuracyWithAge(confirmed.accuracy, ageMs)
                            // A repeated publication doesn't create a new radio measurement.
                        }
                        if (mock?.publish(
                                held, alsoPublishNetworkProvider = true, publishGpsProvider = true
                            ) == true) {
                            prefs.edit()
                                .putBoolean(KEY_HAS_OUTPUT, true)
                                .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, true)
                                .putString(KEY_SOURCE, "LOCAL_RADIO_STALE")
                                .putFloat(KEY_ACCURACY, held.accuracy)
                                .putString(KEY_LAT, held.latitude.toString())
                                .putString(KEY_LON, held.longitude.toString())
                                .putString(KEY_REASONS, getString(R.string.service_radio_scan_error_fallback))
                                .apply()
                            saveServiceStatus(
                                radioMockProviderStatus() + " · scan error · holding last fix for " + (ageMs / 1_000L) +
                                    " s · uncertainty ±" + held.accuracy.toInt() + " m"
                            )
                        } else {
                            mock?.disable()
                            lastRadioMockFix = null
                            lastRadioMockFixAtElapsedMs = 0L
                            prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                                .putBoolean(KEY_HAS_OUTPUT, false).putString(KEY_SOURCE, "NONE")
                                .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY).apply()
                            val reason = mock?.lastError ?: "Проверь выбор Clear GPS в настройках разработчика."
                            saveServiceStatus(getString(R.string.service_mock_not_published_radio_error, reason))
                            DiagnosticLogStore.log(this@LocationMonitorService, "MOCK", "Не удалось удержать mock-позицию после ошибки радио-сканирования: $reason", "ERROR")
                        }
                    } else {
                        val failureReason = getString(R.string.service_radio_scan_error, error.message ?: error.javaClass.simpleName)
                        DiagnosticLogStore.log(this@LocationMonitorService, "RADIO_FIX", failureReason, "ERROR")
                        if (prefs.getBoolean(KEY_MOCK_ENABLED, false)) mock?.disable()
                        lastRadioMockFix = null
                        lastRadioMockFixAtElapsedMs = 0L
                        prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                            .putBoolean(KEY_HAS_OUTPUT, false).putString(KEY_SOURCE, "NONE")
                            .putString(KEY_STATE, FilterState.NO_FALLBACK.name)
                            .putString(KEY_REASONS, failureReason)
                            .putInt(KEY_SCORE, 0)
                            .remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY).apply()
                        saveServiceStatus(failureReason)
                    }
                }
                val baseInterval = prefs.getInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, 3).coerceIn(1, 30)
                val adaptive = prefs.getBoolean(ClearGpsPreferences.KEY_ADAPTIVE_SCAN, true)
                val obdSpeedKmh = if (adaptive) Obd2SharedState.freshSpeedKmh(prefs)?.toFloat() else null
                val profile = BatteryProfile.fromKey(
                    prefs.getString(ClearGpsPreferences.KEY_BATTERY_PROFILE, BatteryProfile.NORMAL.key)
                )
                val nextIntervalMillis = BatteryProfilePolicy.intervalSeconds(
                    baseInterval, obdSpeedKmh, adaptive, profile
                ) * 1_000L
                val remainingDelayMillis = BatteryProfilePolicy.remainingDelayMillis(
                    nextIntervalMillis,
                    cycleStartedAtElapsedMillis,
                    SystemClock.elapsedRealtime()
                )
                if (remainingDelayMillis > 0L) {
                    if (prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true)) {
                        // A successful system/other-app Wi-Fi scan wakes the radio loop early.
                        // The normal interval remains the fallback when Android emits no result.
                        repository.waitForWifiScanOrTimeout(
                            afterElapsedRealtimeMicros = cycleStartedAtElapsedMillis * 1_000L,
                            timeoutMillis = remainingDelayMillis
                        )
                    } else {
                        delay(remainingDelayMillis)
                    }
                }
            }
            } finally {
                repository.close()
            }
        }
    }

    private fun isAutoRadioFallbackActive(): Boolean =
        prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") in setOf("auto", "auto_all") &&
            autoPositionModeState.mode == AutoPositionMode.GPS_RADIO

    private fun isAutoGpsProbeActive(): Boolean =
        isAutoRadioFallbackActive() && autoPositionModeState.isGpsProbeActive

    /** Runs only in Auto mode; GNSS is sampled in a bounded probe while RADIO remains active. */
    private fun startAutoPositionModeLoop() {
        autoPositionModeJob?.cancel()
        autoPositionModeJob = null
        if (prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") !in setOf("auto", "auto_all") ||
            !prefs.getBoolean(KEY_MONITORING, false)
        ) return
        if (autoPositionModeStartedAtElapsedMs <= 0L) {
            autoPositionModeStartedAtElapsedMs = SystemClock.elapsedRealtime()
        }

        autoPositionModeJob = serviceScope.launch {
            while (isActive &&
                prefs.getBoolean(KEY_MONITORING, false) &&
                prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") in setOf("auto", "auto_all")
            ) {
                val nowElapsedMs = SystemClock.elapsedRealtime()
                val nowElapsedNanos = SystemClock.elapsedRealtimeNanos()
                val freshnessWindowMs = maxOf(
                    AutoPositionModePolicy.GPS_DEGRADED_HOLD_MS,
                    configuredUpdateIntervalMillis().coerceAtLeast(1_000L) * 2L
                )
                val lastGpsFixElapsedMs = lastGpsLocationElapsedRealtimeNanos / 1_000_000L
                val gpsFixFresh = lastGpsLocationElapsedRealtimeNanos > 0L &&
                    nowElapsedMs >= lastGpsFixElapsedMs &&
                    nowElapsedMs - lastGpsFixElapsedMs <= freshnessWindowMs
                if (autoPositionModeState.mode == AutoPositionMode.GPS_OK &&
                    autoGpsFixEverReceived && !gpsFixFresh &&
                    autoPositionModeState.degradedSinceElapsedMs == null &&
                    lastGpsFixElapsedMs > 0L
                ) {
                    autoPositionModeState = autoPositionModeState.copy(degradedSinceElapsedMs = lastGpsFixElapsedMs)
                }
                val probeStartedAt = autoPositionModeState.gpsProbeStartedElapsedMs
                val gpsFixReceivedAfterProbe = probeStartedAt == null ||
                    lastGpsLocationElapsedRealtimeNanos > probeStartedAt * 1_000_000L
                val decision = engine.currentDecision()
                val gpsTrusted = decision.state == FilterState.NORMAL &&
                    decision.source.equals("GPS", ignoreCase = true) &&
                    !decision.inRiskZone && gpsFixFresh && gpsFixReceivedAfterProbe
                val transition = AutoPositionModePolicy.update(
                    state = autoPositionModeState,
                    nowElapsedRealtimeMs = nowElapsedMs,
                    gpsTrusted = gpsTrusted,
                    gpsFixEverReceived = autoGpsFixEverReceived,
                    autoModeStartedElapsedRealtimeMs = autoPositionModeStartedAtElapsedMs,
                    gpsFixReceivedAfterProbe = gpsFixReceivedAfterProbe,
                    initialGpsAcquisitionTimeoutMs = maxOf(
                        AutoPositionModePolicy.INITIAL_GPS_ACQUISITION_TIMEOUT_MS,
                        configuredUpdateIntervalMillis().coerceAtLeast(1_000L) * 2L
                    )
                )
                autoPositionModeState = transition.state
                prefs.edit()
                    .putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, transition.state.mode == AutoPositionMode.GPS_RADIO)
                    .apply()
                when (transition.action) {
                    AutoPositionAction.ENTER_RADIO -> enterAutoRadioFallback()
                    AutoPositionAction.START_GPS_PROBE -> startAutoGpsProbe()
                    AutoPositionAction.STOP_GPS_PROBE -> stopAutoGpsProbe()
                    AutoPositionAction.RETURN_TO_GPS -> resumeAutoGpsAfterProbe()
                    AutoPositionAction.NONE -> Unit
                }
                delay(AutoPositionModePolicy.STATE_CHECK_INTERVAL_MS)
            }
        }
    }

    private fun enterAutoRadioFallback() {
        if (!isAutoRadioFallbackActive()) return
        prefs.edit().putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, true).apply()
        try { manager.removeUpdates(this) } catch (_: SecurityException) {}
        unregisterGnssStatus()
        radioFusionJob?.cancel()
        radioFusionJob = null
        obd2FallbackJob?.cancel()
        obd2FallbackJob = null
        positionFusionEngine.reset()
        autoRadioPositionFusionEngine.reset()
        autoRadioMotionAnchor = null
        val recentTrustedGpsAnchor = lastTrustedGpsFixForObd2?.let { Location(it) }
        lastTrustedGpsMotionSeed = recentTrustedGpsAnchor
        lastTrustedGpsFixForObd2 = null
        lastGpsProbeLocation = null
        lastRadioMockFix = null
        lastRadioMockFixAtElapsedMs = 0L

        // Keep a recent, already-trusted physical fix as the initial dead-reckoning anchor.
        // Its uncertainty grows through the fusion model; it is discarded if older than 30 s or blocked.
        val gpsAnchorAgeNanos = recentTrustedGpsAnchor?.let {
            SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos
        } ?: Long.MAX_VALUE
        val gpsAnchorAllowed = recentTrustedGpsAnchor != null &&
            gpsAnchorAgeNanos in 0L..AUTO_RADIO_MAXIMUM_PREDICTION_AGE_NANOS &&
            !spoofZoneService.assess(
                recentTrustedGpsAnchor.latitude,
                recentTrustedGpsAnchor.longitude,
                if (recentTrustedGpsAnchor.hasAccuracy()) recentTrustedGpsAnchor.accuracy.toDouble() else 100.0
            ).blocksRadioData
        val gpsSeedMeasurement = if (gpsAnchorAllowed) {
            PositionFusionLocationAdapter.trustedGnssMeasurement(
                requireNotNull(recentTrustedGpsAnchor),
                FilterState.NORMAL,
                "GPS",
                inRiskZone = false
            )
        } else null
        if (gpsSeedMeasurement != null) {
            autoRadioPositionFusionEngine.update(gpsSeedMeasurement, motionActivityReader?.state(SystemClock.elapsedRealtimeNanos()) ?: PositionMotionState.UNKNOWN)
            val anchor = requireNotNull(recentTrustedGpsAnchor)
            lastRadioMockFix = Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = anchor.latitude
                longitude = anchor.longitude
                accuracy = if (anchor.hasAccuracy()) anchor.accuracy else 100f
                time = anchor.time
                elapsedRealtimeNanos = anchor.elapsedRealtimeNanos
                if (anchor.hasSpeed()) speed = anchor.speed
                if (anchor.hasBearing()) bearing = anchor.bearing
            }
            lastRadioMockFixAtElapsedMs = anchor.elapsedRealtimeNanos / 1_000_000L
            lastTrustedGpsMotionSeed = null
        }
        mock?.disable()
        prefs.edit()
            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
            .putBoolean(KEY_HAS_OUTPUT, false)
            .putString(KEY_SOURCE, "NONE")
            .remove(KEY_LAT)
            .remove(KEY_LON)
            .remove(KEY_ACCURACY)
            .apply()
        startRadioOnlyLoop()
        val reason = getString(R.string.service_auto_radio_fallback)
        saveServiceStatus(reason)
        DiagnosticLogStore.log(this, "AUTO_MODE", reason, "WARN")
    }

    private fun startAutoGpsProbe() {
        if (!isAutoGpsProbeActive()) return
        lastGpsProbeLocation = null
        val hasFinePermission =
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val providerAvailable = manager.allProviders.contains(LocationManager.GPS_PROVIDER)
        val providerEnabled = providerAvailable && runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        if (!hasFinePermission || !providerEnabled) {
            val reason = getString(R.string.service_auto_gps_probe_unavailable)
            saveServiceStatus(reason)
            DiagnosticLogStore.log(this, "AUTO_MODE", reason, "WARN")
            return
        }
        try {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                AutoPositionModePolicy.STATE_CHECK_INTERVAL_MS,
                0f,
                this
            )
            registerGnssStatus()
            val reason = getString(R.string.service_auto_gps_probe_started)
            saveServiceStatus(reason)
            DiagnosticLogStore.log(this, "AUTO_MODE", reason)
        } catch (error: SecurityException) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "GPS probe permission denied: ${error.javaClass.simpleName}", "WARN")
        } catch (error: IllegalArgumentException) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "GPS probe provider unavailable: ${error.javaClass.simpleName}", "WARN")
        }
    }

    private fun stopAutoGpsProbe() {
        try { manager.removeUpdates(this) } catch (_: SecurityException) {}
        unregisterGnssStatus()
        lastGpsProbeLocation = null
        val reason = getString(R.string.service_auto_gps_probe_failed)
        saveServiceStatus(reason)
        DiagnosticLogStore.log(this, "AUTO_MODE", reason, "WARN")
    }

    private fun resumeAutoGpsAfterProbe() {
        prefs.edit().putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, false).apply()
        val probeFix = lastGpsProbeLocation?.let { Location(it) }
        lastGpsProbeLocation = null
        try { manager.removeUpdates(this) } catch (_: SecurityException) {}
        unregisterGnssStatus()
        radioOnlyJob?.cancel()
        radioOnlyJob = null
        positionFusionEngine.reset()
        autoRadioPositionFusionEngine.reset()
        autoRadioMotionAnchor = null
        lastTrustedGpsFixForObd2 = null
        lastRadioMockFix = null
        lastRadioMockFixAtElapsedMs = 0L

        val hasFinePermission =
            checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasLocationPermission = hasFinePermission ||
            checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val gpsAvailable = manager.allProviders.contains(LocationManager.GPS_PROVIDER)
        val gpsEnabled = hasFinePermission && gpsAvailable && runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        try {
            if (gpsEnabled) {
                manager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER, configuredUpdateIntervalMillis(), 0f, this
                )
                registerGnssStatus()
            }
            val networkAvailable = manager.allProviders.contains(LocationManager.NETWORK_PROVIDER)
            if (hasLocationPermission && networkAvailable &&
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            ) {
                manager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER, configuredUpdateIntervalMillis(), 0f, this
                )
            }
        } catch (error: SecurityException) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "Location permission changed during GPS recovery: ${error.javaClass.simpleName}", "WARN")
        } catch (error: IllegalArgumentException) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "Location provider unavailable during GPS recovery: ${error.javaClass.simpleName}", "WARN")
        }
        startObd2FallbackLoop()
        startRadioFusionLoop("auto")
        saveServiceStatus(getString(R.string.service_auto_gps_restored))
        DiagnosticLogStore.log(this, "AUTO_MODE", "Returned from RADIO to trusted physical GPS.")
        probeFix?.let(::onLocationChanged)
    }

    /**
     * Fuses radio-only anchors in a timeline separate from GNSS/Auto. The filter predicts
     * between accepted anchors and lets the shared IMU model correct short-term vehicle motion.
     */
    private fun radioOnlyFusedLocation(
        estimate: RadioEstimate,
        nowWallTimeMillis: Long,
        nowElapsedRealtimeNanos: Long
    ): Location? {
        val measurement = PositionFusionLocationAdapter.radioMeasurement(
            estimate, nowElapsedRealtimeNanos
        ) ?: return null
        val zones = ZoneStore.loadAll(this).filter { it.enabled }.map { it.points }
        if (!RadioFusionZonePolicy.allowsFusion(measurement, zones) ||
            !AutoRadioMotionPolicy.allows(radioOnlyMotionAnchor, measurement)
        ) return null

        val update = radioOnlyPositionFusionEngine.update(measurement, motionActivityReader?.state(SystemClock.elapsedRealtimeNanos()) ?: PositionMotionState.UNKNOWN)
        if (update.status == org.cleargps.fusion.PositionFusionUpdateStatus.REJECTED) {
            DiagnosticLogStore.log(
                this, "RADIO_FIX",
                "Radio-only fusion rejected anchor: ${update.rejectionReason ?: "unknown"}",
                "WARN"
            )
            return null
        }
        radioOnlyMotionAnchor = measurement
        val template = Location(LocationManager.NETWORK_PROVIDER).apply {
            latitude = estimate.latitude
            longitude = estimate.longitude
            accuracy = estimate.accuracyMeters.toFloat().coerceAtLeast(1f)
            time = nowWallTimeMillis -
                ((nowElapsedRealtimeNanos - measurement.elapsedRealtimeNanos) / 1_000_000L)
            elapsedRealtimeNanos = measurement.elapsedRealtimeNanos
        }
        radioOnlyLocationTemplate = template
        val fused = radioOnlyPositionFusionEngine.estimate(nowElapsedRealtimeNanos)
            ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) } ?: return null
        return PositionFusionLocationAdapter.toLocation(
            estimate = fused,
            template = template,
            wallTimeMillis = nowWallTimeMillis,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
        )
    }

    private fun autoRadioFallbackLocation(
        estimate: RadioEstimate,
        nowWallTimeMillis: Long,
        nowElapsedRealtimeNanos: Long
    ): Location? {
        if (!isAutoRadioFallbackActive()) return null
        val measuredAt = estimate.measurementElapsedRealtimeNanos ?: return null
        if (!RadioFixReliability.hasUsableRadioMeasurementTimestamp(measuredAt, nowElapsedRealtimeNanos)) return null
        val ageNanos = nowElapsedRealtimeNanos - measuredAt
        if (ageNanos !in 0L..AUTO_RADIO_MAXIMUM_PREDICTION_AGE_NANOS) return null

        val precise = PositionFusionLocationAdapter.radioMeasurement(estimate, nowElapsedRealtimeNanos)
        val measurement = precise ?: run {
            if (!prefs.getBoolean(KEY_PUBLISH_LOW_ACCURACY, false) ||
                estimate.accuracyMeters <= 5_000.0 ||
                estimate.accuracyMeters > RADIO_FALLBACK_MAX_ACCURACY_METERS ||
                estimate.matchedCount < RADIO_MIN_MATCHES ||
                estimate.matchedRadioIdentifiers.size < RADIO_MIN_MATCHES
            ) return null
            PositionMeasurement(
                source = org.cleargps.fusion.PositionMeasurementSource.RADIO,
                latitude = estimate.latitude,
                longitude = estimate.longitude,
                horizontalUncertaintyMeters = estimate.accuracyMeters,
                elapsedRealtimeNanos = measuredAt
            )
        }
        val zones = ZoneStore.loadAll(this).filter { it.enabled }.map { it.points }
        if (!RadioFusionZonePolicy.allowsFusion(measurement, zones)) return null
        if (!AutoRadioMotionPolicy.allows(autoRadioMotionAnchor, measurement)) return null
        val ageMillis = ageNanos / 1_000_000L
        if (precise == null) {
            autoRadioPositionFusionEngine.reset()
            autoRadioMotionAnchor = measurement
            return Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = measurement.latitude
                longitude = measurement.longitude
                accuracy = measurement.horizontalUncertaintyMeters.toFloat().coerceAtLeast(1f)
                time = nowWallTimeMillis - ageMillis
                elapsedRealtimeNanos = measurement.elapsedRealtimeNanos
            }
        }
        val previous = autoRadioMotionAnchor
        val motionSeed = if (previous == null) {
            lastTrustedGpsMotionSeed?.takeIf { seed ->
                val seedAgeNanos = measurement.elapsedRealtimeNanos - seed.elapsedRealtimeNanos
                seedAgeNanos in 0L..5_000_000_000L &&
                    seed.hasSpeed() && seed.hasBearing() &&
                    seed.speed.isFinite() && seed.speed in 0.5f..100.0f &&
                    seed.bearing.isFinite() && seed.bearing >= 0f && seed.bearing < 360f
            }
        } else null
        val anchoredMeasurement = if (motionSeed != null) {
            measurement.copy(
                initialSpeedMetersPerSecond = motionSeed.speed.toDouble(),
                initialBearingDegrees = motionSeed.bearing.toDouble()
            )
        } else measurement
        val update = autoRadioPositionFusionEngine.update(anchoredMeasurement, motionActivityReader?.state(SystemClock.elapsedRealtimeNanos()) ?: PositionMotionState.UNKNOWN)
        if (update.status == org.cleargps.fusion.PositionFusionUpdateStatus.REJECTED) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "Auto RADIO measurement rejected by position filter: ${update.rejectionReason ?: "unknown"}", "WARN")
            return null
        }
        if (previous == null) lastTrustedGpsMotionSeed = null
        if (previous == null || anchoredMeasurement.elapsedRealtimeNanos > previous.elapsedRealtimeNanos) {
            autoRadioMotionAnchor = anchoredMeasurement
        }
        val fused = autoRadioPositionFusionEngine.estimate(nowElapsedRealtimeNanos)
            ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) } ?: return null
        val template = Location(LocationManager.NETWORK_PROVIDER).apply {
            latitude = estimate.latitude
            longitude = estimate.longitude
            accuracy = estimate.accuracyMeters.toFloat().coerceAtLeast(1f)
            time = nowWallTimeMillis - ageMillis
            elapsedRealtimeNanos = measurement.elapsedRealtimeNanos
        }
        return PositionFusionLocationAdapter.toLocation(fused, template, nowWallTimeMillis, nowElapsedRealtimeNanos)
    }

    /**
     * Periodically obtains a local radio estimate in Auto mode. The radio sample enters the
     * fusion timeline only while the independent trust filter still accepts physical GPS as NORMAL.
     * Radio scans never run in the explicit GPS-only or Radio-only modes.
     */
    private fun startRadioFusionLoop(positionMode: String) {
        radioFusionJob?.cancel()
        radioFusionJob = null
        if (positionMode !in setOf("auto", "auto_all") || isAutoRadioFallbackActive()) return

        radioFusionJob = serviceScope.launch {
            val repository = RadioGeolocationRepository(applicationContext)
            var previousCycleStartedAtElapsedMillis = SystemClock.elapsedRealtime()
            while (isActive &&
                prefs.getBoolean(KEY_MONITORING, false) &&
                prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") in setOf("auto", "auto_all")
            ) {
                // Wi-Fi, cell and BLE collectors enforce their own refresh cooldowns.
                // Keep a start-to-start cadence without overlapping position evaluations.
                val intervalMillis = configuredRadioScanIntervalMillis()
                val remainingDelayMillis = BatteryProfilePolicy.remainingDelayMillis(
                    intervalMillis,
                    previousCycleStartedAtElapsedMillis,
                    SystemClock.elapsedRealtime()
                )
                if (remainingDelayMillis > 0L) delay(remainingDelayMillis)
                previousCycleStartedAtElapsedMillis = SystemClock.elapsedRealtime()
                if (!radioScanCaptureCurrentlyAllowed()) continue

                try {
                    val scan = repository.scan(
                        record = prefs.getBoolean(ClearGpsPreferences.KEY_RECORDING, false),
                        reference = null,
                        mode = "auto",
                        useWifi = prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true),
                        useCells = prefs.getBoolean(ClearGpsPreferences.KEY_USE_CELLS, true),
                        useBle = prefs.getBoolean(ClearGpsPreferences.KEY_USE_BLE, true),
                        awaitFreshWifiScan = false
                    )
                    val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    val radioEstimate = scan.estimate
                    val measurement = radioEstimate?.let {
                        PositionFusionLocationAdapter.radioMeasurement(it, nowElapsedRealtimeNanos)
                    }
                    if (measurement == null) {
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "FUSION",
                            "Radio measurement skipped: no sufficiently fresh, timestamped local estimate"
                        )
                        continue
                    }
                    // Capture and local lookup are useful diagnostics even before the first GPS fix.
                    // Only compare radio position against GPS after a recent physical GPS reference exists.
                    if (!radioScanEvidenceCurrentlyAllowed()) continue

                    val activeZones = ZoneStore.loadAll(this@LocationMonitorService)
                        .filter { it.enabled }
                        .map { it.points }
                    if (!RadioFusionZonePolicy.allowsFusion(measurement, activeZones)) {
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "FUSION",
                            "Radio measurement skipped because its point/uncertainty intersects an enabled risk zone or is too coarse to rule that out"
                        )
                        continue
                    }

                    // This is a separate supporting input. It does not initialize position fusion.
                    val radioDecision = engine.observeRadioPosition(
                        RadioPositionSnapshot(
                            latitude = measurement.latitude,
                            longitude = measurement.longitude,
                            accuracyMeters = measurement.horizontalUncertaintyMeters,
                            elapsedRealtimeNanos = measurement.elapsedRealtimeNanos
                        )
                    )
                    persistRadioEvidenceDecision(radioDecision)
                    if (radioDecision.state != FilterState.NORMAL) {
                        positionFusionEngine.reset()
                        val mockWasActive = prefs.getBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                        mock?.disable()
                        prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
                        saveServiceStatus(getString(R.string.service_gps_radio_disagreement))
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "FUSION",
                            "Radio disagreement contributed to the trust decision: state=${radioDecision.state}, " +
                                "risk=${radioDecision.riskScore}; position fusion and mock output paused",
                            "WARN"
                        )
                        if (mockWasActive) {
                            getSystemService(NotificationManager::class.java).notify(
                                NOTIFICATION_ID,
                                notification(getString(R.string.notification_gnss_radio_disagreement, radioDecision.riskScore))
                            )
                        }
                        continue
                    }
                    if (!radioFusionCurrentlyAllowed()) continue

                    val update = positionFusionEngine.update(measurement, motionActivityReader?.state(SystemClock.elapsedRealtimeNanos()) ?: PositionMotionState.UNKNOWN)
                    if (update.status == org.cleargps.fusion.PositionFusionUpdateStatus.REJECTED) {
                        DiagnosticLogStore.log(
                            this@LocationMonitorService, "FUSION",
                            "Radio measurement rejected: ${update.rejectionReason ?: "unknown reason"}"
                        )
                        continue
                    }

                    val physicalGpsTemplate = lastTrustedGpsFixForObd2 ?: continue
                    val publishAtElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    val fusedEstimate = positionFusionEngine.estimate(publishAtElapsedRealtimeNanos)
                        ?.let { motionCompensatedEstimate(it, publishAtElapsedRealtimeNanos) } ?: continue
                    val fusedLocation = PositionFusionLocationAdapter.toLocation(
                        estimate = fusedEstimate,
                        template = physicalGpsTemplate,
                        wallTimeMillis = System.currentTimeMillis(),
                        nowElapsedRealtimeNanos = publishAtElapsedRealtimeNanos
                    ) ?: continue

                    // A radio result is never allowed to resurrect mock output after trust has
                    // changed. This check is kept immediately before publication.
                    if (!radioFusionCurrentlyAllowed()) continue
                    lastRadioMockFix = Location(fusedLocation)
                    lastRadioMockFixAtElapsedMs = SystemClock.elapsedRealtime()
                    val mockRequested = prefs.getBoolean(KEY_MOCK_ENABLED, false)
                    // Persist the current valid estimate even if the optional system mock-provider
                    // publication fails; otherwise the map would keep exposing an older coordinate.
                    prefs.edit()
                        .putBoolean(KEY_HAS_OUTPUT, true)
                        .putString(KEY_LAT, fusedLocation.latitude.toString())
                        .putString(KEY_LON, fusedLocation.longitude.toString())
                        .putFloat(KEY_ACCURACY, fusedLocation.accuracy)
                        .apply()
                    if (mockRequested && mock?.publish(fusedLocation, publishGpsProvider = false) != true) {
                        prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
                        val reason = mock?.lastError ?: "Mock-location output unavailable"
                        saveServiceStatus(getString(R.string.service_fused_radio_mock_unavailable))
                        DiagnosticLogStore.log(this@LocationMonitorService, "FUSION",
                            "Fused radio update was not published: $reason", "WARN")
                        continue
                    }
                    prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, mockRequested).apply()
                    saveServiceStatus(
                        getString(R.string.service_fused_accuracy, fusedLocation.accuracy.toInt())
                    )
                    DiagnosticLogStore.log(
                        this@LocationMonitorService, "FUSION",
                        "Accepted timestamped RADIO measurement into GNSS timeline: status=${update.status}, " +
                            "sources=${fusedEstimate.sourcesUsed}, accuracy≈${fusedEstimate.horizontalAccuracyMeters.toInt()} m"
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    DiagnosticLogStore.log(
                        this@LocationMonitorService, "FUSION",
                        "Radio fusion scan failed: ${error.javaClass.simpleName}", "WARN"
                    )
                }
            }
        }
    }

    /**
     * Corrects only the already time-bounded constant-velocity prediction with fresh world-frame
     * IMU samples. Missing, stale, gapped or implausible IMU data leaves the base estimate intact.
     * IMU never becomes an absolute measurement and never changes TrustEngine state.
     */
    private fun motionCompensatedEstimate(
        estimate: org.cleargps.fusion.FusedPosition,
        nowElapsedRealtimeNanos: Long
    ): org.cleargps.fusion.FusedPosition {
        if (!prefs.getBoolean(KEY_INERTIAL_NAV_ENABLED, false)) return estimate
        val samples = ImuMotionLiveStore.samplesSince(
            afterElapsedRealtimeNanos = estimate.lastMeasurementElapsedRealtimeNanos,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos,
            maximumAgeNanos = PositionFusionMotionModel.MAXIMUM_PREDICTION_AGE_NANOS +
                PositionFusionMotionModel.MAXIMUM_SAMPLE_GAP_NANOS
        ).map {
            HorizontalAccelerationSample(
                eastMetersPerSecondSquared = it.eastMetersPerSecondSquared,
                northMetersPerSecondSquared = it.northMetersPerSecondSquared,
                elapsedRealtimeNanos = it.elapsedRealtimeNanos
            )
        }
        val compensated = PositionFusionMotionModel.compensate(
            estimate = estimate,
            samples = samples,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
        )
        val output = compensated ?: estimate
        val anchorAgeNanos = nowElapsedRealtimeNanos - estimate.lastMeasurementElapsedRealtimeNanos
        // Seed the visual trail at an absolute fix; append later points only when IMU integration
        // actually succeeded. A missing/stale sensor window must not fabricate a path.
        if (anchorAgeNanos == 0L || compensated != null) {
            InertialNavigationTrailStore.append(
                output.latitude, output.longitude, output.elapsedRealtimeNanos
            )
        }
        return output
    }

    /**
     * Auto mode may collect radio observations without a GPS fix so the user can inspect
     * nearby radios and local database coverage. Risk-zone and fallback guards still apply.
     */
    private fun radioScanCaptureCurrentlyAllowed(): Boolean {
        if (!prefs.getBoolean(KEY_MONITORING, false) ||
            prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") !in setOf("auto", "auto_all") ||
            isAutoRadioFallbackActive()
        ) return false
        val current = engine.currentDecision()
        return !current.inRiskZone && !prefs.getBoolean(KEY_IN_ZONE, false)
    }

    /**
     * Radio evidence may affect the trust decision only after a recent physical GPS reference
     * exists. This keeps collection/diagnostics separate from GPS-vs-radio comparison.
     */
    private fun radioScanEvidenceCurrentlyAllowed(): Boolean {
        if (!radioScanCaptureCurrentlyAllowed()) return false
        // Use the latest physical receiver callback, not only the last trusted fix: the latter
        // stops refreshing precisely when GNSS becomes suspicious, but fresh evidence is still
        // needed to compare successive radio scans during re-evaluation.
        return engine.hasRecentPhysicalGpsReference(SystemClock.elapsedRealtimeNanos())
    }

    private fun persistRadioEvidenceDecision(result: FilterDecision) {
        if (result.state != FilterState.NORMAL || result.source == "GNSS_SIGNAL_ONLY") {
            persistDecision(result)
            return
        }
        // Refresh trust metadata without replacing a newer fused map coordinate with the raw GPS fix.
        prefs.edit()
            .putString(KEY_STATE, result.state.name)
            .putInt(KEY_SCORE, result.riskScore)
            .putBoolean(KEY_IN_ZONE, result.inRiskZone)
            .putString(KEY_SOURCE, result.source)
            .putString(KEY_REASONS, result.reasons.joinToString("\n"))
            .apply()
        RiskBreakdownStore.write(prefs, result.riskBreakdown, SystemClock.elapsedRealtimeNanos())
    }

    private fun radioFusionCurrentlyAllowed(): Boolean {
        if (!prefs.getBoolean(KEY_MONITORING, false) ||
            prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") !in setOf("auto", "auto_all") ||
            isAutoRadioFallbackActive()
        ) return false

        val decision = engine.currentDecision()
        if (decision.state != FilterState.NORMAL || decision.source != "GPS" ||
            decision.inRiskZone || prefs.getBoolean(KEY_IN_ZONE, false)
        ) return false

        // Preferences can retain the last NORMAL decision after callbacks stop. Require a fresh
        // physical fix within the fusion publisher's short prediction horizon before admitting new
        // radio data; otherwise the update could mutate fusion state but be too old to publish.
        val lastGps = lastTrustedGpsFixForObd2 ?: return false
        val gpsAgeNanos = SystemClock.elapsedRealtimeNanos() - lastGps.elapsedRealtimeNanos
        return gpsAgeNanos in 0L..PositionFusionLocationAdapter.MAX_OUTPUT_AGE_NANOS
    }

    /**
     * A successful setTestProviderLocation call is only a heartbeat, not a permanent lease.
     * If location delivery stops, remove the old mock fix so apps cannot consume it forever.
     */
    private fun startMockFreshnessWatchdog() {
        mockFreshnessJob?.cancel()
        mockFreshnessJob = serviceScope.launch {
            while (isActive && prefs.getBoolean(KEY_MONITORING, false)) {
                delay(MOCK_WATCHDOG_CHECK_INTERVAL_MS)
                if (!prefs.getBoolean(KEY_MOCK_ENABLED, false) ||
                    !prefs.getBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)) continue

                val nowElapsed = SystemClock.elapsedRealtime()
                val lastPublished = prefs.getLong(KEY_MOCK_LAST_PUBLISHED_ELAPSED_MS, 0L)
                val timeout = RadioFixReliability.mockPublicationTimeoutMillis(configuredUpdateIntervalMillis())
                val age = if (lastPublished > 0L && nowElapsed >= lastPublished) {
                    nowElapsed - lastPublished
                } else Long.MAX_VALUE
                if (age <= timeout) continue

                mock?.disable()
                lastRadioMockFix = null
                lastRadioMockFixAtElapsedMs = 0L
                val reason = getString(R.string.service_mock_stale, if (age == Long.MAX_VALUE) getString(R.string.common_unknown_time) else (age / 1_000L).toString())
                val currentState = prefs.getString(KEY_STATE, FilterState.WAITING.name)
                val edit = prefs.edit()
                    .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                    .putBoolean(KEY_HAS_OUTPUT, false)
                    .putString(KEY_SOURCE, "NONE")
                    .putString(KEY_REASONS, reason)
                    .remove(KEY_LAT)
                    .remove(KEY_LON)
                    .remove(KEY_ACCURACY)
                if (currentState == FilterState.NORMAL.name || currentState == FilterState.CORRECTING.name) {
                    edit.putString(KEY_STATE, FilterState.NO_FALLBACK.name).putInt(KEY_SCORE, 0)
                }
                edit.apply()
                saveServiceStatus(reason)
                DiagnosticLogStore.log(this@LocationMonitorService, "MOCK", reason, "WARN")
                getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(reason))
            }
        }
    }

    private fun stopTracking() {
        autoPositionModeJob?.cancel()
        autoPositionModeJob = null
        autoPositionModeState = AutoPositionModePolicy.initialState()
        autoPositionModeStartedAtElapsedMs = 0L
        autoGpsFixEverReceived = false
        lastGpsProbeLocation = null
        autoRadioMotionAnchor = null
        autoRadioPositionFusionEngine.reset()
        radioOnlyPositionFusionEngine.reset()
        radioOnlyMotionAnchor = null
        radioOnlyLocationTemplate = null
        lastTrustedGpsMotionSeed = null
        gpsAcquisitionJob?.cancel()
        gpsAcquisitionJob = null
        gpsAcquisitionStartedAtElapsedMs = 0L
        gpsFirstFixReceived = false
        lastGpsLocationElapsedRealtimeNanos = 0L
        demSampleGeneration += 1L
        demSampleJob?.cancel()
        demSampleJob = null
        lastDemSampleRequestElapsedRealtimeNanos = 0L
        SrtmElevationDiagnosticsLiveStore.clear()
        AltitudeDiagnosticsLiveStore.clear()
        lastAltitudeDiagnosticKey = null
        barometerReader?.stop()
        imuMotionReader?.stop()
        motionActivityReader?.stop()
        InertialNavigationTrailStore.clear()
        positionFusionEngine.reset()
        GnssReplayRecorder.stop(this, "SERVICE_STOP")
        stopReplayRadioCapture()
        cancelBeaconDbMockOutput()
        autoRadioDatabaseRefreshJob?.cancel()
        autoRadioDatabaseRefreshJob = null
        radioOnlyJob?.cancel()
        radioOnlyJob = null
        radioFusionJob?.cancel()
        radioFusionJob = null
        obd2FallbackJob?.cancel()
        obd2FallbackJob = null
        mockFreshnessJob?.cancel()
        mockFreshnessJob = null
        vehicleLocationJob?.cancel()
        vehicleLocationJob = null
        if (obd2FallbackPublished) clearObd2FallbackOutput("OBD-II fallback stopped with location monitoring")
        lastTrustedGpsFixForObd2 = null
        try { manager.removeUpdates(this) } catch (_: SecurityException) {}
        unregisterGnssStatus()
        clearGnssReceptionDiagnostics()
        GnssDiagnosticsLiveStore.clear()
        RiskBreakdownStore.clear(prefs)
        riskZoneMembership.reset()
        mock?.disable()
        // This method also runs from onDestroy(), not only from ACTION_STOP. Clear every
        // shared position flag here so the UI cannot claim GPS is active after service death.
        prefs.edit()
            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
            .putBoolean(KEY_AUTO_RADIO_FALLBACK_ACTIVE, false)
            .putBoolean(KEY_HAS_OUTPUT, false)
            .putString(KEY_SOURCE, "NONE")
            .remove(KEY_LAT)
            .remove(KEY_LON)
            .remove(KEY_ACCURACY)
            .apply()
        lastRadioMockFix = null
        lastRadioMockFixAtElapsedMs = 0L
        activePositionMode = null
    }

    private fun createLastResortFallback(decision: FilterDecision): LastResortFallback? {
        if (decision.state != FilterState.NO_FALLBACK || decision.outputLocation != null) return null
        val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        val now = System.currentTimeMillis()
        val estimate = RadioGeolocationRepository.loadLastEstimate(this)
        if (estimate != null) {
            // A preference-backed estimate has no trustworthy elapsed-realtime timestamp.
            // Never turn its wall-clock age into a new mock-location measurement.
            val measurementElapsedRealtimeNanos = estimate.measurementElapsedRealtimeNanos
            val measurementTimestampUsable = RadioFixReliability.hasUsableRadioMeasurementTimestamp(
                measurementElapsedRealtimeNanos, nowElapsedRealtimeNanos
            )
            val wallAge = now - estimate.updatedAt
            val measurementAgeMs = measurementElapsedRealtimeNanos?.let {
                (nowElapsedRealtimeNanos - it) / 1_000_000L
            } ?: Long.MAX_VALUE
            if (measurementTimestampUsable &&
                estimate.matchedCount >= RADIO_MIN_MATCHES &&
                wallAge in 0..RADIO_FALLBACK_MAX_AGE_MS &&
                measurementAgeMs in 0..RADIO_FALLBACK_MAX_AGE_MS &&
                estimate.accuracyMeters <= RADIO_FALLBACK_MAX_ACCURACY_METERS) {
                val location = Location(LocationManager.NETWORK_PROVIDER).apply {
                    latitude = estimate.latitude
                    longitude = estimate.longitude
                    accuracy = estimate.accuracyMeters.toFloat().coerceAtLeast(1f)
                    time = now - measurementAgeMs
                    elapsedRealtimeNanos = requireNotNull(measurementElapsedRealtimeNanos)
                }
                return LastResortFallback("LOCAL_RADIO", location)
            }
        }

        if (!prefs.getBoolean(ClearGpsPreferences.KEY_MANUAL_FALLBACK_ENABLED, false)) return null
        val anchor = ManualLocationStore.load(this) ?: return null
        val anchorSetAt = prefs.getLong(ClearGpsPreferences.KEY_MANUAL_SET_AT, 0L)
        if (anchorSetAt <= 0L || now - anchorSetAt !in 0..MANUAL_FALLBACK_MAX_AGE_MS) return null
        val location = Location(LocationManager.NETWORK_PROVIDER).apply {
            latitude = anchor.latitude
            longitude = anchor.longitude
            accuracy = MANUAL_FALLBACK_ACCURACY_METERS
            time = now
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        return LastResortFallback("MANUAL_ANCHOR", location)
    }

    private fun handleExternalMockLocation(location: Location) {
        val provider = location.provider?.takeIf { it.isNotBlank() } ?: "unknown"
        val reason = getString(R.string.service_external_mock_location, provider)
        val previous = engine.currentDecision()
        val result = FilterDecision(
            state = FilterState.SUSPECT,
            riskScore = 90,
            inRiskZone = previous.inRiskZone,
            source = "EXTERNAL_MOCK",
            outputLocation = null,
            reasons = listOf(reason)
        )

        // The setting is off in this path. Tear down our own provider only if preferences
        // still report an active output; repeated external mock callbacks must not repeatedly
        // unregister providers or flood diagnostic logs.
        val ownOutputActive = prefs.getBoolean(KEY_MOCK_OUTPUT_ACTIVE, false) ||
            prefs.getBoolean(KEY_FUSED_MOCK_ACTIVE, false)
        if (ownOutputActive) mock?.disable()
        persistDecision(result)
        prefs.edit()
            .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
            .putBoolean(KEY_HAS_OUTPUT, false)
            .apply()
        saveServiceStatus(reason)
        DiagnosticLogStore.log(this, "GNSS_EXTERNAL_MOCK", reason, "WARN")
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            notification(getString(R.string.notification_external_mock_rejected))
        )
    }

    override fun onLocationChanged(location: Location) {
        // Never feed any mock callback into the physical GNSS filter. Depending on our own
        // mock setting, classify it as expected output or a possible external mock source.
        if (LocationFilterEngine.isMockLocation(location)) {
            val ownMockEnabled = prefs.getBoolean(KEY_MOCK_ENABLED, false)
            if (shouldFlagExternalMockLocation(location.provider, true, ownMockEnabled)) {
                handleExternalMockLocation(location)
            } else {
                val message = if (ownMockEnabled) {
                    "Mock-location callback ignored while Clear GPS mock output is enabled"
                } else {
                    "Mock-location callback from an unmonitored provider ignored"
                }
                DiagnosticLogStore.log(this, "GNSS", message)
            }
            return
        }
        if (!location.latitude.isFinite() || location.latitude !in -90.0..90.0 ||
            !location.longitude.isFinite() || location.longitude !in -180.0..180.0 ||
            location.elapsedRealtimeNanos <= 0L ||
            !location.hasAccuracy() || !location.accuracy.isFinite() || location.accuracy < 0f) {
            DiagnosticLogStore.log(this, "GNSS", "Некорректный Android location callback проигнорирован", "WARN")
            return
        }
        val gpsFix = location.provider.equals(LocationManager.GPS_PROVIDER, true)
        if (gpsFix && isAutoRadioFallbackActive() && !isAutoGpsProbeActive()) {
            DiagnosticLogStore.log(this, "AUTO_MODE", "Late GPS callback ignored while Auto RADIO is active outside its scheduled probe.")
            return
        }
        if (gpsFix) {
            lastGpsLocationElapsedRealtimeNanos = maxOf(
                lastGpsLocationElapsedRealtimeNanos, location.elapsedRealtimeNanos
            )
            if (activePositionMode in setOf("auto", "auto_all")) autoGpsFixEverReceived = true
            if (GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(activePositionMode ?: "")) {
                gpsFirstFixReceived = true
                gpsAcquisitionJob?.cancel()
                gpsAcquisitionJob = null
            }
        }
        val point = ZonePoint(location.latitude, location.longitude)
        val accuracyMeters = if (location.hasAccuracy() && location.accuracy.isFinite() &&
            location.accuracy >= 0f) location.accuracy.toDouble() else null
        val inZone = if (gpsFix) {
            riskZoneMembership.update(
                point = point,
                enabledZones = ZoneStore.loadAll(this).filter { it.enabled }.map { it.points },
                accuracyMeters = accuracyMeters
            )
        } else engine.currentDecision().inRiskZone

        if (gpsFix) {
            val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            val speedSample = Obd2SharedState.freshSpeedSample(prefs, nowElapsedRealtimeNanos)
            if (speedSample == null) {
                // Missing, disconnected or stale OBD is neutral and clears the previous streak.
                engine.clearObdSpeedEvidence()
            } else {
                engine.observeObdVehicleSpeed(
                    ObdVehicleSpeedSnapshot(
                        speedKmh = speedSample.speedKmh,
                        elapsedRealtimeNanos = speedSample.elapsedRealtimeNanos,
                        queryDurationMillis = speedSample.queryDurationMillis
                    )
                )
            }
        }

        val airportAssessment = if (gpsFix) {
            spoofZoneService.refreshPolicy()
            spoofZoneService.assess(location.latitude, location.longitude, accuracyMeters)
        } else null
        val observedDecision = engine.observe(
            location,
            inZone,
            nearAirport = airportAssessment?.nearAirport == true,
            airportCheckAvailable = airportAssessment?.airportCheckAvailable == true
        )
        if (gpsFix && isAutoGpsProbeActive()) {
            lastGpsProbeLocation = Location(location)
            try { GnssReplayRecorder.recordPosition(this, location, inZone, observedDecision) }
            catch (_: RuntimeException) { /* Probe diagnostics must not interrupt radio positioning. */ }
            DiagnosticLogStore.log(
                this, "AUTO_MODE",
                "GPS probe: state=${observedDecision.state}, source=${observedDecision.source}, risk=${observedDecision.riskScore}, inZone=${observedDecision.inRiskZone}; radio output unchanged."
            )
            return
        }
        if (gpsFix) {
            val trustedPhysicalGps = observedDecision.state == FilterState.NORMAL &&
                observedDecision.source.equals("GPS", ignoreCase = true) &&
                !observedDecision.inRiskZone &&
                airportAssessment?.blocksRadioData != true
            val trustedFixEditor = prefs.edit()
            if (trustedPhysicalGps) {
                trustedFixEditor
                    .putString(KEY_LAST_TRUSTED_GPS_LAT, location.latitude.toString())
                    .putString(KEY_LAST_TRUSTED_GPS_LON, location.longitude.toString())
                    .putFloat(KEY_LAST_TRUSTED_GPS_ACCURACY, location.accuracy)
                    .putLong(KEY_LAST_TRUSTED_GPS_ELAPSED_NANOS, location.elapsedRealtimeNanos)
            } else {
                trustedFixEditor
                    .remove(KEY_LAST_TRUSTED_GPS_LAT)
                    .remove(KEY_LAST_TRUSTED_GPS_LON)
                    .remove(KEY_LAST_TRUSTED_GPS_ACCURACY)
                    .remove(KEY_LAST_TRUSTED_GPS_ELAPSED_NANOS)
            }
            trustedFixEditor.apply()
            GnssDeviceBaselineStore.saveIfChanged(this, engine.deviceBaselineSnapshot())
        }
        val fallback = createLastResortFallback(observedDecision)
        var result = if (fallback != null) {
            observedDecision.copy(state = FilterState.CORRECTING, source = fallback.source, outputLocation = fallback.location)
        } else observedDecision

        var fusionAcceptedCurrentFix = false
        // The Kalman core is an output smoother, not a trust detector. Feed it only a physical,
        // in-zone-free GPS fix that the existing trust engine has explicitly classified NORMAL.
        val trustedGpsDecision = PositionFusionLocationAdapter.isTrustedGpsDecision(
            trustState = result.state,
            decisionSource = result.source,
            inRiskZone = result.inRiskZone
        )
        if (gpsFix) {
            if (!trustedGpsDecision) {
                positionFusionEngine.reset()
                if (PositionFusionLocationAdapter.shouldSuppressGpsOutput(
                        result.state, result.source, result.inRiskZone
                    )
                ) {
                    result = result.copy(
                        outputLocation = null,
                        reasons = (result.reasons + getString(R.string.service_gps_candidate_not_published)).distinct()
                    )
                }
            } else {
                val fusionInput = PositionFusionLocationAdapter.trustedGnssMeasurement(
                    location = location,
                    trustState = result.state,
                    decisionSource = result.source,
                    inRiskZone = result.inRiskZone
                )
                if (fusionInput == null) {
                    // A fix that cannot be normalized conservatively is not allowed to bypass fusion.
                    positionFusionEngine.reset()
                    result = result.copy(
                        outputLocation = null,
                        reasons = (result.reasons + getString(R.string.service_gps_measurement_invalid)).distinct()
                    )
                } else {
                    val fusionUpdate = positionFusionEngine.update(fusionInput, motionActivityReader?.state(SystemClock.elapsedRealtimeNanos()) ?: PositionMotionState.UNKNOWN)
                    val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    val fusedEstimate = positionFusionEngine.estimate(nowElapsedRealtimeNanos)
                ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) }
                    val fusedLocation = fusedEstimate?.let {
                        PositionFusionLocationAdapter.toLocation(
                            estimate = it,
                            template = location,
                            wallTimeMillis = System.currentTimeMillis(),
                            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                        )
                    }
                    if (fusedLocation != null) {
                        result = result.copy(outputLocation = fusedLocation)
                        fusionAcceptedCurrentFix = fusionUpdate.status !=
                            org.cleargps.fusion.PositionFusionUpdateStatus.REJECTED
                    } else {
                        // Do not fall back to the same raw candidate rejected or aged out by fusion.
                        positionFusionEngine.reset()
                        result = result.copy(
                            outputLocation = null,
                            reasons = (result.reasons + getString(R.string.service_gps_fusion_no_fresh)).distinct()
                        )
                        DiagnosticLogStore.log(
                            this, "FUSION",
                            getString(R.string.service_gps_timing_rejected) + " " +
                                "update=${fusionUpdate.status}, reason=${fusionUpdate.rejectionReason ?: "none"}",
                            "WARN"
                        )
                    }
                }
            }
        } else if (PositionFusionLocationAdapter.shouldSuppressGpsOutput(
                result.state, result.source, result.inRiskZone
            )
        ) {
            // A NETWORK callback can cause the trust engine to return its cached GPS candidate.
            // Do not let that raw cached position bypass the current trust decision.
            result = result.copy(
                outputLocation = null,
                reasons = (result.reasons + "GPS-кандидат не опубликован: состояние доверия или зона не допускают прямую публикацию.").distinct()
            )
        } else if (trustedGpsDecision) {
            // NETWORK callbacks may refresh the service decision, but must reuse a fresh fused
            // estimate rather than republishing the cached raw GPS Location.
            val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            val fusedEstimate = positionFusionEngine.estimate(nowElapsedRealtimeNanos)
                ?.let { motionCompensatedEstimate(it, nowElapsedRealtimeNanos) }
            val template = result.outputLocation ?: location
            val fusedLocation = fusedEstimate?.let {
                PositionFusionLocationAdapter.toLocation(
                    estimate = it,
                    template = template,
                    wallTimeMillis = System.currentTimeMillis(),
                    nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
                )
            }
            if (fusedLocation != null) {
                result = result.copy(outputLocation = fusedLocation)
            } else {
                result = result.copy(
                    outputLocation = null,
                    reasons = (result.reasons + getString(R.string.service_gps_cached_candidate_not_published)).distinct()
                )
            }
        }
        val gpsHoldReason = PositionPublicationPolicy.gpsCoordinateHoldReason(
            state = result.state,
            riskScore = result.riskScore,
            inRiskZone = inZone || result.inRiskZone
        )
        val holdGpsBackedOutput = PositionPublicationPolicy.shouldHoldGpsBackedOutput(
            state = result.state,
            riskScore = result.riskScore,
            inRiskZone = inZone || result.inRiskZone,
            source = result.source
        )
        if (holdGpsBackedOutput) {
            result = result.copy(
                outputLocation = null,
                reasons = (result.reasons + listOfNotNull(gpsHoldReason)).distinct()
            )
            positionFusionEngine.reset()
            DiagnosticLogStore.log(
                this, "MOCK",
                "GPS-backed output held by publication guard: state=${result.state}, risk=${result.riskScore}, inZone=${result.inRiskZone}.",
                "WARN"
            )
        }
        try { GnssReplayRecorder.recordPosition(this, location, inZone, result) }
        catch (_: RuntimeException) { /* Replay capture never changes live filter behavior. */ }
        persistDecision(result)
        DiagnosticLogStore.log(
            this, "GNSS",
            "Позиция от Android: provider=${location.provider ?: "unknown"}, filter=${result.state}, source=${result.source}, " +
                "risk=${result.riskScore}, hasOutput=${result.outputLocation != null}"
        )
        if (gpsFix && result.state == FilterState.NORMAL && result.source == "GPS" && !inZone && fusionAcceptedCurrentFix) {
            lastTrustedGpsFixForObd2 = Location(location)
            scheduleSrtmDiagnosticSample(location)
            // A fresh physical GPS fix supersedes the synthetic prediction.
            obd2FallbackPublished = false
        }

        when (fallback?.source) {
            "LOCAL_RADIO" -> saveServiceStatus("Local radio fallback active · about ±" + fallback.location.accuracy.toInt() + " m")
            "MANUAL_ANCHOR" -> saveServiceStatus("Manual anchor fallback active · about ±" + fallback.location.accuracy.toInt() + " m")
            else -> {
                val status = prefs.getString(KEY_SERVICE_STATUS, "") ?: ""
                if (status.startsWith("Local radio fallback") || status.startsWith("Manual anchor fallback")) saveServiceStatus("Monitoring")
            }
        }

        if (prefs.getBoolean(KEY_MOCK_ENABLED, false) && result.outputLocation != null) {
            if (mock?.publish(
                    result.outputLocation, publishGpsProvider = false
                ) == true) {
                prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, true).apply()
                val accuracyText = if (result.outputLocation.hasAccuracy()) getString(R.string.service_accuracy_suffix, result.outputLocation.accuracy.toInt()) else ""
                saveServiceStatus(getString(R.string.service_mock_published, result.source, accuracyText))
                DiagnosticLogStore.log(this, "MOCK", "Mock GPS активен; источник=${result.source}, accuracy=${result.outputLocation.accuracy.toInt()} m")
            } else {
                prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
                val reason = mock?.lastError ?: "Проверь выбор Clear GPS в настройках разработчика."
                saveServiceStatus(getString(R.string.service_mock_unavailable, reason))
                DiagnosticLogStore.log(this, "MOCK", "Mock-публикация из location filter не удалась: $reason", "ERROR")
            }
        } else if (prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
            // Never leave an older test-provider position active when the filter has no safe
            // output candidate. The user can see that mock output is currently unavailable.
            mock?.disable()
            prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            saveServiceStatus(getString(R.string.service_mock_paused))
        }
        if (gpsHoldReason != null && result.outputLocation == null) {
            saveServiceStatus(gpsHoldReason)
        } else if (
            gpsHoldReason == null && gpsFix &&
            result.state == FilterState.NORMAL && result.riskScore < PositionPublicationPolicy.GPS_PUBLICATION_HOLD_SCORE &&
            !result.inRiskZone
        ) {
            val currentStatus = prefs.getString(KEY_SERVICE_STATUS, "") ?: ""
            if (currentStatus.startsWith("GPS-координата удерживается")) saveServiceStatus("Monitoring")
        }
        val sourceHint = when (result.source) {
            "LOCAL_RADIO" -> " · local radio fallback"
            "MANUAL_ANCHOR" -> " · manual anchor fallback"
            else -> ""
        }
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID,
            notification(result.state.name + " · risk " + result.riskScore + "%" + sourceHint))
    }

    @Deprecated("Deprecated by Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) {
        if (!provider.equals(LocationManager.GPS_PROVIDER, ignoreCase = true) ||
            !prefs.getBoolean(KEY_MONITORING, false)
        ) return
        if (isAutoRadioFallbackActive() && !isAutoGpsProbeActive()) return
        if (checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) return
        try {
            if (manager.allProviders.contains(LocationManager.GPS_PROVIDER) &&
                manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            ) {
                manager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    if (isAutoGpsProbeActive()) AutoPositionModePolicy.STATE_CHECK_INTERVAL_MS
                    else configuredUpdateIntervalMillis(),
                    0f,
                    this
                )
                registerGnssStatus()
                if (GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(
                        prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
                    )
                ) {
                    gpsFirstFixReceived = false
                    gpsAcquisitionStartedAtElapsedMs = SystemClock.elapsedRealtime()
                    startGpsAcquisitionWatchdog()
                }
            }
        } catch (_: SecurityException) {
            saveServiceStatus(getString(R.string.service_gps_precise_permission))
        } catch (_: IllegalArgumentException) {
            saveServiceStatus(getString(R.string.service_gps_provider_unavailable))
        }
    }

    override fun onProviderDisabled(provider: String) {
        if (!provider.equals(LocationManager.GPS_PROVIDER, ignoreCase = true) ||
            !prefs.getBoolean(KEY_MONITORING, false)
        ) return
        val mode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
        if (GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(mode)) {
            gpsFirstFixReceived = false
            gpsAcquisitionStartedAtElapsedMs = SystemClock.elapsedRealtime()
            startGpsAcquisitionWatchdog()
        }
    }

    private fun startGpsAcquisitionWatchdog() {
        if (!GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(
                prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
            )
        ) return
        gpsAcquisitionJob?.cancel()
        if (gpsAcquisitionStartedAtElapsedMs <= 0L) {
            gpsAcquisitionStartedAtElapsedMs = SystemClock.elapsedRealtime()
        }
        gpsAcquisitionJob = serviceScope.launch {
            while (
                isActive &&
                prefs.getBoolean(KEY_MONITORING, false) &&
                GpsFixAcquisitionPolicy.requiresPreciseLocationPermission(
                    prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
                )
            ) {
                if (gpsFirstFixReceived) return@launch
                val hasFinePermission =
                    checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                val providerAvailable = manager.allProviders.contains(LocationManager.GPS_PROVIDER)
                val providerEnabled = providerAvailable && runCatching {
                    manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                }.getOrDefault(false)
                val elapsed = (SystemClock.elapsedRealtime() - gpsAcquisitionStartedAtElapsedMs).coerceAtLeast(0L)
                val status = GpsFixAcquisitionPolicy.waitingStatus(
                    hasFineLocationPermission = hasFinePermission,
                    providerAvailable = providerAvailable,
                    providerEnabled = providerEnabled,
                    elapsedSinceTrackingStartedMs = elapsed
                )
                if ((prefs.getString(KEY_SERVICE_STATUS, "") ?: "") != status) {
                    saveServiceStatus(status)
                    DiagnosticLogStore.log(this@LocationMonitorService, "GPS_FIX", status, "WARN")
                }
                delay(GpsFixAcquisitionPolicy.CHECK_INTERVAL_MS)
            }
        }
    }

    private fun seedFreshLastKnownGpsFix() {
        val cached = try {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (_: SecurityException) {
            null
        } ?: return
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        val measuredAt = cached.elapsedRealtimeNanos
        val ageNanos = nowNanos - measuredAt
        if (LocationFilterEngine.isMockLocation(cached) ||
            measuredAt <= 0L ||
            ageNanos < 0L ||
            ageNanos > GpsFixAcquisitionPolicy.LAST_KNOWN_MAX_AGE_NANOS ||
            measuredAt <= lastGpsLocationElapsedRealtimeNanos
        ) return
        DiagnosticLogStore.log(this, "GPS_FIX", "Using a fresh last-known physical GPS location to initialise the fix pipeline.")
        onLocationChanged(cached)
    }
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Let a still-running foreground service refresh its heartbeat before recovery.
        ServiceRecoveryWatchdog.enqueueRecoveryCheck(this)
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        if (::prefs.isInitialized && prefs.getBoolean(KEY_MONITORING, false)) {
            ServiceRecoveryWatchdog.enqueueRecoveryCheck(this)
        }
        stopTracking()
        mock?.close()
        serviceScope.cancel()
        super.onDestroy()
    }


    /**
     * Diagnostics-only DEM lookup. It accepts only the already-trusted physical GPS path above,
     * runs raster I/O off the main thread, and keeps elevation/time only in process memory.
     * It deliberately does not compare vertical datums or contribute to the live risk score.
     */
    private fun scheduleSrtmDiagnosticSample(location: Location) {
        if (!PowerPolicy.canRunOptionalBackground(this)) return
        val nowNanos = SystemClock.elapsedRealtimeNanos()
        if (demSampleJob?.isActive == true) return
        if (!SrtmElevationDiagnosticSamplingPolicy.shouldSample(
                lastAttemptElapsedRealtimeNanos = lastDemSampleRequestElapsedRealtimeNanos,
                nowElapsedRealtimeNanos = nowNanos
            )
        ) return

        lastDemSampleRequestElapsedRealtimeNanos = nowNanos
        val latitude = location.latitude
        val longitude = location.longitude
        val generation = ++demSampleGeneration
        demSampleJob = serviceScope.launch {
            try {
                val sample = withContext(Dispatchers.IO) {
                    runCatching {
                        SrtmHgtElevationStore(File(filesDir, "dem/srtm"))
                            .elevationAt(latitude, longitude)
                    }.getOrNull()
                }
                if (isActive &&
                    generation == demSampleGeneration &&
                    prefs.getBoolean(KEY_MONITORING, false)
                ) {
                    val sampledAtElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    SrtmElevationDiagnosticsLiveStore.update(
                        sample = sample,
                        sampledAtElapsedRealtimeNanos = sampledAtElapsedRealtimeNanos
                    )
                    val altitudeDiagnostics = AltitudeDiagnosticsReadinessPolicy.assess(
                        gnssObservation = AltitudeDiagnosticsReadinessPolicy.gnssObservation(location),
                        demObservation = AltitudeDiagnosticsReadinessPolicy.demObservation(
                            sample = sample,
                            fixElapsedRealtimeNanos = location.elapsedRealtimeNanos
                        ),
                        barometerPressureSample = BarometerPressureLiveStore.snapshot(
                            sampledAtElapsedRealtimeNanos
                        ),
                        nowElapsedRealtimeNanos = sampledAtElapsedRealtimeNanos
                    )
                    AltitudeDiagnosticsLiveStore.update(altitudeDiagnostics)
                    val diagnosticKey = listOf(
                        altitudeDiagnostics.comparisonReadiness.name,
                        altitudeDiagnostics.gnssDatum?.name ?: "none",
                        altitudeDiagnostics.demDatum?.name ?: "none",
                        altitudeDiagnostics.barometerReadiness.name
                    ).joinToString(":")
                    if (diagnosticKey != lastAltitudeDiagnosticKey) {
                        lastAltitudeDiagnosticKey = diagnosticKey
                        DiagnosticLogStore.log(
                            this@LocationMonitorService,
                            "ALTITUDE",
                            AltitudeDiagnosticsReadinessPolicy.description(altitudeDiagnostics),
                            "INFO"
                        )
                    }
                }
            } finally {
                if (generation == demSampleGeneration) demSampleJob = null
            }
        }
    }

    private fun persistGnssReceptionDiagnostics() {
        if (!::prefs.isInitialized) return
        try {
            val nowNanos = SystemClock.elapsedRealtimeNanos()
            val diagnostics = engine.receptionDiagnostics(nowNanos)
            prefs.edit()
                .putString(KEY_GNSS_ENVIRONMENT, diagnostics.environment.context.name)
                .putString(KEY_GNSS_ENVIRONMENT_REASONS, diagnostics.environment.reasons.joinToString("\n"))
                .putBoolean(KEY_GNSS_BASELINE_READY, diagnostics.baselineDeviation.ready)
                .putString(
                    KEY_GNSS_BASELINE_DEVIATIONS,
                    diagnostics.baselineDeviation.deviations.joinToString("\n") { it.reason }
                )
                .putLong(KEY_GNSS_DIAGNOSTICS_AT_NANOS, nowNanos)
                .apply()
        } catch (_: RuntimeException) {
            // Diagnostics are observational and must never interrupt GNSS callbacks.
        }
    }

    private fun clearGnssReceptionDiagnostics() {
        if (!::prefs.isInitialized) return
        try {
            prefs.edit()
                .putString(KEY_GNSS_ENVIRONMENT, "UNKNOWN")
                .putString(KEY_GNSS_ENVIRONMENT_REASONS, "")
                .putBoolean(KEY_GNSS_BASELINE_READY, false)
                .putString(KEY_GNSS_BASELINE_DEVIATIONS, "")
                .putLong(KEY_GNSS_DIAGNOSTICS_AT_NANOS, 0L)
                .apply()
        } catch (_: RuntimeException) {
            // Clearing display-only state must not interrupt service shutdown.
        }
    }

    private fun publishSignalDecision(result: FilterDecision) {
        if (isAutoGpsProbeActive()) {
            DiagnosticLogStore.log(
                this, "AUTO_MODE",
                "GNSS signal assessment during GPS probe: state=${result.state}, risk=${result.riskScore}; radio output unchanged."
            )
            return
        }
        if (result.state != FilterState.NORMAL || result.source == "GNSS_SIGNAL_ONLY") {
            positionFusionEngine.reset()
        }
        persistDecision(result)
        // A signal-only GNSS warning has no safe replacement coordinate. Stop mock publication
        // immediately instead of leaving the last test-provider position looking current.
        if (result.state != FilterState.NORMAL && prefs.getBoolean(KEY_MOCK_ENABLED, false)) {
            mock?.disable()
            prefs.edit().putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false).apply()
            val status = getString(R.string.service_mock_gnss_filter_paused, getString(when (result.state) {
                FilterState.WAITING -> R.string.home_filter_waiting
                FilterState.NORMAL -> R.string.home_filter_normal
                FilterState.SUSPECT -> R.string.home_filter_suspect
                FilterState.ZONE_RISK -> R.string.home_filter_zone_risk
                FilterState.CORRECTING -> R.string.home_filter_correcting
                FilterState.NO_FALLBACK -> R.string.home_filter_no_fallback
            }))
            saveServiceStatus(status)
            DiagnosticLogStore.log(this, "MOCK", status, "WARN")
        } else {
            DiagnosticLogStore.log(
                this, "GNSS",
                "Оценка спутникового сигнала: state=${result.state}, risk=${result.riskScore}"
            )
        }
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            notification(getString(R.string.notification_risk_status, getString(when (result.state) {
                FilterState.WAITING -> R.string.home_filter_waiting
                FilterState.NORMAL -> R.string.home_filter_normal
                FilterState.SUSPECT -> R.string.home_filter_suspect
                FilterState.ZONE_RISK -> R.string.home_filter_zone_risk
                FilterState.CORRECTING -> R.string.home_filter_correcting
                FilterState.NO_FALLBACK -> R.string.home_filter_no_fallback
            }), result.riskScore))
        )
    }

    /**
     * Signal-only warnings update anomaly metadata but do not write position fields.
     */
    private fun persistDecision(result: FilterDecision) {
        if (result.source == "GNSS_SIGNAL_ONLY") {
            // This decision carries no safe position. Clear the last candidate so stale values
            // cannot remain visible or be mistaken for an active mock fix while GNSS is suspect.
            prefs.edit()
                .putString(KEY_STATE, result.state.name)
                .putInt(KEY_SCORE, result.riskScore)
                .putBoolean(KEY_IN_ZONE, result.inRiskZone)
                .putString(KEY_SOURCE, result.source)
                .putString(KEY_REASONS, result.reasons.joinToString("\n"))
                .putBoolean(KEY_HAS_OUTPUT, false)
                .putBoolean(KEY_MOCK_OUTPUT_ACTIVE, false)
                .remove(KEY_LAT)
                .remove(KEY_LON)
                .remove(KEY_ACCURACY)
                .apply()
            RiskBreakdownStore.write(prefs, result.riskBreakdown, SystemClock.elapsedRealtimeNanos())
            return
        }
        persist(result)
    }

    private fun persist(result: FilterDecision) {
        val edit = prefs.edit()
            .putString(KEY_STATE, result.state.name)
            .putInt(KEY_SCORE, result.riskScore)
            .putBoolean(KEY_IN_ZONE, result.inRiskZone)
            .putString(KEY_SOURCE, result.source)
            .putString(KEY_REASONS, result.reasons.joinToString("\n"))
            .putBoolean(KEY_HAS_OUTPUT, result.outputLocation != null)
        result.outputLocation?.let {
            edit.putString(KEY_LAT, it.latitude.toString()).putString(KEY_LON, it.longitude.toString())
                .putFloat(KEY_ACCURACY, if (it.hasAccuracy()) it.accuracy else -1f)
        } ?: run {
            edit.remove(KEY_LAT).remove(KEY_LON).remove(KEY_ACCURACY)
        }
        edit.apply()
        RiskBreakdownStore.write(prefs, result.riskBreakdown, SystemClock.elapsedRealtimeNanos())
    }

    private fun saveServiceStatus(text: String) {
        prefs.edit().putString(KEY_SERVICE_STATUS, text).apply()
    }

    private fun notification(text: String): Notification {
        val builder = Notification.Builder(this, CHANNEL)
        return builder.setContentTitle("Clear GPS").setContentText(text)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation).setOngoing(true).build()
    }

    companion object {
        const val ACTION_START = "org.cleargps.START"
        const val ACTION_RECOVER = "org.cleargps.RECOVER"
        const val ACTION_STOP = "org.cleargps.STOP"
        const val ACTION_DISABLE_MOCK = "org.cleargps.DISABLE_MOCK"
        const val ACTION_REPLAY_CAPTURE_CHANGED = "org.cleargps.REPLAY_CAPTURE_CHANGED"
        const val ACTION_INERTIAL_SETTING_CHANGED = "org.cleargps.INERTIAL_SETTING_CHANGED"
        const val KEY_INERTIAL_NAV_ENABLED = "inertial_navigation_enabled"
        const val ACTION_PUBLISH_BEACONDB_FIX = "org.cleargps.PUBLISH_BEACONDB_FIX"
        const val EXTRA_BEACONDB_LATITUDE = "beacondb_latitude"
        const val EXTRA_BEACONDB_LONGITUDE = "beacondb_longitude"
        const val EXTRA_BEACONDB_ACCURACY = "beacondb_accuracy"
        const val PREFS = "clear_gps"
        const val KEY_MONITORING = "monitoring"
        const val KEY_AUTO_RADIO_FALLBACK_ACTIVE = "auto_radio_fallback_active"
        const val KEY_MOCK_ENABLED = "mock_enabled"
        const val KEY_MOCK_OUTPUT_ACTIVE = "mock_output_active"
        const val KEY_MOCK_LAST_PUBLISHED_ELAPSED_MS = "mock_last_published_elapsed_ms"
        const val KEY_FUSED_MOCK_ACTIVE = "fused_mock_active"
        const val KEY_FUSED_MOCK_STATUS = "fused_mock_status"
        const val KEY_STATE = "state"
        const val KEY_SCORE = "risk_score"
        const val KEY_REASONS = "risk_reasons"
        const val KEY_IN_ZONE = "in_zone"
        const val KEY_SOURCE = "source"
        const val KEY_HAS_OUTPUT = "has_output"
        const val KEY_LAT = "lat"
        const val KEY_LON = "lon"
        const val KEY_ACCURACY = "accuracy"
        const val KEY_PUBLISH_LOW_ACCURACY = "publish_low_accuracy"
        const val KEY_SERVICE_STATUS = "service_status"
        const val KEY_GNSS_ENVIRONMENT = "gnss_environment"
        const val KEY_GNSS_ENVIRONMENT_REASONS = "gnss_environment_reasons"
        const val KEY_GNSS_BASELINE_READY = "gnss_baseline_ready"
        const val KEY_GNSS_BASELINE_DEVIATIONS = "gnss_baseline_deviations"
        const val KEY_GNSS_DIAGNOSTICS_AT_NANOS = "gnss_diagnostics_at_nanos"
        const val KEY_LAST_TRUSTED_GPS_LAT = "last_trusted_physical_gps_lat"
        const val KEY_LAST_TRUSTED_GPS_LON = "last_trusted_physical_gps_lon"
        const val KEY_LAST_TRUSTED_GPS_ACCURACY = "last_trusted_physical_gps_accuracy"
        const val KEY_LAST_TRUSTED_GPS_ELAPSED_NANOS = "last_trusted_physical_gps_elapsed_nanos"

        /**
         * Notify the existing foreground monitor when the user starts/stops an opt-in replay.
         * Does not restart location registration or alter the live positioning source.
         */
        fun notifyInertialNavigationChanged(context: Context) {
            val currentPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!currentPrefs.getBoolean(KEY_MONITORING, false)) return
            val intent = Intent(context, LocationMonitorService::class.java)
                .setAction(ACTION_INERTIAL_SETTING_CHANGED)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                else context.startService(intent)
            } catch (error: Exception) {
                DiagnosticLogStore.log(
                    context, "IMU",
                    "Could not apply inertial navigation setting: ${error.javaClass.simpleName}", "WARN"
                )
            }
        }

        fun notifyReplayRecordingChanged(context: Context) {
            val currentPrefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            if (!currentPrefs.getBoolean(KEY_MONITORING, false)) return
            val intent = Intent(context, LocationMonitorService::class.java)
                .setAction(ACTION_REPLAY_CAPTURE_CHANGED)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (error: Exception) {
                DiagnosticLogStore.log(
                    context, "REPLAY_RADIO",
                    "Could not update replay radio capture: ${error.javaClass.simpleName}", "WARN"
                )
            }
        }

        private const val CHANNEL = "clear_gps_monitor"
        private const val NOTIFICATION_ID = 4101
        private const val MOCK_WATCHDOG_CHECK_INTERVAL_MS = 5_000L
        private const val SERVICE_HEARTBEAT_INTERVAL_MS = 30_000L
        private const val RADIO_SCAN_INTERVAL_MS = 12_000L
        private const val RADIO_MIN_MATCHES = 2
        private const val RADIO_FALLBACK_MAX_AGE_MS = 60_000L
        // Radio-only mode is an approximate estimate; publish multi-signal fixes with
        // honest uncertainty instead of dropping everything above a strict 1 km cutoff.
        private const val RADIO_FALLBACK_MAX_ACCURACY_METERS = 50_000.0
        private const val MANUAL_FALLBACK_ACCURACY_METERS = 1_500f
        private const val MANUAL_FALLBACK_MAX_AGE_MS = 24L * 60L * 60L * 1000L
    }
}
