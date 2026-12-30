package org.cleargps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast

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
