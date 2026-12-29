package org.cleargps

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AppStatusScreen(
    pointCount: Int,
    observationCount: Int,
    cellSiteCount: Int,
    cellSectorCount: Int,
    openCellIdRecordCount: Int,
    lastScanAt: Long,
    wifiCount: Int,
    cellCount: Int,
    bleCount: Int,
    recordedCount: Int,
    scanMessage: String,
    positionModeTitle: String,
    monitorEnabled: Boolean,
    mockOutputActive: Boolean,
    obd2Connected: Boolean,
    useWifi: Boolean,
    useCells: Boolean,
    useBle: Boolean,
    beaconDbConsentEnabled: Boolean,
    beaconDbSourceEnabled: Boolean,
    openCellIdEnabled: Boolean,
    openCellIdKeyConfigured: Boolean,
    openCellIdAutoEnabled: Boolean,
    openStreetMapEnabled: Boolean,
    passiveCaptureEnabled: Boolean,
    mapSourceTitle: String,
    cellMemoryModeTitle: String
) {
    var refreshRevision by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val fineLocationGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val systemLocationEnabled = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) locationManager?.isLocationEnabled == true
        else locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
    }.getOrDefault(false)
    val wifiEnabled = runCatching {
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled == true
    }.getOrDefault(false)
    val bluetoothEnabled = runCatching { BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }
        .getOrDefault(false)
    val internetAvailable = NetworkAccessPolicy.hasValidatedInternet(context)
    val safeMode = CrashLoopGuard.isSafeModeActive(context)
    val backgroundDecision = PowerPolicy.optionalBackgroundDecision(context)
    val beaconPrefs = context.getSharedPreferences("external_radio_database_auto_refresh", Context.MODE_PRIVATE)
    val lastBeaconFallbackAt = beaconPrefs.getLong("beacondb_fallback_last_response_at", 0L)
    val lastBeaconFallbackSuccess = beaconPrefs.getBoolean("beacondb_fallback_last_success", false)
    val lastBeaconFallbackMessage = beaconPrefs.getString("beacondb_fallback_last_message", null).orEmpty()
    val colors = MaterialTheme.colorScheme
    val lastScanText = if (lastScanAt > 0L) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(lastScanAt))
    } else stringResource(R.string.status_not_run_yet)

    Column(verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { refreshRevision += 1 }) { Text(stringResource(R.string.status_refresh) + if (refreshRevision > 0) " · $refreshRevision" else "") }
        }
        StatusGroup(title = stringResource(R.string.status_group_readiness)) {
            StatusLine(
                stringResource(R.string.status_position_mode), positionModeTitle,
                stringResource(R.string.status_position_mode_detail),
                StatusKind.INFO
            )
            StatusLine(
                stringResource(R.string.status_android_fine_location),
                if (fineLocationGranted) stringResource(R.string.status_allowed) else stringResource(R.string.status_permission_missing),
                if (fineLocationGranted) stringResource(R.string.status_radio_permission_detail) else
                    stringResource(R.string.status_radio_permission_missing_detail),
                if (fineLocationGranted) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                stringResource(R.string.status_system_location),
                if (systemLocationEnabled) stringResource(R.string.status_enabled) else stringResource(R.string.status_disabled),
                stringResource(R.string.status_system_location_detail),
                if (systemLocationEnabled) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                stringResource(R.string.status_internet),
                if (internetAvailable) stringResource(R.string.status_available) else stringResource(R.string.status_no_validated_connection),
                stringResource(R.string.status_internet_detail),
                if (internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                stringResource(R.string.status_safe_mode),
                if (safeMode) stringResource(R.string.status_active) else stringResource(R.string.status_inactive),
                if (safeMode) stringResource(R.string.status_safe_mode_active_detail)
                else stringResource(R.string.status_safe_mode_inactive_detail),
                if (safeMode) StatusKind.ERROR else StatusKind.OK
            )
            val backgroundText = if (backgroundDecision.allowed) stringResource(R.string.status_background_allowed) else {
                when (backgroundDecision.blockReason) {
                    PowerBlockReason.SYSTEM_POWER_SAVE -> stringResource(R.string.status_pause_power_save)
                    PowerBlockReason.LOW_BATTERY -> stringResource(R.string.status_pause_low_battery)
                    PowerBlockReason.SCREEN_OFF -> stringResource(R.string.status_pause_screen_off)
                    null -> stringResource(R.string.status_pause_power_policy)
                }
            }
            StatusLine(
                stringResource(R.string.status_optional_background), backgroundText,
                stringResource(R.string.status_background_detail),
                if (backgroundDecision.allowed) StatusKind.OK else StatusKind.WARNING
            )
        }

        StatusGroup(title = stringResource(R.string.status_group_local_db)) {
            StatusLine(
                stringResource(R.string.status_radio_points), pointCount.toString(),
                if (pointCount == 0) stringResource(R.string.status_empty_radio_catalog)
                else stringResource(R.string.status_saved_radio_points),
                if (pointCount > 0) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(stringResource(R.string.status_observations), observationCount.toString(), stringResource(R.string.status_observations_detail), StatusKind.INFO)
            StatusLine(
                stringResource(R.string.status_cell_site_centers), cellSiteCount.toString(),
                stringResource(R.string.status_cell_site_centers_detail),
                if (cellSiteCount > 0) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(stringResource(R.string.status_sectors), cellSectorCount.toString(), stringResource(R.string.status_sectors_detail), StatusKind.INFO)
            StatusLine(stringResource(R.string.status_opencellid_catalog), openCellIdRecordCount.toString(), stringResource(R.string.status_opencellid_catalog_detail), StatusKind.INFO)
        }

        StatusGroup(title = stringResource(R.string.status_group_radio_scan)) {
            StatusLine("Wi-Fi", radioCountLabel(context, useWifi, wifiEnabled, wifiCount), stringResource(R.string.status_wifi_scan_detail), radioAvailabilityKind(useWifi, wifiEnabled))
            StatusLine("Сотовая сеть", radioCountLabel(context, useCells, true, cellCount), stringResource(R.string.status_cell_scan_detail), radioAvailabilityKind(useCells, true))
            StatusLine("Bluetooth LE", radioCountLabel(context, useBle, bluetoothEnabled, bleCount), stringResource(R.string.status_ble_scan_detail), radioAvailabilityKind(useBle, bluetoothEnabled))
            StatusLine(stringResource(R.string.status_last_scan), lastScanText, stringResource(R.string.status_recorded_rows, recordedCount), StatusKind.INFO)
            Text(scanMessage, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }

        StatusGroup(title = stringResource(R.string.status_group_external_sources)) {
            val beaconState = when {
                safeMode -> stringResource(R.string.status_unavailable_safe_mode)
                !beaconDbConsentEnabled -> stringResource(R.string.status_unavailable_network_consent)
                !beaconDbSourceEnabled -> stringResource(R.string.status_unavailable_source_disabled)
                !internetAvailable -> stringResource(R.string.status_unavailable_no_internet)
                else -> stringResource(R.string.status_beacondb_ready)
            }
            StatusLine(
                "BeaconDB", beaconState,
                stringResource(R.string.status_beacondb_detail),
                if (beaconDbConsentEnabled && beaconDbSourceEnabled && internetAvailable && !safeMode) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                stringResource(R.string.status_last_beacondb_response),
                when {
                    lastBeaconFallbackAt <= 0L -> stringResource(R.string.status_not_requested_yet)
                    lastBeaconFallbackSuccess -> stringResource(R.string.status_success)
                    else -> stringResource(R.string.status_no_estimate)
                },
                if (lastBeaconFallbackAt <= 0L) stringResource(R.string.status_auto_fallback_not_run)
                else DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(lastBeaconFallbackAt)) +
                    (lastBeaconFallbackMessage.takeIf { it.isNotBlank() }?.let { context.getString(R.string.status_message_suffix, it) } ?: ""),
                if (lastBeaconFallbackSuccess) StatusKind.OK else if (lastBeaconFallbackAt > 0L) StatusKind.WARNING else StatusKind.INFO
            )
            val openCellState = when {
                !openCellIdEnabled -> stringResource(R.string.status_open_cell_disabled)
                !openCellIdKeyConfigured -> stringResource(R.string.status_api_key_missing)
                !internetAvailable -> stringResource(R.string.status_unavailable_no_internet)
                else -> stringResource(R.string.status_permitted)
            }
            StatusLine(
                "OpenCellID", openCellState,
                if (openCellIdAutoEnabled) stringResource(R.string.status_opencellid_auto_detail)
                else stringResource(R.string.status_opencellid_auto_off_detail),
                if (openCellIdEnabled && openCellIdKeyConfigured && internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "OpenStreetMap / Overpass",
                if (openStreetMapEnabled && internetAvailable) stringResource(R.string.status_permitted) else if (openStreetMapEnabled) stringResource(R.string.status_no_internet) else "Выключен",
                stringResource(R.string.status_osm_detail),
                if (openStreetMapEnabled && internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                stringResource(R.string.status_passive_capture),
                if (passiveCaptureEnabled) stringResource(R.string.status_enabled) else stringResource(R.string.status_disabled),
                stringResource(R.string.status_capture_enabled_detail),
                if (passiveCaptureEnabled) StatusKind.OK else StatusKind.INFO
            )
        }

        StatusGroup(title = stringResource(R.string.status_group_app_operation)) {
            StatusLine(stringResource(R.string.status_monitoring), if (monitorEnabled) stringResource(R.string.status_running) else stringResource(R.string.status_stopped), stringResource(R.string.status_monitoring_detail), if (monitorEnabled) StatusKind.OK else StatusKind.INFO)
            StatusLine("Mock Location", if (mockOutputActive) stringResource(R.string.status_mock_published) else stringResource(R.string.status_mock_not_published), stringResource(R.string.status_mock_detail), if (mockOutputActive) StatusKind.OK else StatusKind.INFO)
            StatusLine("OBD-II", if (obd2Connected) stringResource(R.string.status_obd_connected) else stringResource(R.string.status_obd_not_connected), stringResource(R.string.status_obd_detail), if (obd2Connected) StatusKind.OK else StatusKind.INFO)
            StatusLine(stringResource(R.string.status_map_basemap), mapSourceTitle, if (mapSourceTitle.contains(stringResource(R.string.map_source_offline), true)) stringResource(R.string.status_offline_canvas_detail) else if (internetAvailable) stringResource(R.string.status_online_tiles_available) else stringResource(R.string.status_online_tiles_unavailable), if (mapSourceTitle.contains("Офлайн", true) || internetAvailable) StatusKind.OK else StatusKind.WARNING)
            StatusLine(stringResource(R.string.status_cell_memory), cellMemoryModeTitle, stringResource(R.string.status_cell_memory_detail), StatusKind.INFO)
        }

        StatusGroup(title = stringResource(R.string.status_group_how_it_works)) {
            Text(
                "1. Считывает доступные Wi-Fi, сотовые и BLE-идентификаторы с уровнями сигнала.\n" +
                    "2. Сначала ищет совпадения и координаты в локальной SQLite, рассчитывает центры площадок и объединяет независимые оценки.\n" +
                    "3. Если локальные источники не смогли построить позицию, а BeaconDB разрешён, отправляет допустимые радиоидентификаторы в BeaconDB и использует полученную оценку как резервную.\n" +
                    "4. Результат проходит проверку качества и ограничений зон, после чего может использоваться для радио-позиционирования и, если включено, публикации Mock Location.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(
                stringResource(R.string.status_beacondb_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private enum class StatusKind { OK, WARNING, ERROR, INFO }

@Composable
private fun StatusGroup(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun StatusLine(
    title: String,
    value: String,
    detail: String,
    kind: StatusKind
) {
    val colors = MaterialTheme.colorScheme
    val indicator = when (kind) {
        StatusKind.OK -> colors.primary
        StatusKind.WARNING -> colors.tertiary
        StatusKind.ERROR -> colors.error
        StatusKind.INFO -> colors.outline
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.padding(top = 6.dp).size(8.dp)
                .background(indicator, CircleShape)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(value, style = MaterialTheme.typography.labelLarge, color = indicator)
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

private fun radioCountLabel(context: Context, enabled: Boolean, hardwareEnabled: Boolean, count: Int): String = when {
    !enabled -> context.getString(R.string.status_radio_disabled_settings)
    !hardwareEnabled -> context.getString(R.string.status_radio_disabled_system)
    else -> context.getString(R.string.status_radio_found_count, count)
}

private fun radioAvailabilityKind(enabled: Boolean, hardwareEnabled: Boolean): StatusKind = when {
    !enabled || !hardwareEnabled -> StatusKind.WARNING
    else -> StatusKind.OK
}
