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
        title = { Text(stringResource(R.string.ui_export_title)) },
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
                    Text(stringResource(R.string.ui_export_backup_title))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_cancel)) }
        }
    )
}
@Composable
internal fun AppContentSlot(content: @Composable () -> Unit) {
    content()
}
@Composable
internal fun CrashReportDialog(
    report: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onOpenIssues: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.ui_crash_title)) },
        text = {
            Column(
                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "При предыдущем запуске приложение аварийно завершилось. Ниже сохранён фрагмент стека ошибки. Он хранится только на этом устройстве.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(report, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "Перед публикацией проверь скопированный текст. Сообщение исключения не записывается; узнаваемые радиоидентификаторы и точные координаты маскируются.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCopy) {
                Icon(Icons.Outlined.ContentCopy, null)
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.ui_copy_report))
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onOpenIssues) { Text("GitHub Issues") }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_later)) }
            }
        }
    )
}

@Composable
internal fun DiagnosticLogDialog(
    logText: String,
    onDismiss: () -> Unit,
    onCopy: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.ui_diagnostic_log_title)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                Text(
                    logText.ifBlank { stringResource(R.string.ui_log_empty) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCopy) {
                Icon(Icons.Outlined.ContentCopy, null)
                Spacer(Modifier.width(5.dp))
                Text(stringResource(R.string.ui_copy_all))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ui_close)) } }
    )
}

