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

private enum class AppTab { HOME, MAP, POINTS, ZONES, CAR, SETTINGS }
internal enum class CarSubTab { ANDROID_AUTO, OBD2 }
private enum class PointsView { POINTS, HISTORY, SOURCES, REFINEMENT }
private const val RADIO_POINT_LIST_LIMIT = 5_000
private const val KEY_DATABASE_POINT_SORT_FIELD = "database_point_sort_field"
private const val KEY_DATABASE_POINT_SORT_DESCENDING = "database_point_sort_descending"
private const val KEY_DATABASE_POINT_MIN_SIGHTINGS = "database_point_min_sightings"
private const val KEY_CELL_INTELLIGENCE_MEMORY_MODE = "cell_intelligence_memory_mode"
private enum class DatabaseDataSource(val key: String, val title: String) {
    LOCAL("local", "Локальная"),
    PASSIVE("passive", "Пассивная запись"),
    BEACONDB("beacondb", "BeaconDB · оценка")
}
private enum class RadioPointTypeFilter(val title: String, val type: String?) {
    ALL("Все", null),
    WIFI("Wi‑Fi", "wifi"),
    CELL("Вышки", "cell"),
    BLE("Bluetooth", "ble")
}
private enum class LookupPhase { IDLE, SCANNING, UPDATED, STALE, NO_MATCH, ERROR }
private enum class PositionMode(
    val key: String,
    val title: String,
    val usesRadio: Boolean = false,
    val includesRadio: Boolean = usesRadio,
    val gpsOnly: Boolean = false,
    val usesGps: Boolean = true,
    val usesAndroidAuto: Boolean = false
) {
    AUTO("auto", "GPS + радио", includesRadio = true),
    GPS_ONLY("gps", "Только GPS", gpsOnly = true),
    RADIO_ONLY("radio", "Только радио", usesRadio = true, usesGps = false),
    ANDROID_AUTO_ONLY("android_auto", "Только Android Auto", usesGps = false, usesAndroidAuto = true),
    ANDROID_AUTO_RADIO("android_auto_radio", "Android Auto + радио", usesRadio = true, usesGps = false, usesAndroidAuto = true),
    ANDROID_AUTO_GPS("android_auto_gps", "GPS + Android Auto", usesGps = true, usesAndroidAuto = true),
    AUTO_ALL("auto_all", "Авто · все источники", includesRadio = true, usesGps = true, usesAndroidAuto = true)
}

private fun positionModeTitleRes(mode: PositionMode): Int = when (mode) {
    PositionMode.AUTO -> R.string.position_mode_auto
    PositionMode.GPS_ONLY -> R.string.position_mode_gps
    PositionMode.RADIO_ONLY -> R.string.position_mode_radio
    PositionMode.ANDROID_AUTO_ONLY -> R.string.position_mode_auto_android
    PositionMode.ANDROID_AUTO_RADIO -> R.string.position_mode_android_radio
    PositionMode.ANDROID_AUTO_GPS -> R.string.position_mode_android_gps
    PositionMode.AUTO_ALL -> R.string.position_mode_all
}

private fun loadPositionMode(prefs: android.content.SharedPreferences): PositionMode {
    val storedKey = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
    val normalizedKey = when (storedKey) {
        "gps_obd2" -> "gps"
        "radio_obd2" -> "radio"
        else -> storedKey
    }
    val mode = PositionMode.values().firstOrNull { it.key == normalizedKey } ?: PositionMode.AUTO
    if (storedKey != mode.key) {
        prefs.edit().putString(ClearGpsPreferences.KEY_POSITION_MODE, mode.key).apply()
    }
    return mode
}
private enum class MapThemeMode(val key: String, val title: String) {
    SYSTEM("system", "Система"), LIGHT("light", "Светлая"), DARK("dark", "Тёмная")
}
private enum class MapSourceMode(val key: String, val title: String) {
    ONLINE("online", "Схема (OpenFreeMap)"),
    SATELLITE("satellite", "Спутник (Esri)"),
    HYBRID("hybrid", "Гибрид (Esri)"),
    OFFLINE("offline", "Офлайн-холст")
}

private fun readPublishedMockCoordinate(prefs: android.content.SharedPreferences): MapCoordinate? {
    if (!prefs.getBoolean(LocationMonitorService.KEY_HAS_OUTPUT, false) ||
        !prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)) return null
    val latitude = prefs.all[LocationMonitorService.KEY_LAT]?.toString()?.toDoubleOrNull() ?: return null
    val longitude = prefs.all[LocationMonitorService.KEY_LON]?.toString()?.toDoubleOrNull() ?: return null
    if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
        !longitude.isFinite() || longitude !in -180.0..180.0) return null
    return MapCoordinate(latitude, longitude)
}

private fun readPublishedMockAccuracy(prefs: android.content.SharedPreferences): Double? {
    if (!prefs.getBoolean(LocationMonitorService.KEY_HAS_OUTPUT, false) ||
        !prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)) return null
    return prefs.all[LocationMonitorService.KEY_ACCURACY]?.toString()?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 && it <= 100_000.0 }
}

private fun openBatteryOptimizationExemption(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
        Toast.makeText(
            context,
            "На этой версии Android отдельный список оптимизации батареи недоступен.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    if (powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true) {
        Toast.makeText(
            context,
            "Clear GPS уже исключён из оптимизации батареи.",
            Toast.LENGTH_LONG
        ).show()
        return
    }

    val packageUri = Uri.parse("package:${context.packageName}")
    try {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).setData(packageUri)
        )
        return
    } catch (_: Exception) {
        // Some Android builds omit the direct-request screen; fall back to system settings.
    }

    try {
        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        return
    } catch (_: Exception) {
        // Older or vendor-modified builds may not expose the general battery list.
    }

    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        )
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Не удалось открыть системные настройки батареи. Найди Clear GPS в настройках приложений.",
            Toast.LENGTH_LONG
        ).show()
    }
}

@OptIn(kotlinx.coroutines.FlowPreview::class)
@Composable
fun ClearGpsApp(
    onMapViewCreated: (MapView) -> Unit,
    onMapViewDisposed: (MapView) -> Unit
) {
    val context = LocalContext.current
    remember(context.applicationContext) {
        AlgorithmRunReportStore.recordLaunch(context.applicationContext)
        true
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs = remember { context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE) }
    val premiumHaptics = remember { PremiumHaptics(context.applicationContext) }
    var hapticsEnabled by remember { mutableStateOf(premiumHaptics.isEnabled()) }
    var hapticsIntensity by remember { mutableStateOf(premiumHaptics.intensity()) }
    val repository = remember { RadioGeolocationRepository(context.applicationContext) }
    val database = remember { LocalRadioDatabase(context.applicationContext) }
    val memoryClassMb = remember {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.memoryClass ?: 256
    }
    val cellMemoryCache = remember { CellIntelligenceMemoryCache(database, memoryClassMb) }
    val radioRepository = remember { RadioRepository(database, cellMemoryCache) }
    var cellMemoryMode by remember {
        mutableStateOf(CellIntelligenceMemoryMode.fromKey(prefs.getString(KEY_CELL_INTELLIGENCE_MEMORY_MODE, null)))
    }
    LaunchedEffect(cellMemoryMode) {
        prefs.edit().putString(KEY_CELL_INTELLIGENCE_MEMORY_MODE, cellMemoryMode.key).apply()
        withContext(Dispatchers.IO) { radioRepository.warmCellIntelligenceMemoryCache(cellMemoryMode) }
    }
    val refinementCoordinator = remember { RadioRefinementCoordinator(context.applicationContext) }
    val refinementSettingsPrefs = remember {
        context.getSharedPreferences(RadioRefinementSettings.PREFS_NAME, Context.MODE_PRIVATE)
    }
    val initialRadioPointCounts = remember { radioRepository.pointCounts() }
    val mapController = remember { ClearGpsMapController().apply { setEsriApiKey(EsriApiKeyStore.read(context)) } }
    val obd2Repository = remember { Obd2Repository(context.applicationContext) }
    val systemDark = androidx.compose.foundation.isSystemInDarkTheme()

    var appVisible by remember { mutableStateOf(true) }
    var positionMode by remember {
        mutableStateOf(loadPositionMode(prefs))
    }
    var mapThemeMode by remember {
        mutableStateOf(MapThemeMode.values().firstOrNull { it.key == prefs.getString(ClearGpsPreferences.KEY_MAP_STYLE, "system") } ?: MapThemeMode.SYSTEM)
    }
    var mapSourceMode by remember {
        mutableStateOf(MapSourceMode.values().firstOrNull { it.key == prefs.getString(ClearGpsPreferences.KEY_MAP_SOURCE, "online") && it != MapSourceMode.OFFLINE } ?: MapSourceMode.ONLINE)
    }
    var esriApiKeyConfigured by remember { mutableStateOf(EsriApiKeyStore.hasKey(context)) }
    var esriApiKeyInput by remember { mutableStateOf("") }
    var esriApiKeyMessage by remember {
        mutableStateOf(if (EsriApiKeyStore.hasKey(context)) "API-ключ Esri сохранён в зашифрованном хранилище." else "Для спутника Esri нужен API-ключ.")
    }
    val panelFraction = remember { Animatable(0.46f) }
    var panelVisible by remember { mutableStateOf(true) }
    var backExitArmed by remember { mutableStateOf(false) }
    var pendingMonitorStart by remember { mutableStateOf(false) }
    var pendingMockEnable by remember { mutableStateOf(false) }
    var pendingPositionMode by remember { mutableStateOf<PositionMode?>(null) }
    val mapIsDark = when (mapThemeMode) {
        MapThemeMode.SYSTEM -> systemDark
        MapThemeMode.LIGHT -> false
        MapThemeMode.DARK -> true
    }

    var liveLocation by remember { mutableStateOf<Location?>(null) }
    // Physical GPS data is kept separate so network/passive/mock fixes cannot train calibration.
    var liveGnssLocation by remember { mutableStateOf<Location?>(null) }
    var currentRadioEstimate by remember { mutableStateOf<RadioEstimate?>(null) }
    // Mirror the exact coordinate/accuracy last accepted by the foreground service so the
    // in-app map follows the same fix sent to Android's mock provider.
    var publishedMockCoordinate by remember { mutableStateOf(readPublishedMockCoordinate(prefs)) }
    var publishedMockAccuracy by remember { mutableStateOf(readPublishedMockAccuracy(prefs)) }
    // Focus the map once when a radio mode gets its first estimate; don't fight manual panning.
    var pendingRadioMapFocus by remember { mutableStateOf(positionMode.includesRadio) }
    var manualAnchor by remember { mutableStateOf(ManualLocationStore.load(context)) }
    var manualFallbackEnabled by remember { mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_MANUAL_FALLBACK_ENABLED, false)) }
    var zones by remember { mutableStateOf(ZoneStore.loadAll(context)) }
    var airportAvoidanceEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_AIRPORT_AVOIDANCE_ENABLED, true))
    }
    var airportRadiusMeters by remember {
        mutableStateOf(prefs.getInt(
            ClearGpsPreferences.KEY_AIRPORT_RADIUS_METERS,
            SpoofZoneService.DEFAULT_AIRPORT_RADIUS_METERS
        ).coerceIn(SpoofZoneService.MIN_AIRPORT_RADIUS_METERS, SpoofZoneService.MAX_AIRPORT_RADIUS_METERS))
    }
    var airportExclusions by remember {
        mutableStateOf(prefs.getString(ClearGpsPreferences.KEY_AIRPORT_EXCLUSIONS, "").orEmpty())
    }
    var airportCatalogOnlineEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_AIRPORT_CATALOG_ONLINE_ENABLED, false))
    }
    var airportCatalogSnapshot by remember { mutableStateOf(AirportCatalogStore.load(context)) }
    var airportCatalogRefreshing by remember { mutableStateOf(false) }
    var draftZone by remember { mutableStateOf(emptyList<ZonePoint>()) }
    var mapTapMode by remember { mutableStateOf(MapTapMode.NONE) }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var selectedCarSubTab by remember { mutableStateOf(CarSubTab.ANDROID_AUTO) }
    var vehicleLocationState by remember { mutableStateOf(VehicleLocationRepository.state.value) }
    var obd2Adapters by remember { mutableStateOf(emptyList<Obd2Adapter>()) }
    var selectedObd2Address by remember {
        mutableStateOf(prefs.getString(Obd2SharedState.KEY_ADAPTER_ADDRESS, "").orEmpty())
    }
    var obd2AutoReconnectEnabled by remember {
        mutableStateOf(prefs.getBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, false))
    }
    var pendingObdBleScan by remember { mutableStateOf(false) }
    var obd2PermissionRevision by remember { mutableStateOf(0) }
    var obd2BleScanning by remember { mutableStateOf(false) }
    var obd2Connected by remember { mutableStateOf(false) }
    var obd2Connecting by remember { mutableStateOf(false) }
    var obd2ConnectionRequested by remember { mutableStateOf(false) }
    var obd2ConnectJob by remember { mutableStateOf<Job?>(null) }
    var obd2ReconnectJob by remember { mutableStateOf<Job?>(null) }
    var obd2Telemetry by remember { mutableStateOf(Obd2Telemetry()) }
    var obd2ExternalBroadcastEnabled by remember {
        mutableStateOf(prefs.getBoolean(Obd2ExternalTelemetryBroadcast.KEY_ENABLED, false))
    }
    val obd2SpeedCalibration = remember { Obd2SpeedCalibration() }
    var obd2CalibrationSnapshot by remember { mutableStateOf(Obd2SpeedCalibrationSnapshot()) }
    val obd2GearRatioLearner = remember { Obd2GearRatioLearner() }
    var obd2GearLearningSnapshot by remember { mutableStateOf(Obd2GearLearningSnapshot()) }
    val obd2DriveMetricsTracker = remember { Obd2DriveMetricsTracker() }
    var obd2DriveMetricsSnapshot by remember { mutableStateOf(Obd2DriveMetricsSnapshot()) }
    var obd2Status by remember { mutableStateOf("Не подключено. Выбери сопряжённый Bluetooth OBD-II адаптер.") }
    var obd2StatusIsError by remember { mutableStateOf(false) }
    var fusionNowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var pointsView by remember { mutableStateOf(PointsView.POINTS) }
    var pointSortField by remember {
        mutableStateOf(
            RadioPointSortField.values().firstOrNull {
                it.key == prefs.getString(KEY_DATABASE_POINT_SORT_FIELD, RadioPointSortField.LAST_SEEN.key)
            } ?: RadioPointSortField.LAST_SEEN
        )
    }
    var pointSortDescending by remember {
        mutableStateOf(prefs.getBoolean(KEY_DATABASE_POINT_SORT_DESCENDING, true))
    }
    var minimumPointSightings by remember {
        mutableStateOf(prefs.getInt(KEY_DATABASE_POINT_MIN_SIGHTINGS, 1).coerceIn(1, 100))
    }
    val initialPendingPointDeletionIds = remember(prefs) {
        (prefs.getString(RadioPointDeletionBatcher.PREF_KEY, "") ?: "")
            .split(',').mapNotNull { it.toLongOrNull() }.filter { it > 0L }.toSet()
    }
    var pendingPointDeletionIds by remember { mutableStateOf(initialPendingPointDeletionIds) }
    var points by remember {
        mutableStateOf(
            radioRepository.loadLocalPoints(
                limit = RADIO_POINT_LIST_LIMIT,
                sort = RadioPointSort(pointSortField, pointSortDescending),
                minimumSightings = minimumPointSightings
            ).filterNot { it.id in initialPendingPointDeletionIds }
        )
    }
    var mapPoints by remember { mutableStateOf(emptyList<RadioPointRecord>()) }
    var cellSiteRecords by remember { mutableStateOf(radioRepository.loadCellSites()) }
    var cellSiteSectorRecords by remember { mutableStateOf(radioRepository.loadCellSiteSectors()) }
    var openStreetMapCellSiteObjects by remember {
        mutableStateOf(radioRepository.loadCachedOpenStreetMapCellSiteObjects())
    }
    var lastCellSiteRecalculationAt by remember { mutableStateOf(0L) }
    var mapPointsRevision by remember { mutableStateOf(0) }
    var mapPointLimit by remember {
        mutableStateOf(
            RadioMapPointLimitPolicy.normalizeLimit(
                prefs.getInt(ClearGpsPreferences.KEY_MAP_RADIO_POINT_LIMIT, RadioMapPointLimitPolicy.DEFAULT_LIMIT)
            )
        )
    }
    var geolocatedMapPointCount by remember { mutableStateOf(initialRadioPointCounts.geolocated) }
    var mapPointsLoading by remember { mutableStateOf(false) }
    var mapPointsLoadJob by remember { mutableStateOf<Job?>(null) }
    var history by remember { mutableStateOf(database.listHistory(150)) }
    var radioSources by remember { mutableStateOf(database.listRadioSources()) }
    var sourceDaysBySource by remember { mutableStateOf(database.listRadioSourceDays().groupBy { it.sourceId }) }
    var sourceSegmentsBySource by remember { mutableStateOf(database.listRadioSourceSegments().groupBy { it.sourceId }) }
    var pointCount by remember { mutableStateOf(initialRadioPointCounts.total) }
    var wifiDatabasePointCount by remember { mutableStateOf(initialRadioPointCounts.wifi) }
    var cellDatabasePointCount by remember { mutableStateOf(initialRadioPointCounts.cell) }
    var bleDatabasePointCount by remember { mutableStateOf(initialRadioPointCounts.ble) }
    var observationCount by remember { mutableStateOf(database.observationCount()) }
    var observationRetentionLimit by remember { mutableStateOf(database.observationRetentionLimit()) }
    var retentionLimitUpdating by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var pointTypeFilter by remember { mutableStateOf(RadioPointTypeFilter.ALL) }
    var selectedMapPoint by remember { mutableStateOf<RadioPointRecord?>(null) }
    var selectedMapLocation by remember { mutableStateOf<Pair<MapCoordinate, Double?>?>(null) }
    var pendingTransmitterPointId by remember { mutableStateOf<Long?>(null) }
    var pendingTransmitterCellSiteId by remember { mutableStateOf<Long?>(null) }
    var selectedTransmitterGroundTruth by remember { mutableStateOf<TransmitterGroundTruth?>(null) }
    var selectedCellSite by remember { mutableStateOf<CellSiteRecord?>(null) }
    var showCellSiteDetails by remember { mutableStateOf(false) }
    var cellSiteLatitudeText by remember { mutableStateOf("") }
    var cellSiteLongitudeText by remember { mutableStateOf("") }
    var cellSiteUncertaintyText by remember { mutableStateOf("") }
    var cellSiteCalculationBusy by remember { mutableStateOf(false) }
    var selectedWifiNetworkGroup by remember { mutableStateOf<WifiNetworkGroupRecord?>(null) }
    var selectedWifiNetworkCandidates by remember { mutableStateOf<List<WifiNetworkCandidate>>(emptyList()) }
    var mapViewportTopInWindowPx by remember { mutableStateOf(0) }
    var mapViewportBottomInWindowPx by remember { mutableStateOf(0) }
    var detailsSheetTopInWindowPx by remember { mutableStateOf(0) }
    var mapHeaderHeightPx by remember { mutableStateOf(0) }
    var mapHeaderBottomInWindowPx by remember { mutableStateOf(0) }
    var selectedPointObservations by remember { mutableStateOf(emptyList<RadioPointObservation>()) }
    var pendingObservationDeletion by remember { mutableStateOf<RadioPointObservation?>(null) }
    var selectedPointGroundTruth by remember { mutableStateOf<TransmitterGroundTruth?>(null) }
    var selectedPointCenter by remember { mutableStateOf<RadioPointCenter?>(null) }
    var selectedPointFocusRequest by remember { mutableStateOf(0) }
    var selectedObservationId by remember { mutableStateOf<Long?>(null) }
    var selectedMapPlacePoints by remember { mutableStateOf(emptyList<RadioPointRecord>()) }
    var showRadioPointsOnMap by remember { mutableStateOf(true) }
    var databaseDataSource by remember {
        mutableStateOf(
            DatabaseDataSource.values().firstOrNull {
                it.key == prefs.getString(ClearGpsPreferences.KEY_DATABASE_VIEW_SOURCE, "local")
            } ?: DatabaseDataSource.LOCAL
        )
    }

    var localPositionSourceEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_LOCAL_ENABLED, true))
    }
    // Use any available BeaconDB cache by default; its separate network-consent setting
    // remains opt-in and false by default, so this cannot start an online request.
    var beaconDbPositionSourceEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, true))
    }
    var openCellIdPositionSourceEnabled by remember { mutableStateOf(false) }
    var useWifi by remember { mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_USE_WIFI, true)) }
    var useCells by remember { mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_USE_CELLS, true)) }
    var useBle by remember { mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_USE_BLE, true)) }
    var wifiSsidBlacklist by remember {
        mutableStateOf(prefs.getString(ClearGpsPreferences.KEY_WIFI_SSID_BLACKLIST, RadioSsidFilter.DEFAULT_PATTERNS) ?: RadioSsidFilter.DEFAULT_PATTERNS)
    }
    var scanIntervalSeconds by remember { mutableStateOf(prefs.getInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, 3).coerceIn(1, 30)) }
    var adaptiveScan by remember { mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_ADAPTIVE_SCAN, true)) }
    var batteryProfile by remember {
        mutableStateOf(BatteryProfile.fromKey(prefs.getString(ClearGpsPreferences.KEY_BATTERY_PROFILE, BatteryProfile.NORMAL.key)))
    }
    var powerSavingEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_POWER_SAVING_ENABLED, true))
    }
    var lowBatteryThresholdPercent by remember {
        mutableStateOf(
            prefs.getInt(
                ClearGpsPreferences.KEY_LOW_BATTERY_THRESHOLD_PERCENT,
                PowerPolicy.DEFAULT_LOW_BATTERY_THRESHOLD_PERCENT
            ).coerceIn(
                PowerPolicy.MIN_LOW_BATTERY_THRESHOLD_PERCENT,
                PowerPolicy.MAX_LOW_BATTERY_THRESHOLD_PERCENT
            )
        )
    }
    var recording by remember {
        mutableStateOf(positionMode.includesRadio && prefs.getBoolean(ClearGpsPreferences.KEY_RECORDING, false))
    }
    var scanBusy by remember { mutableStateOf(false) }
    var explicitRadioScanJob by remember { mutableStateOf<Job?>(null) }
    var lastRadioScanHadFreshEstimate by remember { mutableStateOf(false) }
    var pendingRadioMapCenterAfterScan by remember { mutableStateOf(false) }
    var pendingRadioMapCenterWaitJob by remember { mutableStateOf<Job?>(null) }
    var scanMessage by remember {
        mutableStateOf("Сканирование локальное. Запиши радиоточки на известном месте, чтобы затем ориентироваться по ним без GPS.")
    }
    var lookupPhase by remember { mutableStateOf(LookupPhase.IDLE) }
    var wifiCount by remember { mutableStateOf(prefs.getInt(ClearGpsPreferences.KEY_LAST_WIFI_COUNT, 0)) }
    var cellCount by remember { mutableStateOf(prefs.getInt(ClearGpsPreferences.KEY_LAST_CELL_COUNT, 0)) }
    var bleCount by remember { mutableStateOf(prefs.getInt(ClearGpsPreferences.KEY_LAST_BLE_COUNT, 0)) }
    var observedRadioSignals by remember { mutableStateOf(emptyList<RadioSignal>()) }
    var selectedRadioCategory by remember { mutableStateOf<String?>(null) }
    var pendingManualRadioSignal by remember { mutableStateOf<RadioSignal?>(null) }
    var manualRadioPlacementIsGroundTruth by remember { mutableStateOf(false) }
    var manualRadioAccuracyText by remember { mutableStateOf("25") }
    var lastScanAt by remember { mutableStateOf(prefs.getLong(ClearGpsPreferences.KEY_LAST_SCAN_AT, 0L)) }
    var recordedCount by remember { mutableStateOf(prefs.getInt(ClearGpsPreferences.KEY_LAST_RECORDED_COUNT, 0)) }
    var beaconDbEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, false))
    }
    var beaconDbLoading by remember { mutableStateOf(false) }
    var beaconDbLookupResult by remember { mutableStateOf<BeaconDbLookupResult?>(null) }
    var beaconDbMessage by remember {
        mutableStateOf("BeaconDB отключён. Включи разрешение в настройках, если захочешь выполнить ручной запрос.")
    }
    var beaconDbLookupJob by remember { mutableStateOf<Job?>(null) }
    var beaconDbRequestToken by remember { mutableStateOf(0) }
    var openCellIdRecords by remember { mutableStateOf(emptyList<OpenCellIdCellRecord>()) }
    var openCellIdKeyConfigured by remember { mutableStateOf(false) }
    var openCellIdKeyInput by remember { mutableStateOf("") }
    var openCellIdEnabled by remember { mutableStateOf(false) }
    var beaconDbAutoRefinementEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, true))
    }
    var openCellIdLocalDbAutoLookupEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED, false))
    }
    var openStreetMapCellSiteLookupEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_OPENSTREETMAP_CELL_SITE_LOOKUP_ENABLED, false))
    }
    var passiveRadioCaptureEnabled by remember {
        mutableStateOf(prefs.getBoolean(ClearGpsPreferences.KEY_PASSIVE_RADIO_CAPTURE_ENABLED, false))
    }
    var openCellIdLoading by remember { mutableStateOf(false) }
    var openCellIdMessage by remember {
        mutableStateOf("OpenCellID выключен. Сохрани личный API-ключ и отдельно разреши ручные запросы.")
    }
    var openCellIdLookupJob by remember { mutableStateOf<Job?>(null) }
    var openCellIdRequestToken by remember { mutableStateOf(0) }
    var radioRefinementBusy by remember { mutableStateOf(false) }
    var radioRefinementRunningProvider by remember { mutableStateOf<String?>(null) }
    var radioRefinementStatus by remember {
        mutableStateOf("Выбери BeaconDB для получения оценки по текущим радиосигналам. Сотовые координаты вышек не подменяются оценкой телефона.")
    }
    var radioRefinementJob by remember { mutableStateOf<Job?>(null) }
    var radioRefinementEvents by remember { mutableStateOf(RadioRefinementEventStore.read(context)) }
    var openCellIdRefinementRequestsUsedToday by remember {
        mutableStateOf(OpenCellIdLocalDbAutoLookupBudget.requestsUsedToday(context))
    }
    var beaconRefinementIntervalMinutes by remember {
        mutableStateOf(refinementSettingsPrefs.getInt(
            RadioRefinementSettings.KEY_BEACON_INTERVAL_MINUTES,
            RadioRefinementSettings.DEFAULT_INTERVAL_MINUTES
        ).coerceIn(1, 15))
    }
    var beaconRefinementMaxRequests by remember {
        mutableStateOf(refinementSettingsPrefs.getInt(
            RadioRefinementSettings.KEY_BEACON_MAX_REQUESTS,
            RadioRefinementSettings.DEFAULT_MAX_REQUESTS
        ).coerceIn(1, 10))
    }
    var openCellIdRefinementIntervalMinutes by remember {
        mutableStateOf(refinementSettingsPrefs.getInt(
            RadioRefinementSettings.KEY_OPENCELLID_INTERVAL_MINUTES,
            RadioRefinementSettings.DEFAULT_INTERVAL_MINUTES
        ).coerceIn(1, 15))
    }
    var openCellIdRefinementMaxRequests by remember {
        mutableStateOf(refinementSettingsPrefs.getInt(
            RadioRefinementSettings.KEY_OPENCELLID_MAX_REQUESTS,
            RadioRefinementSettings.DEFAULT_MAX_REQUESTS
        ).coerceIn(1, 10))
    }
    var monitorEnabled by remember { mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false)) }
    var inertialNavigationEnabled by remember {
        mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_INERTIAL_NAV_ENABLED, false))
    }
    var autoRadioFallbackActive by remember {
        mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_AUTO_RADIO_FALLBACK_ACTIVE, false))
    }
    var mockEnabled by remember { mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false)) }
    var mockOutputActive by remember { mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)) }
    var publishLowAccuracy by remember {
        mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_PUBLISH_LOW_ACCURACY, false))
    }
    var filterState by remember { mutableStateOf(prefs.getString(LocationMonitorService.KEY_STATE, FilterState.WAITING.name) ?: FilterState.WAITING.name) }
    var riskScore by remember { mutableStateOf(prefs.getInt(LocationMonitorService.KEY_SCORE, 0)) }
    var riskEventSource by remember {
        mutableStateOf(prefs.getString(LocationMonitorService.KEY_SOURCE, "NONE") ?: "NONE")
    }
    var riskFeedbackCount by remember { mutableStateOf(RiskFeedbackStore.count(prefs)) }
    var riskBreakdown by remember {
        mutableStateOf(RiskBreakdownStore.read(prefs, SystemClock.elapsedRealtimeNanos()))
    }
    var riskReasons by remember {
        mutableStateOf((prefs.getString(LocationMonitorService.KEY_REASONS, "") ?: "").split('\n').filter { it.isNotBlank() })
    }
    var serviceStatus by remember { mutableStateOf(prefs.getString(LocationMonitorService.KEY_SERVICE_STATUS, "") ?: "") }
    var fusedMockStatus by remember {
        mutableStateOf(prefs.getString(LocationMonitorService.KEY_FUSED_MOCK_STATUS, "") ?: "")
    }
    var gnssEnvironment by remember {
        mutableStateOf(prefs.getString(LocationMonitorService.KEY_GNSS_ENVIRONMENT, "UNKNOWN") ?: "UNKNOWN")
    }
    var gnssEnvironmentReasons by remember {
        mutableStateOf((prefs.getString(LocationMonitorService.KEY_GNSS_ENVIRONMENT_REASONS, "") ?: "").split('\n').filter { it.isNotBlank() })
    }
    var gnssBaselineReady by remember {
        mutableStateOf(prefs.getBoolean(LocationMonitorService.KEY_GNSS_BASELINE_READY, false))
    }
    var gnssBaselineDeviations by remember {
        mutableStateOf((prefs.getString(LocationMonitorService.KEY_GNSS_BASELINE_DEVIATIONS, "") ?: "").split('\n').filter { it.isNotBlank() })
    }
    var gnssDiagnosticsAtNanos by remember {
        mutableStateOf(prefs.getLong(LocationMonitorService.KEY_GNSS_DIAGNOSTICS_AT_NANOS, 0L))
    }
    var gnssDiagnosticsNowNanos by remember { mutableStateOf(SystemClock.elapsedRealtimeNanos()) }
    var gnssLiveSnapshot by remember {
        mutableStateOf(GnssDiagnosticsLiveStore.snapshot(SystemClock.elapsedRealtimeNanos()))
    }
    var gnssReplayRecording by remember { mutableStateOf(GnssReplayRecorder.isRecording(context)) }
    var gnssReplayBytes by remember { mutableStateOf(GnssReplayRecorder.fileSize(context)) }
    var gnssReplayStopReason by remember { mutableStateOf(GnssReplayRecorder.lastStopReason(context)) }
    var gnssReplaySummary by remember { mutableStateOf("") }
    var detailedLogging by remember { mutableStateOf(prefs.getBoolean(DiagnosticLogStore.KEY_ENABLED, false)) }
    var diagnosticLogMaxKb by remember {
        mutableStateOf(prefs.getInt(DiagnosticLogStore.KEY_MAX_KB, DiagnosticLogStore.DEFAULT_MAX_KB)
            .coerceIn(DiagnosticLogStore.MIN_MAX_KB, DiagnosticLogStore.MAX_MAX_KB))
    }
    var showDiagnosticLogs by remember { mutableStateOf(false) }
    var diagnosticLogText by remember { mutableStateOf("") }
    var pendingCrashReport by remember { mutableStateOf(DiagnosticLogStore.readPendingCrashReport(context)) }

    var pointToEdit by remember { mutableStateOf<RadioPointRecord?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showExportOptions by remember { mutableStateOf(false) }
    var showSourceExportWarning by remember { mutableStateOf(false) }
    var pendingSourceExportId by remember { mutableStateOf<Long?>(null) }
    var pendingSourceExportDay by remember { mutableStateOf<String?>(null) }
    var pendingSourceExportType by remember { mutableStateOf<String?>(null) }
    var pendingSourceExportFileName by remember { mutableStateOf<String?>(null) }
    var showZoneNameDialog by remember { mutableStateOf(false) }
    var zoneName by remember { mutableStateOf("") }
    var zoneToEdit by remember { mutableStateOf<SavedRiskZone?>(null) }
    var showRadioOnlyInfo by remember { mutableStateOf(false) }
    var showMapLayers by remember { mutableStateOf(false) }
    var showMapStyle by remember { mutableStateOf(false) }
    var mapLayerVisibility by remember { mutableStateOf(MapLayerPreferences.load(prefs)) }
    var pendingRecordScan by remember { mutableStateOf(false) }

    // Load and publish the local database UI from the caller's existing coroutine.
    // A scan must not start a nested rememberCoroutineScope job: that scope may already
    // have left the composition by the time an asynchronous scan returns.
    suspend fun refreshMapPointsInCurrentCoroutine(limit: Int = mapPointLimit) {
        val loaded = withContext(Dispatchers.IO) {
            radioRepository.loadMapPoints(limit) to radioRepository.pointCounts().geolocated
        }
        if (limit == mapPointLimit) {
            mapPoints = loaded.first.filterNot { it.id in pendingPointDeletionIds }
            geolocatedMapPointCount = loaded.second
            mapPointsRevision++
        }
    }

    fun changeMapPointLimit(requested: Int) {
        val normalized = RadioMapPointLimitPolicy.normalizeLimit(requested)
        if (normalized == mapPointLimit) return
        mapPointLimit = normalized
        prefs.edit().putInt(ClearGpsPreferences.KEY_MAP_RADIO_POINT_LIMIT, normalized).apply()
        mapPointsLoadJob?.cancel()
        mapPointsLoadJob = scope.launch {
            mapPointsLoading = true
            try {
                refreshMapPointsInCurrentCoroutine(normalized)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Toast.makeText(context, "Не удалось загрузить точки карты: " +
                    (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            } finally {
                if (mapPointLimit == normalized) mapPointsLoading = false
            }
        }
    }

    suspend fun refreshLocalUiInCurrentCoroutine() {
        val query = searchQuery
        val sort = RadioPointSort(pointSortField, pointSortDescending)
        points = withContext(Dispatchers.IO) {
            radioRepository.loadLocalPoints(
                query = query,
                limit = RADIO_POINT_LIST_LIMIT,
                sort = sort,
                minimumSightings = minimumPointSightings
            ).filterNot { it.id in pendingPointDeletionIds }
        }
        refreshMapPointsInCurrentCoroutine(mapPointLimit)
        cellSiteRecords = withContext(Dispatchers.IO) { radioRepository.loadCellSites() }
        cellSiteSectorRecords = withContext(Dispatchers.IO) { radioRepository.loadCellSiteSectors() }
        openStreetMapCellSiteObjects = withContext(Dispatchers.IO) {
            radioRepository.loadCachedOpenStreetMapCellSiteObjects()
        }
        history = withContext(Dispatchers.IO) { database.listHistory(150) }
        radioSources = withContext(Dispatchers.IO) { database.listRadioSources() }
        sourceDaysBySource = withContext(Dispatchers.IO) { database.listRadioSourceDays().groupBy { it.sourceId } }
        sourceSegmentsBySource = withContext(Dispatchers.IO) { database.listRadioSourceSegments().groupBy { it.sourceId } }
        val refreshedPointCounts = withContext(Dispatchers.IO) { radioRepository.pointCounts() }
        pointCount = refreshedPointCounts.total
        wifiDatabasePointCount = refreshedPointCounts.wifi
        cellDatabasePointCount = refreshedPointCounts.cell
        bleDatabasePointCount = refreshedPointCounts.ble
        observationCount = withContext(Dispatchers.IO) { database.observationCount() }
        zones = ZoneStore.loadAll(context)
    }

    fun refreshLocalUi() {
        scope.launch { refreshLocalUiInCurrentCoroutine() }
    }

    val pointDeletionBatcher = remember(database) {
        RadioPointDeletionBatcher(context.applicationContext, database, scope) { pendingIds, didFlush ->
            pendingPointDeletionIds = pendingIds
            if (didFlush) scope.launch { refreshLocalUiInCurrentCoroutine() }
        }
    }

    suspend fun showRadioDeletionUndoSnackbar(message: String, undoToken: String?) {
        if (undoToken == null) {
            snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
            return
        }
        val result = try {
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Отменить",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                database.discardRadioSourceDeletionUndo(undoToken)
            }
            throw cancelled
        }
        if (result == SnackbarResult.ActionPerformed) {
            val restored = withContext(Dispatchers.IO) {
                database.undoRadioSourceDeletion(undoToken)
            }
            refreshLocalUiInCurrentCoroutine()
            snackbarHostState.showSnackbar(
                if (restored) "Удаление отменено, данные восстановлены."
                else "Отмена недоступна: срок истёк или источник уже изменён.",
                withDismissAction = true,
                duration = SnackbarDuration.Short
            )
        } else {
            withContext(Dispatchers.IO) { database.discardRadioSourceDeletionUndo(undoToken) }
        }
    }


    var hadLiveLocation by remember { mutableStateOf(liveLocation != null) }
    LaunchedEffect(liveLocation != null) {
        val hasLocation = liveLocation != null
        if (hasLocation && !hadLiveLocation && appVisible) {
            premiumHaptics.play(PremiumHapticEvent.FIX_ACQUIRED)
        }
        hadLiveLocation = hasLocation
    }

    var hadRadioEstimate by remember { mutableStateOf(currentRadioEstimate != null) }
    LaunchedEffect(currentRadioEstimate != null, positionMode) {
        val hasEstimate = currentRadioEstimate != null
        if (hasEstimate && !hadRadioEstimate && appVisible && positionMode.usesRadio) {
            premiumHaptics.play(PremiumHapticEvent.FIX_ACQUIRED)
        }
        hadRadioEstimate = hasEstimate
    }

    fun navigateToTab(tab: AppTab) {
        if (selectedTab != tab) premiumHaptics.play(PremiumHapticEvent.SELECTION)
        selectedTab = tab
        if (tab != AppTab.MAP) {
            showMapLayers = false
            showMapStyle = false
        }
        panelVisible = true
        scope.launch { panelFraction.animateTo(0.82f, animationSpec = tween(220)) }
        if (tab == AppTab.POINTS) refreshLocalUi()
    }

    fun openRadioPointDetails(pointId: Long) {
        mapController.clearPendingFocus()
        scope.launch {
            // Keep the current detail sheet and map layers in place while the next record
            // loads. Removing them here caused a close/reopen animation and a visible map flash.
            selectedMapPlacePoints = emptyList()
            val loaded = try {
                withContext(Dispatchers.IO) {
                    val point = database.findPoint(pointId) ?: return@withContext null
                    val history = database.listObservations(point).toMutableList()
                    val groundTruth = database.getTransmitterGroundTruth(point.id)
                    val group = if (point.type == "wifi") database.findWifiNetworkGroup(point.id) else null
                    val candidates = if (point.type == "wifi") {
                        val allWifi = radioRepository.loadLocalPoints(
                            limit = RadioRepository.MAX_LIST_LIMIT,
                            minimumSightings = 1
                        ).filter { it.type == "wifi" }
                        WifiNetworkGroupingPolicy.suggestCandidates(
                            source = point,
                            pool = allWifi,
                            excludedPointIds = group?.members?.map { it.id }?.toSet().orEmpty()
                        )
                    } else emptyList()
                    Triple(point, RadioObservationSortPolicy.strongestFirst(history), Triple(group, candidates, groundTruth))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: android.database.sqlite.SQLiteException) {
                Toast.makeText(
                    context,
                    "Не удалось открыть точку: ошибка локальной базы данных.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            val data = loaded ?: return@launch
            val point = data.first
            val observations = data.second
            val center = estimateObservationCenter(observations)
            selectedMapPoint = point
            selectedWifiNetworkGroup = data.third.first
            selectedWifiNetworkCandidates = data.third.second
            selectedPointGroundTruth = data.third.third
            selectedPointObservations = observations
            selectedPointCenter = center
            selectedObservationId = null
            selectedPointFocusRequest += 1
        }
    }

    fun closeRadioPointDetails() {
        mapController.clearPendingFocus()
        selectedMapPlacePoints = emptyList()
        selectedMapPoint = null
        selectedPointGroundTruth = null
        selectedWifiNetworkGroup = null
        selectedWifiNetworkCandidates = emptyList()
        selectedPointObservations = emptyList()
        selectedPointCenter = null
        selectedObservationId = null
        detailsSheetTopInWindowPx = 0
        mapController.setViewportPadding(0, 0)
    }

    fun beginManualRadioPlacement(signal: RadioSignal, groundTruth: Boolean = false) {
        selectedRadioCategory = null
        closeRadioPointDetails()
        pendingManualRadioSignal = signal
        manualRadioPlacementIsGroundTruth = groundTruth
        manualRadioAccuracyText = "25"
        navigateToTab(AppTab.MAP)
        val initial = liveLocation?.let { MapCoordinate(it.latitude, it.longitude) }
            ?: manualAnchor?.let { MapCoordinate(it.latitude, it.longitude) }
        if (initial != null) scope.launch {
            delay(300)
            mapController.focus(initial, 17.0)
        }
    }

    fun handleRadioSignalSelected(signal: RadioSignal) {
        scope.launch {
            val existing = withContext(Dispatchers.IO) {
                database.findPoint(signal.type, signal.identifier)
            }
            if (existing != null) {
                selectedRadioCategory = null
                navigateToTab(AppTab.MAP)
                openRadioPointDetails(existing.id)
            } else {
                beginManualRadioPlacement(signal)
            }
        }
    }

    fun openRadioPointsAtMap(pointIds: List<Long>) {
        val ids = pointIds.asSequence().filter { it > 0L }.distinct().toList()
        if (ids.isEmpty()) return
        if (ids.size == 1) {
            openRadioPointDetails(ids.single())
            return
        }

        mapController.clearPendingFocus()
        scope.launch {
            selectedMapPlacePoints = emptyList()
            selectedMapPoint = null
            selectedPointObservations = emptyList()
            selectedPointCenter = null
            selectedObservationId = null
            detailsSheetTopInWindowPx = 0
            mapController.setViewportPadding(0, 0)
            val loaded = try {
                withContext(Dispatchers.IO) {
                    ids.mapNotNull { pointId -> database.findPoint(pointId) }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: android.database.sqlite.SQLiteException) {
                Toast.makeText(
                    context,
                    "Не удалось открыть список точек: ошибка локальной базы данных.",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            when (loaded.size) {
                0 -> Unit
                1 -> openRadioPointDetails(loaded.single().id)
                else -> {
                    selectedMapPlacePoints = loaded
                    val coordinates = loaded.mapNotNull { point ->
                        val latitude = point.latitude ?: return@mapNotNull null
                        val longitude = point.longitude ?: return@mapNotNull null
                        MapCoordinate(latitude, longitude)
                    }
                    val density = context.resources.displayMetrics.density
                        .takeIf { it.isFinite() && it > 0f } ?: 1f
                    mapController.fitCoordinates(
                        coordinates,
                        paddingPx = (24f * density).roundToInt(),
                        durationMs = 950
                    )
                }
            }
        }
    }

    fun saveUseFlags() {
        prefs.edit().putBoolean(ClearGpsPreferences.KEY_USE_WIFI, useWifi)
            .putBoolean(ClearGpsPreferences.KEY_USE_CELLS, useCells)
            .putBoolean(ClearGpsPreferences.KEY_USE_BLE, useBle).apply()
    }

    fun applyPositionMode(mode: PositionMode) {
        if (!mode.includesRadio) {
            // Switching to a source selection without radio must stop in-flight radio scans and turn off
            // persistent radio recording so it cannot silently resume later.
            explicitRadioScanJob?.cancel()
            explicitRadioScanJob = null
            if (recording) {
                recording = false
                prefs.edit().putBoolean(ClearGpsPreferences.KEY_RECORDING, false).apply()
            }
            scanMessage = "Радиосканирование отключено в режиме GPS."
            lookupPhase = LookupPhase.IDLE
        }
        positionMode = mode
        prefs.edit().putString(ClearGpsPreferences.KEY_POSITION_MODE, mode.key).apply()
        currentRadioEstimate = null
        publishedMockCoordinate = null
        publishedMockAccuracy = null
        pendingRadioMapFocus = mode.includesRadio
        if (!mode.usesGps) {
            liveLocation = null
            liveGnssLocation = null
        }
        if (monitorEnabled) {
            val intent = Intent(context, LocationMonitorService::class.java)
                .setAction(LocationMonitorService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }
        if (mode.usesRadio) showRadioOnlyInfo = true
    }

    suspend fun performScan(recordNow: Boolean, awaitFreshWifiScan: Boolean = true) {
        if (!positionMode.includesRadio) {
            // Hard guard: no route to RadioGeolocationRepository when radio is not selected,
            // including stale callbacks that fire after the user changes mode.
            lastRadioScanHadFreshEstimate = false
            scanMessage = "Радиосканирование отключено в режиме GPS."
            lookupPhase = LookupPhase.IDLE
        } else if (!scanBusy) {
            scanBusy = true
            lastRadioScanHadFreshEstimate = false
            lookupPhase = LookupPhase.SCANNING
            scanMessage = if (recordNow) "Сохраняю наблюдения в локальную SQLite-базу…" else "Сканирую Wi‑Fi, мобильные соты и Bluetooth LE…"
            try {
                val now = System.currentTimeMillis()
                // An estimate derived from the local database is not a ground-truth reference.
                // Never feed it back into the database as a newly "known" coordinate.
                val trustedRadioEstimate = currentRadioEstimate?.takeIf {
                    val age = now - it.updatedAt
                    age in 0..30L * 60L * 1_000L && it.matchedCount >= 3 && it.accuracyMeters <= 1_000.0
                }
                val reference = if (positionMode.usesRadio) null
                    else currentReference(liveLocation, manualAnchor)
                val liveFixForZone = if (positionMode.usesRadio) null
                    else liveLocation?.takeIf { now - it.time in 0..30_000L }
                val observedPosition = if (positionMode.usesRadio) {
                    trustedRadioEstimate?.let { ZonePoint(it.latitude, it.longitude) }
                } else {
                    liveFixForZone?.let { ZonePoint(it.latitude, it.longitude) }
                }
                val observedAccuracyMeters = if (positionMode.usesRadio) {
                    trustedRadioEstimate?.accuracyMeters
                } else {
                    liveFixForZone?.takeIf {
                        it.hasAccuracy() && it.accuracy.isFinite() && it.accuracy >= 0f
                    }?.accuracy?.toDouble()
                }
                val insideRiskZone = observedPosition?.let { point ->
                    zones.any { zone ->
                        zone.enabled && ZoneGeometry.contains(point, zone.points, observedAccuracyMeters)
                    }
                } == true
                val result = repository.scan(
                    record = recordNow && !insideRiskZone,
                    reference = if (insideRiskZone) null else reference,
                    mode = positionMode.key,
                    useWifi = useWifi,
                    useCells = useCells,
                    useBle = useBle,
                    awaitFreshWifiScan = awaitFreshWifiScan
                )
                lastRadioScanHadFreshEstimate = result.estimate != null
                wifiCount = result.wifiCount
                cellCount = result.cellCount
                bleCount = result.beaconCount
                observedRadioSignals = result.observedSignals
                recordedCount = result.recordedCount
                lastScanAt = System.currentTimeMillis()
                val nowAfterScan = System.currentTimeMillis()
                val lastCredibleEstimate = currentRadioEstimate?.takeIf {
                    RadioFixReliability.canDisplayLastRadioEstimateOnMap(
                        it.updatedAt, nowAfterScan, it.matchedCount, it.accuracyMeters
                    )
                }
                // A single throttled/empty radio scan is not evidence that the previously
                // confirmed coordinate vanished. Keep it briefly, with an explicit stale status,
                // instead of flickering the map and mock UI to "no fix" every few seconds.
                currentRadioEstimate = result.estimate ?: lastCredibleEstimate
                val retainedHint = if (result.estimate == null && lastCredibleEstimate != null) {
                    val ageSeconds = ((nowAfterScan - lastCredibleEstimate.updatedAt).coerceAtLeast(0L) / 1_000L)
                    " Последняя подтверждённая радио-оценка сохранена на экране (${ageSeconds} с); текущий скан её не подтвердил."
                } else ""
                scanMessage = result.message +
                    (if (recordNow && result.recordedCount > 0) " Сохранено/обновлено записей: " + result.recordedCount + "." else "") +
                    (if (recordNow && insideRiskZone) " Запись точек отключена: позиция попала в зону риска." else "") +
                    retainedHint
                lookupPhase = when {
                    result.estimate != null -> LookupPhase.UPDATED
                    lastCredibleEstimate != null -> LookupPhase.STALE
                    result.wifiCount + result.cellCount + result.beaconCount == 0 -> LookupPhase.ERROR
                    else -> LookupPhase.NO_MATCH
                }
                refreshLocalUiInCurrentCoroutine()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                // Leaving composition cancels the scan. Do not misreport cancellation as a
                // radio/GPS scan failure, and never launch a new remembered scope from here.
                throw cancelled
            } catch (error: SecurityException) {
                lastRadioScanHadFreshEstimate = false
                DiagnosticLogStore.log(context, "RADIO_UI", "Сканирование отклонено Android: ${error.message ?: "SecurityException"}", "ERROR")
                scanMessage = "Android запретил сканирование. Проверь разрешения и системные настройки геолокации."
                lookupPhase = LookupPhase.ERROR
            } catch (error: Exception) {
                lastRadioScanHadFreshEstimate = false
                DiagnosticLogStore.log(context, "RADIO_UI", "Ошибка локального сканирования: ${error.javaClass.simpleName}: ${error.message ?: "без описания"}", "ERROR")
                scanMessage = "Ошибка локального сканирования: " + (error.message ?: "неизвестная ошибка")
                lookupPhase = LookupPhase.ERROR
            } finally {
                scanBusy = false
            }
        }
    }

    fun completePendingRadioMapCenter() {
        if (!pendingRadioMapCenterAfterScan) return
        pendingRadioMapCenterAfterScan = false
        val estimateCoordinate = currentRadioEstimate?.let {
            MapCoordinate(it.latitude, it.longitude)
        }
        val coordinate = if (riskEventSource.startsWith("LOCAL_RADIO") && mockOutputActive) {
            publishedMockCoordinate ?: estimateCoordinate
        } else {
            estimateCoordinate
        }
        if (coordinate != null) mapController.focus(coordinate, 15.0)
        else mapController.focusPrimary()
    }

    fun waitForCurrentRadioScanAndCenter() {
        if (pendingRadioMapCenterWaitJob?.isActive == true) return
        pendingRadioMapCenterWaitJob = scope.launch {
            while (scanBusy || explicitRadioScanJob?.isActive == true) delay(100L)
            completePendingRadioMapCenter()
            pendingRadioMapCenterWaitJob = null
        }
    }

    fun launchRadioScan(recordNow: Boolean, afterScan: (() -> Unit)? = null) {
        if (!positionMode.includesRadio) {
            pendingRadioMapCenterAfterScan = false
            scanMessage = "Радиоисточник не выбран."
            lookupPhase = LookupPhase.IDLE
            return
        }
        if (scanBusy || explicitRadioScanJob?.isActive == true) {
            if (pendingRadioMapCenterAfterScan) waitForCurrentRadioScanAndCenter()
            return
        }
        explicitRadioScanJob = scope.launch {
            try {
                performScan(recordNow)
                afterScan?.invoke()
            } finally {
                completePendingRadioMapCenter()
            }
        }
    }

    // Ask for the app's runtime permissions as soon as the app opens.
    // ACCESS_MOCK_LOCATION is not a runtime permission; its manifest declaration makes
    // Clear GPS eligible for Android's Developer options mock-location picker.
    val startupPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val missing = mutableListOf<String>()
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            missing += "точная геолокация"
        }
        if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            missing += "геолокация"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) &&
            context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
            missing += "устройства Wi-Fi поблизости"
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                missing += "поиск Bluetooth-устройств"
            }
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                missing += "доступ к Bluetooth"
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            missing += "уведомления"
        }
        if (missing.isNotEmpty()) {
            Toast.makeText(
                context,
                "Не все разрешения выданы: " + missing.distinct().joinToString(", ") +
                    ". Часть функций будет ограничена.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val wifiRttPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        launchRadioScan(pendingRecordScan) {
            if (!granted) scanMessage += " Wi-Fi RTT отключён без разрешения «Устройства поблизости»; обычное Wi-Fi-позиционирование продолжено."
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        launchRadioScan(pendingRecordScan) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && result[Manifest.permission.BLUETOOTH_SCAN] != true) {
                scanMessage += " Bluetooth недоступен без разрешения, но Wi‑Fi и сотовое сканирование продолжены."
            }
        }
    }

    fun startMonitoringWithPermission(enableMock: Boolean) {
        if ((positionMode.gpsOnly || positionMode.usesAndroidAuto) && !hasFineLocationPermission(context)) {
            serviceStatus = "Для режима «Только GPS» требуется разрешение «Точное местоположение»."
            Toast.makeText(context, serviceStatus, Toast.LENGTH_LONG).show()
            return
        }
        try {
            prefs.edit().putBoolean(LocationMonitorService.KEY_MONITORING, true)
                .putBoolean(LocationMonitorService.KEY_MOCK_ENABLED,
                    enableMock || prefs.getBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false)).apply()
            val intent = Intent(context, LocationMonitorService::class.java).setAction(LocationMonitorService.ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent) else context.startService(intent)
            monitorEnabled = true
            serviceStatus = "Мониторинг запущен"
            if (enableMock) {
                mockEnabled = true
                Toast.makeText(context, "Выбери Clear GPS как приложение фиктивного местоположения в настройках разработчика.", Toast.LENGTH_LONG).show()
            }
        } catch (error: Exception) {
            prefs.edit().putBoolean(LocationMonitorService.KEY_MONITORING, false)
                .putBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false).apply()
            monitorEnabled = false; mockEnabled = false
            serviceStatus = "Не удалось запустить мониторинг: " + (error.message ?: error.javaClass.simpleName)
            Toast.makeText(context, serviceStatus, Toast.LENGTH_LONG).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val requestedPositionMode = pendingPositionMode
        if (requestedPositionMode != null) {
            pendingPositionMode = null
            if (hasFineLocationPermission(context)) {
                applyPositionMode(requestedPositionMode)
            } else {
                serviceStatus = "Для режима «Только GPS» требуется разрешение «Точное местоположение»."
                Toast.makeText(context, serviceStatus, Toast.LENGTH_LONG).show()
            }
        } else if (pendingMonitorStart) {
            pendingMonitorStart = false
            val requiredPermissionGranted = if (positionMode.gpsOnly || positionMode.usesAndroidAuto) {
                hasFineLocationPermission(context)
            } else {
                hasAnyLocationPermission(context)
            }
            if (requiredPermissionGranted) {
                startMonitoringWithPermission(pendingMockEnable)
                pendingMockEnable = false
            } else {
                pendingMockEnable = false
                val message = if (positionMode.usesAndroidAuto) {
                    "Android Auto не запущен: дай Clear GPS разрешение «Точное местоположение»."
                } else if (positionMode.gpsOnly) {
                    "Режим «Только GPS» не запущен: дай Clear GPS разрешение «Точное местоположение»."
                } else {
                    "Мониторинг не запущен: разрешение геолокации отклонено."
                }
                serviceStatus = message
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        } else if (!positionMode.includesRadio) {
            pendingRadioMapCenterAfterScan = false
            scanMessage = "Радиоисточник не выбран."
            lookupPhase = LookupPhase.IDLE
        } else if (result.values.any { it }) {
            if (useBle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                bluetoothPermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_SCAN))
            } else {
                launchRadioScan(pendingRecordScan)
            }
        } else {
            pendingRadioMapCenterAfterScan = false
            scanMessage = "Без разрешения геолокации Android ограничивает сканирование Wi‑Fi и сотовых сетей."
            lookupPhase = LookupPhase.ERROR
        }
    }

    fun selectPositionMode(requestedMode: PositionMode) {
        if ((requestedMode.gpsOnly || requestedMode.usesAndroidAuto) && !hasFineLocationPermission(context)) {
            pendingPositionMode = requestedMode
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            applyPositionMode(requestedMode)
        }
    }

    val startScan: (Boolean) -> Unit = { recordNow ->
        if (!positionMode.includesRadio) {
            scanMessage = "Радиоисточник не выбран."
            lookupPhase = LookupPhase.IDLE
        } else {
            pendingRecordScan = recordNow
            if (!hasAnyLocationPermission(context)) {
                locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) &&
                context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
                wifiRttPermissionLauncher.launch(Manifest.permission.NEARBY_WIFI_DEVICES)
            } else if (useBle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                bluetoothPermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_SCAN))
            } else {
                launchRadioScan(recordNow)
            }
        }
    }

    fun startBeaconDbLookup() {
        if (!beaconDbEnabled) {
            beaconDbMessage = "BeaconDB отключён в настройках. Сетевого запроса не было."
            return
        }
        if (beaconDbLoading || beaconDbLookupJob?.isActive == true) return

        val requestToken = beaconDbRequestToken + 1
        beaconDbRequestToken = requestToken
        beaconDbLoading = true
        beaconDbMessage = "Сканирую доступные Wi-Fi, BLE-маяки и соты; запрос ещё не отправлен…"
        val queryJob = scope.launch {
            try {
                val result = repository.lookupBeaconDbAllRadios()
                if (requestToken == beaconDbRequestToken && beaconDbEnabled) {
                    beaconDbLookupResult = result
                    beaconDbMessage = result.message
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (requestToken == beaconDbRequestToken && beaconDbEnabled) {
                    beaconDbMessage = "Ошибка BeaconDB: " + error.javaClass.simpleName +
                        ". Локальная база не изменена."
                    beaconDbLookupResult = null
                }
            } finally {
                if (requestToken == beaconDbRequestToken) {
                    beaconDbLoading = false
                    beaconDbLookupJob = null
                }
            }
        }
        beaconDbLookupJob = queryJob
    }

    fun startOpenCellIdLookup() {
        openCellIdMessage = "OpenCellID отключён. Текущие поддерживаемые сотовые сигналы отправляются в BeaconDB только при отдельном согласии."
        openCellIdLoading = false
    }

    fun saveEsriApiKey() {
        val saved = EsriApiKeyStore.save(context, esriApiKeyInput)
        if (saved) {
            esriApiKeyConfigured = true
            esriApiKeyInput = ""
            esriApiKeyMessage = "API-ключ Esri зашифрован Android Keystore и сохранён локально."
            mapController.setEsriApiKey(EsriApiKeyStore.read(context))
        } else {
            esriApiKeyMessage = "Не удалось сохранить ключ. Проверь формат API-ключа и доступность Android Keystore."
        }
    }

    fun forgetEsriApiKey() {
        EsriApiKeyStore.clear(context)
        esriApiKeyConfigured = false
        esriApiKeyInput = ""
        esriApiKeyMessage = "API-ключ Esri удалён. Спутниковые тайлы не загружаются."
        mapController.setEsriApiKey(null)
    }

    fun saveOpenCellIdApiKey() {
        val saved = OpenCellIdKeyStore.save(context, openCellIdKeyInput)
        if (saved) {
            openCellIdKeyConfigured = true
            openCellIdKeyInput = ""
            openCellIdMessage = "API-ключ зашифрован Android Keystore и сохранён локально."
        } else {
            openCellIdMessage = "Не удалось сохранить ключ. Проверь формат ключа и доступность Android Keystore."
        }
    }

    fun forgetOpenCellIdApiKey() {
        openCellIdRequestToken += 1
        openCellIdLookupJob?.cancel()
        openCellIdLookupJob = null
        openCellIdLoading = false
        OpenCellIdKeyStore.clear(context)
        openCellIdKeyConfigured = false
        openCellIdEnabled = false
        openCellIdKeyInput = ""
        openCellIdMessage = "API-ключ удалён из зашифрованного хранилища; запросы выключены."
    }

    fun appendRadioRefinementEvent(event: RadioRefinementEvent) {
        radioRefinementEvents = RadioRefinementEventStore.read(context)
        radioRefinementStatus = event.message
        openCellIdRefinementRequestsUsedToday = OpenCellIdLocalDbAutoLookupBudget.requestsUsedToday(context)
    }

    fun stopRadioRefinement() {
        radioRefinementJob?.cancel()
        radioRefinementStatus = "Остановка уточнения запрошена. Текущий сетевой вызов может завершиться до отмены."
    }

    fun startBeaconDbLocalRefinement() {
        if (radioRefinementBusy) return
        radioRefinementBusy = true
        radioRefinementRunningProvider = "beacondb"
        radioRefinementStatus = "Подготавливаю недавние Wi-Fi-выборки из локальной базы…"
        val job = scope.launch {
            try {
                val result = refinementCoordinator.refineBeaconDb(
                    requestedMaxRequests = beaconRefinementMaxRequests,
                    intervalMinutes = beaconRefinementIntervalMinutes,
                    onEvent = ::appendRadioRefinementEvent
                )
                radioRefinementStatus = result.message
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                radioRefinementStatus = "Ручное уточнение BeaconDB остановлено."
                throw cancelled
            } catch (error: Exception) {
                val message = "Ошибка уточнения BeaconDB: ${error.message ?: error.javaClass.simpleName}"
                RadioRefinementEventStore.append(context, "BeaconDB", "error", message)
                radioRefinementEvents = RadioRefinementEventStore.read(context)
                radioRefinementStatus = message
            } finally {
                radioRefinementBusy = false
                radioRefinementRunningProvider = null
                radioRefinementJob = null
                radioRefinementEvents = RadioRefinementEventStore.read(context)
                openCellIdRefinementRequestsUsedToday = OpenCellIdLocalDbAutoLookupBudget.requestsUsedToday(context)
                refreshLocalUiInCurrentCoroutine()
            }
        }
        radioRefinementJob = job
    }

    fun startOpenCellIdLocalRefinement() {
        if (radioRefinementBusy) return
        radioRefinementBusy = true
        radioRefinementRunningProvider = "opencellid"
        radioRefinementStatus = "Подготавливаю локальные сотовые точки…"
        val job = scope.launch {
            try {
                val result = refinementCoordinator.refineOpenCellId(
                    requestedMaxRequests = openCellIdRefinementMaxRequests,
                    intervalMinutes = openCellIdRefinementIntervalMinutes,
                    onEvent = ::appendRadioRefinementEvent
                )
                radioRefinementStatus = result.message
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                radioRefinementStatus = "Ручное уточнение OpenCellID остановлено."
                throw cancelled
            } catch (error: Exception) {
                val message = "Ошибка уточнения OpenCellID: ${error.message ?: error.javaClass.simpleName}"
                RadioRefinementEventStore.append(context, "OpenCellID", "error", message)
                radioRefinementEvents = RadioRefinementEventStore.read(context)
                radioRefinementStatus = message
            } finally {
                radioRefinementBusy = false
                radioRefinementRunningProvider = null
                radioRefinementJob = null
                radioRefinementEvents = RadioRefinementEventStore.read(context)
                openCellIdRefinementRequestsUsedToday = OpenCellIdLocalDbAutoLookupBudget.requestsUsedToday(context)
                refreshLocalUiInCurrentCoroutine()
            }
        }
        radioRefinementJob = job
    }

    fun publishBeaconDbEstimateAsMock() {
        if (!beaconDbEnabled) {
            beaconDbMessage = "BeaconDB отключён. Запрос на публикацию не отправлялся."
            return
        }
        val coordinate = beaconDbLookupResult?.coordinate
        if (coordinate == null) {
            beaconDbMessage = "Нет пригодной оценки BeaconDB для публикации."
            return
        }
        if (!monitorEnabled || !mockEnabled) {
            beaconDbMessage = "Сначала включи «Включить фикс» на главном экране и Mock GPS. Оценка не опубликована."
            Toast.makeText(
                context,
                "Сначала включи «Включить фикс» и Mock GPS на главном экране.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        try {
            val intent = Intent(context, LocationMonitorService::class.java).apply {
                action = LocationMonitorService.ACTION_PUBLISH_BEACONDB_FIX
                putExtra(LocationMonitorService.EXTRA_BEACONDB_LATITUDE, coordinate.latitude)
                putExtra(LocationMonitorService.EXTRA_BEACONDB_LONGITUDE, coordinate.longitude)
                putExtra(LocationMonitorService.EXTRA_BEACONDB_ACCURACY, coordinate.accuracyMeters)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            beaconDbMessage =
                "Запрошена публикация результата через Mock GPS + Network на 2 минуты. " +
                "Новые запросы к BeaconDB не выполняются; погрешность будет консервативно увеличиваться."
        } catch (error: Exception) {
            beaconDbMessage = "Не удалось запустить публикацию mock-координат: " +
                (error.message ?: error.javaClass.simpleName)
        }
    }

    val exportGnssReplayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val data = withContext(Dispatchers.IO) { GnssReplayRecorder.readLogBytes(context) }
                if (data.isEmpty()) throw IllegalStateException("Нет доступного replay-файла.")
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.use { it.write(data) }
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                }
                Toast.makeText(context, "Replay сохранён в выбранный файл. Автоматической отправки нет.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка экспорта replay: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    val openGnssReplayLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val raw = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Не удалось открыть replay-файл.")
                    input.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val read = stream.read(buffer)
                            if (read < 0) break
                            total += read
                            if (total > org.cleargps.core.GnssReplayCodec.MAX_BYTES)
                                throw IllegalArgumentException("Replay превышает лимит 2 МиБ.")
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    }
                }
                val importOutcome = withContext(Dispatchers.Default) {
                    val sourceText = String(raw, Charsets.UTF_8)
                    val firstLine = sourceText.removePrefix("\uFEFF").lineSequence().firstOrNull { it.isNotBlank() }?.trim()
                    if (org.cleargps.core.GnssReplayCodec.isSupportedHeader(firstLine)) {
                        val decoded = org.cleargps.core.GnssReplayCodec.decode(sourceText)
                        if (decoded.error != null) throw IllegalArgumentException(decoded.error)
                        Triple(org.cleargps.core.GnssReplayRunner().replay(decoded), false, "")
                    } else {
                        val imported = org.cleargps.core.GnssLoggerCsvImporter.decode(sourceText)
                        if (imported.decoded.error != null) throw IllegalArgumentException(imported.decoded.error)
                        val details = "Google GnssLogger CSV: Raw " + imported.stats.rawRows +
                            ", Fix " + imported.stats.fixRows + ", Status " + imported.stats.statusRows +
                            ", Agc " + imported.stats.agcRows + ", датчиков " + imported.stats.sensorSamples + ". "
                        Triple(org.cleargps.core.GnssReplayRunner().replay(imported.decoded), true, details)
                    }
                }
                val summary = importOutcome.first
                gnssReplaySummary = if (summary.error != null) {
                    "Реплей не выполнен: " + summary.error
                } else {
                    importOutcome.third +
                        "Реплей завершён: GPS " + summary.gpsFixes + ", network " + summary.networkFixes +
                        ", GNSS-кадров " + summary.signalFrames + ", raw measurements " + summary.rawMeasurementRecords +
                        ", отсчётов датчиков " + summary.sensorSamples +
                        ", радиокадров " + summary.radioSnapshots +
                        ", радионаблюдений " + summary.radioObservations +
                        "; пиковый пересчитанный риск " + summary.peakRiskScore +
                        "/100, подтверждённых состояний " + summary.confirmedAssessments +
                        ". Пропущено строк: " + summary.skippedLines + ". " +
                        (if (importOutcome.second) "CSV обработан; завершающая запись Clear GPS не требуется."
                        else if (summary.hasFooter) "Файл завершён корректно."
                        else "Файл неполный: завершающая запись отсутствует.")
                }
            } catch (error: Exception) {
                gnssReplaySummary = "Не удалось выполнить реплей: " + (error.message ?: error.javaClass.simpleName)
            }
        }
    }
    val exportRiskFeedbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val json = withContext(Dispatchers.IO) { RiskFeedbackStore.exportJson(prefs) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(json) }
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                }
                Toast.makeText(context, "Обезличенная разметка риска сохранена в выбранное место. Clear GPS не отправляет файл автоматически.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка экспорта разметки: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val csv = withContext(Dispatchers.IO) { database.exportWigleCsv() }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csv) }
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                }
                Toast.makeText(context, "WiGLE CSV сохранён в выбранное место. История наблюдений включена; Clear GPS не отправляет файл автоматически.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка экспорта: " + (error.message ?: "неизвестная ошибка"), Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportSourceCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        val sourceId = pendingSourceExportId
        val dayKey = pendingSourceExportDay
        val radioType = pendingSourceExportType
        pendingSourceExportId = null
        pendingSourceExportDay = null
        pendingSourceExportType = null
        pendingSourceExportFileName = null
        if (uri != null && sourceId != null) scope.launch {
            try {
                val csv = withContext(Dispatchers.IO) { database.exportWigleCsv(sourceId, dayKey, radioType) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use { it.write(csv) }
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                }
                Toast.makeText(context, "CSV выбранного источника сохранён в выбранное место. Clear GPS не отправляет файл автоматически.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка экспорта источника: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportSqliteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.sqlite3")) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                    output.use { database.exportSqliteBackup(it) }
                }
                Toast.makeText(context, "SQLite-резервная копия Clear GPS сохранена в выбранное место. Clear GPS не отправляет файл автоматически.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка SQLite-экспорта: " + (error.message ?: "неизвестная ошибка"), Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportWigleSqliteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.sqlite3")) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                    output.use { database.exportWigleSqlite(it) }
                }
                Toast.makeText(context, "WiGLE SQLite сохранён в выбранное место: сети и геолокированные наблюдения. Clear GPS не отправляет файл автоматически.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка WiGLE SQLite-экспорта: " + (error.message ?: "неизвестная ошибка"), Toast.LENGTH_LONG).show()
            }
        }
    }

    val exportNeoStumbler = rememberNeoStumblerExportAction(database)
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: throw IllegalStateException("Не удалось открыть файл.")
                    val buffered = BufferedInputStream(input)
                    buffered.mark(16)
                    val signature = ByteArray(16)
                    var signatureBytes = 0
                    while (signatureBytes < signature.size) {
                        val read = buffered.read(signature, signatureBytes, signature.size - signatureBytes)
                        if (read < 0) break
                        signatureBytes += read
                    }
                    buffered.reset()
                    val isSqlite = signatureBytes == 16 &&
                        String(signature, Charsets.US_ASCII).startsWith("SQLite format 3\u0000")
                    if (isSqlite) database.importSqliteDatabase(buffered) else database.importRadioCsv(buffered)
                }
                if (result.observationsImported > 0) {
                    val hasCellHistory = withContext(Dispatchers.IO) {
                        database.listCellIdentitiesWithObservationHistory(limit = 1).isNotEmpty()
                    }
                    if (hasCellHistory) CellSiteRecalculationScheduler.enqueue(context)
                }
                refreshLocalUi()
                Toast.makeText(
                    context,
                    "Формат: " + result.format + ". Новых наблюдений: " + result.observationsImported +
                        "; устройств: " + result.uniqueRadios + "; новых устройств: " + result.newRadios,
                    Toast.LENGTH_LONG
                ).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка импорта: " + (error.message ?: "неизвестная ошибка"), Toast.LENGTH_LONG).show()
            }
        }
    }

    val exportSpoofZonesJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val payload = withContext(Dispatchers.Default) {
                    SpoofZoneExportCodec.encodeJson(zones.toList())
                }
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
                }
                Toast.makeText(context, "Зоны экспортированы в JSON. Сетевой запрос не выполнялся.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка JSON-экспорта зон: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    val exportSpoofZonesGeoJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/geo+json")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val payload = withContext(Dispatchers.Default) {
                    SpoofZoneExportCodec.encodeGeoJson(zones.toList())
                }
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                    output.bufferedWriter(Charsets.UTF_8).use { it.write(payload) }
                }
                Toast.makeText(context, "Зоны экспортированы в GeoJSON. Сетевой запрос не выполнялся.", Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка GeoJSON-экспорта зон: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    val importSpoofZonesLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Не удалось открыть выбранный файл.")
                    SpoofZoneExportCodec.readBounded(input)
                }
                val imported = withContext(Dispatchers.Default) { SpoofZoneExportCodec.decode(text) }
                val merged = zones.toMutableList()
                var added = 0
                var duplicates = 0
                var skippedLimit = 0
                imported.forEach { candidate ->
                    val isDuplicate = merged.any { current ->
                        current.name == candidate.name &&
                            current.enabled == candidate.enabled &&
                            current.points == candidate.points
                    }
                    if (isDuplicate) {
                        duplicates += 1
                    } else if (merged.size >= SpoofZoneExportCodec.MAX_ZONES) {
                        skippedLimit += 1
                    } else {
                        val safeCandidate = if (merged.any { it.id == candidate.id }) {
                            candidate.copy(id = java.util.UUID.randomUUID().toString())
                        } else candidate
                        merged += safeCandidate
                        added += 1
                    }
                }
                withContext(Dispatchers.IO) { ZoneStore.saveAll(context, merged) }
                zones = ZoneStore.loadAll(context)
                mapController.updateZones(zones, draftZone)
                Toast.makeText(
                    context,
                    "Импорт завершён: добавлено $added, уже были $duplicates, не помещено из-за лимита $skippedLimit. Существующие зоны сохранены.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (error: Exception) {
                Toast.makeText(context, "Ошибка импорта зон: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }

    val exportSettingsZoneBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                val snapshot = SettingsZoneBackupSnapshot(
                    positionMode = positionMode.key,
                    mapTheme = mapThemeMode.key,
                    mapSource = mapSourceMode.key,
                    scanIntervalSeconds = scanIntervalSeconds,
                    adaptiveScan = adaptiveScan,
                    batteryProfile = batteryProfile.key,
                    powerSavingEnabled = powerSavingEnabled,
                    lowBatteryThresholdPercent = lowBatteryThresholdPercent,
                    useWifi = useWifi,
                    useCells = useCells,
                    useBle = useBle,
                    zones = zones.toList()
                )
                val text = withContext(Dispatchers.Default) { SettingsZoneBackupCodec.encode(snapshot) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri, "w")?.bufferedWriter(Charsets.UTF_8)?.use {
                        it.write(text)
                    } ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                }
                Toast.makeText(
                    context,
                    "Настройки и зоны экспортированы в выбранный файл. Отправки в сеть нет.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    "Ошибка экспорта настроек: " + (error.message ?: error.javaClass.simpleName),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    val importSettingsZoneBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                if (GnssReplayRecorder.isRecording(context)) {
                    throw IllegalStateException("Сначала останови запись GNSS replay, затем импортируй настройки.")
                }
                val text = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Не удалось открыть файл.")
                    SettingsZoneBackupCodec.readBounded(input)
                }
                val snapshot = withContext(Dispatchers.Default) { SettingsZoneBackupCodec.decode(text) }
                val importedMode = PositionMode.values().firstOrNull { it.key == snapshot.positionMode }
                    ?: throw IllegalArgumentException("Неподдерживаемый режим положения.")
                withContext(Dispatchers.IO) {
                    prefs.edit()
                        .putString(ClearGpsPreferences.KEY_MAP_STYLE, snapshot.mapTheme)
                        .putString(ClearGpsPreferences.KEY_MAP_SOURCE, snapshot.mapSource)
                        .putInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, snapshot.scanIntervalSeconds)
                        .putBoolean(ClearGpsPreferences.KEY_ADAPTIVE_SCAN, snapshot.adaptiveScan)
                        .putString(ClearGpsPreferences.KEY_BATTERY_PROFILE, snapshot.batteryProfile)
                        .putBoolean(ClearGpsPreferences.KEY_POWER_SAVING_ENABLED, snapshot.powerSavingEnabled)
                        .putInt(ClearGpsPreferences.KEY_LOW_BATTERY_THRESHOLD_PERCENT, snapshot.lowBatteryThresholdPercent)
                        .putBoolean(ClearGpsPreferences.KEY_USE_WIFI, snapshot.useWifi)
                        .putBoolean(ClearGpsPreferences.KEY_USE_CELLS, snapshot.useCells)
                        .putBoolean(ClearGpsPreferences.KEY_USE_BLE, snapshot.useBle)
                        .apply()
                    ZoneStore.saveAll(context, snapshot.zones)
                }
                mapThemeMode = MapThemeMode.values().first { it.key == snapshot.mapTheme }
                mapSourceMode = MapSourceMode.values().first { it.key == snapshot.mapSource }
                scanIntervalSeconds = snapshot.scanIntervalSeconds
                adaptiveScan = snapshot.adaptiveScan
                batteryProfile = BatteryProfile.fromKey(snapshot.batteryProfile)
                powerSavingEnabled = snapshot.powerSavingEnabled
                lowBatteryThresholdPercent = snapshot.lowBatteryThresholdPercent
                useWifi = snapshot.useWifi
                useCells = snapshot.useCells
                useBle = snapshot.useBle
                zones = ZoneStore.loadAll(context)
                mapController.updateZones(zones, draftZone)
                applyPositionMode(importedMode)
                Toast.makeText(
                    context,
                    "Настройки и зоны восстановлены. База радио, разрешение BeaconDB, мониторинг и mock-флаги не импортировались.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (error: Exception) {
                Toast.makeText(
                    context,
                    "Ошибка импорта настроек: " + (error.message ?: error.javaClass.simpleName),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    suspend fun loadPairedObdAdapters() {
        try {
            val pairedClassic = obd2Repository.pairedAdapters()
            val previousNonClassicCandidates = obd2Adapters.filter {
                it.transportType != Obd2TransportType.CLASSIC_SPP
            }
            val savedWifiCandidate = selectedObd2Address
                .takeIf { it.startsWith("wifi:", ignoreCase = true) }
                ?.let { key -> runCatching { Obd2AdapterSelection.parse(key) }.getOrNull() }
                ?.takeIf { it.transportType == Obd2TransportType.WIFI_TCP }
                ?.let { Obd2Adapter("Wi-Fi OBD-II TCP", it.address, Obd2TransportType.WIFI_TCP, it.port) }
            val available = (pairedClassic + previousNonClassicCandidates + listOfNotNull(savedWifiCandidate))
                .distinctBy { it.selectionKey }
            obd2Adapters = available
            val selectionIsManualEndpoint = selectedObd2Address.startsWith("ble:", ignoreCase = true) ||
                selectedObd2Address.startsWith("wifi:", ignoreCase = true)
            if (available.none { it.selectionKey.equals(selectedObd2Address, ignoreCase = true) } &&
                (!selectionIsManualEndpoint || selectedObd2Address.isBlank())
            ) {
                selectedObd2Address = available.firstOrNull()?.selectionKey.orEmpty()
                prefs.edit().putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, selectedObd2Address).apply()
            }
            val previousFailureCanNowBeCleared =
                obd2Status.startsWith("Не найден сопряжённый OBD-II адаптер.") ||
                    obd2Status.startsWith("Без разрешения «Устройства поблизости»")
            when {
                available.isEmpty() -> {
                    obd2StatusIsError = false
                    obd2Status = "Сопряжённых Classic SPP-адаптеров не найдено. Можно выполнить BLE-поиск или вручную добавить Wi-Fi OBD. GPS/радиопозиционирование работает независимо."
                }
                obd2Connected && obd2Telemetry.updatedAt > 0L -> {
                    // Refreshing the paired-device list must not hide a live speed-reading
                    // error or overwrite a valid telemetry status with an unrelated message.
                }
                obd2StatusIsError && !previousFailureCanNowBeCleared -> {
                    // Keep a connection/read failure visible until a new connection attempt
                    // succeeds or returns its own current status.
                }
                else -> {
                    obd2StatusIsError = false
                    obd2Status = "Classic SPP: " + pairedClassic.size + "; BLE-кандидатов в текущем списке: " +
                        previousNonClassicCandidates.count { it.transportType == Obd2TransportType.BLE_GATT } + ". BLE-поиск выполняется только вручную."
                }
            }
        } catch (error: Exception) {
            obd2Adapters = obd2Adapters.filter { it.transportType != Obd2TransportType.CLASSIC_SPP }
            obd2StatusIsError = true
            obd2Status = (error.message ?: "Не удалось получить список Bluetooth-устройств.") +
                " Пробуем резервный вариант: позиционирование продолжается по выбранному GPS/радио источнику."
        }
    }

    suspend fun loadBleObdAdapters() {
        obd2BleScanning = true
        try {
            val found = obd2Repository.scanBleAdapters()
            val classic = obd2Adapters.filter { it.transportType == Obd2TransportType.CLASSIC_SPP }
            obd2Adapters = (classic + found).distinctBy { it.selectionKey }
            if (found.isNotEmpty() && obd2Adapters.none {
                it.selectionKey.equals(selectedObd2Address, ignoreCase = true)
            }) {
                selectedObd2Address = found.first().selectionKey
                prefs.edit().putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, selectedObd2Address).apply()
            }
            obd2StatusIsError = false
            obd2Status = if (found.isEmpty()) {
                "BLE-поиск завершён: подходящие по имени OBD/ELM-устройства не найдены. Некоторые клоны не рекламируют распознаваемое имя; Classic SPP доступен отдельно."
            } else {
                "Найдено BLE-кандидатов: " + found.size + ". Выбери устройство и подключись; совместимость подтверждается только успешным чтением."
            }
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            obd2StatusIsError = true
            obd2Status = (error.message ?: "Не удалось выполнить BLE-поиск.") +
                " BLE-идентификаторы не сохранены и не отправлены в сеть."
        } finally {
            obd2BleScanning = false
        }
    }

    val obd2PermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        val connectMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        val scanMissing = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
        val locationMissingForLegacyScan = Build.VERSION.SDK_INT < Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        when {
            connectMissing -> {
                pendingObdBleScan = false
                obd2StatusIsError = true
                obd2Status = "Без разрешения «Устройства поблизости» нельзя подключиться к Bluetooth-адаптеру. GPS/радио продолжает работать."
            }
            pendingObdBleScan && (scanMissing || locationMissingForLegacyScan) -> {
                pendingObdBleScan = false
                obd2StatusIsError = true
                obd2Status = "Для BLE-поиска требуется разрешение сканирования Bluetooth (на старых версиях Android — геолокации)."
            }
            pendingObdBleScan -> {
                pendingObdBleScan = false
                scope.launch { loadBleObdAdapters() }
            }
            else -> {
                obd2PermissionRevision++
                scope.launch { loadPairedObdAdapters() }
            }
        }
    }

    val refreshPairedObdAdapters: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
            obd2PermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
        } else {
            scope.launch { loadPairedObdAdapters() }
        }
    }

    val scanBleObdAdapters: () -> Unit = {
        if (obd2Connected || obd2Connecting || obd2BleScanning) {
            obd2Status = "Сначала отключи текущий адаптер, чтобы выполнять BLE-поиск."
        } else {
            val requested = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                    requested += Manifest.permission.BLUETOOTH_SCAN
                }
                if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    requested += Manifest.permission.BLUETOOTH_CONNECT
                }
            } else if (
                context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
            ) {
                requested += Manifest.permission.ACCESS_FINE_LOCATION
            }
            if (requested.isNotEmpty()) {
                pendingObdBleScan = true
                obd2PermissionLauncher.launch(requested.toTypedArray())
            } else {
                scope.launch { loadBleObdAdapters() }
            }
        }
    }

    val addWifiObdAdapter: (String, String) -> Unit = { hostInput, portInput ->
        try {
            val selection = Obd2AdapterSelection.parse("wifi:${hostInput.trim()}:${portInput.trim()}")
            val adapter = Obd2Adapter(
                name = "Wi-Fi OBD-II TCP",
                address = selection.address,
                transportType = Obd2TransportType.WIFI_TCP,
                port = selection.port
            )
            obd2Adapters = (obd2Adapters.filterNot {
                it.selectionKey.equals(selection.key, ignoreCase = true)
            } + adapter).distinctBy { it.selectionKey }
            selectedObd2Address = selection.key
            prefs.edit().putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, selection.key).apply()
            obd2StatusIsError = false
            obd2Status = "Wi-Fi OBD добавлен: ${selection.address}:${selection.port}. Подключись к Wi-Fi сети адаптера в настройках Android, затем нажми «Подключить и читать параметры»."
        } catch (error: Exception) {
            obd2StatusIsError = true
            obd2Status = error.message ?: "Некорректный адрес Wi-Fi OBD."
        }
    }

    LaunchedEffect(selectedTab, selectedCarSubTab) {
        if (selectedTab == AppTab.CAR && selectedCarSubTab == CarSubTab.OBD2) refreshPairedObdAdapters()
    }

    fun scheduleObdReconnect() {
        if (!obd2ConnectionRequested || !obd2AutoReconnectEnabled ||
            obd2ReconnectJob?.isActive == true
        ) return
        val addressToReconnect = selectedObd2Address
        if (addressToReconnect.isBlank()) {
            obd2ConnectionRequested = false
            return
        }

        obd2Connecting = true
        obd2StatusIsError = false
        obd2Status = "Связь с OBD-II потеряна. Жду включения адаптера и повторяю подключение с растущей паузой."
        obd2ReconnectJob = scope.launch {
            var lastError: Exception? = null
            var backoffStage = 0
            try {
                while (obd2ConnectionRequested && obd2AutoReconnectEnabled) {
                    val waitMillis = Obd2ReconnectPolicy.delayBeforeAttempt(backoffStage) ?: return@launch
                    obd2StatusIsError = false
                    obd2Status = "Автоподключение · попытка ${backoffStage + 1}, следующая через ${waitMillis / 1_000} с…"
                    delay(waitMillis)
                    if (!obd2ConnectionRequested || !obd2AutoReconnectEnabled) return@launch

                    try {
                        val adapter = obd2Repository.connect(addressToReconnect)
                        if (!obd2ConnectionRequested || !obd2AutoReconnectEnabled) {
                            obd2Repository.disconnect()
                            return@launch
                        }
                        selectedObd2Address = adapter.selectionKey
                        prefs.edit()
                            .putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, adapter.selectionKey)
                            .putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true)
                            .apply()
                        Obd2SharedState.clearSpeed(prefs)
                        obd2SpeedCalibration.reset()
                        obd2CalibrationSnapshot = Obd2SpeedCalibrationSnapshot()
                        obd2GearRatioLearner.reset()
                        obd2GearLearningSnapshot = Obd2GearLearningSnapshot()
                        obd2DriveMetricsTracker.reset()
                        obd2DriveMetricsSnapshot = Obd2DriveMetricsSnapshot()
                        obd2Telemetry = Obd2Telemetry()
                        obd2Connected = true
                        obd2StatusIsError = false
                        obd2Status = "Связь с OBD-II восстановлена. Проверяю свежие PID; GPS/радиопозиционирование продолжает работать независимо."
                        return@launch
                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        lastError = error
                        obd2Repository.disconnect()
                        if (!obd2ConnectionRequested || !obd2AutoReconnectEnabled) return@launch
                        if (!Obd2ReconnectPolicy.shouldRetry(error)) {
                            obd2ConnectionRequested = false
                            obd2StatusIsError = true
                            obd2Status = "Автоподключение приостановлено: " +
                                (error.message ?: error.javaClass.simpleName) +
                                ". Проверь Bluetooth, разрешение и выбранный endpoint. Переключатель автоподключения оставлен включённым."
                            return@launch
                        }
                        backoffStage = Obd2ReconnectPolicy.nextBackoffStage(backoffStage)
                        obd2StatusIsError = false
                        obd2Status = "Адаптер пока недоступен" +
                            (lastError?.message?.let { ": $it" } ?: "") +
                            ". Следующая попытка через ${Obd2ReconnectPolicy.delayBeforeAttempt(backoffStage)!! / 1_000} с."
                    }
                }
            } finally {
                obd2Connecting = false
                obd2ReconnectJob = null
            }
        }
    }

    fun beginObdConnection(addressToConnect: String) {
        if (addressToConnect.isBlank() || obd2Connecting) return
        obd2ReconnectJob?.cancel()
        obd2ReconnectJob = null
        obd2ConnectJob?.cancel()
        obd2ConnectionRequested = true
        obd2AutoReconnectEnabled = true
        prefs.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
        obd2ConnectJob = scope.launch {
            obd2Connecting = true
            obd2StatusIsError = false
            obd2Status = if (addressToConnect.startsWith("wifi:", ignoreCase = true)) {
                "Подключение к Wi-Fi OBD TCP…"
            } else {
                "Подключение к Bluetooth-адаптеру…"
            }
            var retryAfterFailure = false
            try {
                val adapter = obd2Repository.connect(addressToConnect)
                if (!obd2ConnectionRequested || !obd2AutoReconnectEnabled) {
                    obd2Repository.disconnect()
                    return@launch
                }
                selectedObd2Address = adapter.selectionKey
                prefs.edit()
                    .putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, adapter.selectionKey)
                    .putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true)
                    .apply()
                Obd2SharedState.clearSpeed(prefs)
                obd2SpeedCalibration.reset()
                obd2CalibrationSnapshot = Obd2SpeedCalibrationSnapshot()
                obd2GearRatioLearner.reset()
                obd2GearLearningSnapshot = Obd2GearLearningSnapshot()
                obd2DriveMetricsTracker.reset()
                obd2DriveMetricsSnapshot = Obd2DriveMetricsSnapshot()
                obd2Telemetry = Obd2Telemetry()
                obd2Connected = true
                obd2StatusIsError = false
                obd2Status = "Подключено. Проверяю карты возможностей, VIN и разрешённые PID; для позиции используется только свежая скорость 0D."
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                obd2Connected = false
                obd2Telemetry = Obd2Telemetry()
                Obd2SharedState.clearSpeed(prefs)
                retryAfterFailure = obd2ConnectionRequested &&
                    obd2AutoReconnectEnabled && Obd2ReconnectPolicy.shouldRetry(error)
                if (retryAfterFailure) {
                    obd2StatusIsError = false
                    obd2Status = (error.message ?: "Адаптер пока не отвечает.") +
                        " Продолжаю автоматические попытки; GPS/радиопозиционирование работает независимо."
                } else {
                    obd2ConnectionRequested = false
                    obd2StatusIsError = true
                    obd2Status = (error.message ?: "Не удалось подключиться к адаптеру.") +
                        " Проверь Bluetooth-разрешение или параметры endpoint. GPS/радиопозиционирование продолжает работать."
                }
            } finally {
                obd2Connecting = false
                obd2ConnectJob = null
            }
            if (retryAfterFailure && obd2ConnectionRequested && obd2AutoReconnectEnabled) {
                scheduleObdReconnect()
            }
        }
    }

    LaunchedEffect(appVisible, obd2AutoReconnectEnabled, selectedObd2Address, obd2Adapters, obd2PermissionRevision) {
        if (!appVisible || !obd2AutoReconnectEnabled || selectedObd2Address.isBlank() ||
            obd2Connected || obd2Connecting || obd2ConnectJob?.isActive == true ||
            obd2ReconnectJob?.isActive == true
        ) return@LaunchedEffect

        val isWifiEndpoint = selectedObd2Address.startsWith("wifi:", ignoreCase = true)
        val bluetoothPermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (!isWifiEndpoint && !bluetoothPermissionGranted) {
            obd2StatusIsError = false
            obd2Status = "Автоподключение ожидает разрешение «Устройства поблизости». Открой вкладку OBD-II и подтверди разрешение."
            return@LaunchedEffect
        }
        beginObdConnection(selectedObd2Address)
    }

    LaunchedEffect(obd2Connected, obd2Telemetry, obd2ExternalBroadcastEnabled) {
        if (obd2ExternalBroadcastEnabled) {
            Obd2ExternalTelemetryBroadcast.publish(
                context = context,
                connected = obd2Connected,
                telemetry = obd2Telemetry.takeIf { it.updatedAt > 0L }
            )
        }
    }

    LaunchedEffect(obd2Connected) {
        if (!obd2Connected) {
            obd2SpeedCalibration.reset()
            obd2CalibrationSnapshot = Obd2SpeedCalibrationSnapshot()
            obd2GearRatioLearner.reset()
            obd2GearLearningSnapshot = Obd2GearLearningSnapshot()
            obd2DriveMetricsTracker.reset()
            obd2DriveMetricsSnapshot = Obd2DriveMetricsSnapshot()
            Obd2SharedState.setSpeedCorrectionScale(prefs, null)
        }
    }

    LaunchedEffect(obd2Connected, obd2Telemetry) {
        if (!obd2Connected) {
            obd2DriveMetricsTracker.reset()
            obd2DriveMetricsSnapshot = Obd2DriveMetricsSnapshot()
            return@LaunchedEffect
        }
        obd2DriveMetricsSnapshot = obd2DriveMetricsTracker.observe(
            speedKmh = Obd2SharedState.freshSpeedKmh(prefs),
            speedSampleElapsedRealtimeNanos = obd2Telemetry.speedSampleElapsedRealtimeNanos,
            nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        )
    }

    LaunchedEffect(obd2Connected, obd2Telemetry, liveGnssLocation, filterState) {
        if (!obd2Connected) return@LaunchedEffect
        val gps = liveGnssLocation
        val speedAccuracy = if (
            gps != null &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            gps.hasSpeedAccuracy()
        ) gps.speedAccuracyMetersPerSecond.toDouble() else null
        val calibration = obd2SpeedCalibration.observe(
            gnssSpeedKmh = gps?.takeIf { it.hasSpeed() }?.speed?.toDouble()?.times(3.6),
            gnssAccuracyMeters = gps?.takeIf { it.hasAccuracy() }?.accuracy?.toDouble(),
            gnssSpeedAccuracyMetersPerSecond = speedAccuracy,
            gnssElapsedRealtimeNanos = gps?.elapsedRealtimeNanos ?: 0L,
            gnssProvider = gps?.provider,
            gnssIsMock = gps == null || isMockLocation(gps),
            gnssTrustedNormal = filterState == FilterState.NORMAL.name,
            obdSpeedKmh = obd2Telemetry.vehicleSpeedKmh,
            obdSampleElapsedRealtimeNanos = obd2Telemetry.speedSampleElapsedRealtimeNanos,
            obdQueryDurationMillis = obd2Telemetry.speedQueryDurationMillis,
            nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        )
        obd2CalibrationSnapshot = calibration
        obd2GearLearningSnapshot = obd2GearRatioLearner.observe(
            engineRpm = obd2Telemetry.engineRpm,
            vehicleSpeedKmh = obd2Telemetry.vehicleSpeedKmh,
            engineLoadPercent = obd2Telemetry.engineLoadPercent,
            throttlePercent = obd2Telemetry.throttlePercent,
            engineRpmSampleElapsedRealtimeNanos = obd2Telemetry.engineRpmSampleElapsedRealtimeNanos,
            engineRpmQueryDurationMillis = obd2Telemetry.engineRpmQueryDurationMillis,
            speedSampleElapsedRealtimeNanos = obd2Telemetry.speedSampleElapsedRealtimeNanos,
            speedQueryDurationMillis = obd2Telemetry.speedQueryDurationMillis,
            trustedSpeedPair = calibration.differenceKmh != null &&
                calibration.status in setOf(
                    Obd2CalibrationStatus.COLLECTING,
                    Obd2CalibrationStatus.CALIBRATED
                ),
            nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        )
        calibration.activeCorrectionScale?.let { scale ->
            Obd2SharedState.setSpeedCorrectionScale(prefs, scale)
        }
    }

    LaunchedEffect(obd2Connected) {
        if (obd2Connected) {
            while (true) {
                try {
                    val latest = obd2Repository.readTelemetry()
                    obd2Telemetry = latest
                    Obd2SharedState.storeTelemetry(prefs, latest)
                    when {
                        latest.speedIssue == Obd2SpeedIssue.TRANSIENT_ZERO_SUPPRESSED -> {
                            obd2StatusIsError = false
                            obd2Status = "Нулевой ответ PID 0D пока не подтверждён. Ноль появится в данных после трёх последовательных нулевых измерений; GPS/радио продолжают работать независимо."
                        }
                        latest.vehicleSpeedKmh != null -> {
                            obd2StatusIsError = false
                            obd2Status = "Скорость получена по стандартному PID 0D. OBD-II используется только как вспомогательный источник; GPS/радио сохраняет приоритет выбранного режима."
                        }
                        latest.speedIssue == Obd2SpeedIssue.PID_UNSUPPORTED -> {
                            obd2StatusIsError = true
                            obd2Status = "ЭБУ сообщил, что PID 0D не поддерживается. Пробуем резервный вариант: продолжаем позиционирование по GPS/радиобазе без автомобильной скорости; неподдерживаемый PID не опрашиваем."
                        }
                        latest.speedIssue == Obd2SpeedIssue.PID_DISABLED_FOR_SESSION -> {
                            obd2StatusIsError = true
                            obd2Status = "Три подряд некорректных ответа PID 0D. Этот PID отключён до переподключения; старые данные очищены, GPS/радиопозиционирование продолжает работать."
                        }
                        else -> {
                            obd2StatusIsError = true
                            obd2Status = "Не удалось получить корректную скорость через PID 0D. Пробуем резервный вариант: позиционирование продолжается по выбранному GPS/радио источнику без старой скорости. Повторяем безопасное чтение; недостоверное значение отброшено."
                        }
                    }
                    delay(Obd2PollingPolicy.nextDelayMillis(latest))
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    if (!obd2Connected) break
                    val failureMessage = error.message ?: "Связь с OBD-II адаптером потеряна."
                    obd2Connected = false
                    obd2Telemetry = Obd2Telemetry()
                    Obd2SharedState.clearSpeed(prefs)
                    obd2Repository.disconnect()
                    if (obd2ConnectionRequested) {
                        obd2StatusIsError = false
                        obd2Status = failureMessage +
                            " Старые данные очищены. Пробую автоматически восстановить связь с тем же адаптером; GPS/радио продолжает работать."
                        scheduleObdReconnect()
                    } else {
                        obd2StatusIsError = true
                        obd2Status = failureMessage +
                            " Старые данные очищены. GPS/радиопозиционирование продолжает работать; при необходимости подключи адаптер вручную."
                    }
                    break
                }
            }
        }
    }

    DisposableEffect(obd2Repository) {
        onDispose {
            obd2ReconnectJob?.cancel()
            obd2ConnectJob?.cancel()
            obd2Repository.close()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> appVisible = true
                Lifecycle.Event.ON_STOP -> appVisible = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(positionMode, hasAnyLocationPermission(context)) {
        if (!positionMode.usesGps) {
            liveLocation = null
            liveGnssLocation = null
        }
        if (!positionMode.includesRadio) {
            // A mode without radio must not keep a hidden radio-recording switch armed.
            prefs.edit().putBoolean(ClearGpsPreferences.KEY_RECORDING, false).apply()
            if (recording) recording = false
        }
    }

    LaunchedEffect(obd2Connected) {
        // Keep OBD-II sample age up to date while connected; after disconnect, let the last
        // timestamped speed expire instead of leaving the UI on a stale prediction.
        while (obd2Connected || Obd2SharedState.freshSpeedKmh(prefs, fusionNowMillis) != null) {
            fusionNowMillis = System.currentTimeMillis()
            delay(1_000L)
        }
        fusionNowMillis = System.currentTimeMillis()
    }

    DisposableEffect(positionMode, hasAnyLocationPermission(context), scanIntervalSeconds) {
        if (!hasAnyLocationPermission(context) || positionMode.usesRadio) {
            onDispose { }
        } else {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (isMockLocation(location)) return
                    if (positionMode.gpsOnly && !location.provider.equals(LocationManager.GPS_PROVIDER, true)) return
                    if (location.provider.equals(LocationManager.GPS_PROVIDER, true)) {
                        val oldGnss = liveGnssLocation
                        if (oldGnss == null || isBetterLocation(location, oldGnss)) {
                            liveGnssLocation = Location(location)
                        }
                    }
                    val old = liveLocation
                    if (old == null || isBetterLocation(location, old)) liveLocation = Location(location)
                }
            }
            try {
                val providers = when {
                    positionMode.gpsOnly -> listOf(LocationManager.GPS_PROVIDER)
                    positionMode.usesGps -> listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                    else -> emptyList()
                }
                providers.forEach { provider ->
                    try {
                        val cached = manager.getLastKnownLocation(provider)
                        if (cached != null && !isMockLocation(cached) &&
                            provider.equals(LocationManager.GPS_PROVIDER, true) &&
                            (liveGnssLocation == null || isBetterLocation(cached, liveGnssLocation!!))) {
                            liveGnssLocation = Location(cached)
                        }
                        if (cached != null && !isMockLocation(cached) &&
                            (!positionMode.gpsOnly || provider == LocationManager.GPS_PROVIDER) &&
                            (liveLocation == null || isBetterLocation(cached, liveLocation!!))) liveLocation = Location(cached)
                        if (manager.allProviders.contains(provider) && manager.isProviderEnabled(provider)) {
                            manager.requestLocationUpdates(provider, scanIntervalSeconds.coerceIn(1, 30) * 1_000L, 0f, listener, Looper.getMainLooper())
                        }
                    } catch (_: SecurityException) {
                    } catch (_: IllegalArgumentException) {
                    }
                }
            } catch (_: Exception) {
            }
            onDispose { try { manager.removeUpdates(listener) } catch (_: SecurityException) { } }
        }
    }

    LaunchedEffect(recording, appVisible, hasAnyLocationPermission(context), positionMode, scanIntervalSeconds, adaptiveScan, batteryProfile, monitorEnabled) {
        // GPS-only mode never runs the radio collection loop. In radio mode the service
        // performs the scan and honours the recording preference when monitoring is active.
        if (recording && positionMode.includesRadio && appVisible && hasAnyLocationPermission(context) &&
            !(positionMode.usesRadio && monitorEnabled)) {
            while (recording && appVisible && positionMode.includesRadio) {
                performScan(true, awaitFreshWifiScan = false)
                val obdSpeedKmh = Obd2SharedState.freshSpeedKmh(prefs)?.toFloat()
                val locationSpeedKmh = if (positionMode.usesRadio) null else liveLocation?.takeIf {
                    System.currentTimeMillis() - it.time in 0..30_000L && it.hasSpeed()
                }?.speed?.times(3.6f)
                val speedKmh = obdSpeedKmh ?: locationSpeedKmh
                delay(effectiveScanIntervalSeconds(scanIntervalSeconds, speedKmh, adaptiveScan, batteryProfile) * 1_000L)
            }
        }
    }

    LaunchedEffect(Unit) {
        val permissionsToRequest = mutableListOf<String>()

        // Ask for precise and approximate location together so Android can offer
        // the precise/approximate choice on supported versions.
        val fineGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fineGranted || !coarseGranted) {
            permissionsToRequest += Manifest.permission.ACCESS_FINE_LOCATION
            permissionsToRequest += Manifest.permission.ACCESS_COARSE_LOCATION
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI_RTT) &&
            context.checkSelfPermission(Manifest.permission.NEARBY_WIFI_DEVICES) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest += Manifest.permission.NEARBY_WIFI_DEVICES
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest += Manifest.permission.BLUETOOTH_SCAN
            }
            if (context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                permissionsToRequest += Manifest.permission.BLUETOOTH_CONNECT
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest += Manifest.permission.POST_NOTIFICATIONS
        }

        if (permissionsToRequest.isNotEmpty()) {
            startupPermissionLauncher.launch(permissionsToRequest.distinct().toTypedArray())
        }
    }

    LaunchedEffect(Unit) {
        refreshLocalUi()
        while (true) {
            monitorEnabled = prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false)
            autoRadioFallbackActive = monitorEnabled &&
                prefs.getBoolean(LocationMonitorService.KEY_AUTO_RADIO_FALLBACK_ACTIVE, false)
            mockEnabled = prefs.getBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false)
            mockOutputActive = prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)
            val outputCoordinate = readPublishedMockCoordinate(prefs)
            if (publishedMockCoordinate != outputCoordinate) publishedMockCoordinate = outputCoordinate
            val outputAccuracy = readPublishedMockAccuracy(prefs)
            if (publishedMockAccuracy != outputAccuracy) publishedMockAccuracy = outputAccuracy
            filterState = prefs.getString(LocationMonitorService.KEY_STATE, FilterState.WAITING.name) ?: FilterState.WAITING.name
            riskScore = prefs.getInt(LocationMonitorService.KEY_SCORE, 0)
            riskEventSource = prefs.getString(LocationMonitorService.KEY_SOURCE, "NONE") ?: "NONE"
            riskFeedbackCount = RiskFeedbackStore.count(prefs)
            riskReasons = (prefs.getString(LocationMonitorService.KEY_REASONS, "") ?: "").split('\n').filter { it.isNotBlank() }
            riskBreakdown = RiskBreakdownStore.read(prefs, SystemClock.elapsedRealtimeNanos())
            serviceStatus = prefs.getString(LocationMonitorService.KEY_SERVICE_STATUS, "") ?: ""
            fusedMockStatus = prefs.getString(LocationMonitorService.KEY_FUSED_MOCK_STATUS, "") ?: ""
            gnssEnvironment = prefs.getString(LocationMonitorService.KEY_GNSS_ENVIRONMENT, "UNKNOWN") ?: "UNKNOWN"
            gnssEnvironmentReasons = (prefs.getString(LocationMonitorService.KEY_GNSS_ENVIRONMENT_REASONS, "") ?: "").split('\n').filter { it.isNotBlank() }
            gnssBaselineReady = prefs.getBoolean(LocationMonitorService.KEY_GNSS_BASELINE_READY, false)
            gnssBaselineDeviations = (prefs.getString(LocationMonitorService.KEY_GNSS_BASELINE_DEVIATIONS, "") ?: "").split('\n').filter { it.isNotBlank() }
            gnssDiagnosticsAtNanos = prefs.getLong(LocationMonitorService.KEY_GNSS_DIAGNOSTICS_AT_NANOS, 0L)
            gnssDiagnosticsNowNanos = SystemClock.elapsedRealtimeNanos()
            gnssLiveSnapshot = GnssDiagnosticsLiveStore.snapshot(gnssDiagnosticsNowNanos)
            gnssReplayRecording = GnssReplayRecorder.isRecording(context)
            gnssReplayBytes = GnssReplayRecorder.fileSize(context)
            gnssReplayStopReason = GnssReplayRecorder.lastStopReason(context)

            // The foreground service owns radio scans while monitoring is active. Mirror its
            // latest persisted counters/message so the screen cannot stay stuck on an older scan.
            val storedScanAt = if (positionMode.includesRadio) prefs.getLong(ClearGpsPreferences.KEY_LAST_SCAN_AT, 0L) else 0L
            if (positionMode.includesRadio && !scanBusy && storedScanAt > 0L && storedScanAt > lastScanAt) {
                wifiCount = prefs.getInt(ClearGpsPreferences.KEY_LAST_WIFI_COUNT, 0)
                cellCount = prefs.getInt(ClearGpsPreferences.KEY_LAST_CELL_COUNT, 0)
                bleCount = prefs.getInt(ClearGpsPreferences.KEY_LAST_BLE_COUNT, 0)
                recordedCount = prefs.getInt(ClearGpsPreferences.KEY_LAST_RECORDED_COUNT, 0)
                lastScanAt = storedScanAt
                scanMessage = prefs.getString(ClearGpsPreferences.KEY_LAST_SCAN_MESSAGE, scanMessage) ?: scanMessage
                val retainedEstimateStillCredible = positionMode.usesRadio && currentRadioEstimate?.let {
                    RadioFixReliability.canRetainLastEstimate(
                        it.updatedAt, System.currentTimeMillis(), it.matchedCount, it.accuracyMeters
                    )
                } == true
                lookupPhase = when {
                    prefs.getBoolean(ClearGpsPreferences.KEY_LAST_SCAN_HAS_ESTIMATE, false) -> LookupPhase.UPDATED
                    retainedEstimateStillCredible -> LookupPhase.STALE
                    wifiCount + cellCount + bleCount == 0 -> LookupPhase.ERROR
                    else -> LookupPhase.NO_MATCH
                }
            }
            val completedCellSiteRecalculationAt = prefs.getLong(
                CellSiteRecalculationScheduler.KEY_LAST_COMPLETED_AT, 0L
            )
            if (CellSiteRecalculationRefreshPolicy.shouldRefresh(
                    lastCellSiteRecalculationAt, completedCellSiteRecalculationAt
                )
            ) {
                // A completed worker must refresh the already-open map, not only SQLite.
                val latestCellSites = withContext(Dispatchers.IO) {
                    Triple(
                        radioRepository.loadCellSites(),
                        radioRepository.loadCellSiteSectors(),
                        radioRepository.loadCachedOpenStreetMapCellSiteObjects()
                    )
                }
                cellSiteRecords = latestCellSites.first
                cellSiteSectorRecords = latestCellSites.second
                openStreetMapCellSiteObjects = latestCellSites.third
                lastCellSiteRecalculationAt = completedCellSiteRecalculationAt
            }

            if (positionMode.usesRadio) {
                // Keep a short-lived last-known estimate through a single failed scan, but never
                // show it indefinitely as a current position when monitoring is off or matches stop.
                val stored = RadioGeolocationRepository.loadLastEstimate(context)?.takeIf {
                    RadioFixReliability.canDisplayLastRadioEstimateOnMap(
                        it.updatedAt, System.currentTimeMillis(), it.matchedCount, it.accuracyMeters
                    )
                }
                if (stored != currentRadioEstimate) currentRadioEstimate = stored
                if (stored != null && lookupPhase in setOf(LookupPhase.NO_MATCH, LookupPhase.ERROR)) {
                    lookupPhase = LookupPhase.STALE
                }
            }
            delay(1_500L)
        }
    }

    val fusionNowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    val freshObdSpeedSample = Obd2SharedState.freshSpeedSample(prefs, fusionNowElapsedRealtimeNanos)
    val freshObdSpeedKmh = freshObdSpeedSample?.speedKmh
    val maxLiveAgeMillis = if (freshObdSpeedKmh != null) 30_000L else 15 * 60 * 1_000L
    val currentFilterState = FilterState.values().firstOrNull { it.name == filterState } ?: FilterState.WAITING
    val currentRiskZone = prefs.getBoolean(LocationMonitorService.KEY_IN_ZONE, false)
    val gpsCoordinateHeld = PositionPublicationPolicy.shouldHideLiveGpsCoordinate(
        state = currentFilterState,
        riskScore = riskScore,
        inRiskZone = currentRiskZone
    )
    val mockCoordinateHeld = PositionPublicationPolicy.shouldHoldGpsBackedOutput(
        state = currentFilterState,
        riskScore = riskScore,
        inRiskZone = currentRiskZone,
        source = riskEventSource
    )
    val validLive = liveLocation?.takeIf { System.currentTimeMillis() - it.time in 0..maxLiveAgeMillis }
    val activeLocation = if (positionMode.usesGps) validLive?.takeIf {
        !it.provider.equals(LocationManager.GPS_PROVIDER, true) || !gpsCoordinateHeld
    } else null
    val freshVehicleFix = vehicleLocationState.fix?.takeIf {
        System.currentTimeMillis() - it.receivedAtMillis in 0..10_000L
    }
    val vehicleCoordinate = freshVehicleFix?.let { MapCoordinate(it.latitude, it.longitude) }
    val vehicleAccuracy = freshVehicleFix?.accuracyMeters
    val measuredCoordinate = activeLocation?.let { MapCoordinate(it.latitude, it.longitude) }
    val estimatedRadioCoordinate = currentRadioEstimate?.let { MapCoordinate(it.latitude, it.longitude) }
    // Prefer the service's exact published fix when available; otherwise show the latest
    // local estimate (including its bounded stale fallback) on the map.
    val publishedRadioOutput = mockOutputActive && publishedMockCoordinate != null &&
        riskEventSource.startsWith("LOCAL_RADIO")
    val radioCoordinate = if (publishedRadioOutput) publishedMockCoordinate else estimatedRadioCoordinate
    val radioAccuracy = if (publishedRadioOutput) {
        publishedMockAccuracy ?: currentRadioEstimate?.accuracyMeters
    } else {
        currentRadioEstimate?.accuracyMeters
    }
    val speedHistoryForMap = activeLocation?.takeIf {
        it.provider.equals(LocationManager.GPS_PROVIDER, true)
    }?.let {
        Obd2SharedState.speedSamplesSince(it.elapsedRealtimeNanos, fusionNowElapsedRealtimeNanos)
    }.orEmpty()
    val predictedGpsPosition = if (
        activeLocation != null &&
        activeLocation.provider.equals(LocationManager.GPS_PROVIDER, true) &&
        freshObdSpeedKmh != null
    ) {
        Obd2LocationFusion.predictFromGps(
            lastFix = MapCoordinate(activeLocation.latitude, activeLocation.longitude),
            baseAccuracyMeters = activeLocation.takeIf { it.hasAccuracy() }?.accuracy?.toDouble(),
            bearingDegrees = activeLocation.takeIf { it.hasBearing() }?.bearing?.toDouble(),
            fixElapsedRealtimeNanos = activeLocation.elapsedRealtimeNanos,
            speedSamples = speedHistoryForMap,
            nowElapsedRealtimeNanos = fusionNowElapsedRealtimeNanos
        )
    } else null
    val gpsCoordinate = predictedGpsPosition?.coordinate ?: measuredCoordinate
    val gpsAccuracy = predictedGpsPosition?.accuracyMeters ?: activeLocation?.takeIf { it.hasAccuracy() }?.accuracy?.toDouble()
    fun bestAvailable(vararg candidates: Pair<MapCoordinate?, Double?>): Pair<MapCoordinate?, Double?> =
        candidates.filter { it.first != null }.minByOrNull { it.second?.takeIf { a -> a.isFinite() && a > 0.0 } ?: Double.MAX_VALUE } ?: (null to null)
    val selectedPosition = when (positionMode) {
        PositionMode.GPS_ONLY -> gpsCoordinate to gpsAccuracy
        PositionMode.RADIO_ONLY -> radioCoordinate to radioAccuracy
        PositionMode.AUTO -> gpsCoordinate?.let { it to gpsAccuracy } ?: (radioCoordinate to radioAccuracy)
        PositionMode.ANDROID_AUTO_ONLY -> vehicleCoordinate to vehicleAccuracy
        PositionMode.ANDROID_AUTO_RADIO -> bestAvailable(vehicleCoordinate to vehicleAccuracy, radioCoordinate to radioAccuracy)
        PositionMode.ANDROID_AUTO_GPS -> bestAvailable(vehicleCoordinate to vehicleAccuracy, gpsCoordinate to gpsAccuracy)
        PositionMode.AUTO_ALL -> bestAvailable(gpsCoordinate to gpsAccuracy, vehicleCoordinate to vehicleAccuracy, radioCoordinate to radioAccuracy)
    }
    val primaryCoordinate = selectedPosition.first
    val primaryAccuracy = selectedPosition.second
    val displayCoordinate = when {
        mockOutputActive && publishedMockCoordinate != null && !mockCoordinateHeld -> publishedMockCoordinate
        else -> primaryCoordinate ?: manualAnchor?.let { MapCoordinate(it.latitude, it.longitude) }
    }
    val displayAccuracy = when {
        mockOutputActive && publishedMockCoordinate != null && !mockCoordinateHeld -> publishedMockAccuracy ?: primaryAccuracy
        else -> primaryAccuracy
    }
    val radioEstimateAgeMillis = currentRadioEstimate?.let { System.currentTimeMillis() - it.updatedAt } ?: Long.MAX_VALUE
    val radioEstimateStale = !publishedRadioOutput && currentRadioEstimate != null &&
        radioEstimateAgeMillis > maxOf(15_000L, scanIntervalSeconds * 2_000L)

    val primarySource = when {
        positionMode.usesAndroidAuto && vehicleCoordinate != null && primaryCoordinate == vehicleCoordinate ->
            "Android Auto"
        mockOutputActive && publishedMockCoordinate != null && !mockCoordinateHeld &&
            serviceStatus.contains("BeaconDB", ignoreCase = true) ->
            "BeaconDB · временная публикация mock GPS"
        positionMode == PositionMode.RADIO_ONLY && publishedMockCoordinate != null && !mockCoordinateHeld ->
            "Mock GPS · опубликованная радиопозиция"
        gpsCoordinateHeld && activeLocation == null && positionMode.usesGps && !positionMode.usesRadio ->
            "GNSS-координата удерживается фильтром доверия"
        positionMode.includesRadio && radioCoordinate != null && primaryCoordinate == radioCoordinate ->
            "Локальная радиобаза"
        predictedGpsPosition != null ->
            "GPS + OBD-II · расчёт по скорости (" + predictedGpsPosition.travelledMeters.toInt() + " м)"
        positionMode == PositionMode.RADIO_ONLY && currentRadioEstimate != null && radioEstimateStale ->
            "Последняя оценка радио · свежего совпадения нет"
        positionMode == PositionMode.RADIO_ONLY && currentRadioEstimate != null && freshObdSpeedKmh != null ->
            "Локальная радиобаза + OBD-II"
        positionMode == PositionMode.RADIO_ONLY && currentRadioEstimate != null -> "Локальная радиобаза"
        positionMode == PositionMode.RADIO_ONLY -> "Ожидание совпадений в радиобазе"
        activeLocation?.provider.equals(LocationManager.GPS_PROVIDER, true) && freshObdSpeedKmh != null ->
            "GPS + OBD-II"
        activeLocation?.provider.equals(LocationManager.GPS_PROVIDER, true) -> "GPS"
        positionMode == PositionMode.GPS_ONLY && activeLocation == null && freshObdSpeedKmh != null ->
            "Ожидание GPS · OBD-II не заменяет координаты"
        positionMode == PositionMode.GPS_ONLY && activeLocation == null -> "Ожидание GPS"
        activeLocation != null -> "Сеть Android"
        currentRadioEstimate != null -> "Локальная база"
        manualAnchor != null -> "Ориентир"
        else -> "Нет фикса"
    }
    val mapPrimaryCoordinate = when {
        mockOutputActive && publishedMockCoordinate != null && !mockCoordinateHeld -> publishedMockCoordinate
        positionMode.usesAndroidAuto && primaryCoordinate == vehicleCoordinate -> null
        primaryCoordinate == radioCoordinate -> null
        else -> primaryCoordinate
    }
    val mapPrimaryAccuracy = if (mockOutputActive && publishedMockCoordinate != null && !mockCoordinateHeld) publishedMockAccuracy ?: primaryAccuracy else primaryAccuracy

    val radioSearchModeKey = when (positionMode) {
        PositionMode.AUTO_ALL -> "auto"
        PositionMode.ANDROID_AUTO_RADIO -> "radio"
        else -> positionMode.key
    }

    fun centerMapOnCurrentPosition() {
        if (!positionMode.includesRadio && vehicleCoordinate != null && primaryCoordinate == vehicleCoordinate) {
            mapController.focus(vehicleCoordinate, 16.0)
            return
        }
        val shouldRefreshRadio = ForegroundRadioPositionSearchPolicy.shouldRefreshMapCenter(
            positionModeKey = radioSearchModeKey,
            hasActiveAndroidLocation = activeLocation != null,
            autoRadioFallbackActive = autoRadioFallbackActive
        )
        if (!shouldRefreshRadio) {
            mapController.focusPrimary()
            return
        }
        pendingRadioMapCenterAfterScan = true
        // Reuse the regular scan permission flow; pending focus completes after a fresh scan.
        startScan(recording)
    }

    val shouldRunForegroundRadioSearch = ForegroundRadioPositionSearchPolicy.shouldSearch(
        appVisible = appVisible && positionMode.includesRadio,
        monitoring = monitorEnabled,
        positionModeKey = radioSearchModeKey,
        hasActiveAndroidLocation = activeLocation != null,
        hasLocationPermission = hasAnyLocationPermission(context),
        autoRadioFallbackActive = autoRadioFallbackActive
    )
    LaunchedEffect(
        shouldRunForegroundRadioSearch,
        appVisible,
        monitorEnabled,
        positionMode.key,
        autoRadioFallbackActive,
        useWifi,
        useCells,
        useBle,
        openCellIdPositionSourceEnabled,
        openCellIdEnabled,
        openCellIdKeyConfigured,
        hasAnyLocationPermission(context),
        scanIntervalSeconds,
        adaptiveScan,
        batteryProfile,
        obd2Telemetry.updatedAt
    ) {
        if (!shouldRunForegroundRadioSearch) return@LaunchedEffect

        // Keep radio discovery active in Auto mode even while GNSS is healthy.
        // The service owns scans only for radio-only positioning or an active Auto radio fallback.
        while (shouldRunForegroundRadioSearch && appVisible &&
            hasAnyLocationPermission(context)
        ) {
            while (scanBusy && appVisible) delay(100L)
            if (!appVisible || !hasAnyLocationPermission(context)) break

            val cycleStartedAtElapsedMillis = SystemClock.elapsedRealtime()
            val speedKmh = Obd2SharedState.freshSpeedKmh(prefs)?.toFloat()
            val updateIntervalMillis = ForegroundRadioPositionSearchPolicy.intervalMillis(
                scanIntervalSeconds, speedKmh, adaptiveScan, batteryProfile
            )

            // Periodic position searches never save a new radio observation/fingerprint (R5).
            if (positionMode.includesRadio) performScan(false, awaitFreshWifiScan = false)

            val radioPositioningNeeded = positionMode.includesRadio &&
                (positionMode.usesRadio || autoRadioFallbackActive || activeLocation == null)
            // OpenCellID is retired. BeaconDB already receives supported current cell identities
            // as part of the ordinary radio-position request.

            if (!appVisible) break
            val remainingDelayMillis = BatteryProfilePolicy.remainingDelayMillis(
                updateIntervalMillis,
                cycleStartedAtElapsedMillis,
                SystemClock.elapsedRealtime()
            )
            if (remainingDelayMillis > 0L) delay(remainingDelayMillis)
        }
    }

    // Update MapLibre only when its actual inputs change. Re-running every map layer update
    // after unrelated UI state changes was rebuilding GeoJSON and causing visible stutter.
    LaunchedEffect(mapIsDark) {
        mapController.setDarkMode(mapIsDark)
    }
    LaunchedEffect(esriApiKeyConfigured) {
        mapController.setEsriApiKey(EsriApiKeyStore.read(context))
    }
    LaunchedEffect(mapSourceMode) {
        mapController.setBaseMapMode(
            offline = mapSourceMode == MapSourceMode.OFFLINE,
            satellite = mapSourceMode == MapSourceMode.SATELLITE,
            hybrid = mapSourceMode == MapSourceMode.HYBRID
        )
    }
    LaunchedEffect(showRadioPointsOnMap, positionMode.includesRadio) {
        // Keep the user's layer visibility unchanged when a details sheet is opened;
        // forcing every radio marker visible during selection can rebuild thousands of features.
        mapController.setShowRadioPoints(positionMode.includesRadio && showRadioPointsOnMap)
    }
    LaunchedEffect(mapPrimaryCoordinate, mapPrimaryAccuracy) {
        mapController.updatePrimary(mapPrimaryCoordinate, mapPrimaryAccuracy)
    }
    LaunchedEffect(inertialNavigationEnabled) {
        if (!inertialNavigationEnabled) {
            mapController.updateInertialTrail(emptyList())
        } else {
            while (true) {
                mapController.updateInertialTrail(
                    InertialNavigationTrailStore.snapshot(SystemClock.elapsedRealtimeNanos()).map { MapCoordinate(it.latitude, it.longitude) }
                )
                delay(1_000L)
            }
        }
    }
    LaunchedEffect(Unit) {
        VehicleLocationRepository.state.collect { state ->
            vehicleLocationState = state
            mapController.updateVehicleLocation(state.fix?.let { MapCoordinate(it.latitude, it.longitude) }, state.fix?.accuracyMeters)
        }
    }
    LaunchedEffect(vehicleLocationState.fix) {
        val fix = vehicleLocationState.fix ?: return@LaunchedEffect
        val remaining = (10_000L - (System.currentTimeMillis() - fix.receivedAtMillis)).coerceAtLeast(0L)
        if (remaining > 0L) delay(remaining)
        if (VehicleLocationRepository.state.value.fix == fix) {
            VehicleLocationRepository.setStatus("Нет свежих координат Android Auto")
        }
    }
    LaunchedEffect(radioCoordinate, radioAccuracy) {
        mapController.updateCalculatedLocation(radioCoordinate, radioAccuracy)
    }
    LaunchedEffect(positionMode.includesRadio, radioCoordinate, pendingRadioMapFocus) {
        if (positionMode.includesRadio && pendingRadioMapFocus && radioCoordinate != null) {
            mapController.focus(radioCoordinate, 15.0)
            pendingRadioMapFocus = false
        }
    }
    LaunchedEffect(manualAnchor) {
        mapController.updateManualAnchor(manualAnchor)
    }
    LaunchedEffect(zones, draftZone) {
        mapController.updateZones(zones, draftZone)
    }
    LaunchedEffect(selectedMapPoint?.id, selectedPointObservations, selectedObservationId, selectedPointCenter, selectedPointGroundTruth) {
        val point = selectedMapPoint
        val evidenceCenter = selectedPointCenter ?: selectedPointGroundTruth?.let { truth ->
            RadioPointCenter(truth.latitude, truth.longitude, truth.accuracyMeters ?: 25.0, 0)
        } ?: point?.let {
            val latitude = it.latitude
            val longitude = it.longitude
            if (latitude != null && longitude != null) RadioPointCenter(latitude, longitude, it.accuracyMeters ?: 1_000.0, 0) else null
        }
        // Cell observations are receiver-location samples too; keep them visible.
        mapController.updateSelectedPointEvidence(
            observations = selectedPointObservations,
            selectedId = selectedObservationId,
            center = evidenceCenter
        )
    }
    // Prepare large radio marker sets off the UI thread. collectLatest cancels obsolete
    // preparations when a newer database snapshot arrives; only the newest result reaches MapLibre.
    LaunchedEffect(Unit) {
        snapshotFlow { mapPoints to mapPointsRevision }.collectLatest { (points, _) ->
            val prepared = withContext(Dispatchers.Default) {
                RadioMapPointPreparation.prepare(points, RadioMapPointLimitPolicy.MAX_LIMIT)
            }
            // LaunchedEffect resumes on Main after withContext; MapLibre is only touched here.
            mapController.updateRadioPoints(prepared)
        }
    }
    LaunchedEffect(cellSiteRecords) {
        mapController.updateCellSites(cellSiteRecords)
    }
    LaunchedEffect(cellSiteSectorRecords) {
        mapController.updateCellSiteSectors(cellSiteSectorRecords)
    }
    LaunchedEffect(openStreetMapCellSiteObjects) {
        mapController.updateOpenStreetMapCellSiteObjects(openStreetMapCellSiteObjects)
    }
    LaunchedEffect(mapLayerVisibility) {
        mapController.setLayerVisibility(mapLayerVisibility)
    }
    LaunchedEffect(beaconDbLookupResult?.coordinate) {
        val coordinate = beaconDbLookupResult?.coordinate?.let {
            MapCoordinate(it.latitude, it.longitude)
        }
        mapController.updateBeaconDbEstimate(coordinate)
    }
    LaunchedEffect(Unit) {
        mapController.updateOpenCellIdPoints(emptyList())
    }
    LaunchedEffect(selectedTab, pointsView) {
        if (selectedTab == AppTab.POINTS && pointsView == PointsView.REFINEMENT) {
            while (true) {
                radioRefinementEvents = RadioRefinementEventStore.read(context)
                openCellIdRefinementRequestsUsedToday = OpenCellIdLocalDbAutoLookupBudget.requestsUsedToday(context)
                delay(5_000L)
            }
        }
    }
    LaunchedEffect(selectedTab, mapTapMode) {
        if (selectedTab == AppTab.MAP) mapController.setTapMode(mapTapMode)
    }
    // Lightweight callback assignments keep handlers fresh without triggering map rendering.
    SideEffect {
        mapController.onRadioPointsTap = { pointIds -> openRadioPointsAtMap(pointIds) }
        mapController.onPrimaryLocationTap = { coordinate, accuracy -> selectedMapLocation = coordinate to accuracy }
        mapController.onRadioPointTap = { pointId -> openRadioPointDetails(pointId) }
        mapController.onObservationTap = { observationId ->
            selectedObservationId = observationId
            selectedPointObservations.firstOrNull { it.id == observationId }?.let { observation ->
                val latitude = observation.latitude
                val longitude = observation.longitude
                if (latitude != null && longitude != null) {
                    mapController.focus(MapCoordinate(latitude, longitude), 17.0)
                }
            }
        }
        mapController.onZoneTap = { zoneId ->
            zones.firstOrNull { it.id == zoneId }?.let { zoneToEdit = it }
        }
        mapController.onCellSiteTap = { siteId ->
            cellSiteRecords.firstOrNull { it.id == siteId }?.let { site ->
                selectedCellSite = site
                cellSiteLatitudeText = site.latitude.toString()
                cellSiteLongitudeText = site.longitude.toString()
                cellSiteUncertaintyText = site.uncertaintyMeters.toString()
                showCellSiteDetails = true
                mapController.focus(MapCoordinate(site.latitude, site.longitude), 16.0)
            }
        }
        mapController.onMapTap = { latitude, longitude ->
            when (mapTapMode) {
                MapTapMode.PLACE_TRANSMITTER -> {
                    val cellSite = pendingTransmitterCellSiteId?.let { id ->
                        selectedCellSite?.takeIf { it.id == id }
                    }
                    val pointId = pendingTransmitterPointId
                    val coordinate = MapCoordinate(latitude, longitude)
                    pendingTransmitterPointId = null
                    pendingTransmitterCellSiteId = null
                    mapTapMode = MapTapMode.NONE
                    scope.launch {
                        val saved = withContext(Dispatchers.IO) {
                            if (cellSite != null) {
                                database.saveCellSiteGroundTruth(cellSite.id, cellSite.stableKey, latitude, longitude)
                            } else {
                                pointId?.let { database.saveTransmitterGroundTruth(it, latitude, longitude) }
                            }
                        }
                        if (saved != null) {
                            selectedTransmitterGroundTruth = saved
                            mapController.focus(coordinate, 17.0)
                        } else {
                            Toast.makeText(context, "Не удалось сохранить эталонную координату передатчика.", Toast.LENGTH_LONG).show()
                        }
                    }
                    true
                }
                MapTapMode.PLACE_ANCHOR -> {
                    val anchor = ManualAnchor(latitude, longitude)
                    ManualLocationStore.save(context, anchor)
                    manualAnchor = anchor
                    mapTapMode = MapTapMode.NONE
                    mapController.focus(MapCoordinate(latitude, longitude))
                    true
                }
                MapTapMode.DRAW_ZONE -> {
                    draftZone = draftZone + ZonePoint(latitude, longitude)
                    true
                }
                MapTapMode.NONE -> false
            }
        }
    }

    fun needsLocationPermissionForCurrentMode(): Boolean =
        !hasAnyLocationPermission(context) ||
            ((positionMode.gpsOnly || positionMode.usesAndroidAuto) && !hasFineLocationPermission(context))

    val runMonitoring: () -> Unit = {
        pendingMockEnable = false
        if (needsLocationPermissionForCurrentMode()) {
            pendingMonitorStart = true
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else startMonitoringWithPermission(enableMock = false)
    }
    val stopMonitoring: () -> Unit = {
        context.startService(Intent(context, LocationMonitorService::class.java).setAction(LocationMonitorService.ACTION_STOP))
        prefs.edit()
            .putBoolean(LocationMonitorService.KEY_MONITORING, false)
            .putBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false)
            .apply()
        monitorEnabled = false
        mockEnabled = false
        serviceStatus = "Фикс и мониторинг остановлены"
    }
    val runFix: () -> Unit = {
        pendingMockEnable = true
        if (needsLocationPermissionForCurrentMode()) {
            pendingMonitorStart = true
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else {
            startMonitoringWithPermission(enableMock = true)
        }
    }
    val stopFix: () -> Unit = {
        prefs.edit()
            .putBoolean(LocationMonitorService.KEY_MONITORING, false)
            .putBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false)
            .apply()
        context.startService(Intent(context, LocationMonitorService::class.java).setAction(LocationMonitorService.ACTION_STOP))
        monitorEnabled = false
        mockEnabled = false
        serviceStatus = "Фикс отключён"
        Toast.makeText(context, "Фикс и mock location отключены.", Toast.LENGTH_SHORT).show()
    }
    val enableMock: () -> Unit = {
        pendingMockEnable = true
        if (needsLocationPermissionForCurrentMode()) {
            pendingMonitorStart = true
            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        } else startMonitoringWithPermission(enableMock = true)
    }
    val disableMock: () -> Unit = {
        context.startService(Intent(context, LocationMonitorService::class.java).setAction(LocationMonitorService.ACTION_DISABLE_MOCK))
        prefs.edit().putBoolean(LocationMonitorService.KEY_MOCK_ENABLED, false).apply()
        mockEnabled = false
    }

    BackHandler(enabled = true) {
        when {
            showSourceExportWarning -> {
                showSourceExportWarning = false
                pendingSourceExportId = null
                pendingSourceExportDay = null
                pendingSourceExportType = null
                pendingSourceExportFileName = null
            }
            showExportOptions -> showExportOptions = false
            showMapStyle -> showMapStyle = false
            showMapLayers -> showMapLayers = false
            selectedMapPoint != null -> closeRadioPointDetails()
            zoneToEdit != null -> zoneToEdit = null
            pointToEdit != null -> pointToEdit = null
            showDeleteAllDialog -> showDeleteAllDialog = false
            showRadioOnlyInfo -> showRadioOnlyInfo = false
            showZoneNameDialog -> showZoneNameDialog = false
            mapTapMode != MapTapMode.NONE -> { mapTapMode = MapTapMode.NONE; draftZone = emptyList() }
            selectedTab != AppTab.HOME -> { navigateToTab(AppTab.HOME); backExitArmed = false }
            !backExitArmed -> {
                backExitArmed = true
                Toast.makeText(context, "Нажми «Назад» ещё раз в течение 2 секунд, чтобы выйти.", Toast.LENGTH_SHORT).show()
                scope.launch { delay(2_000L); backExitArmed = false }
            }
            else -> (context as? android.app.Activity)?.finish()
        }
    }

    ClearGpsTheme(dark = systemDark) {
        val colors = MaterialTheme.colorScheme
        BoxWithConstraints(
            Modifier.fillMaxSize().background(colors.background)
        ) {
            if (selectedTab != AppTab.MAP && selectedTab != AppTab.HOME) {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(
                            WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 75.dp
                        )
                        .background(Color.Black)
                )
            }
            // Keep the target height available during the exit animation; the visibility
            // transition itself slides the panel off-screen rather than removing it abruptly.
            val panelMaxHeight = if (selectedTab == AppTab.MAP) {
                0.dp
            } else {
                val reservedHeaderHeight = if (selectedTab == AppTab.HOME) 8.dp else 75.dp
                (maxHeight - WindowInsets.statusBars.asPaddingValues().calculateTopPadding() - reservedHeaderHeight).coerceAtLeast(0.dp)
            }
            val panelBottomOffset = 0.dp
            val panelHeightPx = with(LocalDensity.current) { maxHeight.toPx() }
            val detailsViewportTopGapPx = with(LocalDensity.current) { 12.dp.roundToPx() }
            val mapHeaderHeightDp = with(LocalDensity.current) { mapHeaderHeightPx.toDp() }
            val navigationBottomInset =
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            // Keep a visible map strip even when the user fully expands the sheet.
            val detailsSheetMaxHeight = (maxHeight - mapHeaderHeightDp - navigationBottomInset - 160.dp)
                .coerceAtLeast(220.dp)
                .coerceAtMost(450.dp)
            val mapPointFitPaddingPx = with(LocalDensity.current) { 24.dp.roundToPx() }

            LaunchedEffect(
                selectedTab,
                selectedMapPoint?.id,
                selectedPointFocusRequest,
                selectedPointObservations
            ) {
                val point = selectedMapPoint
                if (selectedTab != AppTab.MAP || point == null) {
                    mapController.setViewportPadding(0, 0)
                    return@LaunchedEffect
                }

                // The sheet reports its top edge on every animation frame. Wait until
                // its position stabilizes, then update viewport padding and fit all samples
                // in a single camera animation instead of moving the camera frame by frame.
                snapshotFlow {
                    MapViewportInsetsPolicy.calculate(
                        mapTopInWindowPx = mapViewportTopInWindowPx,
                        mapBottomInWindowPx = mapViewportBottomInWindowPx,
                        headerBottomInWindowPx = mapHeaderBottomInWindowPx,
                        sheetTopInWindowPx = detailsSheetTopInWindowPx,
                        topGapPx = detailsViewportTopGapPx
                    )
                }
                    .filter { it != null }
                    .debounce(180)
                    .collect { insets ->
                        val viewportInsets = insets ?: return@collect
                        mapController.setViewportPadding(
                            viewportInsets.topPx,
                            viewportInsets.bottomPx
                        )
                        val observationCoordinates = selectedPointObservations.mapNotNull { observation ->
                            val latitude = observation.latitude ?: return@mapNotNull null
                            val longitude = observation.longitude ?: return@mapNotNull null
                            MapCoordinate(latitude, longitude)
                        }
                        val coordinates = if (observationCoordinates.isNotEmpty()) {
                            observationCoordinates
                        } else {
                            val latitude = point.latitude
                            val longitude = point.longitude
                            if (latitude != null && longitude != null) {
                                listOf(MapCoordinate(latitude, longitude))
                            } else emptyList()
                        }
                        mapController.fitCoordinates(
                            coordinates,
                            paddingPx = mapPointFitPaddingPx,
                            durationMs = 950
                        )
                    }
            }

            if (selectedTab == AppTab.MAP) {
                AndroidView(
                    factory = { viewContext ->
                        MapView(viewContext).also { view ->
                            onMapViewCreated(view)
                            mapController.attach(view, viewContext, mapIsDark, mapSourceMode == MapSourceMode.OFFLINE)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (mapIsDark) Color(0xFF101318) else Color(0xFFF5F3EE))
                        .onGloballyPositioned { coordinates ->
                            val mapTop = coordinates.positionInWindow().y.roundToInt()
                            mapViewportTopInWindowPx = mapTop
                            mapViewportBottomInWindowPx = mapTop + coordinates.size.height
                        },
                    onRelease = { view ->
                        mapController.detach(view)
                        onMapViewDisposed(view)
                    }
                )
            }

            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                if (selectedTab == AppTab.MAP) {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 7.dp)
                        .padding(horizontal = 12.dp)
                        .onGloballyPositioned { coordinates ->
                            if (selectedTab == AppTab.MAP) {
                                mapHeaderHeightPx = coordinates.size.height
                                mapHeaderBottomInWindowPx =
                                    (coordinates.positionInWindow().y + coordinates.size.height).roundToInt()
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selectedTab == AppTab.MAP) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.primary,
                                tonalElevation = 3.dp,
                                shadowElevation = 3.dp
                            ) {
                                IconButton(onClick = { showMapStyle = true }) {
                                    Icon(
                                        Icons.Outlined.Map,
                                        contentDescription = "Выбрать подложку карты",
                                        tint = colors.onPrimary
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = colors.primary,
                                tonalElevation = 3.dp,
                                shadowElevation = 3.dp
                            ) {
                                IconButton(onClick = { showMapLayers = true }) {
                                    Icon(
                                        Icons.Outlined.Layers,
                                        contentDescription = "Слои карты",
                                        tint = colors.onPrimary
                                    )
                                }
                            }
                        }
                        if (mapTapMode != MapTapMode.NONE) {
                            ModeBanner(
                                text = if (mapTapMode == MapTapMode.PLACE_ANCHOR) "Нажми карту, чтобы поставить ориентир"
                                    else "Нажимай карту, чтобы добавить вершины зоны",
                                onCancel = {
                                    mapTapMode = MapTapMode.NONE
                                    if (draftZone.isNotEmpty()) draftZone = emptyList()
                                    mapController.updateZones(zones, draftZone)
                                }
                            )
                        }
                    }
                }

                }


                AnimatedVisibility(
                    visible = selectedTab != AppTab.MAP,
                    modifier = Modifier.fillMaxWidth().padding(
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                            if (selectedTab == AppTab.HOME) 0.dp else 75.dp
                    ),
                    enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(190)) +
                        fadeIn(animationSpec = tween(140)),
                    exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(170)) +
                        fadeOut(animationSpec = tween(120))
                ) {
                Surface(
                    Modifier.fillMaxWidth().height(panelMaxHeight),
                    shape = if (selectedTab == AppTab.MAP) {
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    } else {
                        RoundedCornerShape(0.dp)
                    },
                    color = colors.surfaceContainer, tonalElevation = 4.dp, shadowElevation = 12.dp
                ) {
                    Column(Modifier.fillMaxSize()) {
                        if (selectedTab == AppTab.MAP) {
                        Box(
                            Modifier.fillMaxWidth().height(28.dp)
                                .pointerInput(panelHeightPx) {
                                    detectVerticalDragGestures { change, dragAmount ->
                                        change.consume()
                                        if (panelHeightPx > 0f) {
                                            val nextFraction = panelFraction.value - dragAmount / panelHeightPx
                                            if (nextFraction < 0.22f) {
                                                panelVisible = false
                                            } else {
                                                scope.launch { panelFraction.snapTo(nextFraction.coerceIn(0.22f, 0.82f)) }
                                            }
                                        }
                                    }
                                }
                                .clickable { panelVisible = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(Modifier.width(40.dp).height(5.dp), shape = CircleShape, color = colors.outlineVariant) {}
                                Icon(
                                    Icons.Outlined.ExpandMore,
                                    contentDescription = "Скрыть меню",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f).padding(bottom = 74.dp)) {
                            when (selectedTab) {
                                AppTab.HOME -> MapHomeScreen(
                                    coordinate = displayCoordinate,
                                    accuracy = if (displayCoordinate != null) displayAccuracy else null,
                                    source = primarySource, mode = positionMode, currentEstimate = currentRadioEstimate,
                                    manualAnchor = manualAnchor, wifiCount = wifiCount, cellCount = cellCount, bleCount = bleCount,
                                    observedRadioSignals = observedRadioSignals,
                                    onRadioCategorySelected = { category -> selectedRadioCategory = category },
                                    pointCount = pointCount, recording = recording, scanBusy = scanBusy, lookupPhase = lookupPhase,
                                    scanMessage = scanMessage, lastScanAt = lastScanAt, monitorEnabled = monitorEnabled,
                                    mockEnabled = mockEnabled, fixEnabled = monitorEnabled && mockEnabled,
                                    mockOutputActive = mockOutputActive,
                                    inertialNavigationEnabled = inertialNavigationEnabled,
                                    onInertialNavigationEnabled = { enabled ->
                                        inertialNavigationEnabled = enabled
                                        prefs.edit().putBoolean(LocationMonitorService.KEY_INERTIAL_NAV_ENABLED, enabled).apply()
                                        if (!enabled) {
                                            InertialNavigationTrailStore.clear()
                                            mapController.updateInertialTrail(emptyList())
                                        }
                                        LocationMonitorService.notifyInertialNavigationChanged(context)
                                    },
                                    fusedMockStatus = fusedMockStatus,
                                    scanIntervalSeconds = scanIntervalSeconds,
                                    filterState = filterState, riskScore = riskScore,
                                    riskReasons = riskReasons, serviceStatus = serviceStatus,
                                    riskBreakdown = riskBreakdown,
                                    riskEventSource = riskEventSource,
                                    riskFeedbackCount = riskFeedbackCount,
                                    onRiskFeedback = { label ->
                                        val matchingBreakdown = riskBreakdown?.takeIf { it.finalScore == riskScore }
                                        val record = RiskFeedbackRecord(
                                            timestampEpochMillis = System.currentTimeMillis(),
                                            label = label,
                                            filterState = RiskFeedbackCodec.normalizeState(filterState),
                                            riskScore = riskScore.coerceIn(0, 100),
                                            sourceCode = RiskFeedbackCodec.normalizeSource(riskEventSource),
                                            motionScore = matchingBreakdown?.takeIf { it.motionEvaluated }?.motionScore,
                                            crossSourceScore = matchingBreakdown?.takeIf { it.crossSourceEvaluated }?.crossSourceScore,
                                            gnssSignalScore = matchingBreakdown?.takeIf { it.gnssSignalEvaluated }?.gnssSignalScore,
                                            inRiskZone = prefs.getBoolean(LocationMonitorService.KEY_IN_ZONE, false),
                                            temporalHoldFloorApplied = matchingBreakdown?.temporalHoldFloorApplied == true,
                                            reasonCodes = RiskFeedbackCodec.classifyReasons(
                                                riskReasons, riskEventSource, matchingBreakdown
                                            )
                                        )
                                        RiskFeedbackStore.append(prefs, record)
                                        riskFeedbackCount = RiskFeedbackStore.count(prefs)
                                        Toast.makeText(context, "Метка сохранена локально. Она не меняет детектор.", Toast.LENGTH_SHORT).show()
                                    },
                                    onExportRiskFeedback = {
                                        exportRiskFeedbackLauncher.launch("clear-gps-risk-feedback.json")
                                    },
                                    onClearRiskFeedback = {
                                        RiskFeedbackStore.clear(prefs)
                                        riskFeedbackCount = 0
                                        Toast.makeText(context, "Локальная разметка очищена.", Toast.LENGTH_SHORT).show()
                                    },
                                    replayRecording = gnssReplayRecording,
                                    replayBytes = gnssReplayBytes,
                                    replayStopReason = gnssReplayStopReason,
                                    replaySaved = GnssReplayRecorder.hasSavedLog(context),
                                    replayCanStart = GnssReplayRecorder.canStart(context),
                                    replaySummary = gnssReplaySummary,
                                    onStartReplayRecord = {
                                        val ok = GnssReplayRecorder.start(context)
                                        if (ok) LocationMonitorService.notifyReplayRecordingChanged(context)
                                        gnssReplayRecording = GnssReplayRecorder.isRecording(context)
                                        gnssReplayBytes = GnssReplayRecorder.fileSize(context)
                                        gnssReplayStopReason = GnssReplayRecorder.lastStopReason(context)
                                        if (!ok) Toast.makeText(context,
                                            "Не удалось начать запись. Проверь режим, мониторинг и наличие старого replay-файла.",
                                            Toast.LENGTH_LONG).show()
                                    },
                                    onStopReplayRecord = {
                                        GnssReplayRecorder.stop(context, "USER_STOP")
                                        LocationMonitorService.notifyReplayRecordingChanged(context)
                                        gnssReplayRecording = false
                                        gnssReplayBytes = GnssReplayRecorder.fileSize(context)
                                        gnssReplayStopReason = GnssReplayRecorder.lastStopReason(context)
                                    },
                                    onExportReplay = { exportGnssReplayLauncher.launch("clear-gps-gnss-replay.cgreplay") },
                                    onOpenReplay = { openGnssReplayLauncher.launch(arrayOf("application/octet-stream","text/plain","*/*")) },
                                    onDeleteReplay = {
                                        GnssReplayRecorder.clear(context)
                                        gnssReplayBytes = 0L
                                        gnssReplayStopReason = ""
                                        gnssReplaySummary = ""
                                    },
                                    gnssEnvironment = gnssEnvironment, gnssEnvironmentReasons = gnssEnvironmentReasons,
                                    gnssBaselineReady = gnssBaselineReady, gnssBaselineDeviations = gnssBaselineDeviations,
                                    gnssDiagnosticsAtNanos = gnssDiagnosticsAtNanos, gnssDiagnosticsNowNanos = gnssDiagnosticsNowNanos,
                                    gnssLiveSnapshot = gnssLiveSnapshot,
                                    onMode = { requestedMode -> selectPositionMode(requestedMode) },
                                    obd2Connected = obd2Connected,
                                    onOpenObd2 = { selectedCarSubTab = CarSubTab.OBD2; navigateToTab(AppTab.CAR) },
                                    onFixToggle = { if (monitorEnabled && mockEnabled) stopFix() else runFix() },
                                    onScan = { startScan(recording) },
                                    onManualAnchor = {
                                        navigateToTab(AppTab.MAP)
                                        mapTapMode = if (mapTapMode == MapTapMode.PLACE_ANCHOR) MapTapMode.NONE else MapTapMode.PLACE_ANCHOR
                                    },
                                    onRemoveManualAnchor = {
                                        ManualLocationStore.save(context, null)
                                        manualAnchor = null
                                        mapController.updateManualAnchor(null)
                                    },
                                    onRecording = {
                                        recording = it
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_RECORDING, it).apply()
                                    },
                                    onMonitoring = { if (monitorEnabled) stopMonitoring() else runMonitoring() },
                                    onMock = { if (mockEnabled) disableMock() else enableMock() },
                                    onOpenPoints = { navigateToTab(AppTab.POINTS) },
                                    onOpenZones = { navigateToTab(AppTab.ZONES) }
                                )
                                AppTab.MAP -> Spacer(Modifier.fillMaxSize())
                                AppTab.POINTS -> DatabaseScreen(
                                    points = points, history = history, sources = radioSources, sourceDaysBySource = sourceDaysBySource,
                                    sourceSegmentsBySource = sourceSegmentsBySource,
                                    pointCount = pointCount, observationCount = observationCount,
                                    wifiPointCount = wifiDatabasePointCount,
                                    cellPointCount = cellDatabasePointCount,
                                    blePointCount = bleDatabasePointCount,
                                    mapPointLoadedCount = mapPoints.size,
                                    geolocatedPointCount = geolocatedMapPointCount,
                                    onSetSourceEnabled = { source, enabled ->
                                        scope.launch {
                                            try {
                                                val changed = withContext(Dispatchers.IO) { database.setRadioSourceEnabled(source.id, enabled) }
                                                refreshLocalUiInCurrentCoroutine()
                                                if (!changed) Toast.makeText(context, "Этот источник нельзя выключить.", Toast.LENGTH_SHORT).show()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось изменить источник: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onSetSourceTrustWeight = { source, weight ->
                                        scope.launch {
                                            try {
                                                withContext(Dispatchers.IO) { database.setRadioSourceTrustWeight(source.id, weight) }
                                                refreshLocalUiInCurrentCoroutine()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось изменить доверие: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onDeleteSource = { source ->
                                        scope.launch {
                                            try {
                                                val deleted = withContext(Dispatchers.IO) { database.deleteRadioSource(source.id) }
                                                refreshLocalUiInCurrentCoroutine()
                                                Toast.makeText(
                                                    context,
                                                    if (deleted) "Источник удалён, затронутые координаты пересчитаны." else "Источник не найден или защищён.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось удалить источник: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onDeleteAutoRefinement = { point ->
                                        scope.launch {
                                            try {
                                                val deleted = withContext(Dispatchers.IO) {
                                                    database.deleteAutoRefinementForPoint(point.type, point.identifier)
                                                }
                                                refreshLocalUiInCurrentCoroutine()
                                                Toast.makeText(
                                                    context,
                                                    if (deleted > 0) "Автоуточнение точки удалено, координата пересчитана." else "Автоуточнение этой точки не найдено.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось удалить автоуточнение: " +
                                                    (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onExportSource = { source ->
                                        pendingSourceExportId = source.id
                                        pendingSourceExportDay = null
                                        pendingSourceExportType = null
                                        pendingSourceExportFileName = "ClearGPS-source-" + source.id + ".csv"
                                        showSourceExportWarning = true
                                    },
                                    onExportSourceDay = { source, day ->
                                        pendingSourceExportId = source.id
                                        pendingSourceExportDay = day.dayKey
                                        pendingSourceExportType = null
                                        pendingSourceExportFileName = "ClearGPS-source-" + source.id + "-" + day.dayKey + ".csv"
                                        showSourceExportWarning = true
                                    },
                                    onDeleteSourceDay = { day ->
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        scope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    database.deleteRadioSourceDay(day.sourceId, day.dayKey)
                                                }
                                                refreshLocalUiInCurrentCoroutine()
                                                showRadioDeletionUndoSnackbar(
                                                    "Удалено наблюдений: " + result.observationsDeleted +
                                                        "; пересчитано радиоточек: " + result.radiosRecalculated +
                                                        "; удалено сканирований: " + result.scanHistoryDeleted,
                                                    result.undoToken
                                                )
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                snackbarHostState.showSnackbar(
                                                    "Не удалось удалить день: " + (error.message ?: error.javaClass.simpleName),
                                                    withDismissAction = true,
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    },
                                    onSetSourceSegmentEnabled = { segment, enabled ->
                                        scope.launch {
                                            try {
                                                val changed = withContext(Dispatchers.IO) {
                                                    database.setRadioSourceSegmentEnabled(segment.sourceId, segment.dayKey, segment.radioType, enabled)
                                                }
                                                refreshLocalUiInCurrentCoroutine()
                                                if (!changed) Toast.makeText(context, "Запись источника не найдена.", Toast.LENGTH_SHORT).show()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось изменить запись: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onSetSourceSegmentTrustWeight = { segment, weight ->
                                        scope.launch {
                                            try {
                                                val changed = withContext(Dispatchers.IO) {
                                                    database.setRadioSourceSegmentTrustWeight(segment.sourceId, segment.dayKey, segment.radioType, weight)
                                                }
                                                refreshLocalUiInCurrentCoroutine()
                                                if (!changed) Toast.makeText(context, "Запись источника не найдена.", Toast.LENGTH_SHORT).show()
                                            } catch (error: Exception) {
                                                Toast.makeText(context, "Не удалось изменить доверие записи.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onDeleteSourceSegment = { segment ->
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        scope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    database.deleteRadioSourceSegment(segment.sourceId, segment.dayKey, segment.radioType)
                                                }
                                                refreshLocalUiInCurrentCoroutine()
                                                showRadioDeletionUndoSnackbar(
                                                    "Удалено наблюдений: " + result.observationsDeleted +
                                                        "; пересчитано радиоточек: " + result.radiosRecalculated,
                                                    result.undoToken
                                                )
                                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                                throw cancelled
                                            } catch (error: Exception) {
                                                snackbarHostState.showSnackbar(
                                                    "Не удалось удалить запись: " + (error.message ?: error.javaClass.simpleName),
                                                    withDismissAction = true,
                                                    duration = SnackbarDuration.Short
                                                )
                                            }
                                        }
                                    },
                                    onExportSourceSegment = { segment ->
                                        pendingSourceExportId = segment.sourceId
                                        pendingSourceExportDay = segment.dayKey
                                        pendingSourceExportType = segment.radioType
                                        pendingSourceExportFileName = "ClearGPS-" + segment.sourceId + "-" + segment.dayKey + "-" + segment.radioType + ".csv"
                                        showSourceExportWarning = true
                                    },
                                    observationRetentionLimit = observationRetentionLimit,
                                    retentionLimitUpdating = retentionLimitUpdating,
                                    onObservationRetentionLimit = { requestedLimit ->
                                        if (!retentionLimitUpdating && requestedLimit != observationRetentionLimit) {
                                            retentionLimitUpdating = true
                                            scope.launch {
                                                try {
                                                    val normalized = RadioDatabaseRetentionPolicy.normalizeLimit(requestedLimit)
                                                    val removed = withContext(Dispatchers.IO) {
                                                        database.setObservationRetentionLimit(normalized)
                                                    }
                                                    observationRetentionLimit = normalized
                                                    refreshLocalUiInCurrentCoroutine()
                                                    val message = when {
                                                        normalized == RadioDatabaseRetentionPolicy.UNLIMITED_LIMIT ->
                                                            "Режим «Без лимита» включён. Защита оперативной памяти продолжает работать."
                                                        removed > 0 ->
                                                            "Лимит 450 000 применён: удалено старых наблюдений $removed. Точки и координаты сохранены."
                                                        else -> "Лимит 450 000 наблюдений включён."
                                                    }
                                                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                                } catch (error: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        "Не удалось применить лимит: ${error.message ?: error.javaClass.simpleName}",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } finally {
                                                    retentionLimitUpdating = false
                                                }
                                            }
                                        }
                                    },
                                    searchQuery = searchQuery, onSearch = { query ->
                                        searchQuery = query
                                        scope.launch {
                                            val sort = RadioPointSort(pointSortField, pointSortDescending)
                                            points = withContext(Dispatchers.IO) {
                                                radioRepository.loadLocalPoints(
                                                    query = query,
                                                    limit = RADIO_POINT_LIST_LIMIT,
                                                    sort = sort,
                                                    minimumSightings = minimumPointSightings
                                                )
                                            }
                                        }
                                    },
                                    typeFilter = pointTypeFilter,
                                    onTypeFilter = { pointTypeFilter = it },
                                    sortField = pointSortField,
                                    sortDescending = pointSortDescending,
                                    onSort = { field, descending ->
                                        pointSortField = field
                                        pointSortDescending = descending
                                        prefs.edit()
                                            .putString(KEY_DATABASE_POINT_SORT_FIELD, field.key)
                                            .putBoolean(KEY_DATABASE_POINT_SORT_DESCENDING, descending)
                                            .apply()
                                        refreshLocalUi()
                                    },
                                    minimumSightings = minimumPointSightings,
                                    onMinimumSightings = { minimum ->
                                        minimumPointSightings = minimum.coerceIn(1, 100)
                                        prefs.edit()
                                            .putInt(KEY_DATABASE_POINT_MIN_SIGHTINGS, minimumPointSightings)
                                            .apply()
                                        refreshLocalUi()
                                    },
                                    selectedView = pointsView, onView = { pointsView = it }, onEdit = {
                                        navigateToTab(AppTab.MAP)
                                        openRadioPointDetails(it.id)
                                    },
                                    onDelete = { point ->
                                        pendingPointDeletionIds = pendingPointDeletionIds + point.id
                                        points = points.filterNot { it.id == point.id }
                                        mapPoints = mapPoints.filterNot { it.id == point.id }
                                        pointDeletionBatcher.enqueue(point.id)
                                        Toast.makeText(context, "Точка удалена локально", Toast.LENGTH_SHORT).show()
                                    },
                                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                                    onExport = { showExportOptions = true },
                                    onClear = { showDeleteAllDialog = true },
                                    onRefresh = { refreshLocalUi() },
                                    dataSource = databaseDataSource,
                                    localPositionSourceEnabled = localPositionSourceEnabled,
                                    beaconDbPositionSourceEnabled = beaconDbPositionSourceEnabled,
                                    openCellIdPositionSourceEnabled = openCellIdPositionSourceEnabled,
                                    onLocalPositionSourceEnabled = { enabled ->
                                        localPositionSourceEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_LOCAL_ENABLED, enabled).apply()
                                        if (!enabled) scanMessage = "Локальная база отключена только для расчёта позиции; данные не удалены."
                                    },
                                    onBeaconDbPositionSourceEnabled = { enabled ->
                                        beaconDbPositionSourceEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_BEACONDB_ENABLED, enabled).apply()
                                        beaconDbMessage = if (enabled) {
                                            "BeaconDB включена как источник объединённой позиции. Используется только кэш; ручной запрос по-прежнему управляется отдельным разрешением."
                                        } else {
                                            "BeaconDB исключена из объединённой позиции. Кэш и результат не удалены."
                                        }
                                    },
                                    onOpenCellIdPositionSourceEnabled = { enabled ->
                                        openCellIdPositionSourceEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_RADIO_SOURCE_OPENCELLID_ENABLED, enabled).apply()
                                        openCellIdMessage = if (enabled) {
                                            "OpenCellID включён как источник объединённой позиции. Используется только локальный кэш вышек."
                                        } else {
                                            "OpenCellID исключён из объединённой позиции. Кэш вышек сохранён."
                                        }
                                    },
                                    beaconDbEnabled = beaconDbEnabled,
                                    beaconDbLoading = beaconDbLoading,
                                    beaconDbResult = beaconDbLookupResult,
                                    beaconDbMessage = beaconDbMessage,
                                    openCellIdRecords = openCellIdRecords,
                                    openCellIdKeyConfigured = openCellIdKeyConfigured,
                                    openCellIdKeyInput = openCellIdKeyInput,
                                    openCellIdEnabled = openCellIdEnabled,
                                    openCellIdLoading = openCellIdLoading,
                                    openCellIdMessage = openCellIdMessage,
                                    onOpenCellIdKeyInput = { openCellIdKeyInput = it },
                                    onSaveOpenCellIdKey = { saveOpenCellIdApiKey() },
                                    onForgetOpenCellIdKey = {
                                        if (radioRefinementRunningProvider == "opencellid") stopRadioRefinement()
                                        forgetOpenCellIdApiKey()
                                    },
                                    onOpenCellIdEnabled = {
                                        openCellIdEnabled = it
                                        OpenCellIdKeyStore.setEnabled(context, it)
                                        openCellIdMessage = if (it) {
                                            "Автообновление OpenCellID разрешено: при включённом фиксе приложение проверяет новые соты и сохраняет неизвестные записи. До 3 запросов за пакет, пауза 15 минут и общий лимит 100 попыток в сутки; ручной поиск тоже доступен."
                                        } else {
                                            openCellIdRequestToken += 1
                                            openCellIdLookupJob?.cancel()
                                            openCellIdLookupJob = null
                                            openCellIdLoading = false
                                            "Запросы OpenCellID выключены."
                                        }
                                    },
                                    onOpenCellIdLookup = { startOpenCellIdLookup() },
                                    onDataSource = { source ->
                                        databaseDataSource = source
                                        prefs.edit().putString(ClearGpsPreferences.KEY_DATABASE_VIEW_SOURCE, source.key).apply()
                                        if (source != DatabaseDataSource.BEACONDB && beaconDbLookupJob?.isActive == true) {
                                            beaconDbRequestToken += 1
                                            beaconDbLookupJob?.cancel()
                                            beaconDbLookupJob = null
                                            beaconDbLoading = false
                                            beaconDbMessage = "Запрос BeaconDB отменён при переключении источника."
                                        }
                                        if (openCellIdLookupJob?.isActive == true) {
                                            openCellIdRequestToken += 1
                                            openCellIdLookupJob?.cancel()
                                            openCellIdLookupJob = null
                                            openCellIdLoading = false
                                            openCellIdMessage = "Запрос OpenCellID отменён при переключении источника."
                                        }
                                    },
                                    onBeaconDbLookup = { startBeaconDbLookup() },
                                    onPublishBeaconDbLocation = { publishBeaconDbEstimateAsMock() },
                                    onOpenBeaconDbSettings = { navigateToTab(AppTab.SETTINGS) },
                                    refinementContent = { RadioRefinementScreen(
                                        beaconConsentEnabled = beaconDbEnabled,
                                        beaconAutoEnabled = beaconDbAutoRefinementEnabled,
                                        openCellIdEnabled = openCellIdEnabled,
                                        openCellIdAutoEnabled = openCellIdLocalDbAutoLookupEnabled,
                                        openCellIdKeyConfigured = openCellIdKeyConfigured,
                                        openCellIdKeyInput = openCellIdKeyInput,
                                        beaconIntervalMinutes = beaconRefinementIntervalMinutes,
                                        beaconMaxRequests = beaconRefinementMaxRequests,
                                        openCellIdIntervalMinutes = openCellIdRefinementIntervalMinutes,
                                        openCellIdMaxRequests = openCellIdRefinementMaxRequests,
                                        openCellIdRequestsUsedToday = openCellIdRefinementRequestsUsedToday,
                                        isRunning = radioRefinementBusy,
                                        runningProvider = radioRefinementRunningProvider,
                                        statusMessage = radioRefinementStatus,
                                        events = radioRefinementEvents,
                                        onBeaconConsent = { enabled ->
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, enabled).apply()
                                        beaconDbEnabled = enabled
                                        if (!enabled && radioRefinementRunningProvider == "beacondb") stopRadioRefinement()
                                        beaconDbRequestToken += 1
                                        beaconDbLookupJob?.cancel()
                                        beaconDbLookupJob = null
                                        beaconDbLoading = false
                                        beaconDbLookupResult = null
                                        beaconDbMessage = if (enabled) {
                                        "Сетевые запросы BeaconDB разрешены после отдельного согласия."
                                        } else {
                                        "Новые запросы BeaconDB выключены; ранее сохранённые автоуточнения не удалены."
                                        }
                                        },
                                        onBeaconAutoEnabled = { enabled ->
                                        beaconDbAutoRefinementEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, enabled).apply()
                                        if (!enabled) scope.launch {
                                        withContext(Dispatchers.IO) { database.deleteAutoRefinementBatches("beacondb") }
                                        refreshLocalUiInCurrentCoroutine()
                                        }
                                        },
                                        onBeaconInterval = { value ->
                                        beaconRefinementIntervalMinutes = value.coerceIn(1, 15)
                                        refinementSettingsPrefs.edit().putInt(
                                        RadioRefinementSettings.KEY_BEACON_INTERVAL_MINUTES,
                                        beaconRefinementIntervalMinutes
                                        ).apply()
                                        },
                                        onBeaconMaxRequests = { value ->
                                        beaconRefinementMaxRequests = value.coerceIn(1, 10)
                                        refinementSettingsPrefs.edit().putInt(
                                        RadioRefinementSettings.KEY_BEACON_MAX_REQUESTS,
                                        beaconRefinementMaxRequests
                                        ).apply()
                                        },
                                        onStartBeaconDb = { startBeaconDbLocalRefinement() },
                                        onOpenCellIdEnabled = { enabled ->
                                        openCellIdEnabled = enabled
                                        OpenCellIdKeyStore.setEnabled(context, enabled)
                                        if (!enabled && radioRefinementRunningProvider == "opencellid") stopRadioRefinement()
                                        openCellIdRequestToken += 1
                                        openCellIdLookupJob?.cancel()
                                        openCellIdLookupJob = null
                                        openCellIdLoading = false
                                        openCellIdMessage = if (enabled) {
                                        "Ручные и разрешённые фоновые lookup OpenCellID включены."
                                        } else {
                                        "Новые запросы OpenCellID выключены."
                                        }
                                        },
                                        onOpenCellIdAutoEnabled = { enabled ->
                                        openCellIdLocalDbAutoLookupEnabled = enabled
                                        prefs.edit().putBoolean(
                                        ClearGpsPreferences.KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED, enabled
                                        ).apply()
                                        if (!enabled) scope.launch {
                                        withContext(Dispatchers.IO) { database.deleteAutoRefinementBatches("opencellid") }
                                        refreshLocalUiInCurrentCoroutine()
                                        }
                                        },
                                        onOpenCellIdKeyInput = { openCellIdKeyInput = it },
                                        onSaveOpenCellIdKey = { saveOpenCellIdApiKey() },
                                        onForgetOpenCellIdKey = { forgetOpenCellIdApiKey() },
                                        onOpenCellIdInterval = { value ->
                                        openCellIdRefinementIntervalMinutes = value.coerceIn(1, 15)
                                        refinementSettingsPrefs.edit().putInt(
                                        RadioRefinementSettings.KEY_OPENCELLID_INTERVAL_MINUTES,
                                        openCellIdRefinementIntervalMinutes
                                        ).apply()
                                        },
                                        onOpenCellIdMaxRequests = { value ->
                                        openCellIdRefinementMaxRequests = value.coerceIn(1, 10)
                                        refinementSettingsPrefs.edit().putInt(
                                        RadioRefinementSettings.KEY_OPENCELLID_MAX_REQUESTS,
                                        openCellIdRefinementMaxRequests
                                        ).apply()
                                        },
                                        onStartOpenCellId = { startOpenCellIdLocalRefinement() },
                                        onStop = { stopRadioRefinement() },
                                        onClearEvents = {
                                            RadioRefinementEventStore.clear(context)
                                            radioRefinementEvents = emptyList()
                                        },
                                        embeddedInDatabase = true
                                        ) }
                                )
                                AppTab.ZONES -> ZonesScreen(
                                    zones = zones, draftZone = draftZone, mapTapMode = mapTapMode,
                                    airportAvoidanceEnabled = airportAvoidanceEnabled,
                                    airportRadiusMeters = airportRadiusMeters,
                                    airportExclusions = airportExclusions,
                                    airportCatalogOnlineEnabled = airportCatalogOnlineEnabled,
                                    airportCatalogAvailable = airportCatalogSnapshot.isAvailable,
                                    airportCatalogStale = airportCatalogSnapshot.isStale,
                                    airportCatalogCount = airportCatalogSnapshot.airports.size,
                                    airportCatalogUpdatedAt = airportCatalogSnapshot.updatedAtMillis,
                                    airportCatalogSource = airportCatalogSnapshot.source,
                                    airportCatalogRefreshing = airportCatalogRefreshing,
                                    onAirportAvoidanceEnabled = { enabled ->
                                        airportAvoidanceEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_AIRPORT_AVOIDANCE_ENABLED, enabled).apply()
                                    },
                                    onAirportRadiusMeters = { radius ->
                                        val normalized = radius.coerceIn(
                                            SpoofZoneService.MIN_AIRPORT_RADIUS_METERS,
                                            SpoofZoneService.MAX_AIRPORT_RADIUS_METERS
                                        )
                                        airportRadiusMeters = normalized
                                        prefs.edit().putInt(ClearGpsPreferences.KEY_AIRPORT_RADIUS_METERS, normalized).apply()
                                    },
                                    onAirportExclusions = { codes ->
                                        airportExclusions = codes.take(500)
                                        prefs.edit().putString(ClearGpsPreferences.KEY_AIRPORT_EXCLUSIONS, airportExclusions).apply()
                                    },
                                    onAirportCatalogOnlineEnabled = { enabled ->
                                        airportCatalogOnlineEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_AIRPORT_CATALOG_ONLINE_ENABLED, enabled).apply()
                                    },
                                    onRefreshAirportCatalog = {
                                        if (!airportCatalogRefreshing) {
                                            scope.launch {
                                                airportCatalogRefreshing = true
                                                try {
                                                    val snapshot = withContext(Dispatchers.IO) {
                                                        AirportCatalogStore.refresh(context)
                                                    }
                                                    airportCatalogSnapshot = snapshot
                                                    Toast.makeText(
                                                        context,
                                                        "Каталог сохранён на устройстве: ${snapshot.airports.size} аэропортов.",
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } catch (error: Exception) {
                                                    Toast.makeText(
                                                        context,
                                                        "Не удалось обновить каталог аэропортов: " +
                                                            (error.message ?: error.javaClass.simpleName),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } finally {
                                                    airportCatalogRefreshing = false
                                                }
                                            }
                                        }
                                    },
                                    onStartDraw = {
                                        draftZone = emptyList()
                                        mapTapMode = MapTapMode.DRAW_ZONE
                                        mapController.updateZones(zones, draftZone)
                                        navigateToTab(AppTab.MAP)
                                    },
                                    onSaveDraft = {
                                        if (draftZone.size >= 3) {
                                            zoneName = "Зона спуфинга " + (zones.size + 1); showZoneNameDialog = true
                                        } else Toast.makeText(context, "Нужно минимум 3 точки на карте.", Toast.LENGTH_SHORT).show()
                                    },
                                    onToggle = { zone, enabled ->
                                        zones = zones.map { if (it.id == zone.id) it.copy(enabled = enabled) else it }
                                        ZoneStore.saveAll(context, zones)
                                    },
                                    onEdit = { zone -> zoneToEdit = zone },
                                    onExportJson = { exportSpoofZonesJsonLauncher.launch("ClearGPS-spoof-zones.json") },
                                    onExportGeoJson = { exportSpoofZonesGeoJsonLauncher.launch("ClearGPS-spoof-zones.geojson") },
                                    onImport = { importSpoofZonesLauncher.launch(arrayOf("application/json", "application/geo+json", "*/*")) },
                                    onDelete = { zone ->
                                        zones = zones.filterNot { it.id == zone.id }; ZoneStore.saveAll(context, zones)
                                        mapController.updateZones(zones, draftZone)
                                    },
                                    onCancelDraw = {
                                        mapTapMode = MapTapMode.NONE; draftZone = emptyList()
                                        mapController.updateZones(zones, draftZone)
                                    }
                                )
                                AppTab.CAR -> CarScreen(
                                    selectedTab = selectedCarSubTab,
                                    onTabSelected = { selectedCarSubTab = it },
                                    androidAutoContent = { AndroidAutoPhonePanel() },
                                    obd2Content = { Obd2Screen(
                                    adapters = obd2Adapters,
                                    selectedAddress = selectedObd2Address,
                                    connected = obd2Connected,
                                    connecting = obd2Connecting,
                                    scanningBle = obd2BleScanning,
                                    telemetry = obd2Telemetry,
                                    calibration = obd2CalibrationSnapshot,
                                    gearLearning = obd2GearLearningSnapshot,
                                    driveMetrics = obd2DriveMetricsSnapshot,
                                    status = obd2Status,
                                    statusIsError = obd2StatusIsError,
                                    autoReconnectEnabled = obd2AutoReconnectEnabled,
                                    onAutoReconnectEnabledChange = { enabled ->
                                        obd2AutoReconnectEnabled = enabled
                                        prefs.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, enabled).apply()
                                        if (!enabled) {
                                            obd2ConnectionRequested = false
                                            obd2ReconnectJob?.cancel()
                                            obd2ReconnectJob = null
                                        } else if (obd2Connected) {
                                            obd2ConnectionRequested = true
                                        }
                                    },
                                    externalBroadcastEnabled = obd2ExternalBroadcastEnabled,
                                    onExternalBroadcastEnabledChange = { enabled ->
                                        if (!enabled && obd2ExternalBroadcastEnabled) {
                                            Obd2ExternalTelemetryBroadcast.publishDisabled(context)
                                        }
                                        prefs.edit()
                                            .putBoolean(Obd2ExternalTelemetryBroadcast.KEY_ENABLED, enabled)
                                            .apply()
                                        obd2ExternalBroadcastEnabled = enabled
                                    },
                                    onRefresh = { refreshPairedObdAdapters() },
                                    onScanBle = { scanBleObdAdapters() },
                                    onAddWifi = { host, port -> addWifiObdAdapter(host, port) },
                                    onSelect = {
                                        selectedObd2Address = it
                                        prefs.edit().putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, it).apply()
                                    },
                                    onConnect = {
                                        if (selectedObd2Address.isBlank()) {
                                            obd2StatusIsError = true
                                            obd2Status = "Сначала выбери сопряжённый адаптер или добавь Wi-Fi endpoint."
                                        } else if (!selectedObd2Address.startsWith("wifi:", ignoreCase = true) &&
                                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            // The explicit Connect action also arms auto-connect. Once
                                            // Android grants permission, the paired-device list refresh
                                            // triggers the same startup connection effect.
                                            obd2AutoReconnectEnabled = true
                                            prefs.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
                                            obd2PermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
                                        } else {
                                            beginObdConnection(selectedObd2Address)
                                        }
                                    },
                                    onDisconnect = {
                                        obd2ConnectionRequested = false
                                        obd2AutoReconnectEnabled = false
                                        prefs.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, false).apply()
                                        obd2ReconnectJob?.cancel()
                                        obd2ReconnectJob = null
                                        obd2ConnectJob?.cancel()
                                        obd2ConnectJob = null
                                        obd2Connecting = false
                                        obd2Connected = false
                                        obd2Telemetry = Obd2Telemetry()
                                        Obd2SharedState.clearSpeed(prefs)
                                        obd2Repository.disconnect()
                                        obd2StatusIsError = false
                                        obd2Status = "Отключено пользователем. GPS/радиопозиционирование продолжает работать без скорости OBD-II."
                                    },
                                    onOpenBluetoothSettings = {
                                        try {
                                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                        } catch (_: Exception) {
                                            obd2StatusIsError = true
                                            obd2Status = "Не удалось открыть системные настройки Bluetooth. Пробуем резервный вариант: позиционирование продолжается по выбранному GPS/радио источнику."
                                        }
                                    }
                                ) }
                                )
                                AppTab.SETTINGS -> SettingsScreen(
                                    hapticsEnabled = hapticsEnabled,
                                    hapticsIntensity = hapticsIntensity,
                                    onTestHaptics = {
                                        if (!premiumHaptics.play(PremiumHapticEvent.SUCCESS)) {
                                            Toast.makeText(context, "Вибромотор недоступен или Android отклонил запрос.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onHapticsEnabled = { enabled ->
                                        hapticsEnabled = enabled
                                        premiumHaptics.setEnabled(enabled)
                                        if (enabled) premiumHaptics.play(PremiumHapticEvent.TOGGLE)
                                    },
                                    onHapticsIntensity = { value ->
                                        hapticsIntensity = value
                                        premiumHaptics.setIntensity(value)
                                        premiumHaptics.play(PremiumHapticEvent.SELECTION)
                                    },
                                    mode = positionMode, useWifi = useWifi, useCells = useCells,
                                    useBle = useBle, showRadioPoints = showRadioPointsOnMap,
                                    wifiSsidBlacklist = wifiSsidBlacklist,
                                    manualFallbackEnabled = manualFallbackEnabled,
                                    mapSource = mapSourceMode,
                                    mapThemeMode = mapThemeMode,
                                    onMapSource = { next ->
                                        mapSourceMode = next
                                        prefs.edit().putString(ClearGpsPreferences.KEY_MAP_SOURCE, next.key).apply()
                                    },
                                    onMapThemeMode = { next ->
                                        mapThemeMode = next
                                        prefs.edit().putString(ClearGpsPreferences.KEY_MAP_STYLE, next.key).apply()
                                    },
                                    scanIntervalSeconds = scanIntervalSeconds, adaptiveScan = adaptiveScan,
                                    esriApiKeyConfigured = esriApiKeyConfigured,
                                    esriApiKeyInput = esriApiKeyInput,
                                    esriApiKeyMessage = esriApiKeyMessage,
                                    onEsriApiKeyInput = { esriApiKeyInput = it },
                                    onSaveEsriApiKey = { saveEsriApiKey() },
                                    onForgetEsriApiKey = { forgetEsriApiKey() },
                                    batteryProfile = batteryProfile,
                                    powerSavingEnabled = powerSavingEnabled,
                                    lowBatteryThresholdPercent = lowBatteryThresholdPercent,
                                    publishLowAccuracy = publishLowAccuracy,
                                    onPublishLowAccuracy = { enabled ->
                                        publishLowAccuracy = enabled
                                        prefs.edit().putBoolean(LocationMonitorService.KEY_PUBLISH_LOW_ACCURACY, enabled).apply()
                                        if (monitorEnabled) {
                                            val intent = Intent(context, LocationMonitorService::class.java)
                                                .setAction(LocationMonitorService.ACTION_START)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                                            else context.startService(intent)
                                        }
                                    },
                                    databaseFacts = "Точек: " + pointCount + " · наблюдений: " + observationCount,
                                    statusPointCount = pointCount,
                                    statusObservationCount = observationCount,
                                    statusCellSiteCount = cellSiteRecords.size,
                                    statusCellSectorCount = cellSiteSectorRecords.size,
                                    statusOpenCellIdRecordCount = openCellIdRecords.size,
                                    statusLastScanAt = lastScanAt,
                                    statusWifiCount = wifiCount,
                                    statusCellCount = cellCount,
                                    statusBleCount = bleCount,
                                    statusRecordedCount = recordedCount,
                                    statusScanMessage = scanMessage,
                                    statusMonitorEnabled = monitorEnabled,
                                    statusMockOutputActive = mockOutputActive,
                                    statusObd2Connected = obd2Connected,
                                    statusBeaconDbSourceEnabled = beaconDbPositionSourceEnabled,
                                    statusOpenCellIdEnabled = openCellIdEnabled,
                                    statusOpenCellIdKeyConfigured = openCellIdKeyConfigured,
                                    statusOpenCellIdAutoEnabled = openCellIdLocalDbAutoLookupEnabled,
                                    statusOpenStreetMapEnabled = openStreetMapCellSiteLookupEnabled,
                                    statusPassiveCaptureEnabled = passiveRadioCaptureEnabled,
                                    statusMapSourceTitle = mapSourceMode.title,
                                    statusCellMemoryModeTitle = cellMemoryMode.title,
                                    detailedLogging = detailedLogging,
                                    diagnosticLogMaxKb = diagnosticLogMaxKb,
                                    algorithmRecording = gnssReplayRecording,
                                    algorithmRecordingBytes = gnssReplayBytes,
                                    algorithmRecordingCanStart = GnssReplayRecorder.canStart(context),
                                    onStartAlgorithmRecording = {
                                        val ok = GnssReplayRecorder.start(context)
                                        if (ok) LocationMonitorService.notifyReplayRecordingChanged(context)
                                        gnssReplayRecording = GnssReplayRecorder.isRecording(context)
                                        gnssReplayBytes = GnssReplayRecorder.fileSize(context)
                                        gnssReplayStopReason = GnssReplayRecorder.lastStopReason(context)
                                        if (!ok) Toast.makeText(context, "Не удалось начать запись: проверь мониторинг, режим и предыдущий файл.", Toast.LENGTH_LONG).show()
                                    },
                                    onStopAlgorithmRecording = {
                                        GnssReplayRecorder.stop(context, "USER_STOP")
                                        LocationMonitorService.notifyReplayRecordingChanged(context)
                                        gnssReplayRecording = false
                                        gnssReplayBytes = GnssReplayRecorder.fileSize(context)
                                        gnssReplayStopReason = GnssReplayRecorder.lastStopReason(context)
                                    },
                                    onExportAlgorithmData = { exportGnssReplayLauncher.launch("clear-gps-algorithm-data.cgreplay") },
                                    beaconDbEnabled = beaconDbEnabled,
                                    beaconDbAutoRefinementEnabled = beaconDbAutoRefinementEnabled,
                                    openCellIdLocalDbAutoLookupEnabled = openCellIdLocalDbAutoLookupEnabled,
                                    openStreetMapCellSiteLookupEnabled = openStreetMapCellSiteLookupEnabled,
                                    cellMemoryMode = cellMemoryMode,
                                    passiveRadioCaptureEnabled = passiveRadioCaptureEnabled,
                                    onBeaconDbAutoRefinementEnabled = { enabled ->
                                        beaconDbAutoRefinementEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_BEACONDB_AUTO_REFINEMENT_ENABLED, enabled).apply()
                                        if (!enabled) scope.launch {
                                            withContext(Dispatchers.IO) { database.deleteAutoRefinementBatches("beacondb") }
                                            refreshLocalUiInCurrentCoroutine()
                                        }
                                    },
                                    onOpenCellIdLocalDbAutoLookupEnabled = { enabled ->
                                        openCellIdLocalDbAutoLookupEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_OPENCELLID_LOCAL_DB_AUTO_LOOKUP_ENABLED, enabled).apply()
                                        if (!enabled) scope.launch {
                                            withContext(Dispatchers.IO) { database.deleteAutoRefinementBatches("opencellid") }
                                            refreshLocalUiInCurrentCoroutine()
                                        }
                                    },
                                    onOpenStreetMapCellSiteLookupEnabled = { enabled ->
                                        openStreetMapCellSiteLookupEnabled = enabled
                                        prefs.edit().putBoolean(
                                            ClearGpsPreferences.KEY_OPENSTREETMAP_CELL_SITE_LOOKUP_ENABLED, enabled
                                        ).apply()
                                    },
                                    onCellMemoryMode = { selectedMode -> cellMemoryMode = selectedMode },
                                    onPassiveRadioCaptureEnabled = { enabled ->
                                        val permitted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                                            PackageManager.PERMISSION_GRANTED
                                        if (enabled && !permitted) {
                                            Toast.makeText(context, "Для пассивной записи необходимо разрешение точной геолокации.", Toast.LENGTH_LONG).show()
                                            passiveRadioCaptureEnabled = false
                                            prefs.edit().putBoolean(ClearGpsPreferences.KEY_PASSIVE_RADIO_CAPTURE_ENABLED, false).apply()
                                        } else {
                                            passiveRadioCaptureEnabled = enabled
                                            prefs.edit().putBoolean(ClearGpsPreferences.KEY_PASSIVE_RADIO_CAPTURE_ENABLED, enabled).apply()
                                            val serviceIntent = Intent(context, PassiveRadioCaptureService::class.java)
                                                .setAction(if (enabled) PassiveRadioCaptureService.ACTION_START else PassiveRadioCaptureService.ACTION_STOP)
                                            runCatching {
                                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                                    context.startForegroundService(serviceIntent)
                                                } else if (enabled) {
                                                    context.startService(serviceIntent)
                                                } else {
                                                    context.stopService(Intent(context, PassiveRadioCaptureService::class.java))
                                                }
                                            }.onFailure { error ->
                                                if (enabled) {
                                                    passiveRadioCaptureEnabled = false
                                                    prefs.edit().putBoolean(ClearGpsPreferences.KEY_PASSIVE_RADIO_CAPTURE_ENABLED, false).apply()
                                                }
                                                Toast.makeText(context, "Не удалось изменить пассивную запись: " +
                                                    (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    },
                                    onBeaconDbEnabled = { enabled ->
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_BEACONDB_LOOKUP_ENABLED, enabled).apply()
                                        // Disabling future network requests does not discard an already
                                        // downloaded estimate; the separate position-source switch controls its use.
                                        beaconDbEnabled = enabled
                                        beaconDbRequestToken += 1
                                        beaconDbLookupJob?.cancel()
                                        beaconDbLookupJob = null
                                        beaconDbLoading = false
                                        beaconDbLookupResult = null
                                        beaconDbMessage = if (enabled) {
                                            "Автообновление BeaconDB разрешено: при включённом фиксе обновляется оценка после изменения набора радиосигналов, не чаще одного запроса за 2 минуты; одинаковый набор освежается раз в 15 минут. Ручной поиск тоже доступен."
                                        } else {
                                            "Новые BeaconDB-запросы выключены. Ранее полученный кэш сохранён; его участие управляется отдельным переключателем источника позиции."
                                        }
                                    },
                                    onDetailedLogging = { enabled ->
                                        DiagnosticLogStore.setEnabled(context, enabled)
                                        detailedLogging = enabled
                                    },
                                    onDiagnosticLogMaxKb = { requestedKb ->
                                        val normalized = (((requestedKb + 32) / 64) * 64).coerceIn(
                                            DiagnosticLogStore.MIN_MAX_KB, DiagnosticLogStore.MAX_MAX_KB
                                        )
                                        DiagnosticLogStore.setMaxKb(context, normalized)
                                        diagnosticLogMaxKb = normalized
                                    },
                                    onViewDiagnosticLogs = {
                                        diagnosticLogText = DiagnosticLogStore.read(context)
                                        showDiagnosticLogs = true
                                    },
                                    onClearDiagnosticLogs = {
                                        DiagnosticLogStore.clear(context)
                                        diagnosticLogText = DiagnosticLogStore.read(context)
                                    },
                                    onMode = { requestedMode -> selectPositionMode(requestedMode) },
                                    onScanInterval = {
                                        scanIntervalSeconds = it.coerceIn(1, 30)
                                        prefs.edit().putInt(ClearGpsPreferences.KEY_SCAN_INTERVAL_SECONDS, scanIntervalSeconds).apply()
                                    },
                                    onScanIntervalFinished = {
                                        if (monitorEnabled) {
                                            val intent = Intent(context, LocationMonitorService::class.java)
                                                .setAction(LocationMonitorService.ACTION_START)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                                            else context.startService(intent)
                                        }
                                    },
                                    onAdaptiveScan = {
                                        adaptiveScan = it
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_ADAPTIVE_SCAN, it).apply()
                                    },
                                    onBatteryProfile = { selected ->
                                        batteryProfile = selected
                                        prefs.edit().putString(ClearGpsPreferences.KEY_BATTERY_PROFILE, selected.key).apply()
                                        if (monitorEnabled) {
                                            val intent = Intent(context, LocationMonitorService::class.java)
                                                .setAction(LocationMonitorService.ACTION_START)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
                                            else context.startService(intent)
                                        }
                                    },
                                    onPowerSavingEnabled = { enabled ->
                                        powerSavingEnabled = enabled
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_POWER_SAVING_ENABLED, enabled).apply()
                                    },
                                    onLowBatteryThresholdPercent = { value ->
                                        val normalized = value.coerceIn(
                                            PowerPolicy.MIN_LOW_BATTERY_THRESHOLD_PERCENT,
                                            PowerPolicy.MAX_LOW_BATTERY_THRESHOLD_PERCENT
                                        )
                                        lowBatteryThresholdPercent = normalized
                                        prefs.edit().putInt(
                                            ClearGpsPreferences.KEY_LOW_BATTERY_THRESHOLD_PERCENT,
                                            normalized
                                        ).apply()
                                    },
                                    onWifi = { useWifi = it; saveUseFlags() },
                                    onCells = { useCells = it; saveUseFlags() },
                                    onBle = { useBle = it; saveUseFlags() },
                                    onWifiSsidBlacklist = { value ->
                                        val bounded = value.take(RadioSsidFilter.MAX_CONFIG_LENGTH)
                                        wifiSsidBlacklist = bounded
                                        prefs.edit().putString(ClearGpsPreferences.KEY_WIFI_SSID_BLACKLIST, bounded).apply()
                                    },
                                    onShowPoints = { showRadioPointsOnMap = it },
                                    onManualFallback = {
                                        manualFallbackEnabled = it
                                        prefs.edit().putBoolean(ClearGpsPreferences.KEY_MANUAL_FALLBACK_ENABLED, it).apply()
                                    },
                                    onManualAnchor = { mapTapMode = MapTapMode.PLACE_ANCHOR },
                                    onClearData = { showDeleteAllDialog = true },
                                    onOpenLocationSettings = {
                                        try { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) } catch (_: Exception) { }
                                    },
                                    onRequestBatteryOptimizationExemption = { openBatteryOptimizationExemption(context) },
                                    onExportSettingsZoneBackup = {
                                        exportSettingsZoneBackupLauncher.launch("ClearGPS-settings-zones.cgsettings")
                                    },
                                    onImportSettingsZoneBackup = {
                                        importSettingsZoneBackupLauncher.launch(arrayOf("application/octet-stream", "text/plain", "*/*"))
                                    }
                                )
                            }
                        }

                    }
                }
                }
            }

            ClearGpsExpressiveNavigationBar(
                selectedIndex = AppTab.values().indexOf(selectedTab),
                onTabSelected = { index ->
                    AppTab.values().getOrNull(index)?.let { navigateToTab(it) }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
            if (selectedTab == AppTab.MAP) {
            Surface(
                Modifier.align(Alignment.BottomEnd).padding(end = 16.dp,
                    bottom = panelBottomOffset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp),
                shape = CircleShape, color = colors.primaryContainer, shadowElevation = 6.dp
            ) {
                IconButton(onClick = { centerMapOnCurrentPosition() }, modifier = Modifier.size(50.dp)) {
                    Icon(Icons.Outlined.MyLocation, "Центрировать карту", tint = colors.onPrimaryContainer)
                }
            }
            if (mapSourceMode == MapSourceMode.OFFLINE) {
                Surface(Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = panelBottomOffset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp),
                    shape = RoundedCornerShape(10.dp), color = colors.surfaceContainerHigh.copy(alpha = 0.94f)) {
                    Text("Офлайн-холст · тайлы не запрашиваются", Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
                }
            } else {
                MapAttribution(
                    modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = panelBottomOffset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp),
                    dark = mapIsDark,
                    sourceMode = mapSourceMode,
                    onClick = {
                        val attributionUrl = if (mapSourceMode == MapSourceMode.SATELLITE ||
                            mapSourceMode == MapSourceMode.HYBRID
                        ) {
                            "https://www.esri.com/en-us/legal/terms/full-master-agreement"
                        } else "https://www.openstreetmap.org/copyright"
                        try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(attributionUrl))) } catch (_: Exception) { }
                    }
                )
            }
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp)
                    .padding(
                        bottom = panelBottomOffset +
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                            88.dp
                    )
            )
            if (selectedTab == AppTab.MAP && pendingManualRadioSignal != null) {
                val pendingSignal = pendingManualRadioSignal!!
                Box(Modifier.fillMaxSize().zIndex(10f), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.GpsFixed,
                        contentDescription = if (manualRadioPlacementIsGroundTruth) "Прицел места передатчика" else "Прицел места наблюдения",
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
                        Text(if (manualRadioPlacementIsGroundTruth) "Физическое место передатчика" else "Место наблюдения сигнала", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (pendingSignal.type == "wifi" && pendingSignal.ssid.isNotBlank()) pendingSignal.ssid else pendingSignal.identifier,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(if (manualRadioPlacementIsGroundTruth) "Перемести карту так, чтобы прицел указывал на физическое место передатчика." else "Перемести карту так, чтобы прицел указал место, где телефон принял сигнал этой сети.", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = manualRadioAccuracyText,
                            onValueChange = { manualRadioAccuracyText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(8) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("Погрешность, метры") }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { pendingManualRadioSignal = null }, modifier = Modifier.weight(1f)) {
                                Text("Отмена")
                            }
                            FilledTonalButton(
                                onClick = {
                                    val accuracy = manualRadioAccuracyText.replace(',', '.').toDoubleOrNull()
                                    val coordinate = mapController.cameraTargetCoordinate()
                                    if (accuracy == null || !accuracy.isFinite() || accuracy !in 1.0..100_000.0) {
                                        Toast.makeText(context, "Укажи погрешность от 1 до 100000 метров.", Toast.LENGTH_LONG).show()
                                    } else if (coordinate == null) {
                                        Toast.makeText(context, "Карта ещё не готова. Подожди загрузки и попробуй снова.", Toast.LENGTH_LONG).show()
                                    } else {
                                        scope.launch {
                                            val savedPointId = withContext(Dispatchers.IO) {
                                                if (manualRadioPlacementIsGroundTruth) {
                                                    database.saveManualRadioGroundTruth(
                                                        pendingSignal, coordinate.latitude, coordinate.longitude, accuracy
                                                    )?.pointId
                                                } else {
                                                    database.saveManualRadioObservation(
                                                        pendingSignal, coordinate.latitude, coordinate.longitude, accuracy
                                                    )
                                                }
                                            }
                                            if (savedPointId != null) {
                                                pendingManualRadioSignal = null
                                                refreshLocalUi()
                                                openRadioPointDetails(savedPointId)
                                                val message = if (manualRadioPlacementIsGroundTruth) {
                                                    "Физическое место передатчика сохранено."
                                                } else {
                                                    "Наблюдение сохранено в локальной базе."
                                                }
                                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    if (manualRadioPlacementIsGroundTruth) "Не удалось сохранить место передатчика."
                                                    else "Не удалось сохранить наблюдение в локальную базу.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Сохранить") }
                        }
                    }
                }
            }
            if (selectedTab == AppTab.MAP && selectedMapPoint != null) {
                RadioPointDetailsSheet(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    maxSheetHeight = detailsSheetMaxHeight,
                    onSheetTopInWindowChanged = { detailsSheetTopInWindowPx = it },
                    point = selectedMapPoint!!,
                    observations = selectedPointObservations,
                    center = selectedPointCenter,
                    groundTruth = selectedPointGroundTruth,
                    selectedObservationId = selectedObservationId,
                    wifiNetworkGroup = selectedWifiNetworkGroup,
                    wifiNetworkCandidates = selectedWifiNetworkCandidates,
                    onDismiss = { closeRadioPointDetails() },
                    onSetTransmitterLocation = {
                        selectedMapPoint?.let { point ->
                            beginManualRadioPlacement(
                                RadioSignal(
                                    type = point.type,
                                    identifier = point.identifier,
                                    rssi = point.rssi,
                                    frequency = point.frequency,
                                    ssid = point.ssid
                                ),
                                groundTruth = true
                            )
                        }
                    },
                    onConfirmWifiCandidate = { candidateId ->
                        val current = selectedMapPoint
                        if (current != null) scope.launch {
                            val grouped = withContext(Dispatchers.IO) {
                                database.groupWifiPoints(listOf(current.id, candidateId))
                            }
                            if (grouped != null) {
                                Toast.makeText(context, "Точки объединены в одну Wi-Fi сеть вручную", Toast.LENGTH_SHORT).show()
                                openRadioPointDetails(current.id)
                            } else {
                                Toast.makeText(context, "Не удалось объединить выбранные Wi-Fi точки", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    onRemoveWifiNetworkGroup = {
                        val current = selectedMapPoint
                        if (current != null) scope.launch {
                            val removed = withContext(Dispatchers.IO) {
                                database.removeWifiPointFromNetworkGroup(current.id)
                            }
                            if (removed) {
                                Toast.makeText(context, "Точка отделена от Wi-Fi сети", Toast.LENGTH_SHORT).show()
                                openRadioPointDetails(current.id)
                            }
                        }
                    },
                    onOpenWifiNetworkMember = { memberId -> openRadioPointDetails(memberId) },
                    onObservationLongClick = { observation -> pendingObservationDeletion = observation },
                    onObservationSelected = { observationId ->
                        selectedObservationId = observationId
                        selectedPointObservations.firstOrNull { it.id == observationId }?.let { observation ->
                            val latitude = observation.latitude
                            val longitude = observation.longitude
                            if (latitude != null && longitude != null) {
                                mapController.focus(MapCoordinate(latitude, longitude), 17.0)
                            }
                        }
                    },
                    onEdit = {
                        pointToEdit = selectedMapPoint
                        closeRadioPointDetails()
                    }
                )
            }
    }
    }

    ClearGpsTheme(dark = systemDark) {
        if (selectedMapPlacePoints.isNotEmpty()) {
            RadioPointPlaceSheet(
                points = selectedMapPlacePoints,
                onDismiss = { selectedMapPlacePoints = emptyList() },
                onSelect = { point ->
                    selectedMapPlacePoints = emptyList()
                    openRadioPointDetails(point.id)
                }
            )
        }
    if (selectedMapLocation != null) {
        val selected = selectedMapLocation!!
        AlertDialog(
            onDismissRequest = { selectedMapLocation = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Сведения о местоположении") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Координаты: " + String.format(Locale.US, "%.6f, %.6f", selected.first.latitude, selected.first.longitude))
                    Text("Точность: " + (selected.second?.let { "±" + it.toInt() + " м" } ?: "неизвестна"))
                    Text("Источник: " + primarySource)
                    Text("Режим: " + positionMode.key)
                    Text(
                        "Это сведения о текущем маркере положения. Для эталонной координаты передатчика открой карточку самой Wi‑Fi точки или вышки и выбери «Указать физическое место».",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = { TextButton(onClick = { selectedMapLocation = null }) { Text("Закрыть") } }

        )
    }

    if (pendingObservationDeletion != null) {
        val observationToDelete = pendingObservationDeletion!!
        val pointIdToDelete = selectedMapPoint?.id
        AlertDialog(
            onDismissRequest = { pendingObservationDeletion = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Удалить наблюдение?") },
            text = { Text("Вы уверены, что хотите удалить это наблюдение?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingObservationDeletion = null
                    if (pointIdToDelete != null) scope.launch {
                        val deleted = withContext(Dispatchers.IO) {
                            database.deleteRadioObservation(pointIdToDelete, observationToDelete.id)
                        }
                        if (deleted) {
                            refreshLocalUi()
                            openRadioPointDetails(pointIdToDelete)
                            Toast.makeText(context, "Наблюдение удалено.", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Наблюдение уже отсутствует или не принадлежит этой точке.", Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text("Да") }
            },
            dismissButton = {
                TextButton(onClick = { pendingObservationDeletion = null }) { Text("Нет") }
            }
        )
    }

    if (selectedTransmitterGroundTruth != null) {
        val truth = selectedTransmitterGroundTruth!!
        val center = selectedPointCenter
        val siteEstimate = selectedCellSite?.takeIf { truth.radioType == "cell-site" }
        val centerLatitude = siteEstimate?.latitude ?: center?.latitude
        val centerLongitude = siteEstimate?.longitude ?: center?.longitude
        val centerAccuracy = siteEstimate?.uncertaintyMeters ?: center?.accuracyMeters
        val centerSamples = center?.sampleCount
        val distanceMeters = if (centerLatitude != null && centerLongitude != null) {
            val result = FloatArray(1)
            android.location.Location.distanceBetween(truth.latitude, truth.longitude, centerLatitude, centerLongitude, result)
            result[0].toDouble()
        } else null
        AlertDialog(
            onDismissRequest = { selectedTransmitterGroundTruth = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Эталонное место передатчика") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("Тип: " + when (truth.radioType) { "wifi" -> "Wi‑Fi"; "cell-site" -> "Сотовая площадка"; else -> "Сотовая вышка" })
                    Text("Идентификатор: " + truth.identifier)
                    Text("Эталон: " + String.format(Locale.US, "%.6f, %.6f", truth.latitude, truth.longitude))
                    if (centerLatitude != null && centerLongitude != null) {
                        Text("Расчётная координата: " + String.format(Locale.US, "%.6f, %.6f", centerLatitude, centerLongitude))
                        Text("Расхождение: " + (distanceMeters?.let { value -> "${value.toInt()} м" } ?: "—"))
                        Text("Оценочная погрешность: ±${centerAccuracy?.toInt() ?: 0} м" + (centerSamples?.let { " · $it наблюдений" } ?: ""))
                    } else {
                        Text("Расчётный центр пока отсутствует — недостаточно наблюдений с координатами.")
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
                            put("latitude", truth.latitude); put("longitude", truth.longitude)
                        })
                        if (centerLatitude != null && centerLongitude != null) put("calculated_center", org.json.JSONObject().apply {
                            put("latitude", centerLatitude); put("longitude", centerLongitude)
                            put("accuracy_meters", centerAccuracy)
                            if (centerSamples != null) put("sample_count", centerSamples)
                            put("distance_to_ground_truth_meters", distanceMeters)
                        })
                        put("created_at", truth.createdAt)
                        if (siteEstimate == null && selectedPointObservations.isNotEmpty()) put("observations", org.json.JSONArray().apply {
                            selectedPointObservations.take(200).forEach { observation ->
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
                        if (siteEstimate != null) put("cell_members", org.json.JSONArray().apply {
                            siteEstimate.members.forEach { member ->
                                put(org.json.JSONObject().apply {
                                    put("rat", member.technology.token)
                                    put("mcc", member.mcc); put("mnc", member.mnc)
                                    put("area_code", member.areaCode); put("cell_id", member.cellId)
                                })
                            }
                        })
                    }.toString(2)
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Clear GPS transmitter ground truth", payload))
                        Toast.makeText(context, "Диагностика эталонной точки скопирована.", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(context, "Буфер обмена недоступен.", Toast.LENGTH_SHORT).show()
                }) { Text("Скопировать диагностику") }
            },
            dismissButton = { TextButton(onClick = { selectedTransmitterGroundTruth = null }) { Text("Закрыть") } }
        )
    }

    if (pointToEdit != null) {
        PointEditDialog(pointToEdit!!, onDismiss = { pointToEdit = null }, onSave = { label, ssid, notes, lat, lon, accuracy ->
            val saved = database.updatePoint(pointToEdit!!.id, label, ssid, notes, lat, lon, accuracy)
            pointToEdit = null; refreshLocalUi()
            Toast.makeText(context, if (saved) "Точка сохранена локально" else "Проверь координаты", Toast.LENGTH_SHORT).show()
        })
    }

    if (showZoneNameDialog) {
        AlertDialog(
            onDismissRequest = { showZoneNameDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Сохранить зону спуфинга") },
            text = { OutlinedTextField(value = zoneName, onValueChange = { zoneName = it.take(80) }, label = { Text("Название зоны") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (draftZone.size >= 3) {
                        zones = zones + SavedRiskZone(name = zoneName.trim().ifBlank { "Зона спуфинга" }, points = draftZone.toList())
                        ZoneStore.saveAll(context, zones); draftZone = emptyList(); mapTapMode = MapTapMode.NONE
                        mapController.updateZones(zones, draftZone); showZoneNameDialog = false
                        Toast.makeText(context, "Зона сохранена на устройстве", Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showZoneNameDialog = false }) { Text("Отмена") } }
        )
    }

    if (zoneToEdit != null) {
        SpoofZoneEditorDialog(
            zone = zoneToEdit!!,
            onDismiss = { zoneToEdit = null },
            onSave = { edited ->
                zones = zones.map { if (it.id == edited.id) edited else it }
                ZoneStore.saveAll(context, zones)
                zones = ZoneStore.loadAll(context)
                mapController.updateZones(zones, draftZone)
                zoneToEdit = null
                Toast.makeText(context, "Зона обновлена локально", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showSourceExportWarning) {
        AlertDialog(
            onDismissRequest = {
                showSourceExportWarning = false
                pendingSourceExportId = null
                pendingSourceExportDay = null
                pendingSourceExportType = null
                pendingSourceExportFileName = null
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Экспорт содержит личные радиоданные") },
            text = {
                Text(
                    "WiGLE CSV включает реальные идентификаторы радиосетей (в том числе BSSID/MAC), " +
                        "SSID, доступные координаты и время наблюдений. Перед сохранением проверь место назначения. " +
                        "Clear GPS не отправляет файл автоматически, но выбранное хранилище может синхронизировать его."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val fileName = pendingSourceExportFileName
                    showSourceExportWarning = false
                    if (pendingSourceExportId != null && fileName != null) {
                        exportSourceCsvLauncher.launch(fileName)
                    } else {
                        pendingSourceExportId = null
                        pendingSourceExportDay = null
                        pendingSourceExportType = null
                        pendingSourceExportFileName = null
                    }
                }) { Text("Продолжить") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSourceExportWarning = false
                    pendingSourceExportId = null
                    pendingSourceExportDay = null
                    pendingSourceExportType = null
                    pendingSourceExportFileName = null
                }) { Text("Отмена") }
            }
        )
    }

    if (showExportOptions) {
        RadioDatabaseExportDialog(
            onDismiss = { showExportOptions = false },
            onExportWigleCsv = {
                showExportOptions = false
                exportCsvLauncher.launch("ClearGPS-WiGLE.csv")
            },
            onExportWigleSqlite = {
                showExportOptions = false
                exportWigleSqliteLauncher.launch("ClearGPS-WiGLE.sqlite")
            },
            onExportNeoStumbler = {
                showExportOptions = false
                exportNeoStumbler()
            },
            onExportBackup = {
                showExportOptions = false
                exportSqliteLauncher.launch("ClearGPS-backup.sqlite")
            }
        )
    }

    if (pendingCrashReport != null) {
        AlertDialog(
            onDismissRequest = { pendingCrashReport = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Clear GPS завершилось с ошибкой") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "При предыдущем запуске приложение аварийно завершилось. Ниже сохранён фрагмент стека ошибки. Он хранится только на этом устройстве.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        pendingCrashReport.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Перед публикацией проверь скопированный текст. Сообщение исключения не записывается; узнаваемые радиоидентификаторы и точные координаты маскируются.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val report = pendingCrashReport.orEmpty()
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard == null) {
                        Toast.makeText(context, "Буфер обмена недоступен.", Toast.LENGTH_SHORT).show()
                    } else {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Clear GPS crash report", report))
                        DiagnosticLogStore.clearPendingCrashReport(context)
                        pendingCrashReport = null
                        Toast.makeText(context, "Отчёт о сбое скопирован.", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Outlined.ContentCopy, null)
                    Spacer(Modifier.width(5.dp))
                    Text("Скопировать отчёт")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        val issueUri = Uri.parse("https://github.com/MAKAKAIglitch/clear-gps/issues/new")
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, issueUri)) }
                            .onFailure {
                                Toast.makeText(context, "Не удалось открыть GitHub Issues.", Toast.LENGTH_LONG).show()
                            }
                    }) { Text("GitHub Issues") }
                    TextButton(onClick = { pendingCrashReport = null }) { Text("Позже") }
                }
            }
        )
    }

    if (showDiagnosticLogs) {
        AlertDialog(
            onDismissRequest = { showDiagnosticLogs = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Журнал диагностики Clear GPS") },
            text = {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState())
                ) {
                    Text(
                        diagnosticLogText.ifBlank { "Журнал пуст." },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val latestLog = DiagnosticLogStore.read(context)
                    diagnosticLogText = latestLog
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard == null) {
                        Toast.makeText(context, "Буфер обмена недоступен.", Toast.LENGTH_SHORT).show()
                    } else {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Clear GPS diagnostic log", latestLog))
                        Toast.makeText(context, "Весь актуальный журнал скопирован.", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Outlined.ContentCopy, null)
                    Spacer(Modifier.width(5.dp))
                    Text("Скопировать всё")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiagnosticLogs = false }) { Text("Закрыть") }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            title = { Text("Удалить локальную базу?") },
            text = { Text("Будут удалены все сохранённые радио-точки и история сканирований. Зоны риска и ручной ориентир останутся.") },
            confirmButton = {
                TextButton(onClick = {
                    database.clearAll(); currentRadioEstimate = null
                    prefs.edit().remove(ClearGpsPreferences.KEY_LAST_LAT).remove(ClearGpsPreferences.KEY_LAST_LON)
                        .remove(ClearGpsPreferences.KEY_LAST_ACCURACY).remove(ClearGpsPreferences.KEY_LAST_ESTIMATE_AT)
                        .remove(ClearGpsPreferences.KEY_LAST_FINGERPRINT).remove(ClearGpsPreferences.KEY_LAST_MATCHED_COUNT)
                        .remove(ClearGpsPreferences.KEY_LAST_WIFI_COUNT).remove(ClearGpsPreferences.KEY_LAST_CELL_COUNT)
                        .remove(ClearGpsPreferences.KEY_LAST_BLE_COUNT).remove(ClearGpsPreferences.KEY_LAST_SCAN_AT)
                        .remove(ClearGpsPreferences.KEY_LAST_SCAN_MESSAGE)
                        .remove(ClearGpsPreferences.KEY_LAST_SCAN_HAS_ESTIMATE)
                        .remove(ClearGpsPreferences.KEY_LAST_RECORDED_COUNT).apply()
                    refreshLocalUi(); scanMessage = "Локальная база и история удалены. Данные никуда не отправлялись."
                    showDeleteAllDialog = false
                }) { Text("Удалить всё") }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllDialog = false }) { Text("Отмена") } }
        )
    }

    if (showRadioOnlyInfo) {
        AlertDialog(
            onDismissRequest = { showRadioOnlyInfo = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            icon = { Icon(Icons.Outlined.Info, null) },
            title = { Text("Режим «Только радио»") },
            text = {
                Text("Clear GPS не будет запрашивать GPS-провайдер и будет определять положение только по совпадениям с точками из локальной базы. Сначала собери базу в местах с известными координатами или импортируй WiGLE CSV. Без совпадений координат не будет. Обычное приложение Android не может физически выключить GPS-модуль для всей системы; для этого используй системные настройки. Android также может ограничивать Wi‑Fi/Bluetooth-сканирование, когда глобальная геолокация выключена.")
            },
            confirmButton = { TextButton(onClick = { showRadioOnlyInfo = false }) { Text("Понятно") } }
        )
        }
        if (showCellSiteDetails && selectedCellSite != null) {
            val site = selectedCellSite!!
            val siteSectors = cellSiteSectorRecords.filter { it.siteId == site.id }
            AlertDialog(
                onDismissRequest = { showCellSiteDetails = false },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                title = { Text("Физическая сотовая площадка") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("ID записи: ${site.id}", style = MaterialTheme.typography.labelSmall)
                        Text(
                            "Состав: ${site.members.size} сот",
                            fontWeight = FontWeight.SemiBold
                        )
                        site.members.take(12).forEach { member ->
                            Text(
                                "${member.technology.token.uppercase()} · MCC ${member.mcc} / MNC ${member.mnc} · area ${member.areaCode} · ID ${member.cellId}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (site.members.size > 12) {
                            Text("И ещё ${site.members.size - 12} сот.", style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            if (site.lockedByUser) {
                                "Ручная координата · заданная погрешность ±${site.uncertaintyMeters.toInt()} м"
                            } else {
                                "Оценочный балл координаты: ${(site.confidenceScore * 100.0).toInt()}% · погрешность ±${site.uncertaintyMeters.toInt()} м"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            if (site.lockedByUser) {
                                "Координата закреплена вручную и защищена от автоматического перемещения."
                            } else {
                                "Автоматическая оценка. Балл — внутренний показатель качества, не статистическая вероятность; реальная точность на размеченных сетях ещё не подтверждена."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text("Оценка секторов", fontWeight = FontWeight.SemiBold)
                        if (siteSectors.isEmpty()) {
                            Text(
                                "Подходящего направления пока нет. Нужны минимум 18 пространственно разнесённых локальных измерений с известным каналом и профилем приёмника.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            siteSectors.forEach { sector ->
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
                        }
                        Text(
                            "Сектор строится по историческому уровню сигнала, а не измеряет физический азимут антенны. Длина сектора на карте условная (500 м), не радиус покрытия. Балл модели не является вероятностью.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                pendingTransmitterCellSiteId = site.id
                                pendingTransmitterPointId = null
                                showCellSiteDetails = false
                                mapTapMode = MapTapMode.PLACE_TRANSMITTER
                                Toast.makeText(context, "Коснись карты в физическом месте этой сотовой площадки.", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Указать эталонное физическое место")
                        }
                        OutlinedTextField(
                            value = cellSiteLatitudeText,
                            onValueChange = { cellSiteLatitudeText = it },
                            label = { Text("Широта") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cellSiteLongitudeText,
                            onValueChange = { cellSiteLongitudeText = it },
                            label = { Text("Долгота") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = cellSiteUncertaintyText,
                            onValueChange = { cellSiteUncertaintyText = it },
                            label = { Text("Погрешность, м") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Ручная фиксация не делает неточную координату точной. Укажи погрешность по реальному способу измерения.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val latitude = cellSiteLatitudeText.trim().toDoubleOrNull()
                        val longitude = cellSiteLongitudeText.trim().toDoubleOrNull()
                        val uncertainty = cellSiteUncertaintyText.trim().toDoubleOrNull()
                        if (latitude == null || longitude == null || uncertainty == null ||
                            !latitude.isFinite() || latitude !in -90.0..90.0 ||
                            !longitude.isFinite() || longitude !in -180.0..180.0 ||
                            !uncertainty.isFinite() || uncertainty !in 1.0..100_000.0
                        ) {
                            Toast.makeText(context, "Проверь широту, долготу и погрешность.", Toast.LENGTH_SHORT).show()
                            return@TextButton
                        }
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                radioRepository.lockCellSiteCoordinate(site.id, latitude, longitude, uncertainty)
                            }
                            if (saved) {
                                refreshLocalUiInCurrentCoroutine()
                                showCellSiteDetails = false
                                Toast.makeText(context, "Координата площадки закреплена вручную.", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Площадка уже изменилась. Обнови список и повтори.", Toast.LENGTH_LONG).show()
                            }
                        }
                    }) {
                        Text(if (site.lockedByUser) "Сохранить правку" else "Закрепить координату")
                    }
                },
                dismissButton = {
                    Row {
                        if (site.lockedByUser) {
                            TextButton(onClick = {
                                scope.launch {
                                    val unlocked = withContext(Dispatchers.IO) {
                                        radioRepository.unlockCellSiteCoordinate(site.id)
                                    }
                                    if (unlocked) {
                                        refreshLocalUiInCurrentCoroutine()
                                        showCellSiteDetails = false
                                        Toast.makeText(context, "Автоматическое обновление координаты снова разрешено.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) { Text("Снять фиксацию") }
                        }
                        TextButton(onClick = { showCellSiteDetails = false }) { Text("Закрыть") }
                    }
                }
            )
        }
        if (showMapStyle && selectedTab == AppTab.MAP) {
            MapStyleBottomSheet(
                mapSource = mapSourceMode,
                onMapSource = { next ->
                    mapSourceMode = next
                    prefs.edit().putString(ClearGpsPreferences.KEY_MAP_SOURCE, next.key).apply()
                },
                mapIsDark = mapIsDark,
                onMapTheme = { dark ->
                    mapThemeMode = if (dark) MapThemeMode.DARK else MapThemeMode.LIGHT
                    prefs.edit().putString(ClearGpsPreferences.KEY_MAP_STYLE, mapThemeMode.key).apply()
                },
                esriApiKeyConfigured = esriApiKeyConfigured,
                onOpenEsriSettings = {
                    showMapStyle = false
                    navigateToTab(AppTab.SETTINGS)
                },
                onDismiss = { showMapStyle = false }
            )
        }
        if (showMapLayers && selectedTab == AppTab.MAP) {
            MapLayersBottomSheet(
                visibility = mapLayerVisibility,
                onVisibilityChange = { next ->
                    mapLayerVisibility = next
                    MapLayerPreferences.save(prefs, next)
                },
                beaconDbAvailable = beaconDbLookupResult?.coordinate != null,
                openCellIdCount = openCellIdRecords.count {
                    OpenCellIdLookupPolicy.shouldUseForPosition(it, System.currentTimeMillis())
                },
                mapPointLimit = mapPointLimit,
                loadedMapPointCount = mapPoints.size,
                availableMapPointCount = geolocatedMapPointCount,
                mapPointsLoading = mapPointsLoading,
                onMapPointLimit = ::changeMapPointLimit,
                cellSiteCount = cellSiteRecords.size,
                cellSectorCount = cellSiteSectorRecords.size,
                onFocusCellSites = {
                    val nextVisibility = mapLayerVisibility.copy(showCellSites = true)
                    mapLayerVisibility = nextVisibility
                    MapLayerPreferences.save(prefs, nextVisibility)
                    mapController.setLayerVisibility(nextVisibility)
                    mapController.focusCellSites()
                },
                cellSiteCalculationBusy = cellSiteCalculationBusy,
                onRecalculateCellSites = {
                    if (!cellSiteCalculationBusy) scope.launch {
                        cellSiteCalculationBusy = true
                        try {
                            val calculationStartedAt = SystemClock.elapsedRealtime()
                            val result = withContext(Dispatchers.IO) {
                                radioRepository.calculateAndSaveCachedOpenCellIdCellSites(
                                    onStageTiming = { stage, elapsedMillis ->
                                        DiagnosticLogStore.log(
                                            context, "CELL_SITE",
                                            "Manual calculation stage=$stage elapsed=${elapsedMillis}ms."
                                        )
                                    }
                                )
                            }
                            DiagnosticLogStore.log(
                                context, "CELL_SITE",
                                "Manual recalculation: ${result.estimatesByIdentity.size} estimates, " +
                                    "${result.groups.size} sites, " +
                                    "elapsed=${SystemClock.elapsedRealtime() - calculationStartedAt}ms."
                            )
                            refreshLocalUiInCurrentCoroutine()
                            Toast.makeText(
                                context,
                                if (result.groups.isEmpty()) {
                                    "Недостаточно локальных измерений LTE Timing Advance или подтверждённых OSM-свидетельств для расчёта площадок."
                                } else {
                                    "Рассчитано физических площадок: ${result.groups.size}. Погрешность показана отдельно."
                                },
                                Toast.LENGTH_LONG
                            ).show()
                        } catch (error: Exception) {
                            Toast.makeText(
                                context,
                                "Не удалось рассчитать площадки: ${error.message ?: error.javaClass.simpleName}",
                                Toast.LENGTH_LONG
                            ).show()
                        } finally {
                            cellSiteCalculationBusy = false
                        }
                    }
                },
                onDismiss = { showMapLayers = false }
            )
        }
        if (selectedRadioCategory != null) {
            RadioDetectionsBottomSheet(
                category = selectedRadioCategory!!,
                signals = observedRadioSignals.filter { it.type == selectedRadioCategory },
                onDismiss = { selectedRadioCategory = null },
                onSignalSelected = { signal -> handleRadioSignalSelected(signal) }
            )
        }
    }
}

@Composable
private fun gpsFixStatusLabel(status: String): String = when {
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
private fun gpsFixStatusHint(status: String): String? = when {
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
private fun MapLayerToggleRow(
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
private fun MapStyleBottomSheet(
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
private fun MapLayersBottomSheet(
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
private fun MapHomeScreen(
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
private fun DatabaseScreen(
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
private fun RadioSourceRow(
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
private fun RadioSourceSegmentRow(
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
private fun FusionSourceToggleRow(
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
private fun OpenCellIdDatabaseContent(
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
private fun BeaconDbDatabaseContent(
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
private fun RadioPointRow(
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
private fun PointEditDialog(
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
private fun RadioPointPlaceSheet(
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
private fun wifiFrequencyBandLabel(frequencyMHz: Int): String? = when (frequencyMHz) {
    in 2_400..2_500 -> stringResource(R.string.wifi_band_2_4)
    in 4_900..5_900 -> stringResource(R.string.wifi_band_5)
    in 5_925..7_125 -> stringResource(R.string.wifi_band_6)
    else -> null
}

@Composable
private fun RadioPointDetailsSheet(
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
private fun RadioPointObservationRow(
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
private fun SpoofZoneEditorDialog(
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
private fun ZonesScreen(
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
private fun SettingsScreen(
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
private fun SettingsSectionToggle(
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
private fun SettingSwitch(title: String, description: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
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
private fun HeaderCard(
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
private fun ModeBanner(text: String, onCancel: () -> Unit) {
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
private fun StatusPill(text: String, color: Color, foreground: Color) {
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
private fun PositionSourceOption(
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
private fun SourceChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, active: Boolean, onClick: () -> Unit) {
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
private fun EmptyState(title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = colors.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun MapAttribution(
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

private fun effectiveScanIntervalSeconds(
    configuredSeconds: Int, speedKmh: Float?, adaptive: Boolean, profile: BatteryProfile
): Int = BatteryProfilePolicy.intervalSeconds(configuredSeconds, speedKmh, adaptive, profile)

private fun currentReference(location: Location?, anchor: ManualAnchor?): RadioReference? {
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
private fun hasFineLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun hasAnyLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
@Suppress("DEPRECATION")
private fun isMockLocation(location: Location): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) location.isMock else location.isFromMockProvider
private fun dateTime(time: Long): String = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(time))
private const val RECORD_INTERVAL_MS = 15_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioDetectionsBottomSheet(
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
private fun rememberNeoStumblerExportAction(database: LocalRadioDatabase): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Не удалось открыть файл для записи.")
                    output.use { database.exportNeoStumblerZip(it) }
                }
                Toast.makeText(context, context.getString(R.string.export_neostumbler_success), Toast.LENGTH_LONG).show()
            } catch (error: Exception) {
                Toast.makeText(context, "NeoStumbler ZIP export failed: " + (error.message ?: error.javaClass.simpleName), Toast.LENGTH_LONG).show()
            }
        }
    }
    return { launcher.launch("ClearGPS-NeoStumbler.zip") }
}

@Composable
private fun RadioDatabaseExportDialog(
    onDismiss: () -> Unit,
    onExportWigleCsv: () -> Unit,
    onExportWigleSqlite: () -> Unit,
    onExportNeoStumbler: () -> Unit,
    onExportBackup: () -> Unit
) {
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
                TextButton(onClick = onExportNeoStumbler, modifier = Modifier.fillMaxWidth()) {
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

