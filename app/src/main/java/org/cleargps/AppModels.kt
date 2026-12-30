package org.cleargps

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

internal enum class MapThemeMode(val key: String, val title: String) {
    SYSTEM("system", "Система"), LIGHT("light", "Светлая"), DARK("dark", "Тёмная")
}
internal enum class MapSourceMode(val key: String, val title: String) {
    ONLINE("online", "Схема (OpenFreeMap)"),
    SATELLITE("satellite", "Спутник (Esri)"),
    HYBRID("hybrid", "Гибрид (Esri)"),
    OFFLINE("offline", "Офлайн-холст")
}
