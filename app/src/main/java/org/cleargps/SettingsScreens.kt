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
import org.cleargps.core.ZonePurpose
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
    onStartDraw: (ZonePurpose) -> Unit, onSaveDraft: () -> Unit,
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                FilledTonalButton(
                    onClick = { onStartDraw(ZonePurpose.SPOOF) },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Outlined.EditLocationAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.zones_create_spoof))
                }
                FilledTonalButton(
                    onClick = { onStartDraw(ZonePurpose.PRIVACY) },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.zones_create_privacy))
                }
            }
            FilledTonalButton(
                onClick = onSaveDraft,
                enabled = draftZone.size >= 3,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.zones_save_draft, draftZone.size))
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
                                    if (zone.purpose == ZonePurpose.PRIVACY) stringResource(R.string.zones_privacy_label)
                                    else stringResource(R.string.zones_spoof_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (zone.purpose == ZonePurpose.PRIVACY) colors.tertiary else colors.primary
                                )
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
                                    Text(stringResource(R.string.ui_old_logs_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.ui_old_logs_summary), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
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
                                    Text(stringResource(R.string.ui_algorithm_data_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(stringResource(R.string.ui_algorithm_data_summary), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                }
                            }
                            Text(stringResource(R.string.ui_algorithm_recording_detail), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            Text(stringResource(R.string.ui_recording_file_size, algorithmRecordingBytes / 1024), style = MaterialTheme.typography.labelLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                if (algorithmRecording) {
                                    OutlinedButton(onClick = onStopAlgorithmRecording, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Outlined.Close, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.ui_stop))
                                    }
                                } else {
                                    FilledTonalButton(onClick = onStartAlgorithmRecording, enabled = algorithmRecordingCanStart, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                                        Icon(Icons.Outlined.RadioButtonChecked, null); Spacer(Modifier.width(5.dp)); Text(stringResource(R.string.ui_start_recording))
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
                                Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.ui_self_diagnostics), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            }
                            if (findings.isEmpty()) Text(stringResource(R.string.ui_no_issues_found), style = MaterialTheme.typography.bodySmall)
                            else findings.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            Text(stringResource(R.string.ui_self_diagnostics_disclaimer), style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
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
        title = { Text(stringResource(R.string.ui_run_reports_title)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                Text(algorithmReportsText.ifBlank { stringResource(R.string.ui_no_reports_yet) }, style = MaterialTheme.typography.bodySmall)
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
 
