package org.cleargps

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Owns OBD-II adapter discovery, connection/reconnect lifecycle and its observable state. */
internal class Obd2ConnectionCoordinator(
    context: Context,
    private val preferences: SharedPreferences
) {
    val repository = Obd2Repository(context.applicationContext)

    val adapters = mutableStateOf(emptyList<Obd2Adapter>())
    val selectedAddress = mutableStateOf(preferences.getString(Obd2SharedState.KEY_ADAPTER_ADDRESS, "").orEmpty())
    val autoReconnectEnabled = mutableStateOf(preferences.getBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, false))
    val permissionRevision = mutableStateOf(0)
    val bleScanning = mutableStateOf(false)
    val connected = mutableStateOf(false)
    val connecting = mutableStateOf(false)
    val connectionRequested = mutableStateOf(false)
    val telemetry = mutableStateOf(Obd2Telemetry())
    val status = mutableStateOf("Не подключено. Выбери сопряжённый Bluetooth OBD-II адаптер.")
    val statusIsError = mutableStateOf(false)

    private var connectJob: Job? = null
    private var reconnectJob: Job? = null

    val isConnectJobActive: Boolean get() = connectJob?.isActive == true
    val isReconnectJobActive: Boolean get() = reconnectJob?.isActive == true

    suspend fun loadPairedAdapters() {
        try {
            val pairedClassic = repository.pairedAdapters()
            val previousNonClassicCandidates = adapters.value.filter { it.transportType != Obd2TransportType.CLASSIC_SPP }
            val savedWifiCandidate = selectedAddress.value
                .takeIf { it.startsWith("wifi:", ignoreCase = true) }
                ?.let { key -> runCatching { Obd2AdapterSelection.parse(key) }.getOrNull() }
                ?.takeIf { it.transportType == Obd2TransportType.WIFI_TCP }
                ?.let { Obd2Adapter("Wi-Fi OBD-II TCP", it.address, Obd2TransportType.WIFI_TCP, it.port) }
            val available = (pairedClassic + previousNonClassicCandidates + listOfNotNull(savedWifiCandidate))
                .distinctBy { it.selectionKey }
            adapters.value = available
            val selected = selectedAddress.value
            val manualEndpoint = selected.startsWith("ble:", ignoreCase = true) ||
                selected.startsWith("wifi:", ignoreCase = true)
            if (available.none { it.selectionKey.equals(selected, ignoreCase = true) } &&
                (!manualEndpoint || selected.isBlank())
            ) selectAdapter(available.firstOrNull()?.selectionKey.orEmpty())

            val previousFailureCanNowBeCleared =
                status.value.startsWith("Не найден сопряжённый OBD-II адаптер.") ||
                    status.value.startsWith("Без разрешения «Устройства поблизости»")
            when {
                available.isEmpty() -> setStatus(
                    "Сопряжённых Classic SPP-адаптеров не найдено. Можно выполнить BLE-поиск или вручную добавить Wi-Fi OBD. GPS/радиопозиционирование работает независимо.",
                    false
                )
                connected.value && telemetry.value.updatedAt > 0L -> Unit
                statusIsError.value && !previousFailureCanNowBeCleared -> Unit
                else -> setStatus(
                    "Classic SPP: ${pairedClassic.size}; BLE-кандидатов в текущем списке: " +
                        previousNonClassicCandidates.count { it.transportType == Obd2TransportType.BLE_GATT } +
                        ". BLE-поиск выполняется только вручную.",
                    false
                )
            }
        } catch (error: Exception) {
            adapters.value = adapters.value.filter { it.transportType != Obd2TransportType.CLASSIC_SPP }
            setStatus(
                (error.message ?: "Не удалось получить список Bluetooth-устройств.") +
                    " Пробуем резервный вариант: позиционирование продолжается по выбранному GPS/радио источнику.",
                true
            )
        }
    }

    suspend fun loadBleAdapters() {
        bleScanning.value = true
        try {
            val found = repository.scanBleAdapters()
            val classic = adapters.value.filter { it.transportType == Obd2TransportType.CLASSIC_SPP }
            val updated = (classic + found).distinctBy { it.selectionKey }
            adapters.value = updated
            if (found.isNotEmpty() && updated.none {
                it.selectionKey.equals(selectedAddress.value, ignoreCase = true)
            }) selectAdapter(found.first().selectionKey)
            setStatus(
                if (found.isEmpty()) {
                    "BLE-поиск завершён: подходящие по имени OBD/ELM-устройства не найдены. Некоторые клоны не рекламируют распознаваемое имя; Classic SPP доступен отдельно."
                } else {
                    "Найдено BLE-кандидатов: ${found.size}. Выбери устройство и подключись; совместимость подтверждается только успешным чтением."
                },
                false
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            setStatus(
                (error.message ?: "Не удалось выполнить BLE-поиск.") +
                    " BLE-идентификаторы не сохранены и не отправлены в сеть.",
                true
            )
        } finally {
            bleScanning.value = false
        }
    }

    fun addWifiAdapter(hostInput: String, portInput: String) {
        try {
            val selection = Obd2AdapterSelection.parse("wifi:${hostInput.trim()}:${portInput.trim()}")
            val adapter = Obd2Adapter(
                name = "Wi-Fi OBD-II TCP",
                address = selection.address,
                transportType = Obd2TransportType.WIFI_TCP,
                port = selection.port
            )
            adapters.value = (adapters.value.filterNot {
                it.selectionKey.equals(selection.key, ignoreCase = true)
            } + adapter).distinctBy { it.selectionKey }
            selectAdapter(selection.key)
            setStatus(
                "Wi-Fi OBD добавлен: ${selection.address}:${selection.port}. Подключись к Wi-Fi сети адаптера в настройках Android, затем нажми «Подключить и читать параметры».",
                false
            )
        } catch (error: Exception) {
            setStatus(error.message ?: "Некорректный адрес Wi-Fi OBD.", true)
        }
    }

    fun selectAdapter(selectionKey: String) {
        selectedAddress.value = selectionKey
        preferences.edit().putString(Obd2SharedState.KEY_ADAPTER_ADDRESS, selectionKey).apply()
    }

    fun setAutoReconnectEnabled(enabled: Boolean) {
        autoReconnectEnabled.value = enabled
        preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, enabled).apply()
        if (!enabled) {
            connectionRequested.value = false
            reconnectJob?.cancel()
            reconnectJob = null
        } else if (connected.value) {
            connectionRequested.value = true
        }
    }

    fun armAutoReconnect() {
        autoReconnectEnabled.value = true
        preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
    }

    fun setStatus(message: String, isError: Boolean) {
        status.value = message
        statusIsError.value = isError
    }

    fun requestPermissionRefresh() {
        permissionRevision.value += 1
    }

    fun beginConnection(address: String, scope: CoroutineScope, onSessionReset: () -> Unit) {
        if (address.isBlank() || connecting.value) return
        reconnectJob?.cancel()
        reconnectJob = null
        connectJob?.cancel()
        connectionRequested.value = true
        autoReconnectEnabled.value = true
        preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
        connectJob = scope.launch {
            connecting.value = true
            setStatus(
                if (address.startsWith("wifi:", ignoreCase = true)) "Подключение к Wi-Fi OBD TCP…"
                else "Подключение к Bluetooth-адаптеру…",
                false
            )
            var retryAfterFailure = false
            try {
                val adapter = repository.connect(address)
                if (!connectionRequested.value || !autoReconnectEnabled.value) {
                    repository.disconnect()
                    return@launch
                }
                selectAdapter(adapter.selectionKey)
                preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
                Obd2SharedState.clearSpeed(preferences)
                onSessionReset()
                telemetry.value = Obd2Telemetry()
                connected.value = true
                setStatus(
                    "Подключено. Проверяю карты возможностей, VIN и разрешённые PID; для позиции используется только свежая скорость 0D.",
                    false
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                connected.value = false
                telemetry.value = Obd2Telemetry()
                Obd2SharedState.clearSpeed(preferences)
                retryAfterFailure = connectionRequested.value && autoReconnectEnabled.value &&
                    Obd2ReconnectPolicy.shouldRetry(error)
                if (retryAfterFailure) {
                    setStatus(
                        (error.message ?: "Адаптер пока не отвечает.") +
                            " Продолжаю автоматические попытки; GPS/радиопозиционирование работает независимо.",
                        false
                    )
                } else {
                    connectionRequested.value = false
                    setStatus(
                        (error.message ?: "Не удалось подключиться к адаптеру.") +
                            " Проверь Bluetooth-разрешение или параметры endpoint. GPS/радиопозиционирование продолжает работать.",
                        true
                    )
                }
            } finally {
                connecting.value = false
                connectJob = null
            }
            if (retryAfterFailure && connectionRequested.value && autoReconnectEnabled.value) {
                scheduleReconnect(scope, onSessionReset)
            }
        }
    }

    fun scheduleReconnect(scope: CoroutineScope, onSessionReset: () -> Unit) {
        if (!connectionRequested.value || !autoReconnectEnabled.value || reconnectJob?.isActive == true) return
        val address = selectedAddress.value
        if (address.isBlank()) {
            connectionRequested.value = false
            return
        }
        connecting.value = true
        setStatus(
            "Связь с OBD-II потеряна. Жду включения адаптера и повторяю подключение с растущей паузой.",
            false
        )
        reconnectJob = scope.launch {
            var lastError: Exception? = null
            var backoffStage = 0
            try {
                while (connectionRequested.value && autoReconnectEnabled.value) {
                    val waitMillis = Obd2ReconnectPolicy.delayBeforeAttempt(backoffStage) ?: return@launch
                    setStatus(
                        "Автоподключение · попытка ${backoffStage + 1}, следующая через ${waitMillis / 1_000} с…",
                        false
                    )
                    delay(waitMillis)
                    if (!connectionRequested.value || !autoReconnectEnabled.value) return@launch
                    try {
                        val adapter = repository.connect(address)
                        if (!connectionRequested.value || !autoReconnectEnabled.value) {
                            repository.disconnect()
                            return@launch
                        }
                        selectAdapter(adapter.selectionKey)
                        preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, true).apply()
                        Obd2SharedState.clearSpeed(preferences)
                        onSessionReset()
                        telemetry.value = Obd2Telemetry()
                        connected.value = true
                        setStatus(
                            "Связь с OBD-II восстановлена. Проверяю свежие PID; GPS/радиопозиционирование продолжает работать независимо.",
                            false
                        )
                        return@launch
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        lastError = error
                        repository.disconnect()
                        if (!connectionRequested.value || !autoReconnectEnabled.value) return@launch
                        if (!Obd2ReconnectPolicy.shouldRetry(error)) {
                            connectionRequested.value = false
                            setStatus(
                                "Автоподключение приостановлено: " +
                                    (error.message ?: error.javaClass.simpleName) +
                                    ". Проверь Bluetooth, разрешение и выбранный endpoint. Переключатель автоподключения оставлен включённым.",
                                true
                            )
                            return@launch
                        }
                        backoffStage = Obd2ReconnectPolicy.nextBackoffStage(backoffStage)
                        setStatus(
                            "Адаптер пока недоступен" +
                                (lastError?.message?.let { ": $it" } ?: "") +
                                ". Следующая попытка через " +
                                "${Obd2ReconnectPolicy.delayBeforeAttempt(backoffStage)!! / 1_000} с.",
                            false
                        )
                    }
                }
            } finally {
                connecting.value = false
                reconnectJob = null
            }
        }
    }

    fun disconnectByUser() {
        connectionRequested.value = false
        autoReconnectEnabled.value = false
        preferences.edit().putBoolean(Obd2SharedState.KEY_AUTO_CONNECT_ENABLED, false).apply()
        reconnectJob?.cancel()
        reconnectJob = null
        connectJob?.cancel()
        connectJob = null
        connecting.value = false
        connected.value = false
        telemetry.value = Obd2Telemetry()
        Obd2SharedState.clearSpeed(preferences)
        repository.disconnect()
        setStatus(
            "Отключено пользователем. GPS/радиопозиционирование продолжает работать без скорости OBD-II.",
            false
        )
    }

    fun handleConnectionLost(failureMessage: String, scope: CoroutineScope, onSessionReset: () -> Unit) {
        connected.value = false
        telemetry.value = Obd2Telemetry()
        Obd2SharedState.clearSpeed(preferences)
        repository.disconnect()
        if (connectionRequested.value) {
            setStatus(
                failureMessage +
                    " Старые данные очищены. Пробую автоматически восстановить связь с тем же адаптером; GPS/радио продолжает работать.",
                false
            )
            scheduleReconnect(scope, onSessionReset)
        } else {
            setStatus(
                failureMessage +
                    " Старые данные очищены. GPS/радиопозиционирование продолжает работать; при необходимости подключи адаптер вручную.",
                true
            )
        }
    }

    fun close() {
        reconnectJob?.cancel()
        connectJob?.cancel()
        repository.close()
    }
}
