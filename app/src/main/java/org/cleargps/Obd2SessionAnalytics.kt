package org.cleargps

import android.content.SharedPreferences

/**
 * Owns in-memory analytics for one OBD-II connection session.
 * Keeps calibration, gear learning and drive metrics out of the root Compose function.
 */
internal class Obd2SessionAnalytics {
    private val speedCalibration = Obd2SpeedCalibration()
    private val gearRatioLearner = Obd2GearRatioLearner()
    private val driveMetricsTracker = Obd2DriveMetricsTracker()

    data class TrustedTelemetryResult(
        val calibration: Obd2SpeedCalibrationSnapshot,
        val gearLearning: Obd2GearLearningSnapshot
    )

    fun resetCalibrationAndGearLearning() {
        speedCalibration.reset()
        gearRatioLearner.reset()
    }

    fun resetDriveMetrics() = driveMetricsTracker.reset()

    fun observeDriveMetrics(
        speedKmh: Int?,
        speedSampleElapsedRealtimeNanos: Long?,
        nowElapsedRealtimeNanos: Long
    ): Obd2DriveMetricsSnapshot = driveMetricsTracker.observe(
        speedKmh = speedKmh,
        speedSampleElapsedRealtimeNanos = speedSampleElapsedRealtimeNanos,
        nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
    )

    fun observeTrustedTelemetry(
        gnssSpeedKmh: Double?,
        gnssAccuracyMeters: Double?,
        gnssSpeedAccuracyMetersPerSecond: Double?,
        gnssElapsedRealtimeNanos: Long,
        gnssProvider: String?,
        gnssIsMock: Boolean,
        gnssTrustedNormal: Boolean,
        telemetry: Obd2Telemetry,
        nowElapsedRealtimeNanos: Long
    ): TrustedTelemetryResult {
        val calibration = speedCalibration.observe(
            gnssSpeedKmh = gnssSpeedKmh,
            gnssAccuracyMeters = gnssAccuracyMeters,
            gnssSpeedAccuracyMetersPerSecond = gnssSpeedAccuracyMetersPerSecond,
            gnssElapsedRealtimeNanos = gnssElapsedRealtimeNanos,
            gnssProvider = gnssProvider,
            gnssIsMock = gnssIsMock,
            gnssTrustedNormal = gnssTrustedNormal,
            obdSpeedKmh = telemetry.vehicleSpeedKmh,
            obdSampleElapsedRealtimeNanos = telemetry.speedSampleElapsedRealtimeNanos,
            obdQueryDurationMillis = telemetry.speedQueryDurationMillis,
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
        )
        val gearLearning = gearRatioLearner.observe(
            engineRpm = telemetry.engineRpm,
            vehicleSpeedKmh = telemetry.vehicleSpeedKmh,
            engineLoadPercent = telemetry.engineLoadPercent,
            throttlePercent = telemetry.throttlePercent,
            engineRpmSampleElapsedRealtimeNanos = telemetry.engineRpmSampleElapsedRealtimeNanos,
            engineRpmQueryDurationMillis = telemetry.engineRpmQueryDurationMillis,
            speedSampleElapsedRealtimeNanos = telemetry.speedSampleElapsedRealtimeNanos,
            speedQueryDurationMillis = telemetry.speedQueryDurationMillis,
            trustedSpeedPair = calibration.differenceKmh != null &&
                calibration.status in setOf(
                    Obd2CalibrationStatus.COLLECTING,
                    Obd2CalibrationStatus.CALIBRATED
                ),
            nowElapsedRealtimeNanos = nowElapsedRealtimeNanos
        )
        return TrustedTelemetryResult(calibration, gearLearning)
    }

    fun persistActiveSpeedCorrection(prefs: SharedPreferences) {
        speedCalibration.currentActiveCorrectionScale()?.let { scale ->
            Obd2SharedState.setSpeedCorrectionScale(prefs, scale)
        }
    }
}
