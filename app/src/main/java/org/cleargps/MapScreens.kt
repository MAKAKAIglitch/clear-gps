package org.cleargps

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ImportExport
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import org.cleargps.core.FilterState
import org.cleargps.core.RiskFeedbackCodec
import org.cleargps.core.RiskFeedbackLabel
import org.cleargps.core.RiskFeedbackRecord
import org.cleargps.core.SavedRiskZone
import org.cleargps.core.ZonePoint
import org.cleargps.core.ZoneGeometry
import org.cleargps.core.ZoneStore
import org.cleargps.core.SpoofZoneEditorPolicy
import org.maplibre.android.maps.MapView
import java.io.BufferedInputStream
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt


@Composable

internal fun gpsFixStatusLabel(status: String): String = when {
    status.contains("Точное местоположение", ignoreCase = true) ||
        status.contains("precise location", ignoreCase = true) -> stringResource(R.string.gps_status_precise_permission)
    status.contains("GPS выключен", ignoreCase = true) ||
        status.contains("GPS provider disabled", ignoreCase = true) -> stringResource(R.string.gps_status_disabled)
    status.contains("GPS-провайдер недоступен", ignoreCase = true) ||
        status.contains("GPS provider unavailable", ignoreCase = true) -> stringResource(R.string.gps_status_unavailable)
    status.contains("не выдал координаты за 30 секунд", ignoreCase = true) -> stringResource(R.string.gps_status_no_fix)
    status.contains("ожидание первого спутникового фикса", ignoreCase = true) -> stringResource(R.string.gps_status_searching)
    status.contains("Mock GPS paused", ignoreCase = true) -> stringResource(R.string.gps_status_rejected)
    status.contains("Mock GPS недоступен", ignoreCase = true) ||
        status.contains("Mock GPS unavailable", ignoreCase = true) -> stringResource(R.string.gps_status_mock_unavailable)
    else -> stringResource(R.string.gps_status_waiting)
}

@Composable
internal fun gpsFixStatusHint(status: String): String? = when {
    status.contains("Точное местоположение", ignoreCase = true) ||
        status.contains("precise location", ignoreCase = true) -> stringResource(R.string.gps_hint_precise_permission)
    status.contains("GPS выключен", ignoreCase = true) ||
        status.contains("GPS provider disabled", ignoreCase = true) -> stringResource(R.string.gps_hint_enable_location)
    status.contains("GPS-провайдер недоступен", ignoreCase = true) ||
        status.contains("GPS provider unavailable", ignoreCase = true) -> stringResource(R.string.gps_hint_provider_unavailable)
    status.contains("не выдал координаты за 30 секунд", ignoreCase = true) -> stringResource(R.string.gps_hint_timeout)
    status.contains("ожидание первого спутникового фикса", ignoreCase = true) -> stringResource(R.string.gps_hint_first_fix)
    status.contains("Mock GPS paused", ignoreCase = true) -> stringResource(R.string.gps_hint_filter_rejected)
    status.contains("Mock GPS недоступен", ignoreCase = true) ||
        status.contains("Mock GPS unavailable", ignoreCase = true) -> stringResource(R.string.gps_hint_mock_unavailable)
    status.isBlank() || status == "Monitoring" || status == "Мониторинг запущен" -> null
    else -> status.take(240)
}

@Composable
internal fun MapLayerToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapStyleBottomSheet(
    mapSource: MapSourceMode,
    onMapSource: (MapSourceMode) -> Unit,
    mapIsDark: Boolean,
    onMapTheme: (Boolean) -> Unit,
    esriApiKeyConfigured: Boolean,
    onOpenEsriSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.map_style_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.map_style_subtitle), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_basemap_close))
                }
            }

            val options = listOf(
                Triple(MapSourceMode.ONLINE, "Open Free Map", Icons.Outlined.Map),
                Triple(MapSourceMode.SATELLITE, stringResource(R.string.map_source_satellite), Icons.Outlined.LocationOn),
                Triple(MapSourceMode.HYBRID, stringResource(R.string.map_source_hybrid), Icons.Outlined.Layers)
            )
            options.forEach { (source, title, icon) ->
                val selected = mapSource == source
                val cardColor by androidx.compose.animation.animateColorAsState(
                    targetValue = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                    animationSpec = tween(220),
                    label = "basemap-card-color"
                )
                val cardElevation by animateDpAsState(
                    targetValue = if (selected) 3.dp else 0.dp,
                    animationSpec = tween(220),
                    label = "basemap-card-elevation"
                )
                val cardScale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.985f,
                    animationSpec = tween(220),
                    label = "basemap-card-scale"
                )
                Surface(
                    modifier = Modifier.fillMaxWidth()
                        .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
                        .clickable { onMapSource(source) },
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    tonalElevation = cardElevation
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (selected) colors.primary else colors.surfaceContainerHighest,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = if (selected) colors.onPrimary else colors.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            title,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                            maxLines = 1
                        )
                        if (source == MapSourceMode.ONLINE) {
                            Surface(
                                modifier = Modifier.width(92.dp),
                                shape = CircleShape,
                                color = colors.surfaceContainerHighest
                            ) {
                                Row(Modifier.fillMaxWidth().padding(3.dp)) {
                                    listOf(false, true).forEach { dark ->
                                        val themeSelected = mapIsDark == dark
                                        val themeColor by androidx.compose.animation.animateColorAsState(
                                            targetValue = if (themeSelected) colors.primaryContainer else Color.Transparent,
                                            animationSpec = tween(180),
                                            label = "basemap-theme-color"
                                        )
                                        Surface(
                                            modifier = Modifier.weight(1f).height(36.dp).clip(CircleShape)
                                                .clickable(role = Role.RadioButton) { onMapTheme(dark) },
                                            shape = CircleShape,
                                            color = themeColor
                                        ) {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Crossfade(targetState = themeSelected, animationSpec = tween(180), label = "basemap-theme-icon") { active ->
                                                    Icon(
                                                        if (dark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                                                        contentDescription = stringResource(if (dark) R.string.settings_map_dark else R.string.settings_map_light),
                                                        modifier = Modifier.size(if (active) 20.dp else 18.dp),
                                                        tint = if (active) colors.onPrimaryContainer else colors.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = selected,
                                enter = fadeIn(tween(180)),
                                exit = fadeOut(tween(120))
                            ) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    contentDescription = stringResource(R.string.settings_map_selected),
                                    tint = colors.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = (mapSource == MapSourceMode.SATELLITE || mapSource == MapSourceMode.HYBRID) && !esriApiKeyConfigured,
                enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
            ) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.tertiaryContainer) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(stringResource(R.string.settings_esri_missing_title), style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold, color = colors.onTertiaryContainer)
                        Text(
                            stringResource(R.string.settings_esri_missing_detail),
                            style = MaterialTheme.typography.bodySmall, color = colors.onTertiaryContainer
                        )
                        TextButton(onClick = onOpenEsriSettings) { Text(stringResource(R.string.settings_esri_configure)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapLayersBottomSheet(
    visibility: MapLayerVisibility,
    onVisibilityChange: (MapLayerVisibility) -> Unit,
    beaconDbAvailable: Boolean,
    openCellIdCount: Int,
    mapPointLimit: Int,
    loadedMapPointCount: Int,
    availableMapPointCount: Int,
    mapPointsLoading: Boolean,
    onMapPointLimit: (Int) -> Unit,
    cellSiteCount: Int,
    cellSectorCount: Int,
    cellSiteCalculationBusy: Boolean,
    onFocusCellSites: () -> Unit,
    onRecalculateCellSites: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 680.dp).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.map_layers_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.map_layers_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_layers_close))
                }
            }
            Text(stringResource(R.string.map_point_limit_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                if (mapPointsLoading) {
                    stringResource(R.string.map_points_loading, loadedMapPointCount, availableMapPointCount)
                } else {
                    stringResource(R.string.map_points_loaded, loadedMapPointCount, availableMapPointCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadioMapPointLimitPolicy.LIMIT_OPTIONS.forEach { limit ->
                    val selected = mapPointLimit == limit
                    AssistChip(
                        onClick = { onMapPointLimit(limit) },
                        enabled = !mapPointsLoading,
                        label = { Text(RadioMapPointLimitPolicy.label(limit)) },
                        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) colors.secondaryContainer else colors.surfaceVariant,
                            labelColor = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                        )
                    )
                }
            }
            Text(
                stringResource(R.string.map_point_limit_detail),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            HorizontalDivider(Modifier.padding(vertical = 5.dp), color = colors.outlineVariant)
            Text(stringResource(R.string.map_radio_layers_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            MapLayerToggleRow(stringResource(R.string.map_layer_wifi_title), stringResource(R.string.map_layer_wifi_detail), visibility.showWifiPoints) {
                onVisibilityChange(visibility.copy(showWifiPoints = it))
            }
            MapLayerToggleRow(
                stringResource(R.string.map_layer_cells_title),
                stringResource(R.string.map_layer_cells_detail),
                visibility.showCellPoints
            ) {
                onVisibilityChange(visibility.copy(showCellPoints = it))
            }
            MapLayerToggleRow(stringResource(R.string.map_layer_ble_title), stringResource(R.string.map_layer_ble_detail), visibility.showBlePoints) {
                onVisibilityChange(visibility.copy(showBlePoints = it))
            }
            HorizontalDivider(Modifier.padding(vertical = 5.dp), color = colors.outlineVariant)
            Text(stringResource(R.string.map_layer_position_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            MapLayerToggleRow(stringResource(R.string.map_layer_centers_title), stringResource(R.string.map_layer_centers_detail), visibility.showPositionCenters) {
                onVisibilityChange(visibility.copy(showPositionCenters = it))
            }
            MapLayerToggleRow(stringResource(R.string.map_layer_anchor_title), stringResource(R.string.map_layer_anchor_detail), visibility.showManualAnchor) {
                onVisibilityChange(visibility.copy(showManualAnchor = it))
            }
            MapLayerToggleRow(
                stringResource(R.string.map_layer_beacondb_title),
                if (beaconDbAvailable) stringResource(R.string.map_layer_beacondb_detail)
                else stringResource(R.string.map_layer_beacon_empty),
                visibility.showBeaconDbEstimate
            ) {
                onVisibilityChange(visibility.copy(showBeaconDbEstimate = it))
            }
            MapLayerToggleRow(
                stringResource(R.string.map_layer_sites_title),
                stringResource(R.string.map_layer_sites_detail, cellSiteCount),
                visibility.showCellSites
            ) {
                onVisibilityChange(visibility.copy(showCellSites = it))
            }
            OutlinedButton(
                onClick = onFocusCellSites,
                enabled = cellSiteCount > 0,
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.map_layer_show_sites))
            }
            MapLayerToggleRow(
                stringResource(R.string.map_layer_sectors_title),
                stringResource(R.string.map_layer_sectors_detail, cellSectorCount),
                visibility.showCellSectors
            ) {
                onVisibilityChange(visibility.copy(showCellSectors = it))
            }
            Text(
                stringResource(R.string.map_layer_sector_wedge_note),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onRecalculateCellSites,
                enabled = !cellSiteCalculationBusy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (cellSiteCalculationBusy) stringResource(R.string.map_layer_calculating_sites) else stringResource(R.string.map_layer_recalculate_sites))
            }
            Text(
                stringResource(R.string.map_layer_recalculate_detail),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
            HorizontalDivider(Modifier.padding(vertical = 5.dp), color = colors.outlineVariant)
            Text(stringResource(R.string.map_layer_zones_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            MapLayerToggleRow(stringResource(R.string.map_layer_spoof_zones), stringResource(R.string.map_layer_spoof_zones_detail), visibility.showRiskZones) {
                onVisibilityChange(visibility.copy(showRiskZones = it))
            }
            MapLayerToggleRow(stringResource(R.string.map_layer_privacy_zones), stringResource(R.string.map_layer_privacy_zones_detail), visibility.showPrivacyZones) {
                onVisibilityChange(visibility.copy(showPrivacyZones = it))
            }
            MapLayerToggleRow(stringResource(R.string.map_layer_privacy_zones), stringResource(R.string.map_layer_privacy_zones_detail), visibility.showPrivacyZones) {
                onVisibilityChange(visibility.copy(showPrivacyZones = it))
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapHomeScreen(
    coordinate: MapCoordinate?, accuracy: Double?, source: String, mode: PositionMode,
    currentEstimate: RadioEstimate?, manualAnchor: ManualAnchor?, wifiCount: Int, cellCount: Int, bleCount: Int,
    observedRadioSignals: List<RadioSignal>, onRadioCategorySelected: (String) -> Unit,
    pointCount: Int, recording: Boolean, scanBusy: Boolean, lookupPhase: LookupPhase, scanMessage: String,
    lastScanAt: Long, monitorEnabled: Boolean, mockEnabled: Boolean, fixEnabled: Boolean,
    mockOutputActive: Boolean, inertialNavigationEnabled: Boolean,
    onInertialNavigationEnabled: (Boolean) -> Unit,
    scanIntervalSeconds: Int,
    filterState: String, riskScore: Int,
    riskReasons: List<String>, serviceStatus: String,
    riskBreakdown: org.cleargps.core.RiskBreakdown?,
    riskEventSource: String,
    riskFeedbackCount: Int,
    onRiskFeedback: (RiskFeedbackLabel) -> Unit,
    onExportRiskFeedback: () -> Unit,
    onClearRiskFeedback: () -> Unit,
    replayRecording: Boolean,
    replayBytes: Long,
    replayStopReason: String,
    replaySaved: Boolean,
    replayCanStart: Boolean,
    replaySummary: String,
    onStartReplayRecord: () -> Unit,
    onStopReplayRecord: () -> Unit,
    onExportReplay: () -> Unit,
    onOpenReplay: () -> Unit,
    onDeleteReplay: () -> Unit,
    gnssEnvironment: String, gnssEnvironmentReasons: List<String>,
    gnssBaselineReady: Boolean, gnssBaselineDeviations: List<String>,
    gnssDiagnosticsAtNanos: Long, gnssDiagnosticsNowNanos: Long,
    gnssLiveSnapshot: GnssDiagnosticsLiveSnapshot?,
    onMode: (PositionMode) -> Unit, onFixToggle: () -> Unit, onScan: () -> Unit, onManualAnchor: () -> Unit,
    onRemoveManualAnchor: () -> Unit,
    obd2Connected: Boolean,
    onOpenObd2: () -> Unit,
    onRecording: (Boolean) -> Unit, onMonitoring: () -> Unit, onMock: () -> Unit,
    onOpenPoints: () -> Unit, onOpenZones: () -> Unit,
    beaconDbSourceEnabled: Boolean,
    beaconDbLookupAllowed: Boolean,
    beaconDbLoading: Boolean,
    beaconDbLastEvent: RadioRefinementEvent?,
    onBeaconDbSourceEnabled: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showDetails by remember { mutableStateOf(false) }
    var coordinatesRevealed by remember { mutableStateOf(false) }
    var sourceMenuExpanded by remember { mutableStateOf(false) }
    var pendingUseGps by remember { mutableStateOf(mode.usesGps) }
    var pendingUseRadio by remember { mutableStateOf(mode.includesRadio) }
    var pendingUseAndroidAuto by remember { mutableStateOf(mode.usesAndroidAuto) }
    var pendingBeaconDbSource by remember { mutableStateOf(beaconDbSourceEnabled) }
    val sourceLabel = stringResource(positionModeTitleRes(mode))

    val gpsWaitHint = if (mode.gpsOnly && monitorEnabled && !mockOutputActive) {
        gpsFixStatusHint(serviceStatus)
    } else null

    fun applyPendingSourceSelection() {
        val selectedMode = when {
            pendingUseGps && pendingUseRadio && pendingUseAndroidAuto -> PositionMode.AUTO_ALL
            pendingUseGps && pendingUseRadio -> PositionMode.AUTO
            pendingUseGps && pendingUseAndroidAuto -> PositionMode.ANDROID_AUTO_GPS
            pendingUseRadio && pendingUseAndroidAuto -> PositionMode.ANDROID_AUTO_RADIO
            pendingUseGps -> PositionMode.GPS_ONLY
            pendingUseRadio -> PositionMode.RADIO_ONLY
            pendingUseAndroidAuto -> PositionMode.ANDROID_AUTO_ONLY
            else -> mode
        }
        if (selectedMode != mode) onMode(selectedMode)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .animateContentSize(animationSpec = tween(280))
            .padding(horizontal = ClearGpsUiTokens.ScreenHorizontalPadding, vertical = ClearGpsUiTokens.ScreenVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
    ) {
        Surface(
            Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(280)),
            shape = RoundedCornerShape(30.dp),
            color = colors.primaryContainer,
            tonalElevation = 2.dp
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface.copy(alpha = 0.62f),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.GpsFixed,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(11.dp))
                    Text(
                        stringResource(R.string.home_current_position),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimaryContainer
                    )
                    StatusPill(
                        when {
                            fixEnabled && mockOutputActive &&
                                serviceStatus.contains("Mock GPS + network published", ignoreCase = true) -> "Mock GPS + Network"
                            fixEnabled && mockOutputActive -> stringResource(R.string.home_mock_active)
                            fixEnabled -> gpsFixStatusLabel(serviceStatus)
                            coordinate != null -> stringResource(R.string.home_coordinates_found)
                            else -> stringResource(R.string.home_no_fix)
                        },
                        if ((fixEnabled && mockOutputActive) || coordinate != null) colors.secondaryContainer else colors.surfaceVariant,
                        if ((fixEnabled && mockOutputActive) || coordinate != null) colors.onSecondaryContainer else colors.onSurfaceVariant
                    )
                }
                if (coordinate != null) {
                    val coordinateBlur by animateDpAsState(
                        targetValue = if (coordinatesRevealed) 0.dp else 10.dp,
                        animationSpec = tween(220),
                        label = "coordinatePrivacyBlur"
                    )
                    Text(
                        String.format(Locale.US, "%.5f, %.5f", coordinate.latitude, coordinate.longitude),
                        modifier = Modifier
                            .blur(coordinateBlur)
                            .clickable(role = Role.Button) { coordinatesRevealed = !coordinatesRevealed },
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (coordinatesRevealed) "Нажми, чтобы скрыть координаты" else "Нажми, чтобы показать координаты",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.72f)
                    )
                    Text(
                        (if (accuracy != null) stringResource(if (mode.usesRadio) R.string.home_radio_accuracy else R.string.home_gps_accuracy, accuracy.toInt()) else stringResource(R.string.home_accuracy_unknown)) + " · " + source,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (mode.usesRadio && currentEstimate != null) {
                        Text(
                            stringResource(R.string.home_match_count_detail, currentEstimate.matchedCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                        if (currentEstimate.ambiguousFingerprint) {
                            Text(
                                stringResource(R.string.home_ambiguous_radio_match),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.tertiary
                            )
                        }
                    }
                } else {
                    Text(
                        when (mode) {
                            PositionMode.RADIO_ONLY, PositionMode.ANDROID_AUTO_RADIO -> stringResource(R.string.home_no_local_match)
                            PositionMode.ANDROID_AUTO_ONLY -> stringResource(R.string.home_wait_android_auto)
                            PositionMode.ANDROID_AUTO_GPS -> stringResource(R.string.home_wait_gps_android_auto)
                            PositionMode.AUTO_ALL -> stringResource(R.string.home_wait_sources)
                            PositionMode.GPS_ONLY -> PositionPublicationPolicy.gpsCoordinateHoldReason(
                                FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING,
                                riskScore,
                                filterState == FilterState.ZONE_RISK.name
                            ) ?: stringResource(R.string.home_wait_gps_fix)
                            PositionMode.AUTO -> PositionPublicationPolicy.gpsCoordinateHoldReason(
                                FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING,
                                riskScore,
                                filterState == FilterState.ZONE_RISK.name
                            ) ?: stringResource(R.string.home_no_coordinates)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        when {
                            mode.usesRadio && pointCount > 0 ->
                                stringResource(R.string.home_radio_points_not_confirmed, pointCount)
                            mode.usesRadio ->
                                stringResource(R.string.home_record_radio_points_hint)
                            else -> if (mode.gpsOnly) {
                                PositionPublicationPolicy.gpsCoordinateHoldReason(
                                    FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING,
                                    riskScore,
                                    filterState == FilterState.ZONE_RISK.name
                                ) ?: gpsWaitHint ?: stringResource(R.string.home_gps_only_hint)
                            } else {
                                PositionPublicationPolicy.gpsCoordinateHoldReason(
                                    FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING,
                                    riskScore,
                                    filterState == FilterState.ZONE_RISK.name
                                ) ?: stringResource(R.string.home_location_hint)
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                val gpsPositionNotice = PositionPublicationPolicy.gpsCoordinateHoldReason(
                    FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING,
                    riskScore,
                    filterState == FilterState.ZONE_RISK.name
                ) ?: gpsWaitHint
                if (coordinate != null && gpsPositionNotice != null) {
                    Text(
                        gpsPositionNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow,
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    pendingUseGps = mode.usesGps
                    pendingUseRadio = mode.includesRadio
                    pendingUseAndroidAuto = mode.usesAndroidAuto
                    pendingBeaconDbSource = beaconDbSourceEnabled
                    sourceMenuExpanded = true
                }.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.GpsFixed, null, tint = colors.onSecondaryContainer)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.home_sources_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(sourceLabel, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                }
                Icon(Icons.Outlined.ExpandMore, contentDescription = stringResource(R.string.home_sources_open), tint = colors.onSurfaceVariant)
            }
        }
        if (sourceMenuExpanded) {
            ModalBottomSheet(
                onDismissRequest = {
                    applyPendingSourceSelection()
                    sourceMenuExpanded = false
                },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = colors.surfaceContainerHigh
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(R.string.home_sources_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(
                                stringResource(R.string.home_sources_auto_apply),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = {
                            applyPendingSourceSelection()
                            sourceMenuExpanded = false
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.home_sources_close_apply))
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            pendingUseGps = true
                            pendingUseRadio = true
                            pendingUseAndroidAuto = true
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_sources_enable_all))
                    }

                    Text(stringResource(R.string.home_sources_coordinate_heading), style = MaterialTheme.typography.labelLarge, color = colors.primary)

                    PositionSourceOption(
                        title = "GPS / GNSS",
                        description = stringResource(R.string.home_source_android_location),
                        icon = Icons.Outlined.GpsFixed,
                        checked = pendingUseGps,
                        enabled = !pendingUseGps || pendingUseRadio,
                        onCheckedChange = { checked ->
                            if (checked || pendingUseRadio) pendingUseGps = checked
                        }
                    )
                    PositionSourceOption(
                        title = "Android Auto",
                        description = stringResource(R.string.home_source_car_location),
                        icon = Icons.Outlined.DirectionsCar,
                        checked = pendingUseAndroidAuto,
                        enabled = !pendingUseAndroidAuto || pendingUseGps || pendingUseRadio,
                        onCheckedChange = { checked -> if (checked || pendingUseGps || pendingUseRadio) pendingUseAndroidAuto = checked }
                    )
                    PositionSourceOption(
                        title = stringResource(R.string.home_source_radio_title),
                        description = stringResource(R.string.home_source_radio_detail),
                        icon = Icons.Outlined.Storage,
                        checked = pendingUseRadio,
                        enabled = !pendingUseRadio || pendingUseGps,
                        onCheckedChange = { checked ->
                            if (checked || pendingUseGps) pendingUseRadio = checked
                        }
                    )

                    PositionSourceOption(
                        title = stringResource(R.string.home_source_beacondb_title),
                        description = stringResource(R.string.home_source_beacondb_detail),
                        icon = Icons.Outlined.Cloud,
                        checked = pendingBeaconDbSource,
                        enabled = true,
                        onCheckedChange = { checked ->
                            pendingBeaconDbSource = checked
                            onBeaconDbSourceEnabled(checked)
                        }
                    )

                    HorizontalDivider(color = colors.outlineVariant)

                    Text(stringResource(R.string.home_sources_aux_heading), style = MaterialTheme.typography.labelLarge, color = colors.primary)

                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable {
                            applyPendingSourceSelection()
                            sourceMenuExpanded = false
                            onOpenObd2()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainer
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.tertiaryContainer
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.DirectionsCar, null, tint = colors.onTertiaryContainer)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("OBD-II", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (obd2Connected) stringResource(R.string.home_obd_connected)
                                    else stringResource(R.string.home_obd_disconnected),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Outlined.ExpandMore, contentDescription = stringResource(R.string.home_open_obd), tint = colors.onSurfaceVariant)
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainer
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerHigh
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Info, null, tint = colors.onSurfaceVariant)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.home_imu_barometer), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    stringResource(R.string.home_sensor_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                    SettingSwitch(
                        title = stringResource(R.string.home_inertial_navigation),
                        description = stringResource(R.string.home_inertial_navigation_detail),
                        checked = inertialNavigationEnabled,
                        onChecked = onInertialNavigationEnabled
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }

        val beaconDbStatusLabel = when {
            !beaconDbSourceEnabled -> stringResource(R.string.home_beacondb_source_off)
            !beaconDbLookupAllowed -> stringResource(R.string.home_beacondb_requests_off)
            beaconDbLoading -> stringResource(R.string.home_beacondb_requesting)
            beaconDbLastEvent == null -> stringResource(R.string.home_beacondb_waiting)
            beaconDbLastEvent.status == "success" -> stringResource(R.string.home_beacondb_event_success)
            beaconDbLastEvent.status == "warning" || beaconDbLastEvent.status == "rate_limited" -> stringResource(R.string.home_beacondb_event_warning)
            beaconDbLastEvent.status == "error" || beaconDbLastEvent.status == "failure" -> stringResource(R.string.home_beacondb_event_error)
            else -> stringResource(R.string.home_beacondb_event_info)
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerLow, tonalElevation = 1.dp) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = RoundedCornerShape(13.dp), color = colors.secondaryContainer, modifier = Modifier.size(40.dp)) {
                    Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Cloud, contentDescription = null, tint = colors.onSecondaryContainer) }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.home_beacondb_card_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(beaconDbStatusLabel, style = MaterialTheme.typography.labelSmall, color = when { !beaconDbSourceEnabled || !beaconDbLookupAllowed -> colors.onSurfaceVariant; beaconDbLastEvent?.status == "success" -> colors.primary; beaconDbLastEvent?.status == "error" || beaconDbLastEvent?.status == "failure" -> colors.error; else -> colors.onSurfaceVariant }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(beaconDbLastEvent?.message ?: stringResource(R.string.home_beacondb_waiting_detail), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    beaconDbLastEvent?.let { event -> Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(event.timestampMillis)), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant.copy(alpha = 0.75f)) }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
                onClick = onFixToggle,
                modifier = Modifier.weight(1.15f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(if (fixEnabled) Icons.Outlined.CheckCircle else Icons.Outlined.GpsFixed, null)
                Spacer(Modifier.width(7.dp))
                Text(if (fixEnabled) stringResource(R.string.home_disable_fix) else stringResource(R.string.home_enable_fix), maxLines = 1)
            }
            OutlinedButton(
                onClick = onManualAnchor,
                modifier = Modifier.weight(0.85f).heightIn(min = 48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Outlined.EditLocationAlt, null)
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.home_anchor), maxLines = 1)
            }
            if (manualAnchor != null) {
                IconButton(onClick = onRemoveManualAnchor, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.home_remove_anchor), tint = colors.error)
                }
            }
        }
        Text(
            when {
                !fixEnabled -> stringResource(R.string.home_fix_disabled)
                mockOutputActive && serviceStatus.contains("holding last", ignoreCase = true) ->
                    stringResource(R.string.home_mock_holding)
                mockOutputActive -> stringResource(R.string.home_mock_updated, if (serviceStatus.contains("Mock GPS + network published", ignoreCase = true)) "GPS + Network" else "GPS", scanIntervalSeconds)
                else -> stringResource(R.string.home_mock_not_published)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (fixEnabled && !mockOutputActive) colors.error else if (fixEnabled) colors.primary else colors.onSurfaceVariant,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (fixEnabled && !mockOutputActive) {
            Text(
                stringResource(R.string.home_no_mock_status, serviceStatus.ifBlank { stringResource(R.string.home_wait_sources) }),
                style = MaterialTheme.typography.bodySmall,
                color = colors.error
            )
        } else if (fixEnabled && mockOutputActive) {
            Text(
                stringResource(R.string.home_mock_notice),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
        if (mode.includesRadio) {
            if (scanBusy) LinearProgressIndicator(Modifier.fillMaxWidth())

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SourceChip(Icons.Outlined.Wifi, "Wi‑Fi $wifiCount", wifiCount > 0) { onRadioCategorySelected("wifi") }
                SourceChip(Icons.Outlined.SignalCellularAlt, stringResource(R.string.home_cell_count, cellCount), cellCount > 0) { onRadioCategorySelected("cell") }
                SourceChip(Icons.Outlined.Bluetooth, "BLE $bleCount", bleCount > 0) { onRadioCategorySelected("ble") }
            }

            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (lookupPhase == LookupPhase.ERROR) colors.errorContainer else colors.surfaceContainer
            ) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            when (lookupPhase) {
                                LookupPhase.UPDATED -> Icons.Outlined.CheckCircle
                                LookupPhase.ERROR -> Icons.Outlined.Info
                                else -> Icons.Outlined.Refresh
                            },
                            null,
                            tint = if (lookupPhase == LookupPhase.ERROR) colors.onErrorContainer else colors.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when (lookupPhase) {
                                LookupPhase.SCANNING -> stringResource(R.string.home_lookup_scanning)
                                LookupPhase.UPDATED -> stringResource(R.string.home_lookup_updated)
                                LookupPhase.STALE -> stringResource(R.string.home_lookup_stale)
                                LookupPhase.NO_MATCH -> stringResource(R.string.home_lookup_no_match)
                                LookupPhase.ERROR -> stringResource(R.string.home_lookup_error)
                                LookupPhase.IDLE -> stringResource(R.string.home_lookup_idle)
                            },
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = if (lookupPhase == LookupPhase.ERROR) colors.onErrorContainer else colors.onSurface
                        )
                    }
                    Text(
                        scanMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (lookupPhase == LookupPhase.ERROR) colors.onErrorContainer else colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = if (recording) colors.secondaryContainer else colors.surfaceContainer
            ) {
                Row(
                    Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (recording) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                        null,
                        tint = if (recording) colors.onSecondaryContainer else colors.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                    Spacer(Modifier.width(9.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (recording) stringResource(R.string.home_recording_enabled) else stringResource(R.string.home_local_recording),
                            fontWeight = FontWeight.SemiBold,
                            color = if (recording) colors.onSecondaryContainer else colors.onSurface
                        )
                        Text(
                            if (recording) stringResource(R.string.home_recording_active_detail)
                            else stringResource(R.string.home_recording_off_detail),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (recording) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Switch(checked = recording, onCheckedChange = onRecording)
                }
            }


        }

        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainer) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Shield, null, tint = colors.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_gnss_filter), fontWeight = FontWeight.SemiBold)
                        Text(
                            when (filterState) {
                                FilterState.WAITING.name -> stringResource(R.string.home_filter_waiting)
                                FilterState.NORMAL.name -> stringResource(R.string.home_filter_normal)
                                FilterState.SUSPECT.name -> stringResource(R.string.home_filter_suspect)
                                FilterState.ZONE_RISK.name -> stringResource(R.string.home_filter_zone_risk)
                                FilterState.CORRECTING.name -> stringResource(R.string.home_filter_correcting)
                                FilterState.NO_FALLBACK.name -> stringResource(R.string.home_filter_no_fallback)
                                else -> filterState
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        riskScore.toString() + "/100",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (riskScore >= 60) colors.error else colors.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { riskScore.coerceIn(0, 100) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (riskScore >= 60) colors.error else colors.primary,
                    trackColor = colors.surfaceVariant
                )
                Text(stringResource(R.string.home_risk_disclaimer), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            }
        }

        TextButton(onClick = { showDetails = !showDetails }, modifier = Modifier.fillMaxWidth()) {
            Icon(if (showDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
            Spacer(Modifier.width(6.dp))
            Text(if (showDetails) stringResource(R.string.home_hide_diagnostics) else stringResource(R.string.home_show_diagnostics))
        }

        if (showDetails) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (mode.includesRadio) {
                    FilledTonalButton(
                        onClick = onScan,
                        enabled = !scanBusy,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, null)
                        Spacer(Modifier.width(7.dp))
                        Text(if (scanBusy) stringResource(R.string.home_scanning_now) else stringResource(R.string.home_scan_now))
                    }
                    if (lastScanAt > 0L) {
                        Text(stringResource(R.string.home_last_scan, dateTime(lastScanAt)), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                } else {
                    Text(
                        stringResource(R.string.home_gps_mode_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (mode.usesRadio) {
                    Text(
                        stringResource(R.string.home_radio_mode_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                if (manualAnchor != null) {
                    Text(
                        stringResource(R.string.home_manual_anchor_coordinates, String.format(Locale.US, "%.5f, %.5f", manualAnchor.latitude, manualAnchor.longitude)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                RiskBreakdownPanel(
                    breakdown = riskBreakdown,
                    currentRiskScore = riskScore,
                    monitorEnabled = monitorEnabled,
                    radioOnly = mode.usesRadio
                )
                RiskFeedbackPanel(
                    filterState = filterState,
                    riskScore = riskScore,
                    riskSource = riskEventSource,
                    riskReasons = riskReasons,
                    riskBreakdown = riskBreakdown,
                    monitorEnabled = monitorEnabled,
                    radioOnly = mode.usesRadio,
                    savedCount = riskFeedbackCount,
                    onLabel = onRiskFeedback,
                    onExport = onExportRiskFeedback,
                    onClear = onClearRiskFeedback
                )
                GnssReplayPanel(
                    monitorEnabled=monitorEnabled, radioOnly=mode.usesRadio,
                    radioCaptureAvailable=mode == PositionMode.AUTO,
                    recording=replayRecording, canStart=replayCanStart,
                    hasSavedLog=replaySaved, sizeBytes=replayBytes,
                    stopReason=replayStopReason, replayResult=replaySummary,
                    onStart=onStartReplayRecord, onStop=onStopReplayRecord,
                    onExport=onExportReplay, onImport=onOpenReplay, onDelete=onDeleteReplay
                )
                if (riskReasons.isNotEmpty()) {
                    Text(
                        stringResource(R.string.home_risk_reasons, riskReasons.joinToString(" · ")),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (riskScore >= 60) colors.error else colors.onSurfaceVariant
                    )
                } else {
                    Text(
                        stringResource(R.string.home_risk_explanation),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                val gnssDiagnosticsFresh = gnssDiagnosticsAtNanos > 0L &&
                    gnssDiagnosticsNowNanos >= gnssDiagnosticsAtNanos &&
                    gnssDiagnosticsNowNanos - gnssDiagnosticsAtNanos <= 10_000_000_000L
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceContainer
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(stringResource(R.string.home_gnss_diagnostics_title), fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                mode.usesRadio -> stringResource(R.string.home_gnss_radio_mode)
                                !monitorEnabled -> stringResource(R.string.home_gnss_monitoring_hint)
                                !gnssDiagnosticsFresh -> stringResource(R.string.home_gnss_waiting_fresh)
                                else -> when (gnssEnvironment) {
                                    "LIKELY_OPEN_SKY" -> stringResource(R.string.home_gnss_open_sky)
                                    "POSSIBLE_PARTIAL_OBSTRUCTION" -> stringResource(R.string.home_gnss_partial_obstruction)
                                    "POSSIBLE_SEVERE_OBSTRUCTION" -> stringResource(R.string.home_gnss_severe_obstruction)
                                    "GNSS_UNAVAILABLE" -> stringResource(R.string.home_gnss_unavailable)
                                    else -> stringResource(R.string.home_gnss_context_unknown)
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        if (gnssDiagnosticsFresh && !mode.usesRadio && monitorEnabled) {
                            if (gnssEnvironmentReasons.isNotEmpty()) {
                                Text(
                                    gnssEnvironmentReasons.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Text(
                                when {
                                    !gnssBaselineReady -> stringResource(R.string.home_gnss_baseline_not_ready)
                                    gnssBaselineDeviations.isNotEmpty() -> stringResource(R.string.home_gnss_baseline_deviations, gnssBaselineDeviations.joinToString(" · "))
                                    gnssEnvironment == "UNKNOWN" || gnssEnvironment == "GNSS_UNAVAILABLE" ->
                                        stringResource(R.string.home_gnss_baseline_insufficient)
                                    else -> stringResource(R.string.home_gnss_baseline_normal)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (gnssBaselineReady && gnssBaselineDeviations.isNotEmpty()) colors.error else colors.onSurfaceVariant
                            )
                        }
                        Text(
                            stringResource(R.string.home_gnss_quality_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                GnssSatelliteDiagnosticsPanel(
                    snapshot = gnssLiveSnapshot,
                    monitorEnabled = monitorEnabled,
                    radioOnly = mode.usesRadio
                )
                Text(
                    serviceStatus.ifBlank { if (monitorEnabled) stringResource(R.string.home_monitoring_active) else stringResource(R.string.home_monitoring_off) },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onMonitoring, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(if (monitorEnabled) stringResource(R.string.home_stop_monitoring) else stringResource(R.string.home_monitoring))
                    }
                    FilledTonalButton(onClick = onMock, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Text(if (mockEnabled) stringResource(R.string.home_disable_mock) else stringResource(R.string.home_enable_mock))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenPoints, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.Storage, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.home_database_count, pointCount))
                    }
                    OutlinedButton(onClick = onOpenZones, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.Shield, null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.home_risk_zones))
                    }
                }
                Text(
                    stringResource(R.string.home_radio_privacy_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}
@Composable
internal fun ManualRadioPlacementOverlay(
    signal: RadioSignal,
    isGroundTruth: Boolean,
    accuracyText: String,
    onAccuracyChange: (String) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().zIndex(10f), contentAlignment = Alignment.Center) {
            Icon(
            Icons.Outlined.GpsFixed,
            contentDescription = stringResource(if (isGroundTruth) R.string.a11y_transmitter_sight else R.string.a11y_observation_sight),
            tint = colors.primary,
                modifier = Modifier.size(42.dp).zIndex(10f)
            )
        }
        Surface(
            modifier = Modifier.align(Alignment.TopCenter)
            .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp)
            .fillMaxWidth(0.94f),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerHigh,
        shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (isGroundTruth) stringResource(R.string.ui_transmitter_location) else stringResource(R.string.ui_observation_location),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                if (signal.type == "wifi" && signal.ssid.isNotBlank()) signal.ssid else signal.identifier,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                if (isGroundTruth) {
                    stringResource(R.string.ui_move_map_transmitter)
                } else {
                    stringResource(R.string.ui_move_map_observation)
                },
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = accuracyText,
                onValueChange = { onAccuracyChange(it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(8)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.ui_accuracy_m)) }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_cancel))
                }
                FilledTonalButton(onClick = onSave, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ui_save))
                }
            }
        }
    }
}
}
@Composable
internal fun MapFloatingControls(
    panelBottomOffset: Dp,
    sourceMode: MapSourceMode,
    dark: Boolean,
    onCenter: () -> Unit,
    onAttributionClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        Surface(
            Modifier.align(Alignment.BottomEnd).padding(
                end = 16.dp,
                bottom = panelBottomOffset +
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp
            ),
            shape = CircleShape,
            color = colors.primaryContainer,
            shadowElevation = 6.dp
        ) {
            IconButton(onClick = onCenter, modifier = Modifier.size(50.dp)) {
                Icon(Icons.Outlined.MyLocation, stringResource(R.string.a11y_center_map), tint = colors.onPrimaryContainer)
            }
        }
        if (sourceMode == MapSourceMode.OFFLINE) {
            Surface(
                Modifier.align(Alignment.BottomStart).padding(
                    start = 12.dp,
                    bottom = panelBottomOffset +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp
                ),
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceContainerHigh.copy(alpha = 0.94f)
            ) {
                Text(
                    stringResource(R.string.ui_offline_canvas),
                    Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurface
                )
            }
        } else {
            MapAttribution(
                modifier = Modifier.align(Alignment.BottomStart).padding(
                    start = 12.dp,
                    bottom = panelBottomOffset +
                        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp
                ),
                dark = dark,
                sourceMode = sourceMode,
                onClick = onAttributionClick
            )
        }
    }
}

