package org.cleargps

import android.content.Context
import android.os.Build
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small, local-only startup reports for diagnosing regressions between app runs.
 * Deliberately excludes coordinates, radio identifiers, SSIDs, URLs and exception messages.
 */
internal object AlgorithmRunReportStore {
    private const val DIRECTORY = "diagnostics"
    private const val FILE_NAME = "algorithm-runs.log"
    private const val MAX_REPORTS = 40
    private const val MAX_BYTES = 48 * 1024
    private val format = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)

    fun recordLaunch(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(ClearGpsPreferences.PREFS, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val lastScan = prefs.getLong(ClearGpsPreferences.KEY_LAST_SCAN_AT, 0L)
            val ageSeconds = if (lastScan > 0L) ((now - lastScan).coerceAtLeast(0L) / 1_000L).toString() else "unknown"
            val monitoring = prefs.getBoolean(LocationMonitorService.KEY_MONITORING, false)
            val mode = prefs.getString(ClearGpsPreferences.KEY_POSITION_MODE, "auto") ?: "auto"
            val wifi = prefs.getInt(ClearGpsPreferences.KEY_LAST_WIFI_COUNT, 0).coerceAtLeast(0)
            val cells = prefs.getInt(ClearGpsPreferences.KEY_LAST_CELL_COUNT, 0).coerceAtLeast(0)
            val ble = prefs.getInt(ClearGpsPreferences.KEY_LAST_BLE_COUNT, 0).coerceAtLeast(0)
            val version = runCatching {
                if (Build.VERSION.SDK_INT >= 33) {
                    context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0)).versionName
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }
            }.getOrNull().orEmpty().ifBlank { "unknown" }
            val findings = buildList {
                if (!monitoring) add("monitoring_off")
                if (lastScan <= 0L) add("no_previous_scan")
                else if (now - lastScan > 120_000L) add("scan_stale")
                if (wifi + cells + ble == 0) add("no_radio_points_in_last_scan")
            }.ifEmpty { listOf("no_obvious_startup_issue") }.joinToString(",")
            val report = buildString {
                append(format.format(Date(now)))
                append(" | app=").append(version)
                append(" | android_api=").append(Build.VERSION.SDK_INT)
                append(" | monitoring=").append(monitoring)
                append(" | mode=").append(mode.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(24))
                append(" | last_scan_age_s=").append(ageSeconds)
                append(" | radio_counts=wifi:").append(wifi).append(",cell:").append(cells).append(",ble:").append(ble)
                append(" | findings=").append(findings)
            }
            val dir = File(context.filesDir, DIRECTORY)
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, FILE_NAME)
            val old = if (file.isFile) file.readLines(Charsets.UTF_8) else emptyList()
            val lines = (old + report).takeLast(MAX_REPORTS)
            var output = lines.joinToString("\n", postfix = "\n")
            while (output.toByteArray(Charsets.UTF_8).size > MAX_BYTES && lines.size > 1) {
                output = lines.drop(1).joinToString("\n", postfix = "\n")
            }
            file.writeText(output, Charsets.UTF_8)
        }
    }

    fun read(context: Context): String = runCatching {
        val file = File(File(context.filesDir, DIRECTORY), FILE_NAME)
        if (file.isFile) file.readText(Charsets.UTF_8).takeLast(MAX_BYTES) else "Отчётов запусков пока нет."
    }.getOrDefault("Не удалось прочитать отчёты запусков.")

    fun count(context: Context): Int = runCatching {
        val file = File(File(context.filesDir, DIRECTORY), FILE_NAME)
        if (file.isFile) file.useLines { it.count() } else 0
    }.getOrDefault(0)
}
