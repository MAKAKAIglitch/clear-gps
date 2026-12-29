package org.cleargps

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
internal fun AppStatusScreen(
    pointCount: Int,
    observationCount: Int,
    cellSiteCount: Int,
    cellSectorCount: Int,
    openCellIdRecordCount: Int,
    lastScanAt: Long,
    wifiCount: Int,
    cellCount: Int,
    bleCount: Int,
    recordedCount: Int,
    scanMessage: String,
    positionModeTitle: String,
    monitorEnabled: Boolean,
    mockOutputActive: Boolean,
    obd2Connected: Boolean,
    useWifi: Boolean,
    useCells: Boolean,
    useBle: Boolean,
    beaconDbConsentEnabled: Boolean,
    beaconDbSourceEnabled: Boolean,
    openCellIdEnabled: Boolean,
    openCellIdKeyConfigured: Boolean,
    openCellIdAutoEnabled: Boolean,
    openStreetMapEnabled: Boolean,
    passiveCaptureEnabled: Boolean,
    mapSourceTitle: String,
    cellMemoryModeTitle: String
) {
    var refreshRevision by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val fineLocationGranted = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val systemLocationEnabled = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) locationManager?.isLocationEnabled == true
        else locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
    }.getOrDefault(false)
    val wifiEnabled = runCatching {
        (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled == true
    }.getOrDefault(false)
    val bluetoothEnabled = runCatching { BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }
        .getOrDefault(false)
    val internetAvailable = NetworkAccessPolicy.hasValidatedInternet(context)
    val safeMode = CrashLoopGuard.isSafeModeActive(context)
    val backgroundDecision = PowerPolicy.optionalBackgroundDecision(context)
    val beaconPrefs = context.getSharedPreferences("external_radio_database_auto_refresh", Context.MODE_PRIVATE)
    val lastBeaconFallbackAt = beaconPrefs.getLong("beacondb_fallback_last_response_at", 0L)
    val lastBeaconFallbackSuccess = beaconPrefs.getBoolean("beacondb_fallback_last_success", false)
    val lastBeaconFallbackMessage = beaconPrefs.getString("beacondb_fallback_last_message", null).orEmpty()
    val colors = MaterialTheme.colorScheme
    val lastScanText = if (lastScanAt > 0L) {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(lastScanAt))
    } else "Ещё не выполнялось"

    Column(verticalArrangement = Arrangement.spacedBy(ClearGpsUiTokens.SectionSpacing)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { refreshRevision += 1 }) { Text("Обновить статусы" + if (refreshRevision > 0) " · $refreshRevision" else "") }
        }
        StatusGroup(title = "Общая готовность") {
            StatusLine(
                "Режим положения", positionModeTitle,
                "Определяет, откуда приложение получает координаты.",
                StatusKind.INFO
            )
            StatusLine(
                "Точная геолокация Android",
                if (fineLocationGranted) "Разрешена" else "Нет разрешения",
                if (fineLocationGranted) "Разрешение доступно для чтения радиоидентификаторов." else
                    "Без него Android может скрывать Wi-Fi, Bluetooth и сотовые идентификаторы.",
                if (fineLocationGranted) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "Системная геолокация",
                if (systemLocationEnabled) "Включена" else "Выключена",
                "Это состояние системной службы Android, а не доказательство наличия GPS-фикса.",
                if (systemLocationEnabled) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "Интернет",
                if (internetAvailable) "Доступен" else "Нет проверенного соединения",
                "Нужен для BeaconDB, OpenCellID, Overpass и онлайн-карт.",
                if (internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "Безопасный режим",
                if (safeMode) "Активен" else "Не активен",
                if (safeMode) "Сетевые внешние источники и часть фоновых задач заблокированы после повторных сбоев."
                else "Ограничения безопасного режима не применяются.",
                if (safeMode) StatusKind.ERROR else StatusKind.OK
            )
            val backgroundText = if (backgroundDecision.allowed) "Разрешены" else {
                when (backgroundDecision.blockReason) {
                    PowerBlockReason.SYSTEM_POWER_SAVE -> "Пауза: системное энергосбережение"
                    PowerBlockReason.LOW_BATTERY -> "Пауза: низкий заряд"
                    PowerBlockReason.SCREEN_OFF -> "Пауза: экран выключен"
                    null -> "Пауза по политике питания"
                }
            }
            StatusLine(
                "Необязательные фоновые задачи", backgroundText,
                "Ручной запрос и активное позиционирование оцениваются отдельно.",
                if (backgroundDecision.allowed) StatusKind.OK else StatusKind.WARNING
            )
        }

        StatusGroup(title = "Локальная база данных") {
            StatusLine(
                "Радиоточки", pointCount.toString(),
                if (pointCount == 0) "Локальный каталог пуст: при отсутствии локальной оценки приложение может перейти к BeaconDB."
                else "Сохранённые локальные точки для сопоставления радиосигналов.",
                if (pointCount > 0) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine("Наблюдения", observationCount.toString(), "Исторические записи измерений в SQLite.", StatusKind.INFO)
            StatusLine(
                "Центры сотовых площадок", cellSiteCount.toString(),
                "Рассчитанные GSM/WCDMA/LTE/NR площадки Cell Intelligence.",
                if (cellSiteCount > 0) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine("Секторы", cellSectorCount.toString(), "Отдельные оценённые направления секторов.", StatusKind.INFO)
            StatusLine("Каталог OpenCellID", openCellIdRecordCount.toString(), "Сотовые записи, сохранённые в локальном каталоге.", StatusKind.INFO)
        }

        StatusGroup(title = "Радиосканирование") {
            StatusLine("Wi-Fi", radioCountLabel(useWifi, wifiEnabled, wifiCount), "Последний скан: точки доступа и уровни сигнала.", radioAvailabilityKind(useWifi, wifiEnabled))
            StatusLine("Сотовая сеть", radioCountLabel(useCells, true, cellCount), "Последний скан: доступные Android CellInfo; 5G NR пока не поддерживается BeaconDB.", radioAvailabilityKind(useCells, true))
            StatusLine("Bluetooth LE", radioCountLabel(useBle, bluetoothEnabled, bleCount), "Последний скан: обнаруженные BLE-идентификаторы.", radioAvailabilityKind(useBle, bluetoothEnabled))
            StatusLine("Последнее сканирование", lastScanText, "Записано строк: $recordedCount.", StatusKind.INFO)
            Text(scanMessage, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }

        StatusGroup(title = "Внешние источники") {
            val beaconState = when {
                safeMode -> "Недоступен: безопасный режим"
                !beaconDbConsentEnabled -> "Недоступен: сетевое разрешение выключено"
                !beaconDbSourceEnabled -> "Недоступен: источник позиции выключен"
                !internetAvailable -> "Недоступен: нет интернета"
                else -> "Готов: резервная оценка при отсутствии локального фикса"
            }
            StatusLine(
                "BeaconDB", beaconState,
                "Используется автоматически, когда локальная SQLite и локальные каталоги не дали координаты. Кэш ограничен по времени; cooldown: 2 мин для нового набора, 15 мин после успеха, 5 мин после ошибки.",
                if (beaconDbConsentEnabled && beaconDbSourceEnabled && internetAvailable && !safeMode) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "Последний ответ BeaconDB",
                when {
                    lastBeaconFallbackAt <= 0L -> "Ещё не запрашивался"
                    lastBeaconFallbackSuccess -> "Успешно"
                    else -> "Не получена оценка"
                },
                if (lastBeaconFallbackAt <= 0L) "Автоматический резервный запрос ещё не выполнялся."
                else DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(lastBeaconFallbackAt)) +
                    (lastBeaconFallbackMessage.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                if (lastBeaconFallbackSuccess) StatusKind.OK else if (lastBeaconFallbackAt > 0L) StatusKind.WARNING else StatusKind.INFO
            )
            val openCellState = when {
                !openCellIdEnabled -> "Отключён"
                !openCellIdKeyConfigured -> "Недоступен: не задан API-ключ"
                !internetAvailable -> "Недоступен: нет интернета"
                else -> "Разрешён"
            }
            StatusLine(
                "OpenCellID", openCellState,
                if (openCellIdAutoEnabled) "Автоуточнение локальных сотовых записей включено; действует дневной лимит."
                else "Автоматическое уточнение локального каталога выключено.",
                if (openCellIdEnabled && openCellIdKeyConfigured && internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "OpenStreetMap / Overpass",
                if (openStreetMapEnabled && internetAvailable) "Разрешён" else if (openStreetMapEnabled) "Нет интернета" else "Выключен",
                "Ищет кандидатов телекоммуникационных сооружений рядом с рассчитанными площадками; OSM-объект не считается подтверждённой вышкой.",
                if (openStreetMapEnabled && internetAvailable) StatusKind.OK else StatusKind.WARNING
            )
            StatusLine(
                "Пассивная запись радиоданных",
                if (passiveCaptureEnabled) "Включена" else "Выключена",
                "Сохраняет разрешённые наблюдения во время активного мониторинга.",
                if (passiveCaptureEnabled) StatusKind.OK else StatusKind.INFO
            )
        }

        StatusGroup(title = "Работа приложения") {
            StatusLine("Мониторинг", if (monitorEnabled) "Работает" else "Остановлен", "Фоновая служба отслеживания состояния.", if (monitorEnabled) StatusKind.OK else StatusKind.INFO)
            StatusLine("Mock Location", if (mockOutputActive) "Публикуется" else "Не публикуется", "Передача расчётной позиции Android-приложениям.", if (mockOutputActive) StatusKind.OK else StatusKind.INFO)
            StatusLine("OBD-II", if (obd2Connected) "Подключён" else "Не подключён", "Скорость автомобиля может помогать адаптировать интервал сканирования.", if (obd2Connected) StatusKind.OK else StatusKind.INFO)
            StatusLine("Подложка карты", mapSourceTitle, if (mapSourceTitle.contains("Офлайн", true)) "Локальный холст без сетевых тайлов." else if (internetAvailable) "Сетевая подложка доступна при ответе поставщика тайлов." else "Без интернета сетевые тайлы не загрузятся.", if (mapSourceTitle.contains("Офлайн", true) || internetAvailable) StatusKind.OK else StatusKind.WARNING)
            StatusLine("Память Cell Intelligence", cellMemoryModeTitle, "Ограниченный RAM-кэш; SQLite остаётся основным хранилищем.", StatusKind.INFO)
        }

        StatusGroup(title = "Что делает Clear GPS") {
            Text(
                "1. Считывает доступные Wi-Fi, сотовые и BLE-идентификаторы с уровнями сигнала.\n" +
                    "2. Сначала ищет совпадения и координаты в локальной SQLite, рассчитывает центры площадок и объединяет независимые оценки.\n" +
                    "3. Если локальные источники не смогли построить позицию, а BeaconDB разрешён, отправляет допустимые радиоидентификаторы в BeaconDB и использует полученную оценку как резервную.\n" +
                    "4. Результат проходит проверку качества и ограничений зон, после чего может использоваться для радио-позиционирования и, если включено, публикации Mock Location.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(
                "BeaconDB получает Wi-Fi BSSID, стабильные BLE MAC и поддерживаемые GSM/WCDMA/LTE идентификаторы с уровнями сигнала; сервер также видит IP-адрес. SSID, Bluetooth-имена, GPS-координаты и история не отправляются. IP-fallback отключён. Загрузка пользовательских наблюдений не выполняется.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

private enum class StatusKind { OK, WARNING, ERROR, INFO }

@Composable
private fun StatusGroup(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun StatusLine(
    title: String,
    value: String,
    detail: String,
    kind: StatusKind
) {
    val colors = MaterialTheme.colorScheme
    val indicator = when (kind) {
        StatusKind.OK -> colors.primary
        StatusKind.WARNING -> colors.tertiary
        StatusKind.ERROR -> colors.error
        StatusKind.INFO -> colors.outline
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.padding(top = 6.dp).size(8.dp)
                .background(indicator, CircleShape)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(value, style = MaterialTheme.typography.labelLarge, color = indicator)
            }
            Text(detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

private fun radioCountLabel(enabled: Boolean, hardwareEnabled: Boolean, count: Int): String = when {
    !enabled -> "Выключено в настройках"
    !hardwareEnabled -> "Выключено системой"
    else -> "$count найдено"
}

private fun radioAvailabilityKind(enabled: Boolean, hardwareEnabled: Boolean): StatusKind = when {
    !enabled || !hardwareEnabled -> StatusKind.WARNING
    else -> StatusKind.OK
}
