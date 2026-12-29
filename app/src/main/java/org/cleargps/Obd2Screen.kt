package org.cleargps

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import android.os.SystemClock
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale

@Composable
internal fun Obd2Screen(
    adapters: List<Obd2Adapter>,
    selectedAddress: String,
    connected: Boolean,
    connecting: Boolean,
    scanningBle: Boolean,
    telemetry: Obd2Telemetry,
    calibration: Obd2SpeedCalibrationSnapshot,
    gearLearning: Obd2GearLearningSnapshot,
    driveMetrics: Obd2DriveMetricsSnapshot,
    status: String,
    statusIsError: Boolean,
    autoReconnectEnabled: Boolean,
    onAutoReconnectEnabledChange: (Boolean) -> Unit,
    externalBroadcastEnabled: Boolean,
    onExternalBroadcastEnabledChange: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onScanBle: () -> Unit,
    onAddWifi: (String, String) -> Unit,
    onSelect: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenBluetoothSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var wifiHost by remember { mutableStateOf("192.168.0.10") }
    var wifiPort by remember { mutableStateOf(Obd2AdapterSelection.DEFAULT_WIFI_PORT.toString()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = ClearGpsUiTokens.ScreenHorizontalPadding, vertical = ClearGpsUiTokens.ScreenVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.obd_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.obd_transport_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            AssistChip(
                onClick = { },
                enabled = false,
                label = { Text(when { connected -> stringResource(R.string.obd_status_connected); connecting -> stringResource(R.string.obd_status_connecting); else -> stringResource(R.string.obd_status_disconnected) }) },
                leadingIcon = { Icon(Icons.Outlined.DirectionsCar, null, modifier = Modifier.size(17.dp)) }
            )
        }

        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(ClearGpsUiTokens.CardCornerRadius), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(ClearGpsUiTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.RowSpacing)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Bluetooth, null, tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.obd_adapters_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    stringResource(R.string.obd_adapter_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.obd_auto_connect), fontWeight = FontWeight.Medium)
                        Text(
                            stringResource(R.string.obd_auto_connect_help),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoReconnectEnabled,
                        onCheckedChange = onAutoReconnectEnabledChange
                    )
                }
                if (adapters.isEmpty()) {
                    Text(
                        stringResource(R.string.obd_empty_adapters),
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    adapters.forEach { adapter ->
                        val selected = selectedAddress.equals(adapter.selectionKey, ignoreCase = true)
                        Surface(
                            Modifier.fillMaxWidth().clickable(enabled = !connected && !connecting) {
                                onSelect(adapter.selectionKey)
                            },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) colors.secondaryContainer else colors.surfaceContainer
                        ) {
                            Row(
                                Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        adapter.name,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(adapter.transportType.displayName + " · " + adapter.address, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                }
                                RadioButton(
                                    selected = selected,
                                    enabled = !connected && !connecting,
                                    onClick = { onSelect(adapter.selectionKey) }
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = onScanBle,
                    enabled = !connected && !connecting && !scanningBle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    shape = RoundedCornerShape(ClearGpsUiTokens.ControlCornerRadius)
                ) {
                    Icon(Icons.Outlined.Bluetooth, null)
                    Spacer(Modifier.width(7.dp))
                    Text(if (scanningBle) stringResource(R.string.obd_ble_searching) else stringResource(R.string.obd_ble_find))
                }
                if (scanningBle) LinearProgressIndicator(Modifier.fillMaxWidth())

                Text(stringResource(R.string.obd_wifi_manual_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.obd_wifi_manual_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                OutlinedTextField(
                    value = wifiHost,
                    onValueChange = { wifiHost = it.trim().take(15) },
                    label = { Text(stringResource(R.string.obd_local_ipv4)) },
                    placeholder = { Text("192.168.0.10") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = wifiPort,
                    onValueChange = { wifiPort = it.filter(Char::isDigit).take(5) },
                    label = { Text(stringResource(R.string.obd_tcp_port)) },
                    placeholder = { Text("35000") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onAddWifi(wifiHost.trim(), wifiPort.trim()) },
                    enabled = !connected && !connecting && !scanningBle,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(stringResource(R.string.obd_add_wifi)) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onRefresh,
                        enabled = !connecting,
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.common_refresh))
                    }
                    OutlinedButton(
                        onClick = onOpenBluetoothSettings,
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Bluetooth, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Bluetooth")
                    }
                }
                if (connecting) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (connected || connecting) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text(if (connecting) stringResource(R.string.obd_cancel_connection) else stringResource(R.string.obd_disconnect_adapter)) }
                } else {
                    FilledTonalButton(
                        onClick = onConnect,
                        enabled = selectedAddress.isNotBlank() && !connecting && adapters.any {
                            it.selectionKey.equals(selectedAddress, ignoreCase = true)
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Bluetooth, null)
                        Spacer(Modifier.width(7.dp))
                        Text(if (connecting) stringResource(R.string.obd_connecting_action) else stringResource(R.string.obd_connect_read))
                    }
                }
            }
        }

        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(ClearGpsUiTokens.CardCornerRadius), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(ClearGpsUiTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.RowSpacing)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.DirectionsCar, null, tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.obd_vehicle_data), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
                if (statusIsError) {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = colors.errorContainer
                    ) {
                        Row(
                            Modifier.padding(11.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.Shield, null, tint = colors.onErrorContainer)
                            Spacer(Modifier.width(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    stringResource(R.string.obd_speed_unavailable),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onErrorContainer
                                )
                                Text(
                                    status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onErrorContainer
                                )
                            }
                        }
                    }
                } else {
                    Text(status, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        stringResource(R.string.obd_vin_memory),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        telemetry.vehicleVin ?: when (telemetry.vinIssue) {
                            Obd2VinIssue.INFO_TYPE_UNSUPPORTED -> stringResource(R.string.obd_vin_unsupported)
                            Obd2VinIssue.NO_VALID_RESPONSE -> stringResource(R.string.obd_vin_invalid)
                            null -> if (connected) stringResource(R.string.obd_vin_checking) else "—"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (telemetry.vehicleVin != null) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_speed),
                        value = telemetry.vehicleSpeedKmh?.toString() ?: "—",
                        unit = stringResource(R.string.unit_speed_kmh),
                        modifier = Modifier.weight(1f)
                    )
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_rpm),
                        value = telemetry.engineRpm?.toString() ?: "—",
                        unit = stringResource(R.string.unit_rpm),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_load),
                        value = telemetry.engineLoadPercent?.toString() ?: "—",
                        unit = "%",
                        modifier = Modifier.weight(1f)
                    )
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_throttle),
                        value = telemetry.throttlePercent?.toString() ?: "—",
                        unit = "%",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_map),
                        value = telemetry.manifoldPressureKpa?.toString() ?: "—",
                        unit = stringResource(R.string.unit_kpa),
                        modifier = Modifier.weight(1f)
                    )
                    VehicleMetric(
                        title = stringResource(R.string.obd_pid_temperature),
                        value = telemetry.coolantTemperatureCelsius?.toString() ?: "—",
                        unit = "°C",
                        modifier = Modifier.weight(1f)
                    )
                }
                VehicleMetric(
                    title = stringResource(R.string.obd_pid_barometric),
                    value = telemetry.barometricPressureKpa?.toString() ?: "—",
                    unit = stringResource(R.string.unit_kpa),
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceContainer
                ) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.obd_drive_session), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            VehicleMetric(
                                title = stringResource(R.string.obd_estimated_distance),
                                value = String.format(Locale.ROOT, "%.2f", driveMetrics.sessionDistanceMeters / 1_000.0),
                                unit = stringResource(R.string.unit_km),
                                modifier = Modifier.weight(1f)
                            )
                            VehicleMetric(
                                title = stringResource(R.string.obd_acceleration),
                                value = driveMetrics.longitudinalAccelerationMps2?.let { String.format(Locale.ROOT, "%+.1f", it) } ?: "—",
                                unit = stringResource(R.string.unit_mps2),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            stringResource(R.string.obd_accepted_speed_samples, driveMetrics.acceptedSpeedSamples),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            stringResource(R.string.obd_distance_estimate_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceContainer
                ) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.obd_gnss_compare_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            when (calibration.status) {
                                Obd2CalibrationStatus.WAITING_FOR_DATA -> stringResource(R.string.obd_cal_wait_data)
                                Obd2CalibrationStatus.WAITING_FOR_TRUSTED_GNSS -> stringResource(R.string.obd_cal_wait_trusted)
                                Obd2CalibrationStatus.WAITING_FOR_PHYSICAL_GNSS -> stringResource(R.string.obd_cal_wait_physical_gnss)
                                Obd2CalibrationStatus.LOW_GNSS_QUALITY -> stringResource(R.string.obd_cal_low_quality)
                                Obd2CalibrationStatus.TIME_MISMATCH -> stringResource(R.string.obd_cal_time_mismatch)
                                Obd2CalibrationStatus.OBD_QUERY_TOO_SLOW -> stringResource(R.string.obd_cal_query_slow)
                                Obd2CalibrationStatus.WAITING_FOR_MOVEMENT -> stringResource(R.string.obd_cal_wait_movement)
                                Obd2CalibrationStatus.COLLECTING -> stringResource(R.string.obd_cal_collecting)
                                Obd2CalibrationStatus.SPEEDS_DIVERGE -> stringResource(R.string.obd_cal_speeds_diverge)
                                Obd2CalibrationStatus.CALIBRATED -> stringResource(R.string.obd_calibrated)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            stringResource(R.string.obd_calibration_pairs, calibration.acceptedPairs, Obd2SpeedCalibration.MAX_SAMPLE_WINDOW, Obd2SpeedCalibration.MIN_CALIBRATION_SAMPLES),
                            style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
                        )
                        calibration.differenceKmh?.let { difference ->
                            Text(stringResource(R.string.obd_gnss_obd_delta, difference), style = MaterialTheme.typography.labelMedium)
                        }
                        calibration.candidateScale?.takeIf { calibration.activeCorrectionScale == null }?.let { scale ->
                            Text(
                                stringResource(R.string.obd_preliminary_scale, scale),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        calibration.activeCorrectionScale?.let { scale ->
                            Text(
                                stringResource(R.string.obd_distance_scale, scale),
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = colors.primary
                            )
                        }
                    }
                }
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceContainer
                ) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.obd_gear_learning_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            when (gearLearning.status) {
                                Obd2GearLearningStatus.WAITING_FOR_DATA -> stringResource(R.string.obd_gear_wait_data)
                                Obd2GearLearningStatus.WAITING_FOR_TRUSTED_SPEED_PAIR -> stringResource(R.string.obd_gear_wait_trusted)
                                Obd2GearLearningStatus.TIME_MISMATCH -> stringResource(R.string.obd_gear_time_mismatch)
                                Obd2GearLearningStatus.WAITING_FOR_STEADY_DRIVING -> stringResource(R.string.obd_gear_wait_steady)
                                Obd2GearLearningStatus.LEARNING -> stringResource(R.string.obd_gear_learning)
                                Obd2GearLearningStatus.RATIOS_LEARNED -> stringResource(R.string.obd_gear_learned)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        gearLearning.currentRatioRpmPerKmh?.let { ratio ->
                            Text(
                                stringResource(R.string.obd_current_rpm_ratio, ratio),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (gearLearning.bands.isEmpty()) {
                            Text(
                                stringResource(R.string.obd_no_gear_bands, Obd2GearRatioLearner.MIN_BAND_SAMPLES),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            gearLearning.bands.forEachIndexed { index, band ->
                                Text(
                                    stringResource(R.string.obd_gear_band, index + 1, band.medianRpmPerKmh, band.samples),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Text(
                            stringResource(R.string.obd_gear_memory_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                val unavailablePids = telemetry.pidIssues.filterValues {
                    it == Obd2PidIssue.NO_VALID_RESPONSE
                }.keys
                val suppressedZeroPids = telemetry.pidIssues.filterValues {
                    it == Obd2PidIssue.TRANSIENT_ZERO_SUPPRESSED
                }.keys
                val unsupportedPids = telemetry.pidIssues.filterValues {
                    it == Obd2PidIssue.PID_UNSUPPORTED
                }.keys
                val disabledPids = telemetry.pidIssues.filterValues {
                    it == Obd2PidIssue.PID_DISABLED_FOR_SESSION
                }.keys
                if (unsupportedPids.isNotEmpty()) {
                    Text(
                        stringResource(R.string.obd_pid_unsupported_list, unsupportedPids.sorted().joinToString { Obd2Protocol.pidLabel(it) }),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (unavailablePids.isNotEmpty()) {
                    Text(
                        stringResource(R.string.obd_pid_invalid_list, unavailablePids.sorted().joinToString { Obd2Protocol.pidLabel(it) }),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error
                    )
                }
                if (disabledPids.isNotEmpty()) {
                    Text(
                        stringResource(R.string.obd_pid_disabled_list, disabledPids.sorted().joinToString { Obd2Protocol.pidLabel(it) }),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error
                    )
                }
                if (suppressedZeroPids.isNotEmpty()) {
                    Text(
                        stringResource(R.string.obd_pid_zero_suppressed, suppressedZeroPids.sorted().joinToString { Obd2Protocol.pidLabel(it) }),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.tertiary
                    )
                }
                if (telemetry.updatedAt > 0L) {
                    Text(
                        stringResource(R.string.obd_last_attempt, java.text.DateFormat.getTimeInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(telemetry.updatedAt)),
                            if (telemetry.vehicleSpeedKmh != null) stringResource(R.string.obd_speed_received) else stringResource(R.string.obd_speed_not_received)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(13.dp),
                    color = colors.surfaceContainer
                ) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(stringResource(R.string.obd_pid_trace_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.obd_pid_age_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        Obd2PidDiagnostics.rows(
                            telemetry = telemetry,
                            nowEpochMillis = System.currentTimeMillis(),
                            nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                        ).forEachIndexed { index, row ->
                            if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                            val issueText = when (row.issue) {
                                Obd2PidIssue.PID_UNSUPPORTED -> stringResource(R.string.obd_issue_unsupported)
                                Obd2PidIssue.NO_VALID_RESPONSE -> stringResource(R.string.obd_issue_no_response)
                                Obd2PidIssue.PID_DISABLED_FOR_SESSION -> stringResource(R.string.obd_issue_disabled)
                                Obd2PidIssue.TRANSIENT_ZERO_SUPPRESSED -> stringResource(R.string.obd_issue_zero_pending)
                                null -> if (row.value != null) stringResource(R.string.obd_value_received) else stringResource(R.string.obd_no_data)
                            }
                            val ageText = row.ageMillis?.let { age ->
                                if (age < 1_000L) stringResource(R.string.obd_age_milliseconds, age.toInt())
                                else stringResource(R.string.obd_age_seconds, age / 1_000.0)
                            } ?: "—"
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "PID ${row.pid.toString(16).uppercase(Locale.ROOT).padStart(2, '0')} · ${row.label}",
                                        modifier = Modifier.weight(1f),
                                        fontWeight = FontWeight.Medium,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(row.value ?: "—", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    stringResource(R.string.obd_pid_state_age, issueText, ageText),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.issue == Obd2PidIssue.NO_VALID_RESPONSE ||
                                        row.issue == Obd2PidIssue.PID_DISABLED_FOR_SESSION
                                    ) colors.error else colors.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.obd_consumer_label, row.consumers.joinToString("; ")),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    row.ageBasis,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(ClearGpsUiTokens.CardCornerRadius),
            color = if (externalBroadcastEnabled) colors.primaryContainer else colors.surfaceContainer
        ) {
            Row(
                Modifier.fillMaxWidth().padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        stringResource(R.string.obd_external_broadcast_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (externalBroadcastEnabled) colors.onPrimaryContainer else colors.onSurface
                    )
                    Text(
                        if (externalBroadcastEnabled) {
                            stringResource(R.string.obd_broadcast_enabled)
                        } else {
                            stringResource(R.string.obd_broadcast_disabled)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (externalBroadcastEnabled) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.obd_broadcast_format, Obd2ExternalTelemetryBroadcast.ACTION_TELEMETRY),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (externalBroadcastEnabled) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
                Switch(
                    checked = externalBroadcastEnabled,
                    onCheckedChange = onExternalBroadcastEnabledChange
                )
            }
        }

        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(ClearGpsUiTokens.CardCornerRadius), color = colors.surfaceContainer) {
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, null, tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.obd_read_only_guarantees), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    stringResource(R.string.obd_read_only_protocol_detail),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    stringResource(R.string.obd_read_only_behavior_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.obd_supported_adapters_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VehicleMetric(title: String, value: String, unit: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier, shape = RoundedCornerShape(13.dp), color = colors.surfaceContainer) {
        Column(Modifier.padding(horizontal = 7.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(unit, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}