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

internal enum class AppTab { HOME, MAP, POINTS, ZONES, CAR, SETTINGS }
internal enum class CarSubTab { ANDROID_AUTO, OBD2 }
internal enum class PointsView { POINTS, HISTORY, SOURCES, REFINEMENT }
internal const val RADIO_POINT_LIST_LIMIT = 5_000
internal const val KEY_DATABASE_POINT_SORT_FIELD = "database_point_sort_field"
internal const val KEY_DATABASE_POINT_SORT_DESCENDING = "database_point_sort_descending"
internal const val KEY_DATABASE_POINT_MIN_SIGHTINGS = "database_point_min_sightings"
internal const val KEY_CELL_INTELLIGENCE_MEMORY_MODE = "cell_intelligence_memory_mode"
internal enum class DatabaseDataSource(val key: String, val title: String) {
    LOCAL("local", "Локальная"),
    PASSIVE("passive", "Пассивная запись"),
    BEACONDB("beacondb", "BeaconDB · оценка")
}
internal enum class RadioPointTypeFilter(val title: String, val type: String?) {
    ALL("Все", null),
    WIFI("Wi‑Fi", "wifi"),
    CELL("Вышки", "cell"),
    BLE("Bluetooth", "ble")
}
internal enum class LookupPhase { IDLE, SCANNING, UPDATED, STALE, NO_MATCH, ERROR }
internal enum class PositionMode(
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

internal fun positionModeTitleRes(mode: PositionMode): Int = when (mode) {
    PositionMode.AUTO -> R.string.position_mode_auto
    PositionMode.GPS_ONLY -> R.string.position_mode_gps
    PositionMode.RADIO_ONLY -> R.string.position_mode_radio
    PositionMode.ANDROID_AUTO_ONLY -> R.string.position_mode_auto_android
    PositionMode.ANDROID_AUTO_RADIO -> R.string.position_mode_android_radio
    PositionMode.ANDROID_AUTO_GPS -> R.string.position_mode_android_gps
    PositionMode.AUTO_ALL -> R.string.position_mode_all
}

internal fun loadPositionMode(prefs: android.content.SharedPreferences): PositionMode {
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
internal enum class MapThemeMode(val key: String, val title: String) {
    SYSTEM("system", "Система"), LIGHT("light", "Светлая"), DARK("dark", "Тёмная")
}
internal enum class MapSourceMode(val key: String, val title: String) {
    ONLINE("online", "Схема (OpenFreeMap)"),
    SATELLITE("satellite", "Спутник (Esri)"),
    HYBRID("hybrid", "Гибрид (Esri)"),
    OFFLINE("offline", "Офлайн-холст")
}

internal fun readPublishedMockCoordinate(prefs: android.content.SharedPreferences): MapCoordinate? {
    if (!prefs.getBoolean(LocationMonitorService.KEY_HAS_OUTPUT, false) ||
        !prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)) return null
    val latitude = prefs.all[LocationMonitorService.KEY_LAT]?.toString()?.toDoubleOrNull() ?: return null
    val longitude = prefs.all[LocationMonitorService.KEY_LON]?.toString()?.toDoubleOrNull() ?: return null
    if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
        !longitude.isFinite() || longitude !in -180.0..180.0) return null
    return MapCoordinate(latitude, longitude)
}

internal fun readPublishedMockAccuracy(prefs: android.content.SharedPreferences): Double? {
    if (!prefs.getBoolean(LocationMonitorService.KEY_HAS_OUTPUT, false) ||
        !prefs.getBoolean(LocationMonitorService.KEY_MOCK_OUTPUT_ACTIVE, false)) return null
    return prefs.all[LocationMonitorService.KEY_ACCURACY]?.toString()?.toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0.0 && it <= 100_000.0 }
}

internal fun openBatteryOptimizationExemption(context: Context) {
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
            database = database,
            onDismiss = { showExportOptions = false },
            onExportWigleCsv = {
                showExportOptions = false
                exportCsvLauncher.launch("ClearGPS-WiGLE.csv")
            },
            onExportWigleSqlite = {
                showExportOptions = false
                exportWigleSqliteLauncher.launch("ClearGPS-WiGLE.sqlite")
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

