package org.cleargps

import android.content.Context
import androidx.compose.ui.res.stringResource
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.LocationManager
import android.net.wifi.rtt.WifiRttManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class DeviceCapabilityItem(
    val title: String,
    val status: String,
    val detail: String,
    val supported: Boolean?
)

private data class DeviceCapabilityReport(
    val androidVersion: String,
    val apiLevel: Int,
    val items: List<DeviceCapabilityItem>
)

@Composable
internal fun DeviceCapabilitiesPanel() {
    val context = LocalContext.current
    var report by remember(context) { mutableStateOf(readDeviceCapabilityReport(context)) }
    val colors = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.capability_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            "Android ${report.androidVersion} · API ${report.apiLevel}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        Text(
            stringResource(R.string.capability_local_check),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { report = readDeviceCapabilityReport(context) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(stringResource(R.string.common_refresh_report))
        }
        report.items.forEach { item ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceContainerHigh
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        item.status,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = when (item.supported) {
                            true -> colors.primary
                            false -> colors.onSurfaceVariant
                            null -> colors.secondary
                        }
                    )
                    Text(
                        item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
        Text(
            stringResource(R.string.capability_unknown_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant
        )
        OfflineDemPanel()
    }
}

private fun readDeviceCapabilityReport(context: Context): DeviceCapabilityReport {
    val packageManager = context.packageManager
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    val gnssSnapshot = runCatching {
        GnssDiagnosticsLiveStore.snapshot(nowElapsedRealtimeNanos)
    }.getOrNull()

    val hasGpsProvider = runCatching {
        locationManager?.allProviders?.contains(LocationManager.GPS_PROVIDER) == true
    }.getOrDefault(false)
    val gpsEnabled = if (hasGpsProvider) runCatching {
        locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER)
    }.getOrNull() else false

    val rawMeasurementsFresh = gnssSnapshot?.measurementsElapsedRealtimeNanos != null
    val agcSatelliteCount = gnssSnapshot?.satellites?.count { it.agcDb != null } ?: 0
    val agcBandCount = gnssSnapshot?.agcBands?.size ?: 0
    val observedBands = GnssFrequencyBandPolicy.observedBands(
        gnssSnapshot?.satellites.orEmpty().mapNotNull {
            it.reportedCarrierFrequencyHz ?: it.measurementCarrierFrequencyHz
        }
    )

    val wifiRttSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && runCatching {
        packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT)
    }.getOrDefault(false)
    val wifiRttAvailable = if (wifiRttSupported) runCatching {
        (context.getSystemService(Context.WIFI_RTT_RANGING_SERVICE) as? WifiRttManager)?.isAvailable
    }.getOrNull() else false

    fun hasSensor(type: Int): Boolean = runCatching {
        sensorManager?.getDefaultSensor(type) != null
    }.getOrDefault(false)

    val rawGnssItem = when {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.N -> DeviceCapabilityItem(
            context.getString(R.string.capability_raw_gnss),
            context.getString(R.string.capability_api_unavailable),
            context.getString(R.string.capability_raw_api_missing),
            false
        )
        rawMeasurementsFresh -> DeviceCapabilityItem(
            context.getString(R.string.capability_raw_gnss),
            context.getString(R.string.capability_measurements_recent),
            context.getString(R.string.capability_raw_fresh_detail),
            true
        )
        else -> DeviceCapabilityItem(
            context.getString(R.string.capability_raw_gnss),
            context.getString(R.string.capability_not_confirmed),
            context.getString(R.string.capability_raw_not_seen),
            null
        )
    }

    val agcItem = when {
        agcSatelliteCount > 0 || agcBandCount > 0 -> DeviceCapabilityItem(
            "AGC",
            context.getString(R.string.capability_data_available),
            context.getString(R.string.capability_agc_available_detail, agcSatelliteCount, agcBandCount),
            true
        )
        rawMeasurementsFresh -> DeviceCapabilityItem(
            "AGC",
            context.getString(R.string.capability_agc_not_reported),
            context.getString(R.string.capability_agc_missing_detail),
            null
        )
        else -> DeviceCapabilityItem(
            "AGC",
            context.getString(R.string.capability_check_again),
            context.getString(R.string.capability_agc_unknown_detail),
            null
        )
    }

    val multiFrequencyItem = when {
        GnssFrequencyBandPolicy.indicatesMultiFrequency(observedBands) -> DeviceCapabilityItem(
            context.getString(R.string.capability_multiband_title),
            context.getString(R.string.capability_bands_observed, observedBands.map { it.label }.sorted().joinToString()),
            context.getString(R.string.capability_multiband_detail),
            true
        )
        observedBands.size == 1 -> DeviceCapabilityItem(
            context.getString(R.string.capability_multiband_title),
            context.getString(R.string.capability_one_band_observed, observedBands.first().label),
            context.getString(R.string.capability_second_band_missing),
            null
        )
        else -> DeviceCapabilityItem(
            context.getString(R.string.capability_multiband_title),
            context.getString(R.string.capability_check_again),
            context.getString(R.string.capability_bands_not_reported),
            null
        )
    }

    val rttItem = when {
        !wifiRttSupported -> DeviceCapabilityItem(
            context.getString(R.string.capability_wifi_rtt),
            context.getString(R.string.capability_system_no_rtt),
            context.getString(R.string.capability_rtt_unsupported),
            false
        )
        wifiRttAvailable == true -> DeviceCapabilityItem(
            context.getString(R.string.capability_wifi_rtt),
            context.getString(R.string.capability_rtt_available),
            context.getString(R.string.capability_rtt_not_used),
            true
        )
        else -> DeviceCapabilityItem(
            context.getString(R.string.capability_wifi_rtt),
            context.getString(R.string.capability_rtt_service_unavailable),
            context.getString(R.string.capability_rtt_unavailable_detail),
            null
        )
    }

    val barometer = hasSensor(Sensor.TYPE_PRESSURE)
    val pressureSample = BarometerPressureLiveStore.snapshot(nowElapsedRealtimeNanos)
    val demSample = SrtmElevationDiagnosticsLiveStore.snapshot(nowElapsedRealtimeNanos)
    val demItem = when {
        demSample == null -> DeviceCapabilityItem(
            context.getString(R.string.capability_dem_title),
            context.getString(R.string.capability_no_fresh_sample),
            context.getString(R.string.capability_dem_no_sample_detail),
            null
        )
        demSample.elevationMeters == null || demSample.verticalDatum == null -> DeviceCapabilityItem(
            context.getString(R.string.capability_dem_title),
            context.getString(R.string.capability_elevation_missing),
            context.getString(R.string.capability_dem_missing_detail),
            null
        )
        else -> DeviceCapabilityItem(
            context.getString(R.string.capability_dem_title),
            context.getString(R.string.capability_sample_available),
            context.getString(R.string.capability_dem_value, String.format(java.util.Locale.ROOT, "%.1f", demSample.elevationMeters), (nowElapsedRealtimeNanos - demSample.sampledAtElapsedRealtimeNanos) / 1_000_000_000L),
            true
        )
    }
    val accelerometer = hasSensor(Sensor.TYPE_ACCELEROMETER)
    val gyroscope = hasSensor(Sensor.TYPE_GYROSCOPE)
    val magnetometer = hasSensor(Sensor.TYPE_MAGNETIC_FIELD)
    val linearAcceleration = hasSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    val rotationVector = hasSensor(Sensor.TYPE_ROTATION_VECTOR)
    val imuSample = ImuMotionLiveStore.snapshot(nowElapsedRealtimeNanos)
    val imuMotionItem = when {
        !linearAcceleration || !rotationVector -> DeviceCapabilityItem(
            context.getString(R.string.capability_imu_horizontal),
            context.getString(R.string.capability_imu_sensors_missing),
            context.getString(R.string.capability_imu_sensors_missing_detail),
            false
        )
        imuSample == null -> DeviceCapabilityItem(
            context.getString(R.string.capability_imu_horizontal),
            context.getString(R.string.capability_no_fresh_measurements),
            context.getString(R.string.capability_imu_no_fresh_detail),
            null
        )
        else -> DeviceCapabilityItem(
            context.getString(R.string.capability_imu_horizontal),
            context.getString(R.string.capability_imu_sample_received),
            context.getString(R.string.capability_imu_sample_detail, String.format(java.util.Locale.ROOT, "%.2f", imuSample.eastMetersPerSecondSquared), String.format(java.util.Locale.ROOT, "%.2f", imuSample.northMetersPerSecondSquared), (nowElapsedRealtimeNanos - imuSample.elapsedRealtimeNanos) / 1_000_000L),
            true
        )
    }

    return DeviceCapabilityReport(
        androidVersion = Build.VERSION.RELEASE ?: context.getString(R.string.common_unknown),
        apiLevel = Build.VERSION.SDK_INT,
        items = listOf(
            DeviceCapabilityItem(
                context.getString(R.string.capability_gps_provider),
                when (gpsEnabled) {
                    true -> context.getString(R.string.capability_available_enabled)
                    false -> if (hasGpsProvider) context.getString(R.string.capability_present_disabled) else context.getString(R.string.capability_not_detected)
                    null -> context.getString(R.string.capability_state_unknown)
                },
                context.getString(R.string.capability_gps_provider_detail),
                gpsEnabled
            ),
            rawGnssItem,
            agcItem,
            multiFrequencyItem,
            DeviceCapabilityItem(
                context.getString(R.string.capability_barometer),
                when {
                    !barometer -> context.getString(R.string.capability_sensor_not_detected)
                    pressureSample != null -> context.getString(R.string.capability_sensor_fresh)
                    else -> context.getString(R.string.capability_sensor_no_fresh)
                },
                when {
                    !barometer -> context.getString(R.string.capability_barometer_unavailable)
                    pressureSample != null -> context.getString(R.string.capability_pressure_value, String.format(java.util.Locale.ROOT, "%.2f", pressureSample.pressurePascals / 100.0), (nowElapsedRealtimeNanos - pressureSample.elapsedRealtimeNanos) / 1_000_000_000L)
                    else -> context.getString(R.string.capability_pressure_not_fresh)
                },
                when {
                    !barometer -> false
                    pressureSample != null -> true
                    else -> null
                }
            ),
            demItem,
            imuMotionItem,
            rttItem,
            DeviceCapabilityItem(
                context.getString(R.string.capability_accelerometer),
                if (accelerometer) context.getString(R.string.capability_sensor_present) else context.getString(R.string.capability_sensor_not_detected),
                if (accelerometer) context.getString(R.string.capability_imu_fusion_not_used)
                else context.getString(R.string.capability_accel_unavailable),
                accelerometer
            ),
            DeviceCapabilityItem(
                context.getString(R.string.capability_gyroscope),
                if (gyroscope) context.getString(R.string.capability_sensor_present) else context.getString(R.string.capability_sensor_not_detected),
                if (gyroscope) context.getString(R.string.capability_imu_fusion_not_used)
                else context.getString(R.string.capability_gyro_unavailable),
                gyroscope
            ),
            DeviceCapabilityItem(
                context.getString(R.string.capability_magnetometer),
                if (magnetometer) context.getString(R.string.capability_sensor_present) else context.getString(R.string.capability_sensor_not_detected),
                if (magnetometer) context.getString(R.string.capability_magnetometer_not_fused)
                else context.getString(R.string.capability_magnetic_heading_unavailable),
                magnetometer
            )
        )
    )
}
