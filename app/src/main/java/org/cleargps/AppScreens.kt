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
                "BeaconDB",
                if (beaconDbAvailable) stringResource(R.string.map_layer_beacon_latest)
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
    fusedMockStatus: String, scanIntervalSeconds: Int,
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
    onOpenPoints: () -> Unit, onOpenZones: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var showDetails by remember { mutableStateOf(false) }
    var coordinatesRevealed by remember { mutableStateOf(false) }
    var sourceMenuExpanded by remember { mutableStateOf(false) }
    var pendingUseGps by remember { mutableStateOf(mode.usesGps) }
    var pendingUseRadio by remember { mutableStateOf(mode.includesRadio) }
    var pendingUseAndroidAuto by remember { mutableStateOf(mode.usesAndroidAuto) }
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
        if (fixEnabled && fusedMockStatus.isNotBlank()) {
            val fusedStatusIsWarning = listOf("не принял", "недоступен", "не удалось", "ошибка", "проверь")
                .any { fusedMockStatus.contains(it, ignoreCase = true) }
            Text(
                stringResource(R.string.home_fused_status, fusedMockStatus),
                style = MaterialTheme.typography.bodySmall,
                color = if (fusedStatusIsWarning) colors.error else colors.onSurfaceVariant
            )
        }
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
internal fun DatabaseScreen(
    points: List<RadioPointRecord>, history: List<RadioScanHistoryItem>, pointCount: Int, observationCount: Int,
    wifiPointCount: Int, cellPointCount: Int, blePointCount: Int,
    mapPointLoadedCount: Int, geolocatedPointCount: Int,
    observationRetentionLimit: Int, retentionLimitUpdating: Boolean, onObservationRetentionLimit: (Int) -> Unit,
    searchQuery: String, onSearch: (String) -> Unit,
    sources: List<RadioSourceRecord>,
    sourceDaysBySource: Map<Long, List<RadioSourceDayRecord>>,
    sourceSegmentsBySource: Map<Long, List<RadioSourceSegmentRecord>>,
    onSetSourceEnabled: (RadioSourceRecord, Boolean) -> Unit,
    onSetSourceTrustWeight: (RadioSourceRecord, Double) -> Unit,
    onDeleteSource: (RadioSourceRecord) -> Unit,
    onDeleteAutoRefinement: (RadioPointRecord) -> Unit,
    onExportSource: (RadioSourceRecord) -> Unit,
    onExportSourceDay: (RadioSourceRecord, RadioSourceDayRecord) -> Unit,
    onDeleteSourceDay: (RadioSourceDayRecord) -> Unit,
    onSetSourceSegmentEnabled: (RadioSourceSegmentRecord, Boolean) -> Unit,
    onSetSourceSegmentTrustWeight: (RadioSourceSegmentRecord, Double) -> Unit,
    onDeleteSourceSegment: (RadioSourceSegmentRecord) -> Unit,
    onExportSourceSegment: (RadioSourceSegmentRecord) -> Unit,
    typeFilter: RadioPointTypeFilter, onTypeFilter: (RadioPointTypeFilter) -> Unit,
    sortField: RadioPointSortField, sortDescending: Boolean,
    onSort: (RadioPointSortField, Boolean) -> Unit,
    minimumSightings: Int, onMinimumSightings: (Int) -> Unit,
    selectedView: PointsView, onView: (PointsView) -> Unit, onEdit: (RadioPointRecord) -> Unit,
    onDelete: (RadioPointRecord) -> Unit, onImport: () -> Unit, onExport: () -> Unit, onClear: () -> Unit, onRefresh: () -> Unit,
    dataSource: DatabaseDataSource,
    localPositionSourceEnabled: Boolean, beaconDbPositionSourceEnabled: Boolean,
    openCellIdPositionSourceEnabled: Boolean,
    onLocalPositionSourceEnabled: (Boolean) -> Unit,
    onBeaconDbPositionSourceEnabled: (Boolean) -> Unit,
    onOpenCellIdPositionSourceEnabled: (Boolean) -> Unit,
    beaconDbEnabled: Boolean, beaconDbLoading: Boolean,
    beaconDbResult: BeaconDbLookupResult?, beaconDbMessage: String,
    onDataSource: (DatabaseDataSource) -> Unit, onBeaconDbLookup: () -> Unit,
    onPublishBeaconDbLocation: () -> Unit, onOpenBeaconDbSettings: () -> Unit,
    refinementContent: @Composable () -> Unit,
    openCellIdRecords: List<OpenCellIdCellRecord>, openCellIdKeyConfigured: Boolean,
    openCellIdKeyInput: String, openCellIdEnabled: Boolean, openCellIdLoading: Boolean,
    openCellIdMessage: String, onOpenCellIdKeyInput: (String) -> Unit,
    onSaveOpenCellIdKey: () -> Unit, onForgetOpenCellIdKey: () -> Unit,
    onOpenCellIdEnabled: (Boolean) -> Unit, onOpenCellIdLookup: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val databaseScrollState = rememberScrollState()
    var pendingDeleteSource by remember { mutableStateOf<RadioSourceRecord?>(null) }
    var pendingDeleteAutoRefinement by remember { mutableStateOf<RadioPointRecord?>(null) }
    var pendingPassiveSourceDeletion by remember { mutableStateOf<RadioSourceRecord?>(null) }
    var pendingDeleteSourceDay by remember { mutableStateOf<RadioSourceDayRecord?>(null) }
    var expandedSourceIds by remember { mutableStateOf(emptySet<Long>()) }
    var expandedSourceDayKeys by remember { mutableStateOf(emptySet<String>()) }
    var pendingDeleteSourceSegment by remember { mutableStateOf<RadioSourceSegmentRecord?>(null) }
    var sourceNameFilter by remember { mutableStateOf("") }
    var sourceDateFilter by remember { mutableStateOf("") }
    var sourceTypeFilter by remember { mutableStateOf("all") }
    var sourceMinRssi by remember { mutableStateOf(-110f) }
    var sourceMinObservations by remember { mutableStateOf(1f) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var pointFilterDialogExpanded by remember { mutableStateOf(false) }
    var draftMinimumSightings by remember(minimumSightings) {
        mutableStateOf(minimumSightings.toFloat())
    }
    val filteredPoints = points.filter { point -> typeFilter.type == null || point.type == typeFilter.type }
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(databaseScrollState)
            .padding(horizontal = ClearGpsUiTokens.ScreenHorizontalPadding, vertical = ClearGpsUiTokens.ScreenVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("База данных", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
                color = colors.primaryContainer
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(19.dp),
                        color = colors.secondaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Storage, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("$pointCount точек", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                        Text("$observationCount наблюдений", style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.78f))
                    }
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = colors.onPrimaryContainer)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DatabaseDataSource.values().forEach { source ->
                val selected = dataSource == source
                Surface(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).clickable { onDataSource(source) },
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                    border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 13.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            if (source == DatabaseDataSource.LOCAL) Icons.Outlined.Storage else Icons.Outlined.SignalCellularAlt,
                            contentDescription = null,
                            tint = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            modifier = Modifier.size(23.dp)
                        )
                        Text(
                            source.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(17.dp))
                        else Spacer(Modifier.size(17.dp))
                    }
                }
            }
        }
        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainer
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.database_fusion_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.database_fusion_detail),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
                FusionSourceToggleRow(
                    title = stringResource(R.string.database_local_source),
                    description = stringResource(R.string.database_local_source_detail),
                    checked = localPositionSourceEnabled,
                    onCheckedChange = onLocalPositionSourceEnabled
                )
                HorizontalDivider(color = colors.outlineVariant)
                FusionSourceToggleRow(
                    title = "BeaconDB",
                    description = stringResource(R.string.database_beacon_source_detail),
                    checked = beaconDbPositionSourceEnabled,
                    onCheckedChange = onBeaconDbPositionSourceEnabled
                )
            }
        }
        if (dataSource == DatabaseDataSource.LOCAL) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.database_local_source), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.database_point_count, pointCount, observationCount),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { onTypeFilter(RadioPointTypeFilter.WIFI) },
                        label = { Text(stringResource(R.string.database_type_wifi, wifiPointCount)) },
                        leadingIcon = { Icon(Icons.Outlined.Wifi, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = { onTypeFilter(RadioPointTypeFilter.CELL) },
                        label = { Text(stringResource(R.string.database_type_cell, cellPointCount)) },
                        leadingIcon = { Icon(Icons.Outlined.SignalCellularAlt, contentDescription = null) }
                    )
                    AssistChip(
                        onClick = { onTypeFilter(RadioPointTypeFilter.BLE) },
                        label = { Text(stringResource(R.string.database_type_ble, blePointCount)) },
                        leadingIcon = { Icon(Icons.Outlined.Bluetooth, contentDescription = null) }
                    )
                }
                Text(
                    stringResource(R.string.database_loaded_count, points.size, pointCount, filteredPoints.size, mapPointLoadedCount, geolocatedPointCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            IconButton(onClick = onRefresh) { Icon(Icons.Outlined.Refresh, stringResource(R.string.database_refresh_list)) }
        }
        if (selectedView != PointsView.REFINEMENT) {
        Surface(
            Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = colors.surfaceContainer
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stringResource(R.string.database_retention_title), fontWeight = FontWeight.SemiBold)
                Text(
                    if (observationRetentionLimit == RadioDatabaseRetentionPolicy.UNLIMITED_LIMIT)
                        observationCount.toString() + " наблюдений · без лимита количества записей"
                    else observationCount.toString() + " / " + observationRetentionLimit + " наблюдений",
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
                )
                RadioDatabaseMemoryStatus()
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RadioDatabaseRetentionPolicy.MODE_OPTIONS.forEach { limit ->
                        val selected = observationRetentionLimit == limit
                        AssistChip(
                            onClick = { onObservationRetentionLimit(limit) },
                            enabled = !retentionLimitUpdating,
                            label = { Text(RadioDatabaseRetentionPolicy.label(limit)) },
                            colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
                                containerColor = if (selected) colors.secondaryContainer else colors.surfaceVariant,
                                labelColor = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(PointsView.POINTS, R.string.database_tab_points, Icons.Outlined.Storage),
                Triple(PointsView.HISTORY, R.string.database_tab_history, Icons.Outlined.History),
                Triple(PointsView.SOURCES, R.string.database_tab_sources, Icons.Outlined.SignalCellularAlt),
                Triple(PointsView.REFINEMENT, R.string.database_tab_refinement, Icons.Outlined.Refresh)
            ).chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { (view, titleRes, icon) ->
                        val selected = selectedView == view
                        Surface(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).clickable { onView(view) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) colors.tertiaryContainer else colors.surfaceContainer,
                            border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(icon, null, tint = if (selected) colors.onTertiaryContainer else colors.onSurfaceVariant)
                                Text(
                                    stringResource(titleRes),
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) colors.onTertiaryContainer else colors.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = colors.onTertiaryContainer, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        if (selectedView == PointsView.POINTS) {
            OutlinedTextField(value = searchQuery, onValueChange = onSearch, singleLine = true,
                modifier = Modifier.fillMaxWidth(), placeholder = { Text(stringResource(R.string.database_search_placeholder)) },
                label = { Text(stringResource(R.string.database_search_label)) })
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RadioPointTypeFilter.values().toList().chunked(2).forEach { filterRow ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        filterRow.forEach { filter ->
                            val selected = typeFilter == filter
                            val filterIcon = when (filter) {
                                RadioPointTypeFilter.ALL -> Icons.Outlined.Storage
                                RadioPointTypeFilter.WIFI -> Icons.Outlined.Wifi
                                RadioPointTypeFilter.CELL -> Icons.Outlined.SignalCellularAlt
                                RadioPointTypeFilter.BLE -> Icons.Outlined.Bluetooth
                            }
                            Surface(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(20.dp))
                                    .clickable { onTypeFilter(filter) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) colors.secondaryContainer else colors.surfaceContainerLow,
                                border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                filterIcon,
                                                contentDescription = null,
                                                tint = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        filter.title,
                                        modifier = Modifier.weight(1f),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) colors.onSecondaryContainer else colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selected) {
                                        Icon(Icons.Outlined.CheckCircle, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                        if (filterRow.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.database_sort_by), style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                Box {
                    TextButton(onClick = { sortMenuExpanded = true }) {
                        Text(sortField.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Icon(Icons.Outlined.ExpandMore, null)
                    }
                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        RadioPointSortField.values().forEach { field ->
                            DropdownMenuItem(
                                text = { Text(field.title) },
                                onClick = {
                                    sortMenuExpanded = false
                                    onSort(field, sortDescending)
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = { onSort(sortField, !sortDescending) }) {
                    Icon(
                        if (sortDescending) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                        contentDescription = if (sortDescending) stringResource(R.string.database_sort_desc) else stringResource(R.string.database_sort_asc)
                    )
                }
                AssistChip(
                    onClick = {
                        draftMinimumSightings = minimumSightings.toFloat()
                        pointFilterDialogExpanded = true
                    },
                    label = {
                        Text(if (minimumSightings > 1) "≥$minimumSightings" else stringResource(R.string.database_filter))
                    }
                )
                Spacer(Modifier.weight(1f))
            }
        }
        if (selectedView != PointsView.REFINEMENT) {
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(onClick = onImport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Outlined.ImportExport, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.database_import_csv))
            }
            OutlinedButton(onClick = onExport, modifier = Modifier.weight(1f), shape = RoundedCornerShape(15.dp)) {
                Icon(Icons.Outlined.ImportExport, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.database_export_more))
            }
            IconButton(onClick = onClear) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.database_delete_title)) }
        }
        Text(when (selectedView) {
            PointsView.POINTS -> stringResource(R.string.database_points_hint)
            PointsView.HISTORY -> stringResource(R.string.database_history_hint)
            PointsView.SOURCES -> stringResource(R.string.database_sources_hint)
            PointsView.REFINEMENT -> stringResource(R.string.database_refinement_hint)
        }, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)

        }
        if (selectedView == PointsView.POINTS) {
            if (filteredPoints.isEmpty()) {
                if (points.isEmpty()) EmptyState(stringResource(R.string.database_empty_points_title), stringResource(R.string.database_empty_points_detail))
                else EmptyState(stringResource(R.string.database_empty_filtered_title), stringResource(R.string.database_empty_filtered_detail))
            } else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(filteredPoints, key = { it.id }) { point ->
                    RadioPointRow(
                        point,
                        onEdit = { onEdit(point) },
                        onDelete = { onDelete(point) },
                        onDeleteAutoRefinement = { pendingDeleteAutoRefinement = point }
                    )
                }
            }
        } else if (selectedView == PointsView.HISTORY) {
            if (history.isEmpty()) EmptyState(stringResource(R.string.database_empty_history_title), stringResource(R.string.database_empty_history_detail))
            else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(history, key = { it.id }) { entry ->
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerHigh) {
                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.History, null, tint = colors.primary); Spacer(Modifier.width(7.dp))
                                Text(dateTime(entry.time), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (entry.recorded) StatusPill(stringResource(R.string.database_recording), colors.tertiaryContainer, colors.onTertiaryContainer)
                            }
                            Text(stringResource(R.string.database_history_counts, entry.wifiCount, entry.cellCount, entry.bleCount, entry.matchedCount),
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            if (entry.latitude != null && entry.longitude != null) {
                                Text(stringResource(R.string.database_coordinates_accuracy, String.format(Locale.US, "%.5f", entry.latitude), String.format(Locale.US, "%.5f", entry.longitude), String.format(Locale.US, "%.0f", entry.accuracyMeters ?: 0.0)),
                                    style = MaterialTheme.typography.bodySmall)
                            } else Text(stringResource(R.string.database_no_coordinates), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        } else if (selectedView == PointsView.SOURCES) {
            val sourceFilterPolicy = RadioSourceFilterPolicy(
                sourceNameQuery = sourceNameFilter,
                dateQuery = sourceDateFilter,
                radioType = sourceTypeFilter,
                minimumRssi = sourceMinRssi.toInt(),
                minimumObservations = sourceMinObservations.toInt()
            )
            val segmentsBySource = sourceSegmentsBySource.mapValues { (_, rows) ->
                rows.filter(sourceFilterPolicy::matchesSegment)
            }
            val daysBySource = sourceDaysBySource.mapValues { (sourceId, days) ->
                val matchingSegments = segmentsBySource[sourceId].orEmpty()
                days.filter { day -> sourceFilterPolicy.matchesDay(day.dayKey, matchingSegments) }
            }
            val visibleSources = sources.filter { source ->
                sourceFilterPolicy.matchesSource(source, daysBySource[source.id].orEmpty().isNotEmpty())
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sourceNameFilter,
                        onValueChange = { sourceNameFilter = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(stringResource(R.string.database_source_filter)) },
                        placeholder = { Text("WiGLE, Clear GPS…") }
                    )
                    OutlinedTextField(
                        value = sourceDateFilter,
                        onValueChange = { sourceDateFilter = it.take(10) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        label = { Text(stringResource(R.string.database_date_filter)) },
                        placeholder = { Text("YYYY-MM-DD") }
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    AssistChip(onClick = { sourceTypeFilter = "all" }, label = { Text(if (sourceTypeFilter == "all") "✓ " + stringResource(R.string.database_filter_all) else stringResource(R.string.database_filter_all)) })
                    AssistChip(onClick = { sourceTypeFilter = "wifi" }, label = { Text(if (sourceTypeFilter == "wifi") "✓ Wi‑Fi" else "Wi‑Fi") })
                    AssistChip(onClick = { sourceTypeFilter = "cell" }, label = { Text(if (sourceTypeFilter == "cell") "✓ " + stringResource(R.string.database_filter_cells) else stringResource(R.string.database_filter_cells)) })
                    AssistChip(onClick = { sourceTypeFilter = "ble" }, label = { Text(if (sourceTypeFilter == "ble") "✓ BLE" else "BLE") })
                }
                Text(stringResource(R.string.database_min_rssi, sourceMinRssi.toInt()), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = sourceMinRssi,
                    onValueChange = { sourceMinRssi = it },
                    valueRange = -110f..-20f,
                    steps = 17
                )
                Text(stringResource(R.string.database_min_observations, sourceMinObservations.toInt()), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = sourceMinObservations,
                    onValueChange = { sourceMinObservations = it },
                    valueRange = 1f..100f,
                    steps = 98
                )
                if (visibleSources.isEmpty()) {
                    EmptyState(stringResource(R.string.database_no_matches_title), stringResource(R.string.database_no_matches_detail))
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleSources, key = { it.id }) { source ->
                            RadioSourceRow(
                                source = source,
                                days = daysBySource[source.id].orEmpty(),
                                segments = segmentsBySource[source.id].orEmpty(),
                                daysExpanded = source.id in expandedSourceIds,
                                expandedDayKeys = expandedSourceDayKeys,
                                onToggleDays = {
                                    expandedSourceIds = if (source.id in expandedSourceIds) expandedSourceIds - source.id else expandedSourceIds + source.id
                                },
                                onToggleDaySegments = { day ->
                                    val key = source.id.toString() + ":" + day.dayKey
                                    expandedSourceDayKeys = if (key in expandedSourceDayKeys) expandedSourceDayKeys - key else expandedSourceDayKeys + key
                                },
                                onEnabled = { enabled -> onSetSourceEnabled(source, enabled) },
                                onTrustWeight = { weight -> onSetSourceTrustWeight(source, weight) },
                                onExport = { onExportSource(source) },
                                onDelete = { pendingDeleteSource = source },
                                onExportDay = { day -> onExportSourceDay(source, day) },
                                onDeleteDay = { day -> pendingDeleteSourceDay = day },
                                onSetSegmentEnabled = onSetSourceSegmentEnabled,
                                onSetSegmentTrustWeight = onSetSourceSegmentTrustWeight,
                                onExportSegment = onExportSourceSegment,
                                onDeleteSegment = { segment -> pendingDeleteSourceSegment = segment }
                            )
                        }
                    }
                }
            }
        } else {
            refinementContent()
        }
        val autoRefinementPendingDeletion = pendingDeleteAutoRefinement
        if (autoRefinementPendingDeletion != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteAutoRefinement = null },
                title = { Text(stringResource(R.string.database_delete_refinement_title)) },
                text = {
                    Text(stringResource(R.string.database_delete_refinement_detail, autoRefinementPendingDeletion.identifier))
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingDeleteAutoRefinement = null
                        onDeleteAutoRefinement(autoRefinementPendingDeletion)
                    }) { Text(stringResource(R.string.database_delete_refinement)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteAutoRefinement = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
        val sourcePendingDeletion = pendingDeleteSource
        if (sourcePendingDeletion != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteSource = null },
                title = { Text(stringResource(R.string.database_delete_source_title)) },
                text = {
                    Text(
                        stringResource(R.string.database_delete_source_detail, sourcePendingDeletion.name)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingDeleteSource = null
                        onDeleteSource(sourcePendingDeletion)
                    }) { Text(stringResource(R.string.common_delete)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteSource = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
        val segmentPendingDeletion = pendingDeleteSourceSegment
        if (segmentPendingDeletion != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteSourceSegment = null },
                title = { Text(stringResource(R.string.database_delete_segment_title, segmentPendingDeletion.radioType)) },
                text = {
                    Text(stringResource(R.string.database_delete_segment_detail, segmentPendingDeletion.dayKey, segmentPendingDeletion.radioType))
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingDeleteSourceSegment = null
                        onDeleteSourceSegment(segmentPendingDeletion)
                    }) { Text(stringResource(R.string.database_delete_record)) }
                },
                dismissButton = { TextButton(onClick = { pendingDeleteSourceSegment = null }) { Text(stringResource(R.string.common_cancel)) } }
            )
        }
        val dayPendingDeletion = pendingDeleteSourceDay
        if (dayPendingDeletion != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteSourceDay = null },
                title = { Text(stringResource(R.string.database_delete_day_title, dayPendingDeletion.dayKey)) },
                text = {
                    Text(stringResource(R.string.database_delete_day_detail))
                },
                confirmButton = {
                    TextButton(onClick = {
                        pendingDeleteSourceDay = null
                        onDeleteSourceDay(dayPendingDeletion)
                    }) { Text(stringResource(R.string.database_delete_day)) }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteSourceDay = null }) { Text(stringResource(R.string.common_cancel)) }
                }
            )
        }
        } else if (dataSource == DatabaseDataSource.PASSIVE) {
            val passiveSources = sources.filter { it.name.startsWith("Clear GPS · пассивная запись ·") }
                .sortedByDescending { it.createdAt }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text(stringResource(R.string.database_passive_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.database_passive_detail),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
                if (passiveSources.isEmpty()) {
                    EmptyState(stringResource(R.string.database_passive_empty_title), stringResource(R.string.database_passive_empty_detail))
                } else {
                    passiveSources.forEach { source ->
                        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp), color = colors.surfaceContainerHigh) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(source.name, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            stringResource(R.string.database_passive_counts, source.radioCount, source.observationCount, dateTime(source.createdAt)),
                                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                                        )
                                    }
                                    Switch(checked = source.enabled, onCheckedChange = { onSetSourceEnabled(source, it) })
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onExportSource(source) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.ImportExport, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.common_export))
                                    }
                                    OutlinedButton(onClick = { pendingPassiveSourceDeletion = source }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.DeleteOutline, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.database_delete_day))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val passivePending = pendingPassiveSourceDeletion
            if (passivePending != null) {
                AlertDialog(
                    onDismissRequest = { pendingPassiveSourceDeletion = null },
                    title = { Text(stringResource(R.string.database_passive_delete_title)) },
                    text = {
                        Text(stringResource(R.string.database_passive_delete_detail, passivePending.name))
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingPassiveSourceDeletion = null
                            onDeleteSource(passivePending)
                        }) { Text(stringResource(R.string.database_delete_day)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingPassiveSourceDeletion = null }) { Text(stringResource(R.string.common_cancel)) }
                    }
                )
            }
        } else if (dataSource == DatabaseDataSource.BEACONDB) {
            BeaconDbDatabaseContent(
                modifier = Modifier.fillMaxWidth(),
                enabled = beaconDbEnabled,
                loading = beaconDbLoading,
                result = beaconDbResult,
                message = beaconDbMessage,
                onLookup = onBeaconDbLookup,
                onPublishAsMock = onPublishBeaconDbLocation,
                onOpenSettings = onOpenBeaconDbSettings
            )
        } else {
            Text(
                "Этот источник отключён.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
    if (pointFilterDialogExpanded) {
        AlertDialog(
            onDismissRequest = { pointFilterDialogExpanded = false },
            title = { Text(stringResource(R.string.database_filter_dialog_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.database_min_sightings, draftMinimumSightings.toInt()))
                    Slider(
                        value = draftMinimumSightings,
                        onValueChange = { draftMinimumSightings = it },
                        valueRange = 1f..100f,
                        steps = 98
                    )
                    Text(
                        stringResource(R.string.database_filter_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pointFilterDialogExpanded = false
                    onMinimumSightings(draftMinimumSightings.toInt())
                }) { Text(stringResource(R.string.database_apply)) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        draftMinimumSightings = 1f
                        pointFilterDialogExpanded = false
                        onMinimumSightings(1)
                    }) { Text(stringResource(R.string.database_reset)) }
                    TextButton(onClick = { pointFilterDialogExpanded = false }) { Text(stringResource(R.string.common_cancel)) }
                }
            }
        )
    }
}

@Composable
internal fun RadioSourceRow(
    source: RadioSourceRecord,
    days: List<RadioSourceDayRecord>,
    segments: List<RadioSourceSegmentRecord>,
    daysExpanded: Boolean,
    expandedDayKeys: Set<String>,
    onToggleDays: () -> Unit,
    onToggleDaySegments: (RadioSourceDayRecord) -> Unit,
    onEnabled: (Boolean) -> Unit,
    onTrustWeight: (Double) -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onExportDay: (RadioSourceDayRecord) -> Unit,
    onDeleteDay: (RadioSourceDayRecord) -> Unit,
    onSetSegmentEnabled: (RadioSourceSegmentRecord, Boolean) -> Unit,
    onSetSegmentTrustWeight: (RadioSourceSegmentRecord, Double) -> Unit,
    onExportSegment: (RadioSourceSegmentRecord) -> Unit,
    onDeleteSegment: (RadioSourceSegmentRecord) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var trustWeight by remember(source.id, source.trustWeight) {
        mutableStateOf(source.trustWeight.toFloat().coerceIn(0f, 1f))
    }
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainerHigh
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(source.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.database_source_type, when (source.kind) {
                            "local" -> stringResource(R.string.database_source_local)
                            "wigle" -> "WiGLE"
                            "custom" -> when {
                                source.name.startsWith("Clear GPS · пассивная запись ·") -> stringResource(R.string.database_source_passive)
                                source.name.startsWith("BeaconDB · автоуточнение ·") -> stringResource(R.string.database_source_beacon_auto)
                                source.name.startsWith("OpenCellID · автоуточнение ·") -> stringResource(R.string.database_source_opencell_auto)
                                else -> stringResource(R.string.database_source_custom)
                            }
                            "beacondb" -> "BeaconDB"
                            else -> source.kind
                        }),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.database_source_count, source.radioCount, source.observationCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        stringResource(R.string.database_source_added, dateTime(source.createdAt), dateTime(source.lastSeen)),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
                Checkbox(checked = source.enabled, onCheckedChange = onEnabled, enabled = source.kind != "local")
            }
            Text(
                if (source.enabled) stringResource(R.string.database_source_enabled) else stringResource(R.string.database_source_disabled),
                style = MaterialTheme.typography.bodySmall,
                color = if (source.enabled) colors.primary else colors.onSurfaceVariant
            )
            if (source.kind == "local") {
                Text(
                    stringResource(R.string.database_source_local_immutable),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            } else {
                Text(
                    stringResource(R.string.database_source_trust_weight, String.format(Locale.ROOT, "%.0f%%", trustWeight * 100f)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Slider(
                    value = trustWeight,
                    onValueChange = { trustWeight = it.coerceIn(0f, 1f) },
                    onValueChangeFinished = { onTrustWeight(trustWeight.toDouble()) },
                    valueRange = 0f..1f,
                    steps = 9
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onExport,
                        enabled = source.radioCount > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text(stringResource(R.string.database_source_export_csv)) }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.database_source_delete)) }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            TextButton(onClick = onToggleDays) {
                Text(if (daysExpanded) stringResource(R.string.database_source_hide_days, days.size) else stringResource(R.string.database_source_show_days, days.size))
            }
            if (daysExpanded) {
                if (days.isEmpty()) {
                    Text(stringResource(R.string.database_source_days_empty),
                        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(days, key = { it.dayKey }) { day ->
                            val expandedKey = source.id.toString() + ":" + day.dayKey
                            val daySegments = segments.filter { it.dayKey == day.dayKey }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = colors.surface
                            ) {
                                Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Text(day.dayKey, fontWeight = FontWeight.SemiBold)
                                            Text(stringResource(R.string.database_source_day_counts, day.observationCount, day.radioCount),
                                                style = MaterialTheme.typography.bodySmall)
                                            Text(stringResource(R.string.database_source_day_radio_counts, day.wifiObservations, day.cellObservations, day.bleObservations),
                                                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            TextButton(onClick = { onExportDay(day) }) { Text("CSV") }
                                            TextButton(onClick = { onDeleteDay(day) }) { Text(stringResource(R.string.database_delete_day)) }
                                        }
                                    }
                                    TextButton(onClick = { onToggleDaySegments(day) }) {
                                        Text(if (expandedKey in expandedDayKeys) stringResource(R.string.database_source_hide_records, daySegments.size) else stringResource(R.string.database_source_records_by_type, daySegments.size))
                                    }
                                    if (expandedKey in expandedDayKeys) {
                                        if (daySegments.isEmpty()) {
                                            Text(stringResource(R.string.database_source_records_empty), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        } else {
                                            daySegments.forEach { segment ->
                                                RadioSourceSegmentRow(
                                                    segment = segment,
                                                    onEnabled = { enabled -> onSetSegmentEnabled(segment, enabled) },
                                                    onTrustWeight = { weight -> onSetSegmentTrustWeight(segment, weight) },
                                                    onExport = { onExportSegment(segment) },
                                                    onDelete = { onDeleteSegment(segment) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
internal fun RadioSourceSegmentRow(
    segment: RadioSourceSegmentRecord,
    onEnabled: (Boolean) -> Unit,
    onTrustWeight: (Double) -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var weight by remember(segment.sourceId, segment.dayKey, segment.radioType, segment.trustWeight) {
        mutableStateOf(segment.trustWeight.toFloat().coerceIn(0f, 1f))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceContainerHigh
    ) {
        Column(Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        when (segment.radioType) {
                            "wifi" -> "Wi‑Fi"
                            "cell" -> stringResource(R.string.database_segment_type_cell)
                            "ble" -> "Bluetooth LE"
                            else -> segment.radioType
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(stringResource(R.string.database_segment_count, segment.radioCount, segment.observationCount),
                        style = MaterialTheme.typography.bodySmall)
                    Text(stringResource(R.string.database_segment_rssi, segment.minRssi, segment.maxRssi),
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                Checkbox(checked = segment.enabled, onCheckedChange = onEnabled)
            }
            Text(
                stringResource(R.string.database_segment_trust, String.format(Locale.ROOT, "%.0f%%", weight * 100f), if (segment.enabled) stringResource(R.string.database_segment_enabled) else stringResource(R.string.database_segment_disabled)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Slider(
                value = weight,
                onValueChange = { weight = it.coerceIn(0f, 1f) },
                onValueChangeFinished = { onTrustWeight(weight.toDouble()) },
                valueRange = 0f..1f,
                steps = 9
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onExport,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) { Text("CSV") }
                TextButton(onClick = onDelete) { Text(stringResource(R.string.database_segment_delete)) }
            }
        }
    }
}

@Composable
internal fun FusionSourceToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
internal fun OpenCellIdDatabaseContent(
    modifier: Modifier = Modifier,
    records: List<OpenCellIdCellRecord>,
    keyConfigured: Boolean,
    keyInput: String,
    enabled: Boolean,
    loading: Boolean,
    message: String,
    onKeyInput: (String) -> Unit,
    onSaveKey: () -> Unit,
    onForgetKey: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onLookup: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val usage = OpenCellIdUsageBudget.snapshot(context)
    Column(modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.opencellid_title),
                    fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.opencellid_description),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                )
            }
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainer) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.opencellid_manual_requests), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.opencellid_manual_detail),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Switch(checked = enabled, onCheckedChange = onEnabled, enabled = !loading)
                }
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = onKeyInput,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.opencellid_key_label)) },
                    placeholder = { Text(if (keyConfigured) stringResource(R.string.opencellid_key_saved_placeholder) else stringResource(R.string.opencellid_key_placeholder)) },
                    visualTransformation = PasswordVisualTransformation()
                )
                Text(
                    if (keyConfigured) stringResource(R.string.opencellid_key_encrypted)
                    else stringResource(R.string.opencellid_key_missing),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = onSaveKey,
                        enabled = keyInput.isNotBlank() && !loading,
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)
                    ) { Text(if (keyConfigured) stringResource(R.string.opencellid_replace_key) else stringResource(R.string.opencellid_save_key)) }
                    TextButton(onClick = onForgetKey, enabled = keyConfigured && !loading) {
                        Text(stringResource(R.string.opencellid_delete_key))
                    }
                }
            }
        }
        FilledTonalButton(
            onClick = onLookup,
            enabled = enabled && keyConfigured && !loading,
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Outlined.Refresh, null)
            Spacer(Modifier.width(7.dp))
            Text(if (loading) stringResource(R.string.opencellid_loading) else stringResource(R.string.opencellid_find_current))
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(message, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), color = colors.surfaceContainer) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    stringResource(R.string.opencellid_usage, usage.requestsUsed, OpenCellIdUsageBudget.DAILY_APP_BUDGET, usage.requestsRemaining),
                    style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold
                )
                Text(
                    stringResource(R.string.opencellid_batch_limit, OpenCellIdLookupPolicy.MAX_LOOKUPS_PER_ACTION, 15),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
                )
                if (usage.serverLimitReached) {
                    Text(
                        stringResource(R.string.opencellid_server_quota),
                        style = MaterialTheme.typography.labelSmall, color = colors.error
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.opencellid_cached_count, records.size), fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://opencellid.org")))
            }) { Text("OpenCellID") }
        }
        if (records.isEmpty()) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = colors.surfaceContainer) {
                Text(stringResource(R.string.opencellid_empty),
                    Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                Modifier.fillMaxWidth().heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(records, key = { it.key.toString() }) { cell ->
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = colors.surfaceContainerHigh) {
                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.opencellid_cell_identity, cell.key.radio, cell.key.mcc, cell.key.mnc),
                                fontWeight = FontWeight.SemiBold)
                            Text(stringResource(R.string.opencellid_cell_area, cell.key.area, cell.key.cellId),
                                style = MaterialTheme.typography.bodySmall)
                            Text(String.format(Locale.US, "%.4f, %.4f", cell.latitude, cell.longitude),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                (cell.rangeMeters?.let { stringResource(R.string.opencellid_range, it) } ?: stringResource(R.string.opencellid_range_missing)) + stringResource(R.string.opencellid_samples, cell.samples),
                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                            )
                            Text(stringResource(R.string.opencellid_checked, dateTime(cell.checkedAtMillis)),
                                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Text(
            stringResource(R.string.opencellid_attribution),
            style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://creativecommons.org/licenses/by-sa/4.0/")))
            }) { Text(stringResource(R.string.opencellid_license)) }
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://docs.opencellid.org/docs/attribution")))
            }) { Text(stringResource(R.string.opencellid_attribution_terms)) }
        }
    }
}

@Composable
internal fun BeaconDbDatabaseContent(
    modifier: Modifier = Modifier,
    enabled: Boolean,
    loading: Boolean,
    result: BeaconDbLookupResult?,
    message: String,
    onLookup: () -> Unit,
    onPublishAsMock: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerHigh) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(stringResource(R.string.beacondb_title), fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.beacondb_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
        if (!enabled) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainer) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.beacondb_disabled_title), fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.beacondb_disabled_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.Settings, null)
                        Spacer(Modifier.width(7.dp))
                        Text(stringResource(R.string.beacondb_settings))
                    }
                }
            }
        } else {
            FilledTonalButton(
                onClick = onLookup,
                enabled = !loading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Outlined.Refresh, null)
                Spacer(Modifier.width(7.dp))
                Text(if (loading) stringResource(R.string.beacondb_loading) else stringResource(R.string.beacondb_lookup))
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            if (result != null) {
                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerHigh) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            if (result.success) stringResource(R.string.beacondb_result_success) else stringResource(R.string.beacondb_result_other),
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                        val coordinate = result.coordinate
                        if (coordinate != null) {
                            Text(
                                String.format(Locale.US, "%.6f, %.6f", coordinate.latitude, coordinate.longitude),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.beacondb_accuracy, coordinate.accuracyMeters.toInt()),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            if (result.fromCache) {
                                val cacheAge = if (result.cacheAgeMillis < 1_000L) {
                                    stringResource(R.string.beacondb_cache_age_under1)
                                } else {
                                    stringResource(R.string.beacondb_cache_age_seconds, result.cacheAgeMillis / 1_000L)
                                }
                                Text(
                                    stringResource(R.string.beacondb_cache_age, cacheAge),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onPublishAsMock,
                                enabled = !loading,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.GpsFixed, null)
                                Spacer(Modifier.width(7.dp))
                                Text(stringResource(R.string.beacondb_publish_mock))
                            }
                            Text(
                                stringResource(R.string.beacondb_publish_detail),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        } else {
                            Text(stringResource(R.string.beacondb_no_coordinates), style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant)
                        }
                        Text(
                            stringResource(R.string.beacondb_request_counts, result.wifiAccessPoints.size, result.bluetoothBeacons.size, result.cells.size, if (result.unsupportedCellCount > 0) stringResource(R.string.beacondb_unsupported_cells, result.unsupportedCellCount) else ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                        if (result.queriedAtMillis > 0L) {
                            Text(stringResource(R.string.beacondb_request_time, dateTime(result.queriedAtMillis)),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant)
                        }
                    }
                }
                if (result.cells.isNotEmpty() || result.wifiAccessPoints.isNotEmpty() ||
                    result.bluetoothBeacons.isNotEmpty()
                ) {
                    Text(stringResource(R.string.beacondb_radio_heading),
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.beacondb_radio_detail),
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    LazyColumn(
                        Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (result.wifiAccessPoints.isNotEmpty()) {
                            item { Text(stringResource(R.string.beacondb_wifi_heading, result.wifiAccessPoints.size), style = MaterialTheme.typography.labelLarge, color = colors.primary) }
                            items(result.wifiAccessPoints, key = { "wifi:" + it.identifier }) { point ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), color = colors.surfaceContainerHigh) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Wifi, null, tint = colors.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(point.macAddress, fontWeight = FontWeight.SemiBold)
                                            Text((point.frequencyMhz?.let { "${it} MHz · " } ?: "") +
                                                (point.ageMillis?.let { stringResource(R.string.beacondb_signal_age, it / 1_000) } ?: stringResource(R.string.beacondb_signal_age_unknown)),
                                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                        Text(stringResource(R.string.beacondb_signal_strength, point.signalStrength),
                                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (result.bluetoothBeacons.isNotEmpty()) {
                            item { Text(stringResource(R.string.beacondb_ble_heading, result.bluetoothBeacons.size), style = MaterialTheme.typography.labelLarge, color = colors.primary) }
                            items(result.bluetoothBeacons, key = { "ble:" + it.identifier }) { beacon ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), color = colors.surfaceContainerHigh) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Bluetooth, null, tint = colors.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(beacon.macAddress, fontWeight = FontWeight.SemiBold)
                                            Text(beacon.ageMillis?.let { stringResource(R.string.beacondb_signal_age, it / 1_000) } ?: stringResource(R.string.beacondb_signal_age_unknown),
                                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                        }
                                        Text(stringResource(R.string.beacondb_signal_strength, beacon.signalStrength),
                                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                        if (result.cells.isNotEmpty()) {
                            item { Text(stringResource(R.string.beacondb_cells_heading, result.cells.size), style = MaterialTheme.typography.labelLarge, color = colors.primary) }
                            items(result.cells, key = { "cell:" + it.identifier }) { cell ->
                                Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(13.dp), color = colors.surfaceContainerHigh) {
                                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.SignalCellularAlt, null, tint = colors.primary)
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(stringResource(R.string.beacondb_cell_identity, cell.radioType.uppercase(), cell.mobileCountryCode, cell.mobileNetworkCode),
                                                fontWeight = FontWeight.SemiBold)
                                            Text(stringResource(R.string.beacondb_cell_area, cell.locationAreaCode, cell.cellId),
                                                style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(cell.signalStrength.toString() + " dBm",
                                            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

@Composable
internal fun RadioPointRow(
    point: RadioPointRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleteAutoRefinement: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val hasAutoRefinement = point.positionSource == "beacondb-auto-refined" ||
        point.positionSource == "opencellid-auto-refined"
    val typeLabel = when (point.type) { "wifi" -> "Wi‑Fi"; "cell" -> stringResource(R.string.radio_point_cell_type); else -> "Bluetooth LE" }
    Surface(onClick = onEdit, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(17.dp), color = colors.surfaceContainerHigh) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = when (point.type) {
                "wifi" -> Color(0xFFD7F5E1); "cell" -> Color(0xFFF1DFFF); else -> Color(0xFFFFE8BE)
            }, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(when (point.type) {
                        "wifi" -> Icons.Outlined.Wifi
                        "cell" -> Icons.Outlined.SignalCellularAlt
                        else -> Icons.Outlined.Bluetooth
                    }, null, tint = Color(0xFF263248))
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(point.label.ifBlank { point.ssid.ifBlank { typeLabel + " · " + point.identifier.takeLast(11) } },
                    fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (point.type == "wifi" && point.ssid.isNotBlank()) {
                    Text("SSID: " + point.ssid, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(stringResource(R.string.radio_point_count_line, typeLabel + " · " + point.identifier, point.rssi, point.sightings),
                    style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(if (point.latitude != null && point.longitude != null)
                    String.format(Locale.US, "%.5f, %.5f", point.latitude, point.longitude)
                else stringResource(R.string.radio_point_no_coordinates), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                if (point.notes.isNotBlank()) Text(point.notes, style = MaterialTheme.typography.labelSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
            }
            Column {
                IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) { Icon(Icons.Outlined.Edit, stringResource(R.string.radio_point_details_cd)) }
                if (hasAutoRefinement) {
                    IconButton(onClick = onDeleteAutoRefinement, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.radio_point_delete_refinement_cd))
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.radio_point_delete_cd)) }
            }
        }
    }
}

@Composable
internal fun PointEditDialog(
    point: RadioPointRecord, onDismiss: () -> Unit,
    onSave: (String, String, String, Double?, Double?, Double?) -> Unit
) {
    var label by remember(point.id) { mutableStateOf(point.label) }
    var ssid by remember(point.id) { mutableStateOf(point.ssid) }
    var notes by remember(point.id) { mutableStateOf(point.notes) }
    var lat by remember(point.id) { mutableStateOf(point.latitude?.toString().orEmpty()) }
    var lon by remember(point.id) { mutableStateOf(point.longitude?.toString().orEmpty()) }
    var accuracy by remember(point.id) { mutableStateOf(point.accuracyMeters?.toString().orEmpty()) }
    var error by remember(point.id) { mutableStateOf("") }
    val bothCoordinatesMessage = stringResource(R.string.point_edit_both_coordinates)
    val coordinateRangeMessage = stringResource(R.string.point_edit_range_error)
    val accuracyMessage = stringResource(R.string.point_edit_accuracy_error)
    AlertDialog(
        onDismissRequest = onDismiss, title = { Text(stringResource(R.string.point_edit_title)) },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        text = {
            Column(Modifier.heightIn(max = 470.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(point.identifier, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (point.type == "wifi") {
                    OutlinedTextField(value = ssid, onValueChange = { ssid = it.take(100) },
                        label = { Text("SSID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(value = label, onValueChange = { label = it.take(100) }, label = { Text(stringResource(R.string.point_edit_label)) }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it.take(1_000) }, label = { Text(stringResource(R.string.point_edit_notes)) }, minLines = 2)
                OutlinedTextField(value = lat, onValueChange = { lat = it }, label = { Text(stringResource(R.string.point_edit_latitude)) }, singleLine = true)
                OutlinedTextField(value = lon, onValueChange = { lon = it }, label = { Text(stringResource(R.string.point_edit_longitude)) }, singleLine = true)
                OutlinedTextField(value = accuracy, onValueChange = { accuracy = it }, label = { Text(stringResource(R.string.point_edit_accuracy)) }, singleLine = true)
                if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val latitude = lat.trim().takeIf { it.isNotBlank() }?.replace(',', '.')?.toDoubleOrNull()
                val longitude = lon.trim().takeIf { it.isNotBlank() }?.replace(',', '.')?.toDoubleOrNull()
                val acc = accuracy.trim().takeIf { it.isNotBlank() }?.replace(',', '.')?.toDoubleOrNull()
                if ((latitude == null) != (longitude == null)) error = bothCoordinatesMessage
                else if (latitude != null && (!latitude.isFinite() || latitude !in -90.0..90.0 ||
                        longitude == null || !longitude.isFinite() || longitude !in -180.0..180.0)) error = coordinateRangeMessage
                else if (acc != null && (!acc.isFinite() || acc <= 0.0)) error = accuracyMessage
                else onSave(label, ssid, notes, latitude, longitude, acc)
            }) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RadioPointPlaceSheet(
    points: List<RadioPointRecord>,
    onDismiss: () -> Unit,
    onSelect: (RadioPointRecord) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.radio_place_title), style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold)
                    val sharedMldMac = points.mapNotNull { it.wifiMldMac?.lowercase() }.distinct()
                    val oneWifi7Device = points.size > 1 && points.all { it.type == "wifi" } &&
                        sharedMldMac.size == 1 && points.all { it.wifiMldMac?.equals(sharedMldMac.single(), true) == true }
                    Text(
                        if (oneWifi7Device) {
                            stringResource(R.string.radio_place_mlo_detail)
                        } else {
                            stringResource(R.string.radio_place_choose_count, points.size)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.radio_place_close))
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                items(points, key = { it.id }) { point ->
                    val kind = when (point.type) {
                        "wifi" -> "Wi‑Fi"
                        "cell" -> stringResource(R.string.radio_point_cell_tower)
                        else -> "Bluetooth LE"
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(point) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                when (point.type) {
                                    "wifi" -> Icons.Outlined.Wifi
                                    "cell" -> Icons.Outlined.SignalCellularAlt
                                    else -> Icons.Outlined.Bluetooth
                                },
                                contentDescription = null,
                                tint = colors.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    point.ssid.ifBlank { point.label.ifBlank { kind } },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$kind · ${point.identifier}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                stringResource(R.string.radio_point_sightings, point.sightings),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun wifiFrequencyBandLabel(frequencyMHz: Int): String? = when (frequencyMHz) {
    in 2_400..2_500 -> stringResource(R.string.wifi_band_2_4)
    in 4_900..5_900 -> stringResource(R.string.wifi_band_5)
    in 5_925..7_125 -> stringResource(R.string.wifi_band_6)
    else -> null
}

@Composable
internal fun RadioPointDetailsSheet(
    modifier: Modifier = Modifier,
    maxSheetHeight: Dp,
    onSheetTopInWindowChanged: (Int) -> Unit,
    point: RadioPointRecord,
    observations: List<RadioPointObservation>,
    center: RadioPointCenter?,
    groundTruth: TransmitterGroundTruth?,
    selectedObservationId: Long?,
    wifiNetworkGroup: WifiNetworkGroupRecord?,
    wifiNetworkCandidates: List<WifiNetworkCandidate>,
    onDismiss: () -> Unit,
    onSetTransmitterLocation: () -> Unit,
    onConfirmWifiCandidate: (Long) -> Unit,
    onRemoveWifiNetworkGroup: () -> Unit,
    onOpenWifiNetworkMember: (Long) -> Unit,
    onEdit: () -> Unit,
    onObservationSelected: (Long) -> Unit,
    onObservationLongClick: (RadioPointObservation) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val kind = when (point.type) {
        "wifi" -> "Wi‑Fi"
        "cell" -> stringResource(R.string.radio_point_cell_tower)
        else -> "Bluetooth LE"
    }
    val pointIcon = when (point.type) {
        "wifi" -> Icons.Outlined.Wifi
        "cell" -> Icons.Outlined.SignalCellularAlt
        else -> Icons.Outlined.Bluetooth
    }
    val iconContainer = when (point.type) {
        "wifi" -> colors.primaryContainer
        "cell" -> colors.secondaryContainer
        else -> colors.tertiaryContainer
    }
    val iconTint = when (point.type) {
        "wifi" -> colors.onPrimaryContainer
        "cell" -> colors.onSecondaryContainer
        else -> colors.onTertiaryContainer
    }

    // This is a non-modal bottom panel rather than a full-screen modal sheet.
    // Only the visible card consumes touches, so MapLibre remains interactive above it.
    AnimatedVisibility(
        visible = true,
        modifier = modifier,
        enter = slideInVertically(
            initialOffsetY = { fullHeight -> fullHeight },
            animationSpec = tween(220)
        ) + fadeIn(animationSpec = tween(180)),
        label = "radio-point-details-panel"
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .onGloballyPositioned { coordinates ->
                    onSheetTopInWindowChanged(coordinates.positionInWindow().y.roundToInt())
                },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.surfaceContainerLow,
            tonalElevation = 1.dp,
            shadowElevation = 8.dp
        ) {
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            Box(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.width(32.dp).height(4.dp),
                    shape = RoundedCornerShape(50),
                    color = colors.outlineVariant
                ) {}
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.primaryContainer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 14.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(17.dp),
                        color = iconContainer,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                pointIcon,
                                contentDescription = kind,
                                tint = iconTint,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            point.ssid.ifBlank { point.label.ifBlank { kind } },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.surface.copy(alpha = 0.72f)
                            ) {
                                Text(
                                    kind,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurface
                                )
                            }
                            Text(
                                stringResource(R.string.radio_point_sightings, point.sightings),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.radio_details_close),
                            tint = colors.onPrimaryContainer
                        )
                    }
                }
            }
            HorizontalDivider(color = colors.outlineVariant)
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                item(key = "transmitter-ground-truth-action") {
                    FilledTonalButton(
                        onClick = onSetTransmitterLocation,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                        shape = RoundedCornerShape(18.dp),
                        enabled = point.type in setOf("wifi", "cell", "ble")
                    ) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.radio_details_set_physical), fontWeight = FontWeight.SemiBold)
                    }
                }
                item(key = "summary") {
                    Surface(
                        Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceContainer
                    ) {
                        Column(
                            Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.secondaryContainer,
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.onSecondaryContainer)
                                    }
                                }
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    stringResource(R.string.radio_details_network_info),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.secondaryContainer
                                ) {
                                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("RSSI", style = MaterialTheme.typography.labelMedium, color = colors.onSecondaryContainer)
                                        Text(
                                            "${point.rssi} dBm",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onSecondaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.tertiaryContainer
                                ) {
                                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Пик сигнала", style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer)
                                        Text(
                                            "${point.peakRssi} dBm",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                            Text("MAC / ID: " + point.identifier, style = MaterialTheme.typography.bodySmall)
                            if (point.type == "wifi") {
                                Text("SSID: " + point.ssid.ifBlank { stringResource(R.string.radio_details_ssid_unknown) })
                            }
                            if (point.frequency > 0) Text(stringResource(R.string.radio_details_last_frequency, point.frequency))
                            val frequencies = observations.map { it.frequency }.filter { it > 0 }.distinct().sorted()
                            if (point.type == "wifi" && frequencies.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.radio_details_frequencies, frequencies.joinToString(" / ") { "$it MHz" }),
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    stringResource(R.string.radio_details_bands, frequencies.mapNotNull { wifiFrequencyBandLabel(it) }.distinct().joinToString(", ")),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            if (point.type == "wifi" && !point.wifiMldMac.isNullOrBlank()) {
                                Text("MLD MAC (Wi-Fi 7): " + point.wifiMldMac, fontWeight = FontWeight.SemiBold)
                                Text(
                                    stringResource(R.string.radio_details_mlo),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            if (groundTruth != null) {
                                Text(stringResource(R.string.radio_details_reference), fontWeight = FontWeight.SemiBold, color = colors.primary)
                                Text(String.format(Locale.US, "%.6f, %.6f", groundTruth.latitude, groundTruth.longitude), style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.radio_details_manual_accuracy, (groundTruth.accuracyMeters ?: 25.0).toInt()), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            Text(
                                stringResource(R.string.radio_details_saved_source, point.positionSource),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            if (point.notes.isNotBlank()) Text(stringResource(R.string.radio_details_notes, point.notes))
                            HorizontalDivider(color = colors.outlineVariant)
                            if (center != null) {
                                Text(
                                    stringResource(R.string.radio_details_observation_center),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                                Text(
                                    String.format(Locale.US, "%.6f, %.6f", center.latitude, center.longitude),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    stringResource(R.string.radio_details_center_samples, center.sampleCount, center.accuracyMeters.toInt()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.radio_details_center_explainer),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            } else if (point.latitude != null && point.longitude != null) {
                                Text(
                                    stringResource(R.string.radio_details_saved_coordinate),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                                Text(
                                    String.format(Locale.US, "%.6f, %.6f", point.latitude, point.longitude),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    stringResource(R.string.radio_details_insufficient_history),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    stringResource(R.string.radio_details_accuracy, point.accuracyMeters?.toInt()?.toString() ?: "—"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    stringResource(R.string.radio_details_coordinates_unknown),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                                Text(
                                    stringResource(R.string.radio_details_no_coordinates),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                if (point.type == "wifi" && wifiNetworkGroup != null) {
                    item(key = "wifi-network-group") {
                        Surface(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            color = colors.secondaryContainer
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.radio_details_wifi_network), fontWeight = FontWeight.SemiBold,
                                    color = colors.onSecondaryContainer)
                                Text(
                                    stringResource(R.string.radio_details_network_members, wifiNetworkGroup.label, wifiNetworkGroup.members.size),
                                    color = colors.onSecondaryContainer
                                )
                                Text(
                                    stringResource(R.string.radio_details_manual_link),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSecondaryContainer
                                )
                                wifiNetworkGroup.members.filter { it.id != point.id }.forEach { member ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(
                                                member.ssid.ifBlank { stringResource(R.string.radio_details_ssid_missing) },
                                                color = colors.onSecondaryContainer,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(member.identifier, color = colors.onSecondaryContainer,
                                                style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(onClick = { onOpenWifiNetworkMember(member.id) }) {
                                            Text(stringResource(R.string.radio_details_open))
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onRemoveWifiNetworkGroup,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.radio_details_detach)) }
                            }
                        }
                    }
                }
                if (point.type == "wifi" && wifiNetworkCandidates.isNotEmpty()) {
                    item(key = "wifi-network-candidates-title") {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(stringResource(R.string.radio_details_related_points), style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(R.string.radio_details_related_explainer),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                    items(wifiNetworkCandidates, key = { "wifi-candidate-${it.point.id}" }) { candidate ->
                        Surface(
                            Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surfaceContainerHigh
                        ) {
                            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            candidate.point.ssid.ifBlank { stringResource(R.string.radio_details_hidden_ssid) },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(candidate.point.identifier, style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant)
                                    }
                                    Text(
                                        stringResource(R.string.radio_details_score, candidate.score),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                candidate.reasons.forEach { reason ->
                                    Text("• " + reason, style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant)
                                }
                                FilledTonalButton(
                                    onClick = { onConfirmWifiCandidate(candidate.point.id) },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(stringResource(R.string.radio_details_confirm_network)) }
                            }
                        }
                    }
                }
                item(key = "observations-title") {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            stringResource(R.string.radio_details_observations_map, observations.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 3.dp)
                        )
                        Text(
                            stringResource(R.string.radio_details_observations_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                if (observations.isEmpty()) {
                    item(key = "observations-empty") {
                        EmptyState(
                            stringResource(R.string.radio_details_history_empty),
                            stringResource(R.string.radio_details_imported_no_history)
                        )
                    }
                } else {
                    items(observations, key = { it.id }) { observation ->
                        RadioPointObservationRow(
                            observation = observation,
                            selected = observation.id == selectedObservationId,
                            onClick = { onObservationSelected(observation.id) },
                            onLongClick = { onObservationLongClick(observation) }
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) { Text(stringResource(R.string.radio_details_close_button)) }
                FilledTonalButton(
                    onClick = onEdit,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.radio_details_edit))
                }
            }
        }
    }
}
}
@Composable
internal fun RadioPointObservationRow(
    observation: RadioPointObservation,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(15.dp),
        color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh
    ) {
        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (selected) Icons.Outlined.MyLocation else Icons.Outlined.History,
                    contentDescription = null,
                    tint = if (selected) colors.onSecondaryContainer else colors.primary
                )
                Spacer(Modifier.width(7.dp))
                Text(dateTime(observation.observedAt), fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text("${observation.rssi} dBm", style = MaterialTheme.typography.labelLarge,
                    color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
            if (observation.latitude != null && observation.longitude != null) {
                Text(String.format(Locale.US, "%.6f, %.6f", observation.latitude, observation.longitude),
                    style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.radio_observation_accuracy, observation.accuracyMeters?.toInt()?.toString() ?: "—"),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.radio_observation_no_coordinates),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (observation.frequency > 0) {
                Text(stringResource(R.string.radio_observation_frequency, observation.frequency),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Text(stringResource(R.string.radio_observation_position_source, observation.positionSource),
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
            Text(stringResource(R.string.radio_observation_data_source, observation.sourceName?.takeIf { it.isNotBlank() } ?: stringResource(R.string.radio_observation_local_source)),
                style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SpoofZoneEditorDialog(
    zone: SavedRiskZone,
    onDismiss: () -> Unit,
    onSave: (SavedRiskZone) -> Unit
) {
    val context = LocalContext.current
    val initial = remember(zone.id) {
        SpoofZoneEditorPolicy.parameters(zone)
            ?: SpoofZoneEditorPolicy.parameters(
                zone.copy(points = zone.points.take(3))
            )
    }
    var name by remember(zone.id) { mutableStateOf(zone.name) }
    var latitude by remember(zone.id) {
        mutableStateOf(initial?.latitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty())
    }
    var longitude by remember(zone.id) {
        mutableStateOf(initial?.longitude?.let { String.format(Locale.US, "%.6f", it) }.orEmpty())
    }
    var radius by remember(zone.id) {
        mutableStateOf(initial?.radiusMeters?.toInt()?.toString() ?: "500")
    }
    var enabled by remember(zone.id) { mutableStateOf(zone.enabled) }
    var error by remember(zone.id) { mutableStateOf<String?>(null) }
    val nameRequiredMessage = stringResource(R.string.zone_editor_name_required)
    val coordinatesInvalidMessage = stringResource(R.string.zone_editor_coordinates_invalid)
    val parametersInvalidMessage = stringResource(R.string.zone_editor_parameters_invalid)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.zone_editor_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.zone_editor_name)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it.take(24) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.zone_editor_latitude)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it.take(24) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.zone_editor_longitude)) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = radius,
                    onValueChange = { radius = it.filter { char -> char.isDigit() }.take(6) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.zone_editor_radius)) },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.zone_editor_active), modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text(
                    stringResource(R.string.zone_editor_shape_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val lat = latitude.trim().replace(',', '.').toDoubleOrNull()
                val lon = longitude.trim().replace(',', '.').toDoubleOrNull()
                val meters = radius.toDoubleOrNull()
                val zoneName = name.trim()
                when {
                    zoneName.isBlank() -> error = nameRequiredMessage
                    lat == null || lon == null || meters == null -> error = coordinatesInvalidMessage
                    else -> try {
                        val points = SpoofZoneEditorPolicy.circlePoints(lat, lon, meters)
                        onSave(zone.copy(name = zoneName, points = points, enabled = enabled))
                    } catch (validation: IllegalArgumentException) {
                        error = validation.message ?: parametersInvalidMessage
                    }
                }
            }) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

@Composable
internal fun ZonesScreen(
    zones: List<SavedRiskZone>, draftZone: List<ZonePoint>, mapTapMode: MapTapMode,
    airportAvoidanceEnabled: Boolean, airportRadiusMeters: Int, airportExclusions: String,
    airportCatalogOnlineEnabled: Boolean, airportCatalogAvailable: Boolean, airportCatalogStale: Boolean,
    airportCatalogCount: Int, airportCatalogUpdatedAt: Long, airportCatalogSource: String,
    airportCatalogRefreshing: Boolean,
    onAirportAvoidanceEnabled: (Boolean) -> Unit, onAirportRadiusMeters: (Int) -> Unit,
    onAirportExclusions: (String) -> Unit, onAirportCatalogOnlineEnabled: (Boolean) -> Unit,
    onRefreshAirportCatalog: () -> Unit,
    onStartDraw: () -> Unit, onSaveDraft: () -> Unit,
    onToggle: (SavedRiskZone, Boolean) -> Unit, onEdit: (SavedRiskZone) -> Unit,
    onExportJson: () -> Unit, onExportGeoJson: () -> Unit, onImport: () -> Unit,
    onDelete: (SavedRiskZone) -> Unit, onCancelDraw: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    // A stale/missing offline catalogue may use the read-only online fallback only after consent.
    LaunchedEffect(airportCatalogOnlineEnabled, airportCatalogAvailable, airportCatalogStale) {
        if (airportCatalogOnlineEnabled && (!airportCatalogAvailable || airportCatalogStale)) {
            onRefreshAirportCatalog()
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = ClearGpsUiTokens.ScreenHorizontalPadding,
                vertical = ClearGpsUiTokens.ScreenVerticalPadding
            ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(
                stringResource(R.string.zones_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                stringResource(R.string.zones_description),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomEnd = 18.dp, bottomStart = 18.dp),
            color = colors.primaryContainer
        ) {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primary.copy(alpha = 0.12f)
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        modifier = Modifier.padding(13.dp).size(28.dp),
                        tint = colors.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        zones.size.toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                    Text(
                        stringResource(R.string.zones_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onPrimaryContainer
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        zones.count { it.enabled }.toString(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onPrimaryContainer
                    )
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth().animateContentSize(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(16.dp), color = colors.secondaryContainer) {
                        Icon(
                            Icons.Outlined.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.padding(10.dp).size(23.dp),
                            tint = colors.onSecondaryContainer
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(R.string.zones_airports), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.zones_airport_detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(checked = airportAvoidanceEnabled, onCheckedChange = onAirportAvoidanceEnabled)
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (airportAvoidanceEnabled) colors.secondaryContainer.copy(alpha = 0.55f)
                    else colors.surfaceContainerHighest
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text(
                            stringResource(R.string.zones_airport_radius, airportRadiusMeters),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Slider(
                            value = airportRadiusMeters.toFloat(),
                            onValueChange = { onAirportRadiusMeters(it.toInt()) },
                            valueRange = SpoofZoneService.MIN_AIRPORT_RADIUS_METERS.toFloat()..
                                SpoofZoneService.MAX_AIRPORT_RADIUS_METERS.toFloat(),
                            steps = 19,
                            enabled = airportAvoidanceEnabled
                        )
                    }
                }

                OutlinedTextField(
                    value = airportExclusions,
                    onValueChange = onAirportExclusions,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.zones_icao_label)) },
                    placeholder = { Text(stringResource(R.string.zones_icao_placeholder)) },
                    supportingText = { Text(stringResource(R.string.zones_icao_support)) },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 3,
                    enabled = airportAvoidanceEnabled,
                    shape = RoundedCornerShape(18.dp)
                )

                HorizontalDivider(color = colors.outlineVariant)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(stringResource(R.string.zones_catalog_consent), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.zones_catalog_consent_detail),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = airportCatalogOnlineEnabled,
                        onCheckedChange = onAirportCatalogOnlineEnabled
                    )
                }

                val catalogStatus = when {
                    !airportCatalogAvailable -> stringResource(R.string.zones_catalog_missing)
                    airportCatalogStale -> stringResource(
                        R.string.zones_catalog_stale, airportCatalogCount, airportCatalogSource
                    )
                    else -> stringResource(
                        R.string.zones_catalog_available, airportCatalogCount, dateTime(airportCatalogUpdatedAt)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceContainerHighest
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = colors.onSurfaceVariant)
                        Spacer(Modifier.width(9.dp))
                        Text(
                            catalogStatus,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onRefreshAirportCatalog,
                    enabled = airportCatalogOnlineEnabled && !airportCatalogRefreshing,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (airportCatalogRefreshing) stringResource(R.string.zones_catalog_loading)
                        else stringResource(R.string.zones_catalog_refresh)
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.zones_draw_start), style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = onStartDraw,
                    modifier = Modifier.weight(1.15f).heightIn(min = 58.dp),
                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
                ) {
                    Icon(Icons.Outlined.EditLocationAlt, contentDescription = null)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        if (mapTapMode == MapTapMode.DRAW_ZONE) stringResource(R.string.zones_draw_enabled)
                        else stringResource(R.string.zones_draw_start)
                    )
                }
                FilledTonalButton(
                    onClick = onSaveDraft,
                    enabled = draftZone.size >= 3,
                    modifier = Modifier.weight(0.85f).heightIn(min = 58.dp),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 22.dp, bottomStart = 12.dp, bottomEnd = 22.dp)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.zones_save_draft, draftZone.size))
                }
            }
            AnimatedVisibility(visible = mapTapMode == MapTapMode.DRAW_ZONE) {
                Surface(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.tertiaryContainer
                ) {
                    Row(
                        Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                stringResource(R.string.zones_draft_points, draftZone.size),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onTertiaryContainer
                            )
                            Text(
                                stringResource(R.string.zones_cancel_drawing),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        TextButton(onClick = onCancelDraw) {
                            Text(stringResource(R.string.common_cancel), color = colors.onTertiaryContainer)
                        }
                    }
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = colors.surfaceContainerLow
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ImportExport, contentDescription = null, tint = colors.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.zones_exchange_title), style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    stringResource(R.string.zones_exchange_detail),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = onExportJson,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.zones_export_json)) }
                    FilledTonalButton(
                        onClick = onExportGeoJson,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp)
                    ) { Text(stringResource(R.string.zones_export_geojson)) }
                }
                OutlinedButton(
                    onClick = onImport,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Outlined.Storage, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.zones_import_geojson))
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.zones_title),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                zones.size.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = colors.onSurfaceVariant
            )
        }

        if (zones.isEmpty()) {
            EmptyState(stringResource(R.string.zones_empty_title), stringResource(R.string.zones_empty_detail))
        } else {
            zones.forEachIndexed { index, zone ->
                Surface(
                    Modifier.fillMaxWidth().animateContentSize(),
                    shape = when (index) {
                        0 -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                        zones.lastIndex -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 28.dp, bottomEnd = 28.dp)
                        else -> RoundedCornerShape(18.dp)
                    },
                    color = if (zone.enabled) colors.surfaceContainer else colors.surfaceContainerLow
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(15.dp),
                                color = if (zone.enabled) colors.primaryContainer else colors.surfaceContainerHighest
                            ) {
                                Icon(
                                    Icons.Outlined.Shield,
                                    contentDescription = null,
                                    modifier = Modifier.padding(10.dp).size(22.dp),
                                    tint = if (zone.enabled) colors.onPrimaryContainer else colors.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(zone.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    if (zone.enabled) stringResource(R.string.zones_vertices_enabled, zone.points.size)
                                    else stringResource(R.string.zones_vertices_disabled, zone.points.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Switch(checked = zone.enabled, onCheckedChange = { onToggle(zone, it) })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onEdit(zone) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.zones_edit))
                            }
                            OutlinedButton(
                                onClick = { onDelete(zone) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.zones_delete))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsScreen(
    hapticsEnabled: Boolean, hapticsIntensity: Float,
    onHapticsEnabled: (Boolean) -> Unit, onHapticsIntensity: (Float) -> Unit,
    onTestHaptics: () -> Unit,
    mode: PositionMode, useWifi: Boolean, useCells: Boolean, useBle: Boolean,
    showRadioPoints: Boolean, manualFallbackEnabled: Boolean, databaseFacts: String,
    statusPointCount: Int, statusObservationCount: Int, statusCellSiteCount: Int,
    statusCellSectorCount: Int, statusOpenCellIdRecordCount: Int, statusLastScanAt: Long,
    statusWifiCount: Int, statusCellCount: Int, statusBleCount: Int, statusRecordedCount: Int,
    statusScanMessage: String, statusMonitorEnabled: Boolean, statusMockOutputActive: Boolean,
    statusObd2Connected: Boolean, statusBeaconDbSourceEnabled: Boolean,
    statusOpenCellIdEnabled: Boolean, statusOpenCellIdKeyConfigured: Boolean,
    statusOpenCellIdAutoEnabled: Boolean, statusOpenStreetMapEnabled: Boolean,
    statusPassiveCaptureEnabled: Boolean, statusMapSourceTitle: String, statusCellMemoryModeTitle: String,
    wifiSsidBlacklist: String, onWifiSsidBlacklist: (String) -> Unit,
    detailedLogging: Boolean, diagnosticLogMaxKb: Int,
    algorithmRecording: Boolean, algorithmRecordingBytes: Long, algorithmRecordingCanStart: Boolean,
    onStartAlgorithmRecording: () -> Unit, onStopAlgorithmRecording: () -> Unit,
    onExportAlgorithmData: () -> Unit,
    beaconDbEnabled: Boolean,
    beaconDbAutoRefinementEnabled: Boolean,
    openCellIdLocalDbAutoLookupEnabled: Boolean,
    openStreetMapCellSiteLookupEnabled: Boolean,
    cellMemoryMode: CellIntelligenceMemoryMode,
    passiveRadioCaptureEnabled: Boolean,
    onBeaconDbAutoRefinementEnabled: (Boolean) -> Unit,
    onOpenCellIdLocalDbAutoLookupEnabled: (Boolean) -> Unit,
    onOpenStreetMapCellSiteLookupEnabled: (Boolean) -> Unit,
    onCellMemoryMode: (CellIntelligenceMemoryMode) -> Unit,
    onPassiveRadioCaptureEnabled: (Boolean) -> Unit,
    onBeaconDbEnabled: (Boolean) -> Unit,
    onDetailedLogging: (Boolean) -> Unit, onDiagnosticLogMaxKb: (Int) -> Unit,
    onViewDiagnosticLogs: () -> Unit, onClearDiagnosticLogs: () -> Unit,
    mapSource: MapSourceMode, mapThemeMode: MapThemeMode,
    onMapSource: (MapSourceMode) -> Unit, onMapThemeMode: (MapThemeMode) -> Unit,
    esriApiKeyConfigured: Boolean, esriApiKeyInput: String, esriApiKeyMessage: String,
    onEsriApiKeyInput: (String) -> Unit, onSaveEsriApiKey: () -> Unit, onForgetEsriApiKey: () -> Unit,
    scanIntervalSeconds: Int, adaptiveScan: Boolean, batteryProfile: BatteryProfile,
    powerSavingEnabled: Boolean, lowBatteryThresholdPercent: Int,
    publishLowAccuracy: Boolean, onPublishLowAccuracy: (Boolean) -> Unit,
    onMode: (PositionMode) -> Unit,
    onScanInterval: (Int) -> Unit, onScanIntervalFinished: () -> Unit,
    onAdaptiveScan: (Boolean) -> Unit, onBatteryProfile: (BatteryProfile) -> Unit,
    onPowerSavingEnabled: (Boolean) -> Unit,
    onLowBatteryThresholdPercent: (Int) -> Unit,
    onWifi: (Boolean) -> Unit, onCells: (Boolean) -> Unit, onBle: (Boolean) -> Unit,
    onShowPoints: (Boolean) -> Unit, onManualFallback: (Boolean) -> Unit, onManualAnchor: () -> Unit,
    onClearData: () -> Unit, onOpenLocationSettings: () -> Unit,
    onRequestBatteryOptimizationExemption: () -> Unit,
    onExportSettingsZoneBackup: () -> Unit, onImportSettingsZoneBackup: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val settingsScope = rememberCoroutineScope()
    var showStatusTab by remember { mutableStateOf(false) }
    var selectedSettingsCategory by remember { mutableStateOf<String?>(null) }
    var showCapabilitiesTab by remember { mutableStateOf(false) }
    var showVibrationOptions by remember { mutableStateOf(false) }
    var showSettingsZoneBackupImportConfirm by remember { mutableStateOf(false) }
    var showAlgorithmReports by remember { mutableStateOf(false) }
    var algorithmReportsText by remember { mutableStateOf("") }
    var showMapOptions by remember { mutableStateOf(false) }
    var showRadioOptions by remember { mutableStateOf(false) }
    var showAdvancedOptions by remember { mutableStateOf(false) }
    var showDiagnosticOptions by remember { mutableStateOf(false) }
    var showPrivacyOptions by remember { mutableStateOf(false) }
    var pendingDiagnosticLogMaxKb by remember(diagnosticLogMaxKb) { mutableStateOf(diagnosticLogMaxKb.toFloat()) }
    var pendingHapticsIntensity by remember(hapticsIntensity) { mutableStateOf(hapticsIntensity) }
    var pendingScanInterval by remember(scanIntervalSeconds) { mutableStateOf(scanIntervalSeconds.toFloat()) }
    var pendingLowBatteryThreshold by remember(lowBatteryThresholdPercent) {
        mutableStateOf(lowBatteryThresholdPercent.toFloat())
    }

    var settingsSearchQuery by remember { mutableStateOf("") }
    var pendingSearchTarget by remember { mutableStateOf<String?>(null) }
    var settingsRootY by remember { mutableStateOf(0f) }
    var sectionOffsets by remember { mutableStateOf(emptyMap<String, Int>()) }
    val settingsScrollState = rememberScrollState()
    val searchEntries = listOf(
            Triple(stringResource(R.string.settings_search_group_vibration), "тактильная отдача haptics вибромотор интенсивность", "vibration"),
            Triple(stringResource(R.string.settings_search_beacon_consent), "сеть интернет приватность отправка радиоданных согласие", "privacy"),
            Triple(stringResource(R.string.settings_search_beacon_wifi), "wifi вайфай точки сети автоматическое обновление", "privacy"),
            Triple(stringResource(R.string.settings_search_overpass), "osm вышки карты координаты запросы", "privacy"),
            Triple(stringResource(R.string.settings_search_passive), "фоновая запись наблюдения база данных", "privacy"),
            Triple(stringResource(R.string.settings_search_group_position), "авто gps радио геолокация источник координат", "position"),
            Triple(stringResource(R.string.settings_search_gps_only), "спутники gnss точность", "position"),
            Triple(stringResource(R.string.settings_search_radio_only), "соты wifi bluetooth без gps", "position"),
            Triple(stringResource(R.string.settings_search_map_source), "онлайн офлайн тайлы openfreemap спутник esri api ключ", "map"),
            Triple(stringResource(R.string.settings_search_esri_key), "спутниковые снимки гибрид карта токен", "map"),
            Triple(stringResource(R.string.settings_search_map_theme), "светлая темная системная оформление", "map"),
            Triple(stringResource(R.string.settings_search_wifi), "вайфай bssid rssi беспроводная сеть", "radio"),
            Triple(stringResource(R.string.settings_search_cells), "gsm wcdma lte nr 4g 5g сотовая связь", "radio"),
            Triple(stringResource(R.string.settings_search_ble), "ble bluetooth low energy маяки", "radio"),
            Triple(stringResource(R.string.settings_search_ssid), "имена wifi blacklist исключения шаблоны", "radio"),
            Triple(stringResource(R.string.settings_search_interval), "частота фикса секунд сканирование период", "radio"),
            Triple(stringResource(R.string.settings_search_adaptive), "адаптивное сканирование скорость автомобиль", "radio"),
            Triple(stringResource(R.string.settings_search_battery_profile), "eco normal max батарея расход", "radio"),
            Triple(stringResource(R.string.settings_search_background), "аккумулятор заряд выключенный экран", "radio"),
            Triple(stringResource(R.string.settings_search_low_battery), "проценты батареи аккумулятор", "radio"),
            Triple(stringResource(R.string.settings_search_low_accuracy), "погрешность координаты фикса", "radio"),
            Triple(stringResource(R.string.settings_search_radio_points), "показывать точки слой карта", "radio"),
            Triple(stringResource(R.string.settings_search_gnss), "спутники agc диапазоны барометр wifi rtt imu сенсоры", "device"),
            Triple(stringResource(R.string.settings_search_anchor), "резервная точка координаты карта", "advanced"),
            Triple(stringResource(R.string.settings_search_location), "разрешения местоположение android gps", "advanced"),
            Triple(stringResource(R.string.settings_search_background_battery), "оптимизация исключение фон службы", "advanced"),
            Triple(stringResource(R.string.settings_search_privacy), "beacondb osm данные", "advanced"),
            Triple(stringResource(R.string.settings_search_export), "резервная копия backup файл", "advanced"),
            Triple(stringResource(R.string.settings_search_import), "восстановление backup файл", "advanced"),
            Triple(stringResource(R.string.settings_search_delete_db), "очистка данные база хранения", "advanced"),
            Triple(stringResource(R.string.settings_search_logging), "диагностика журнал ошибки", "diagnostics"),
            Triple(stringResource(R.string.settings_search_log_size), "логи лимит килобайты хранение", "diagnostics"),
            Triple(stringResource(R.string.settings_search_view_logs), "журнал диагностика посмотреть", "diagnostics"),
            Triple(stringResource(R.string.settings_search_clear_logs), "удалить журнал диагностика", "diagnostics")
    )
    val normalizedSearch = settingsSearchQuery.trim()
    val filteredSearchEntries = remember(normalizedSearch) {
        val tokens = normalizedSearch.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) emptyList()
        else searchEntries.filter { entry ->
            val searchableText = "${entry.first} ${entry.second}"
            tokens.all { token -> searchableText.contains(token, ignoreCase = true) }
        }
    }
    fun recordSectionPosition(key: String, y: Float) {
        val offset = (y - settingsRootY + settingsScrollState.value).roundToInt()
        if (sectionOffsets[key] != offset) sectionOffsets = sectionOffsets + (key to offset)
    }
    fun openSearchTarget(target: String) {
        when (target) {
            "status" -> { showStatusTab = true; showCapabilitiesTab = false; selectedSettingsCategory = null }
            "device" -> { showStatusTab = false; showCapabilitiesTab = true; selectedSettingsCategory = null }
            else -> {
                showStatusTab = false
                showCapabilitiesTab = false
                selectedSettingsCategory = target
            }
        }
        settingsSearchQuery = ""
    }
    BackHandler(enabled = selectedSettingsCategory != null || showStatusTab || showCapabilitiesTab) {
        selectedSettingsCategory = null
        showStatusTab = false
        showCapabilitiesTab = false
    }

    val settingsSubpage = selectedSettingsCategory != null || showStatusTab || showCapabilitiesTab
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
                .onGloballyPositioned { settingsRootY = it.positionInRoot().y }
                .verticalScroll(settingsScrollState)
                .padding(horizontal = ClearGpsUiTokens.ScreenHorizontalPadding, vertical = ClearGpsUiTokens.ScreenVerticalPadding),
            verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)
        ) {
        if (settingsSubpage) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    selectedSettingsCategory = null
                    showStatusTab = false
                    showCapabilitiesTab = false
                    settingsSearchQuery = ""
                }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.settings_back))
                }
                Text(
                    when {
                        showStatusTab -> stringResource(R.string.settings_tab_status)
                        showCapabilitiesTab -> stringResource(R.string.settings_tab_capabilities)
                        else -> when (selectedSettingsCategory) {
                            "position" -> stringResource(R.string.settings_search_group_position)
                            "privacy" -> stringResource(R.string.settings_search_group_privacy)
                            "map" -> stringResource(R.string.settings_search_group_map)
                            "radio" -> stringResource(R.string.settings_search_group_radio)
                            "advanced" -> stringResource(R.string.settings_search_group_advanced)
                            "vibration" -> stringResource(R.string.settings_search_group_vibration)
                            else -> stringResource(R.string.settings_search_group_other)
                        }
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        if (showStatusTab) {
            AppStatusScreen(
                pointCount = statusPointCount,
                observationCount = statusObservationCount,
                cellSiteCount = statusCellSiteCount,
                cellSectorCount = statusCellSectorCount,
                openCellIdRecordCount = statusOpenCellIdRecordCount,
                lastScanAt = statusLastScanAt,
                wifiCount = statusWifiCount,
                cellCount = statusCellCount,
                bleCount = statusBleCount,
                recordedCount = statusRecordedCount,
                scanMessage = statusScanMessage,
                positionModeTitle = stringResource(positionModeTitleRes(mode)),
                monitorEnabled = statusMonitorEnabled,
                mockOutputActive = statusMockOutputActive,
                obd2Connected = statusObd2Connected,
                useWifi = useWifi,
                useCells = useCells,
                useBle = useBle,
                beaconDbConsentEnabled = beaconDbEnabled,
                beaconDbSourceEnabled = statusBeaconDbSourceEnabled,
                openCellIdEnabled = statusOpenCellIdEnabled,
                openCellIdKeyConfigured = statusOpenCellIdKeyConfigured,
                openCellIdAutoEnabled = statusOpenCellIdAutoEnabled,
                openStreetMapEnabled = statusOpenStreetMapEnabled,
                passiveCaptureEnabled = statusPassiveCaptureEnabled,
                mapSourceTitle = statusMapSourceTitle,
                cellMemoryModeTitle = statusCellMemoryModeTitle
            )
        } else if (showCapabilitiesTab) {
            DeviceCapabilitiesPanel()
        } else {

        Text(
            stringResource(R.string.settings_title),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = settingsSearchQuery,
            onValueChange = { settingsSearchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                AnimatedVisibility(
                    visible = settingsSearchQuery.isNotEmpty(),
                    enter = fadeIn(tween(120)) + androidx.compose.animation.scaleIn(initialScale = 0.75f, animationSpec = tween(160)),
                    exit = fadeOut(tween(90)) + androidx.compose.animation.scaleOut(targetScale = 0.75f, animationSpec = tween(120))
                ) {
                    IconButton(onClick = { settingsSearchQuery = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_search_clear))
                    }
                }
            },
            placeholder = { Text(stringResource(R.string.settings_search_placeholder)) },
        )
        AnimatedVisibility(
            visible = settingsSearchQuery.isNotBlank(),
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(160))
        ) {
            Surface(
                Modifier.fillMaxWidth().animateContentSize(animationSpec = tween(200)),
                shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (filteredSearchEntries.isEmpty()) stringResource(R.string.settings_search_no_results) else stringResource(R.string.settings_search_count, filteredSearchEntries.size),
                            style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { settingsSearchQuery = "" }) { Text(stringResource(R.string.common_cancel)) }
                    }
                    Crossfade(targetState = filteredSearchEntries, animationSpec = tween(160), label = "settings-search-results") { results ->
                        if (results.isEmpty()) {
                            Text(
                                stringResource(R.string.settings_search_hint),
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                results.forEach { result ->
                                    Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                            .clickable { openSearchTarget(result.third) }
                                            .padding(horizontal = 10.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(result.first, style = MaterialTheme.typography.bodyLarge)
                                            Text(
                                                when (result.third) {
                                                    "privacy" -> stringResource(R.string.settings_search_group_privacy)
                                                    "position" -> stringResource(R.string.settings_search_group_position)
                                                    "map" -> stringResource(R.string.settings_search_group_map)
                                                    "radio" -> stringResource(R.string.settings_search_group_radio)
                                                    "device" -> stringResource(R.string.settings_tab_capabilities)
                                                    "vibration" -> stringResource(R.string.settings_search_group_vibration)
                                                    "advanced" -> stringResource(R.string.settings_search_group_advanced)
                                                    else -> stringResource(R.string.settings_search_group_other)
                                                },
                                                style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant
                                            )
                                        }
                                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = stringResource(R.string.settings_search_open_section), tint = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }


        AnimatedVisibility(
            visible = settingsSearchQuery.isBlank(),
            enter = fadeIn(tween(220)) + expandVertically(expandFrom = Alignment.Top, animationSpec = tween(240)),
            exit = fadeOut(tween(140)) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(180))
        ) {
            Column(
                Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.GpsFixed,
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                title = stringResource(R.string.settings_search_group_position),
                summary = stringResource(R.string.position_desc_auto),
                expanded = false,
                onClick = { selectedSettingsCategory = "position" }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "position",
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(180))
        ) {
            if (selectedSettingsCategory == "position") Surface(
                Modifier.fillMaxWidth().onGloballyPositioned { recordSectionPosition("position", it.positionInRoot().y) },
                shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(stringResource(R.string.settings_search_group_position), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    PositionMode.values().forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { if (mode != item) onMode(item) }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(positionModeTitleRes(item)), fontWeight = FontWeight.Medium)
                                Text(
                                    when (item) {
                                        PositionMode.AUTO -> stringResource(R.string.position_desc_auto)
                                        PositionMode.GPS_ONLY -> stringResource(R.string.position_desc_gps)
                                        PositionMode.RADIO_ONLY -> stringResource(R.string.position_desc_radio)
                                        PositionMode.ANDROID_AUTO_ONLY -> stringResource(R.string.position_desc_android_auto)
                                        PositionMode.ANDROID_AUTO_RADIO -> stringResource(R.string.position_desc_android_radio)
                                        PositionMode.ANDROID_AUTO_GPS -> stringResource(R.string.position_desc_android_gps)
                                        PositionMode.AUTO_ALL -> stringResource(R.string.position_desc_all)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            RadioButton(selected = mode == item, onClick = { onMode(item) })
                        }
                    }
                }
            }
        }

        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Shield,
                shape = RoundedCornerShape(12.dp),
                title = stringResource(R.string.settings_search_group_privacy),
                summary = stringResource(R.string.settings_network_privacy_summary),
                expanded = selectedSettingsCategory == "privacy",
                onClick = { selectedSettingsCategory = "privacy" },
                onPositioned = { recordSectionPosition("privacy", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "privacy",
            enter = fadeIn(tween(180)) + expandVertically(expandFrom = Alignment.Top, animationSpec = tween(220)),
            exit = fadeOut(tween(120)) + shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = tween(180))
        ) {
        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                SettingSwitch(
                    stringResource(R.string.settings_beacon_consent_title),
                    stringResource(R.string.settings_beacon_consent_detail),
                    beaconDbEnabled,
                    onBeaconDbEnabled
                )
                Text(
                    stringResource(R.string.settings_beacon_fallback_detail),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
                SettingSwitch(
                    stringResource(R.string.settings_beacon_wifi_title),
                    stringResource(R.string.settings_beacon_wifi_detail),
                    beaconDbAutoRefinementEnabled,
                    onBeaconDbAutoRefinementEnabled
                )
                HorizontalDivider(color = colors.outlineVariant)
                SettingSwitch(
                    stringResource(R.string.settings_overpass_title),
                    stringResource(R.string.settings_overpass_detail),
                    openStreetMapCellSiteLookupEnabled,
                    onOpenStreetMapCellSiteLookupEnabled
                )
                HorizontalDivider(color = colors.outlineVariant)
                SettingSwitch(
                    stringResource(R.string.settings_passive_capture_title),
                    stringResource(R.string.settings_passive_capture_detail),
                    passiveRadioCaptureEnabled,
                    onPassiveRadioCaptureEnabled
                )
            }
        }
        }


        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Map,
                shape = RoundedCornerShape(12.dp),
                title = stringResource(R.string.settings_search_group_map),
                summary = stringResource(R.string.settings_map_summary),
                expanded = selectedSettingsCategory == "map",
                onClick = { selectedSettingsCategory = "map" },
                onPositioned = { recordSectionPosition("map", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "map",
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            )
        ) {
            Surface(
                Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerLow
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        stringResource(R.string.settings_search_map_source),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    val mapSources = listOf(
                        MapSourceMode.ONLINE,
                        MapSourceMode.SATELLITE,
                        MapSourceMode.HYBRID
                    )
                    mapSources.forEach { source ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onMapSource(source) }
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    when (source) {
                                        MapSourceMode.ONLINE -> "OpenFreeMap"
                                        MapSourceMode.SATELLITE -> stringResource(R.string.map_source_satellite)
                                        MapSourceMode.HYBRID -> stringResource(R.string.map_source_hybrid)
                                        MapSourceMode.OFFLINE -> source.title
                                    },
                                    fontWeight = FontWeight.Medium
                                )
                                if (source == MapSourceMode.ONLINE) {
                                    Text(
                                        stringResource(R.string.settings_map_summary),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                            RadioButton(selected = mapSource == source, onClick = { onMapSource(source) })
                        }
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(
                        stringResource(R.string.settings_search_map_theme),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    MapThemeMode.values().forEach { theme ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onMapThemeMode(theme) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                when (theme) {
                                    MapThemeMode.SYSTEM -> stringResource(R.string.settings_map_system)
                                    MapThemeMode.LIGHT -> stringResource(R.string.settings_map_light)
                                    MapThemeMode.DARK -> stringResource(R.string.settings_map_dark)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            RadioButton(selected = mapThemeMode == theme, onClick = { onMapThemeMode(theme) })
                        }
                    }
                    AnimatedVisibility(
                        visible = mapSource == MapSourceMode.SATELLITE || mapSource == MapSourceMode.HYBRID,
                        enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                        exit = fadeOut(tween(140)) + shrinkVertically(tween(140))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            HorizontalDivider(color = colors.outlineVariant)
                            Text(
                                stringResource(R.string.settings_search_esri_key),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (esriApiKeyConfigured) stringResource(R.string.settings_esri_key_saved)
                                else stringResource(R.string.settings_esri_key_missing),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = esriApiKeyInput,
                                onValueChange = onEsriApiKeyInput,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("Esri API key") },
                                placeholder = { Text(stringResource(R.string.settings_esri_key_placeholder)) },
                                visualTransformation = PasswordVisualTransformation(),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Text(esriApiKeyMessage, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onSaveEsriApiKey,
                                    enabled = esriApiKeyInput.isNotBlank(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (esriApiKeyConfigured) stringResource(R.string.settings_esri_replace_key) else stringResource(R.string.settings_save_key))
                                }
                                if (esriApiKeyConfigured) {
                                    OutlinedButton(onClick = onForgetEsriApiKey) {
                                        Text(stringResource(R.string.common_delete))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Wifi,
                shape = RoundedCornerShape(12.dp),
                title = stringResource(R.string.settings_search_group_radio),
                summary = stringResource(R.string.settings_radio_summary),
                expanded = selectedSettingsCategory == "radio",
                onClick = { selectedSettingsCategory = "radio" },
                onPositioned = { recordSectionPosition("radio", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "radio",
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            )
        ) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        stringResource(R.string.settings_radio_local_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_cell_memory_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.settings_cell_memory_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    CellIntelligenceMemoryMode.values().forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onCellMemoryMode(item) }.padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.Medium)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                Text(
                                    stringResource(R.string.settings_memory_budget, item.targetBudgetBytes / (1024L * 1024L)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            RadioButton(selected = cellMemoryMode == item, onClick = { onCellMemoryMode(item) })
                        }
                    }
                    SettingSwitch(stringResource(R.string.settings_wifi_title), stringResource(R.string.settings_wifi_detail), useWifi, onWifi)
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(stringResource(R.string.settings_search_cells), stringResource(R.string.settings_cells_detail), useCells, onCells)
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(stringResource(R.string.settings_search_ble), stringResource(R.string.settings_ble_detail), useBle, onBle)
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_ssid_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = wifiSsidBlacklist,
                        onValueChange = onWifiSsidBlacklist,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.settings_ssid_placeholder)) },
                        placeholder = { Text("70mai*, guest-*") },
                        minLines = 2,
                        maxLines = 3
                    )
                    Text(
                        stringResource(R.string.settings_ssid_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_scan_interval, pendingScanInterval.roundToInt()), style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = pendingScanInterval,
                        onValueChange = { pendingScanInterval = it },
                        onValueChangeFinished = {
                            val selectedInterval = pendingScanInterval.roundToInt().coerceIn(1, 30)
                            if (selectedInterval != scanIntervalSeconds) {
                                onScanInterval(selectedInterval)
                                onScanIntervalFinished()
                            }
                        },
                        valueRange = 1f..30f,
                        steps = 28,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        stringResource(R.string.settings_scan_interval_detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    SettingSwitch(
                        stringResource(R.string.settings_adaptive_title),
                        stringResource(R.string.settings_adaptive_detail),
                        adaptiveScan,
                        onAdaptiveScan
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_search_battery_profile), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    BatteryProfile.values().forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onBatteryProfile(item) }.padding(vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(item.title, fontWeight = FontWeight.Medium)
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            RadioButton(selected = batteryProfile == item, onClick = { onBatteryProfile(item) })
                        }
                    }
                    Text(
                        stringResource(R.string.settings_battery_profile_detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(
                        stringResource(R.string.settings_background_power_title),
                        stringResource(R.string.settings_background_power_detail),
                        powerSavingEnabled,
                        onPowerSavingEnabled
                    )
                    if (powerSavingEnabled) {
                        Text(
                            stringResource(R.string.settings_low_battery_threshold, pendingLowBatteryThreshold.roundToInt()),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Slider(
                            value = pendingLowBatteryThreshold,
                            onValueChange = { pendingLowBatteryThreshold = it },
                            onValueChangeFinished = {
                                val selectedThreshold = (pendingLowBatteryThreshold / 5f)
                                    .roundToInt().times(5).coerceIn(
                                        PowerPolicy.MIN_LOW_BATTERY_THRESHOLD_PERCENT,
                                        PowerPolicy.MAX_LOW_BATTERY_THRESHOLD_PERCENT
                                    )
                                pendingLowBatteryThreshold = selectedThreshold.toFloat()
                                if (selectedThreshold != lowBatteryThresholdPercent) {
                                    onLowBatteryThresholdPercent(selectedThreshold)
                                }
                            },
                            valueRange = PowerPolicy.MIN_LOW_BATTERY_THRESHOLD_PERCENT.toFloat()..PowerPolicy.MAX_LOW_BATTERY_THRESHOLD_PERCENT.toFloat(),
                            steps = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            stringResource(R.string.settings_low_battery_detail),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(
                        stringResource(R.string.settings_publish_low_accuracy_title),
                        stringResource(R.string.settings_publish_low_accuracy_detail),
                        publishLowAccuracy,
                        onPublishLowAccuracy
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(
                        stringResource(R.string.settings_search_radio_points),
                        stringResource(R.string.settings_show_radio_points_detail),
                        showRadioPoints,
                        onShowPoints
                    )
                }
            }
        
        }

        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Settings,
                shape = RoundedCornerShape(12.dp),
                title = stringResource(R.string.settings_search_group_advanced),
                summary = stringResource(R.string.settings_advanced_summary),
                expanded = selectedSettingsCategory == "advanced",
                onClick = { selectedSettingsCategory = "advanced" },
                onPositioned = { recordSectionPosition("advanced", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "advanced",
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            )
        ) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    AppLanguageSetting()
                    HorizontalDivider(color = colors.outlineVariant)
                    SettingSwitch(
                        stringResource(R.string.settings_manual_anchor_title),
                        stringResource(R.string.settings_manual_anchor_detail),
                        manualFallbackEnabled,
                        onManualFallback
                    )
                    OutlinedButton(onClick = onManualAnchor, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.LocationOn, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_place_anchor))
                    }
                    OutlinedButton(onClick = onOpenLocationSettings, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.GpsFixed, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_location_settings))
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_search_background_battery), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.settings_background_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onRequestBatteryOptimizationExemption,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Settings, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_background_button))
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_privacy_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        (if (beaconDbEnabled) {
                            stringResource(R.string.settings_beacon_active_detail)
                        } else {
                            stringResource(R.string.settings_beacon_inactive_detail)
                        }),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Text(databaseFacts, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                    HorizontalDivider(color = colors.outlineVariant)
                    Text(stringResource(R.string.settings_backup_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.settings_backup_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onExportSettingsZoneBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(stringResource(R.string.common_export)) }
                        OutlinedButton(
                            onClick = { showSettingsZoneBackupImportConfirm = true },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text(stringResource(R.string.common_import)) }
                    }
                    OutlinedButton(onClick = onClearData, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Outlined.DeleteOutline, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_search_delete_db))
                    }
                    Text(
                        stringResource(R.string.settings_map_privacy_detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        
        }

        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Vibration,
                shape = RoundedCornerShape(12.dp),
                title = stringResource(R.string.settings_search_group_vibration),
                summary = stringResource(R.string.settings_vibration_summary),
                expanded = selectedSettingsCategory == "vibration",
                onClick = { selectedSettingsCategory = "vibration" },
                onPositioned = { recordSectionPosition("vibration", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "vibration",
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            )
        ) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_vibration_detail),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    SettingSwitch(
                        stringResource(R.string.settings_vibration_enabled),
                        stringResource(R.string.settings_vibration_enabled_detail),
                        hapticsEnabled,
                        onHapticsEnabled
                    )
                    Text(stringResource(R.string.settings_vibration_intensity, (pendingHapticsIntensity * 100).roundToInt()), style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = pendingHapticsIntensity,
                        onValueChange = { pendingHapticsIntensity = it },
                        onValueChangeFinished = { onHapticsIntensity(pendingHapticsIntensity) },
                        valueRange = 0.25f..1f,
                        steps = 2,
                        enabled = hapticsEnabled,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = onTestHaptics,
                        enabled = hapticsEnabled,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Outlined.Vibration, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_vibration_test))
                    }
                    Text(
                        stringResource(R.string.settings_vibration_motor_detail),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        if (selectedSettingsCategory == null) {
            SettingsSectionToggle(
                icon = Icons.Outlined.Info,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 32.dp, bottomEnd = 32.dp),
                title = stringResource(R.string.settings_search_group_other),
                summary = stringResource(R.string.settings_diagnostics_summary),
                expanded = selectedSettingsCategory == "diagnostics",
                onClick = { selectedSettingsCategory = "diagnostics" },
                onPositioned = { recordSectionPosition("diagnostics", it.toFloat()) }
            )
        }
        AnimatedVisibility(
            visible = selectedSettingsCategory == "diagnostics",
            enter = fadeIn(animationSpec = tween(180)) + expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(120)) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            )
        ) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerLow) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerHigh) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.History, null, tint = colors.primary)
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Старые добрые логи", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("События приложения, службы и ошибок", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                            SettingSwitch(stringResource(R.string.settings_search_logging), stringResource(R.string.settings_logging_detail), detailedLogging, onDetailedLogging)
                            Text(stringResource(R.string.settings_logs_privacy), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text(stringResource(R.string.settings_log_max_size, diagnosticLogMaxKb), style = MaterialTheme.typography.titleSmall)
                            Slider(
                                value = pendingDiagnosticLogMaxKb,
                                onValueChange = { pendingDiagnosticLogMaxKb = it },
                                onValueChangeFinished = {
                                    val requested = pendingDiagnosticLogMaxKb.roundToInt()
                                    val normalized = (((requested + 32) / 64) * 64).coerceIn(DiagnosticLogStore.MIN_MAX_KB, DiagnosticLogStore.MAX_MAX_KB)
                                    pendingDiagnosticLogMaxKb = normalized.toFloat()
                                    if (normalized != diagnosticLogMaxKb) onDiagnosticLogMaxKb(normalized)
                                },
                                valueRange = DiagnosticLogStore.MIN_MAX_KB.toFloat()..DiagnosticLogStore.MAX_MAX_KB.toFloat(),
                                steps = 6, modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(onClick = onViewDiagnosticLogs, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Outlined.History, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.settings_view_logs))
                                }
                                OutlinedButton(onClick = onClearDiagnosticLogs, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, null); Spacer(Modifier.width(6.dp)); Text(stringResource(R.string.common_clear))
                                }
                            }
                        }
                    }
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = colors.surfaceContainerHigh) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.GpsFixed, null, tint = colors.primary)
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("Данные для улучшения алгоритма", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text("GNSS, Wi-Fi, сотовые сети, BLE и датчики", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Text("Отдельная запись синхронизирует GNSS, радионаблюдения и IMU. Она запускается только при активном мониторинге и поддерживаемом режиме; экспорт выполняется вручную.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text("Файл: ${algorithmRecordingBytes / 1024} КБ", style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (algorithmRecording) {
                                    OutlinedButton(onClick = onStopAlgorithmRecording, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Outlined.Close, null); Spacer(Modifier.width(5.dp)); Text("Остановить")
                                    }
                                } else {
                                    FilledTonalButton(onClick = onStartAlgorithmRecording, enabled = algorithmRecordingCanStart, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Outlined.RadioButtonChecked, null); Spacer(Modifier.width(5.dp)); Text("Начать запись")
                                    }
                                }
                                OutlinedButton(onClick = onExportAlgorithmData, enabled = algorithmRecordingBytes > 0L && !algorithmRecording, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                    Icon(Icons.Outlined.ImportExport, null); Spacer(Modifier.width(5.dp)); Text("Экспорт")
                                }
                            }
                            OutlinedButton(onClick = { algorithmReportsText = AlgorithmRunReportStore.read(context); showAlgorithmReports = true }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Outlined.Assessment, null); Spacer(Modifier.width(7.dp)); Text("Отчёты самодиагностики")
                            }
                            Text("Отчёты запусков сохраняются автоматически локально. Постоянные радиоидентификаторы и точные координаты в них не записываются.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                    val findings = buildList {
                        if (!statusMonitorEnabled) add("Мониторинг выключен.")
                        else if (statusLastScanAt <= 0L) add("Нет сохранённого результата сканирования.")
                        else if (System.currentTimeMillis() - statusLastScanAt > 120_000L) add("Последнее сканирование старше двух минут.")
                        else if (statusWifiCount + statusCellCount + statusBleCount == 0) add("Последнее сканирование не обнаружило радиоточек.")
                        if (statusMonitorEnabled && statusScanMessage.contains("ошиб", ignoreCase = true)) add("В последнем статусе службы упоминается ошибка.")
                    }
                    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = if (findings.isEmpty()) colors.secondaryContainer else colors.tertiaryContainer) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (findings.isEmpty()) Icons.Outlined.CheckCircle else Icons.Outlined.Info, null)
                                Spacer(Modifier.width(8.dp)); Text("Самодиагностика", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            if (findings.isEmpty()) Text("По доступным показателям явных проблем не обнаружено.", style = MaterialTheme.typography.bodySmall)
                            else findings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text("Это эвристическая проверка состояния службы и последнего сканирования, а не гарантия точности GPS.", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                        }
                    }
                }
            }
        
        }
    
            }
        }
        }
        }
}
    if (showAlgorithmReports) AlertDialog(
        onDismissRequest = { showAlgorithmReports = false },
        containerColor = colors.surfaceContainerHigh,
        title = { Text("Отчёты запусков") },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                Text(algorithmReportsText.ifBlank { "Отчётов пока нет." }, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (clipboard != null) clipboard.setPrimaryClip(ClipData.newPlainText("Clear GPS run reports", algorithmReportsText))
            }) { Text("Скопировать") }
        },
        dismissButton = { TextButton(onClick = { showAlgorithmReports = false }) { Text("Закрыть") } }
    )

    if (showSettingsZoneBackupImportConfirm) AlertDialog(
        onDismissRequest = { showSettingsZoneBackupImportConfirm = false },
        title = { Text(stringResource(R.string.settings_import_title)) },
        text = {
            Text(
                stringResource(R.string.settings_import_body)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                showSettingsZoneBackupImportConfirm = false
                onImportSettingsZoneBackup()
            }) { Text(stringResource(R.string.settings_choose_file)) }
        },
        dismissButton = {
            TextButton(onClick = { showSettingsZoneBackupImportConfirm = false }) { Text(stringResource(R.string.common_cancel)) }
        }
    )
}

@Composable
internal fun SettingsSectionToggle(
    title: String,
    summary: String,
    expanded: Boolean,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Settings,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    onPositioned: (Int) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    val haptics = remember(context) { PremiumHaptics(context.applicationContext) }
    Surface(
        Modifier.fillMaxWidth()
            .animateContentSize(animationSpec = tween(260))
            .onGloballyPositioned { onPositioned(it.positionInRoot().y.toInt()) }
            .clickable {
                haptics.play(PremiumHapticEvent.TAP)
                onClick()
            },
        shape = shape,
        color = colors.surfaceContainerLow
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(Modifier.size(48.dp), shape = RoundedCornerShape(17.dp), color = colors.secondaryContainer) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.onSecondaryContainer)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(summary, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun SettingSwitch(title: String, description: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val context = LocalContext.current
    val haptics = remember(context) { PremiumHaptics(context.applicationContext) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = {
                haptics.play(PremiumHapticEvent.TOGGLE)
                onChecked(it)
            })
            .padding(vertical = 8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun HeaderCard(
    tab: AppTab,
    mode: PositionMode,
    monitorEnabled: Boolean,
    filterState: String,
    riskScore: Int,
    onCenter: () -> Unit,
    onSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val statusLabel = when {
        mode.usesRadio && mode.usesAndroidAuto -> stringResource(R.string.header_status_android_radio)
        mode.usesRadio -> stringResource(R.string.header_status_radio_only)
        !monitorEnabled -> stringResource(R.string.header_status_monitor_off)
        filterState == FilterState.WAITING.name -> stringResource(R.string.header_status_waiting)
        filterState == FilterState.NORMAL.name -> stringResource(R.string.header_status_normal)
        filterState == FilterState.SUSPECT.name -> stringResource(R.string.header_status_suspect)
        filterState == FilterState.ZONE_RISK.name -> stringResource(R.string.header_status_zone_risk)
        filterState == FilterState.CORRECTING.name -> stringResource(R.string.header_status_fallback)
        filterState == FilterState.NO_FALLBACK.name -> stringResource(R.string.header_status_no_fallback)
        else -> stringResource(R.string.header_status_analyzing)
    }
    val statusContainer = when {
        mode.usesRadio -> colors.secondaryContainer
        !monitorEnabled -> colors.surfaceVariant
        filterState == FilterState.SUSPECT.name || filterState == FilterState.CORRECTING.name ->
            colors.tertiaryContainer
        filterState == FilterState.ZONE_RISK.name || filterState == FilterState.NO_FALLBACK.name ->
            colors.errorContainer
        else -> colors.primaryContainer
    }
    val statusForeground = when {
        mode.usesRadio -> colors.onSecondaryContainer
        !monitorEnabled -> colors.onSurfaceVariant
        filterState == FilterState.SUSPECT.name || filterState == FilterState.CORRECTING.name ->
            colors.onTertiaryContainer
        filterState == FilterState.ZONE_RISK.name || filterState == FilterState.NO_FALLBACK.name ->
            colors.onErrorContainer
        else -> colors.onPrimaryContainer
    }
    // A persisted score is not current evidence when the monitor is stopped or GNSS is intentionally unused.
    val riskAvailable = tab == AppTab.MAP && monitorEnabled && mode.usesGps &&
        filterState != FilterState.WAITING.name
    val visibleScore = riskScore.coerceIn(0, 100)
    val animatedRisk by animateFloatAsState(
        targetValue = if (riskAvailable) visibleScore / 100f else 0f,
        animationSpec = tween(durationMillis = 360)
    )
    val riskColor = when {
        !riskAvailable -> colors.outlineVariant
        visibleScore >= 60 -> colors.error
        visibleScore >= 30 -> colors.tertiary
        else -> colors.primary
    }

    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = colors.surfaceContainerLow,
        tonalElevation = 3.dp,
        shadowElevation = 4.dp
    ) {
        Column(
            Modifier.padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(20.dp), color = colors.primaryContainer, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.GpsFixed, null, tint = colors.onPrimaryContainer, modifier = Modifier.size(24.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Clear GPS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(when (tab) {
                        AppTab.HOME -> stringResource(R.string.header_home_subtitle)
                        AppTab.MAP -> stringResource(R.string.header_map_subtitle)
                        AppTab.POINTS -> stringResource(R.string.header_points_subtitle)
                        AppTab.ZONES -> stringResource(R.string.header_zones_subtitle)
                        AppTab.CAR -> stringResource(R.string.header_car_subtitle)
                        AppTab.SETTINGS -> stringResource(R.string.header_settings_subtitle)
                    }, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
                if (tab == AppTab.MAP) {
                    IconButton(onClick = onCenter) { Icon(Icons.Outlined.MyLocation, stringResource(R.string.header_my_location)) }
                }
                if (tab != AppTab.SETTINGS) {
                    IconButton(onClick = onSettings) {
                         Icon(
                             if (tab == AppTab.MAP) Icons.Outlined.Layers else Icons.Outlined.Settings,
                             if (tab == AppTab.MAP) stringResource(R.string.header_map_layers) else stringResource(R.string.header_settings)
                         )
                     }
                }
            }
            if (tab == AppTab.MAP) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(statusLabel, statusContainer, statusForeground)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (riskAvailable) stringResource(R.string.header_risk_level)
                                else if (mode.usesAndroidAuto && mode.usesRadio) stringResource(R.string.header_risk_gps_unavailable)
                                else if (!mode.usesGps) stringResource(R.string.header_risk_gps_unavailable)
                                else stringResource(R.string.header_risk_no_fresh),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(6.dp))
                            Crossfade(targetState = if (riskAvailable) "$visibleScore/100" else "—") { label ->
                                Text(
                                    label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = riskColor
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { animatedRisk },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                            color = riskColor,
                            trackColor = colors.surfaceVariant
                        )
                    }
                }
                Text(
                    if (riskAvailable) stringResource(R.string.header_risk_explainer)
                    else stringResource(R.string.header_risk_need_gnss),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun ModeBanner(text: String, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), color = colors.tertiaryContainer, shape = RoundedCornerShape(18.dp), shadowElevation = 3.dp) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.EditLocationAlt, null, tint = colors.onTertiaryContainer)
            Spacer(Modifier.width(8.dp))
            Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = colors.onTertiaryContainer)
            IconButton(onClick = onCancel) { Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.mode_banner_cancel), tint = colors.onTertiaryContainer) }
        }
    }
}

@Composable
internal fun StatusPill(text: String, color: Color, foreground: Color) {
    Surface(shape = CircleShape, color = color) {
        Crossfade(targetState = text) { animatedText ->
            Text(
                animatedText,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                color = foreground,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun PositionSourceOption(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = Modifier.fillMaxWidth()
            .clip(shape)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            ),
        shape = shape,
        color = if (checked) colors.secondaryContainer else colors.surfaceContainer
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (checked) colors.primaryContainer else colors.surfaceContainerHigh
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (checked) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (checked) colors.onSecondaryContainer else colors.onSurface
                )
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (checked) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
            Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        }
    }
}

@Composable
internal fun SourceChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, active: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    AssistChip(onClick = onClick, enabled = true, label = { Text(text, maxLines = 1) },
        leadingIcon = { Icon(icon, null, modifier = Modifier.size(17.dp)) }, shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
            disabledContainerColor = if (active) colors.secondaryContainer else colors.surfaceVariant,
            disabledLabelColor = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant,
            disabledLeadingIconContentColor = if (active) colors.onSecondaryContainer else colors.onSurfaceVariant
        ))
}

@Composable
internal fun EmptyState(title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MapAttribution(
    modifier: Modifier = Modifier,
    dark: Boolean,
    sourceMode: MapSourceMode,
    onClick: () -> Unit
) {
    val attribution = when (sourceMode) {
        MapSourceMode.SATELLITE ->
            "Imagery: Esri, Maxar, Earthstar Geographics, GIS User Community"
        MapSourceMode.HYBRID ->
            "Esri World Imagery · Transportation · Boundaries and Places"
        else -> "OpenFreeMap · OpenMapTiles · © OpenStreetMap"
    }
    Surface(modifier = modifier, shape = RoundedCornerShape(9.dp),
        color = (if (dark) Color(0xFF222631) else Color.White).copy(alpha = 0.92f), shadowElevation = 2.dp, onClick = onClick) {
        Text(attribution, modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            color = if (dark) Color.White else Color(0xFF253044), style = MaterialTheme.typography.labelSmall)
    }
}

internal fun effectiveScanIntervalSeconds(
    configuredSeconds: Int, speedKmh: Float?, adaptive: Boolean, profile: BatteryProfile
): Int = BatteryProfilePolicy.intervalSeconds(configuredSeconds, speedKmh, adaptive, profile)

internal fun currentReference(location: Location?, anchor: ManualAnchor?): RadioReference? {
    val now = System.currentTimeMillis()
    if (location != null && now - location.time in 0..60_000L && !isMockLocation(location) &&
        location.hasAccuracy() && location.accuracy in 1f..500f) {
        return RadioReference(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracy.toDouble(),
            source = "android-location",
            measurementElapsedRealtimeNanos = location.elapsedRealtimeNanos.takeIf { it > 0L }
        )
    }
    return anchor?.let { RadioReference(it.latitude, it.longitude, 1_500.0, "manual-anchor") }
}
internal fun hasFineLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

internal fun hasAnyLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
@Suppress("DEPRECATION")
internal fun isMockLocation(location: Location): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) location.isMock else location.isFromMockProvider
internal fun dateTime(time: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(time))
internal const val RECORD_INTERVAL_MS = 15_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RadioDetectionsBottomSheet(
    category: String,
    signals: List<RadioSignal>,
    onDismiss: () -> Unit,
    onSignalSelected: (RadioSignal) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val title = when (category) {
        "wifi" -> stringResource(R.string.radio_detected_wifi)
        "cell" -> stringResource(R.string.radio_detected_cells)
        else -> stringResource(R.string.radio_detected_ble)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerHigh
    ) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 620.dp).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.radio_signal_count, signals.size), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.common_close)) }
            }
            HorizontalDivider(color = colors.outlineVariant)
            if (signals.isEmpty()) {
                Text(stringResource(R.string.radio_no_matching_signals), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            } else {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 500.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(signals, key = { it.type + "|" + it.identifier }) { signal ->
                        Column(Modifier.fillMaxWidth().clickable { onSignalSelected(signal) }.padding(vertical = 7.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (signal.type == "wifi" && signal.ssid.isNotBlank()) signal.ssid else signal.identifier,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("${signal.rssi} dBm", fontWeight = FontWeight.SemiBold)
                            }
                            val details = buildList {
                                if (signal.type == "wifi") {
                                    add(signal.identifier)
                                    if (signal.frequency > 0) add("${signal.frequency} MHz")
                                } else if (signal.type == "cell") {
                                    signal.cellMetadata?.let { add("${it.technology.token} · ${it.mcc}/${it.mnc}") }
                                }
                            }
                            if (details.isNotEmpty()) Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }
            Text(
                stringResource(R.string.radio_choose_device),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}


@Composable
internal fun RadioDatabaseExportDialog(
    database: LocalRadioDatabase,
    onDismiss: () -> Unit,
    onExportWigleCsv: () -> Unit,
    onExportWigleSqlite: () -> Unit,
    onExportBackup: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val neoStumblerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Could not open export file.")
                    output.use { database.exportNeoStumblerZip(it) }
                }
                Toast.makeText(context, context.getString(R.string.export_neostumbler_success), Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    "NeoStumbler ZIP export failed: " + (error.message ?: error.javaClass.simpleName),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Экспорт данных") },
        text = {
            Text(
                "WiGLE и NeoStumbler exports содержат реальные идентификаторы радио (включая BSSID/MAC), " +
                    "SSID, доступные координаты и время наблюдений. Clear GPS backup содержит полную локальную " +
                    "радиобазу и историю. Файл сохраняется в выбранном месте; Clear GPS не отправляет его автоматически, " +
                    "но стороннее хранилище может синхронизировать содержимое."
            )
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                TextButton(onClick = onExportWigleCsv, modifier = Modifier.fillMaxWidth()) { Text("WiGLE CSV") }
                TextButton(onClick = onExportWigleSqlite, modifier = Modifier.fillMaxWidth()) { Text("WiGLE SQLite") }
                TextButton(
                    onClick = { neoStumblerLauncher.launch("ClearGPS-NeoStumbler.zip") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.export_neostumbler_zip))
                }
                TextButton(onClick = onExportBackup, modifier = Modifier.fillMaxWidth()) {
                    Text("Резервная копия Clear GPS")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}


