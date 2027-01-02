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
            Text(stringResource(R.string.ui_database_title), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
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
                        Text(stringResource(R.string.ui_points_count, pointCount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer)
                        Text(stringResource(R.string.ui_observations_count, observationCount), style = MaterialTheme.typography.bodyMedium, color = colors.onPrimaryContainer.copy(alpha = 0.78f))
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
                        if (result.ignoredBluetoothBeaconCount > 0) {
                            Text(
                                stringResource(R.string.beacondb_ble_not_supported, result.ignoredBluetoothBeaconCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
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
    evidence: RadioScanEvidence?,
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
        "wifi" -> stringResource(R.string.radio_evidence_type_wifi)
        "cell" -> stringResource(R.string.radio_point_cell_tower)
        else -> stringResource(R.string.radio_evidence_type_ble)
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
                item(key = "position-evidence") {
                    RadioPointEvidenceCard(
                        evidence = evidence,
                        observations = observations
                    )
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
                                        Text(stringResource(R.string.radio_details_peak_signal), style = MaterialTheme.typography.labelMedium, color = colors.onTertiaryContainer)
                                        Text(
                                            "${point.peakRssi} dBm",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                            Text(stringResource(R.string.radio_details_identifier, point.identifier), style = MaterialTheme.typography.bodySmall)
                            if (point.type == "wifi") {
                                Text(stringResource(R.string.radio_details_ssid_value, point.ssid.ifBlank { stringResource(R.string.radio_details_ssid_unknown) }))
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
                                Text(stringResource(R.string.radio_details_mld_mac, point.wifiMldMac), fontWeight = FontWeight.SemiBold)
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
internal fun CellSiteDetailsDialog(
    site: CellSiteRecord,
    sectors: List<CellSiteSectorRecord>,
    latitudeText: String,
    longitudeText: String,
    uncertaintyText: String,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onUncertaintyChange: (String) -> Unit,
    onPlaceTransmitter: () -> Unit,
    onSave: () -> Unit,
    onUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.ui_cell_site_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(stringResource(R.string.ui_cell_site_id, site.id), style = MaterialTheme.typography.labelSmall)
                Text(stringResource(R.string.ui_cell_site_members, site.members.size), fontWeight = FontWeight.SemiBold)
                site.members.take(12).forEach { member ->
                    Text(
                        "${member.technology.token.uppercase()} · MCC ${member.mcc} / MNC ${member.mnc} · area ${member.areaCode} · ID ${member.cellId}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (site.members.size > 12) Text("И ещё ${site.members.size - 12} сот.", style = MaterialTheme.typography.labelSmall)
                Text(
                    if (site.lockedByUser) {
                        stringResource(R.string.ui_cell_site_manual_accuracy, site.uncertaintyMeters.toInt())
                    } else {
                        "Оценочный балл координаты: ${(site.confidenceScore * 100.0).toInt()}% · погрешность ±${site.uncertaintyMeters.toInt()} м"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    if (site.lockedByUser) {
                        stringResource(R.string.ui_cell_site_locked_note)
                    } else {
                        stringResource(R.string.ui_cell_site_estimated_note)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(stringResource(R.string.ui_cell_site_sectors), fontWeight = FontWeight.SemiBold)
                if (sectors.isEmpty()) {
                    Text(
                        stringResource(R.string.ui_cell_site_sector_missing),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else sectors.forEach { sector ->
                    Text(
                        "${sector.identity.technology.token.uppercase()} · азимут ${sector.azimuthDegrees.toInt()}° · ширина ${sector.widthDegrees.toInt()}°",
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Оценочный балл модели ${(sector.confidenceScore * 100.0).toInt()}% · выборок ${sector.sampleCount} · канал(ы): ${sector.frequencyKeys.joinToString()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Разброс между моделями: ${sector.modelDirectionSpreadDegrees.toInt()}° · контраст сигнала: ${"%.1f".format(java.util.Locale.ROOT, sector.signalContrastDb)} дБ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    "Сектор строится по историческому уровню сигнала, а не измеряет физический азимут антенны. Длина сектора на карте условная (500 м), не радиус покрытия. Балл модели не является вероятностью.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onPlaceTransmitter, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ui_set_transmitter_location))
                }
                OutlinedTextField(value = latitudeText, onValueChange = onLatitudeChange, label = { Text(stringResource(R.string.ui_latitude)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = longitudeText, onValueChange = onLongitudeChange, label = { Text(stringResource(R.string.ui_longitude)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = uncertaintyText, onValueChange = onUncertaintyChange, label = { Text(stringResource(R.string.ui_accuracy_m)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.ui_manual_accuracy_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(if (site.lockedByUser) stringResource(R.string.ui_save_edit) else stringResource(R.string.ui_lock_coordinate))
            }
        },
        dismissButton = {
            Row {
                if (site.lockedByUser) TextButton(onClick = onUnlock) { Text(stringResource(R.string.ui_unlock_coordinate)) }
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        }
    )
}
@Composable
internal fun TransmitterGroundTruthDialog(
    truth: TransmitterGroundTruth,
    center: RadioPointCenter?,
    siteEstimate: CellSiteRecord?,
    observations: List<RadioPointObservation>,
    onDismiss: () -> Unit,
    onCopyPayload: (String) -> Unit
) {
    val centerLatitude = siteEstimate?.latitude ?: center?.latitude
    val centerLongitude = siteEstimate?.longitude ?: center?.longitude
    val centerAccuracy = siteEstimate?.uncertaintyMeters ?: center?.accuracyMeters
    val centerSamples = center?.sampleCount
    val distanceMeters = if (centerLatitude != null && centerLongitude != null) {
        val result = FloatArray(1)
        android.location.Location.distanceBetween(
            truth.latitude, truth.longitude, centerLatitude, centerLongitude, result
        )
        result[0].toDouble()
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(stringResource(R.string.ui_ground_truth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Тип: " + when (truth.radioType) {
                    "wifi" -> "Wi‑Fi"
                    "cell-site" -> "Сотовая площадка"
                    else -> "Сотовая вышка"
                })
                Text(stringResource(R.string.ui_radio_identifier, truth.identifier))
                Text(stringResource(R.string.ui_ground_truth_coordinate, String.format(Locale.US, "%.6f, %.6f", truth.latitude, truth.longitude)))
                if (centerLatitude != null && centerLongitude != null) {
                    Text(stringResource(R.string.ui_estimated_coordinate, String.format(Locale.US, "%.6f, %.6f", centerLatitude, centerLongitude)))
                    Text(stringResource(R.string.ui_coordinate_difference, distanceMeters?.let { value -> "${value.toInt()} м" } ?: "—"))
                    Text("Оценочная погрешность: ±${centerAccuracy?.toInt() ?: 0} м" + (centerSamples?.let { " · $it наблюдений" } ?: ""))
                } else {
                    Text(stringResource(R.string.ui_ground_truth_no_center))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val payload = org.json.JSONObject().apply {
                    put("format", "clear-gps-transmitter-ground-truth-v1")
                    put("radio_type", truth.radioType)
                    put("identifier", truth.identifier)
                    put("label", truth.label)
                    put("ground_truth", org.json.JSONObject().apply {
                        put("latitude", truth.latitude)
                        put("longitude", truth.longitude)
                    })
                    if (centerLatitude != null && centerLongitude != null) {
                        put("calculated_center", org.json.JSONObject().apply {
                            put("latitude", centerLatitude)
                            put("longitude", centerLongitude)
                            put("accuracy_meters", centerAccuracy)
                            if (centerSamples != null) put("sample_count", centerSamples)
                            put("distance_to_ground_truth_meters", distanceMeters)
                        })
                    }
                    put("created_at", truth.createdAt)
                    if (siteEstimate == null && observations.isNotEmpty()) {
                        put("observations", org.json.JSONArray().apply {
                            observations.take(200).forEach { observation ->
                                put(org.json.JSONObject().apply {
                                    put("observed_at", observation.observedAt)
                                    put("latitude", observation.latitude)
                                    put("longitude", observation.longitude)
                                    put("accuracy_meters", observation.accuracyMeters)
                                    put("rssi_dbm", observation.rssi)
                                    put("frequency_mhz", observation.frequency)
                                    put("position_source", observation.positionSource)
                                })
                            }
                        })
                    }
                    if (siteEstimate != null) {
                        put("cell_members", org.json.JSONArray().apply {
                            siteEstimate.members.forEach { member ->
                                put(org.json.JSONObject().apply {
                                    put("rat", member.technology.token)
                                    put("mcc", member.mcc)
                                    put("mnc", member.mnc)
                                    put("area_code", member.areaCode)
                                    put("cell_id", member.cellId)
                                })
                            }
                        })
                    }
                }.toString(2)
                onCopyPayload(payload)
            }) {
                Icon(Icons.Outlined.ContentCopy, null)
                Spacer(Modifier.width(5.dp))
                Text("Скопировать диагностику")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

