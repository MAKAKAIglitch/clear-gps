package org.cleargps

import android.content.Context
import android.location.Criteria
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.Build
import android.os.SystemClock

/**
 * Reject invalid coordinates before creating or publishing an Android mock location.
 * Kept platform-independent so boundary and non-finite values can be unit-tested.
 */
internal fun isValidMockCoordinate(latitude: Double, longitude: Double): Boolean =
    latitude.isFinite() && latitude in -90.0..90.0 &&
        longitude.isFinite() && longitude in -180.0..180.0

/**
 * Validates timestamps carried by a calculated position before it reaches Android providers.
 * Do not infer a fresh measurement timestamp when the source omitted it.
 */
internal fun isValidMockLocationTimestamp(
    wallTimeMillis: Long,
    elapsedRealtimeNanos: Long,
    nowElapsedRealtimeNanos: Long
): Boolean = wallTimeMillis > 0L &&
    elapsedRealtimeNanos > 0L &&
    nowElapsedRealtimeNanos > 0L &&
    elapsedRealtimeNanos <= nowElapsedRealtimeNanos

/**
 * Determines which Android providers may be replaced without disrupting Clear GPS's physical
 * inputs. The direct GPS provider is intentionally omitted in GPS/Auto modes.
 */
internal fun systemMockProviderNames(
    publishGpsProvider: Boolean,
    alsoPublishNetworkProvider: Boolean,
    apiLevel: Int
): List<String> = buildList {
    if (publishGpsProvider) add(LocationManager.GPS_PROVIDER)
    if (publishGpsProvider && alsoPublishNetworkProvider) add(LocationManager.NETWORK_PROVIDER)
    if (apiLevel >= Build.VERSION_CODES.S) add("fused")
}

/** Publishes a calculated fix through Android's system test providers. */
class MockLocationOutput(context: Context) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val providerLock = Any()
    private val registeredProviders = linkedSetOf<String>()

    @Volatile
    var lastError: String? = null
        private set

    @Volatile
    var lastWarning: String? = null
        private set

    @Volatile
    var lastPublishedProviders: Set<String> = emptySet()
        private set

    /**
     * @param publishGpsProvider false in GPS/Auto modes so test-provider registration does not
     * replace the physical GPS input that Clear GPS is actively filtering.
     * @param alsoPublishNetworkProvider true in radio-only mode, where Android network location is
     * not used as an input. The system fused provider is updated when supported.
     */
    fun publish(
        source: Location,
        alsoPublishNetworkProvider: Boolean = false,
        publishGpsProvider: Boolean = true
    ): Boolean {
        if (!isValidMockCoordinate(source.latitude, source.longitude)) {
            return fail(
                "Отвергнуты некорректные координаты источника",
                IllegalArgumentException("Latitude/longitude out of range or not finite")
            )
        }

        if (!isValidMockLocationTimestamp(
                wallTimeMillis = source.time,
                elapsedRealtimeNanos = source.elapsedRealtimeNanos,
                nowElapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            )) {
            return fail(
                "Отвергнута позиция с отсутствующей или будущей меткой исходного измерения",
                IllegalArgumentException("Wall-clock or elapsed-realtime timestamp is missing or invalid")
            )
        }

        val desiredProviders = systemMockProviderNames(
            publishGpsProvider = publishGpsProvider,
            alsoPublishNetworkProvider = alsoPublishNetworkProvider,
            apiLevel = Build.VERSION.SDK_INT
        )
        synchronized(providerLock) {
            registeredProviders.toList().filterNot { it in desiredProviders }.forEach {
                cleanupProviderLocked(it)
            }
        }

        val providerErrors = mutableListOf<String>()
        val successfulProviders = linkedSetOf<String>()
        desiredProviders.forEach { provider ->
            val error = publishToSystemProvider(provider, source)
            if (error == null) successfulProviders += provider else providerErrors += error
        }
        lastPublishedProviders = successfulProviders.toSet()

        persistSystemFusedProviderActive("fused" in successfulProviders)
        if (successfulProviders.isNotEmpty()) {
            appContext.getSharedPreferences(LocationMonitorService.PREFS, Context.MODE_PRIVATE).edit()
                .putLong(LocationMonitorService.KEY_MOCK_LAST_PUBLISHED_ELAPSED_MS, SystemClock.elapsedRealtime())
                .apply()
        }

        if (successfulProviders.isNotEmpty()) {
            lastError = null
            lastWarning = providerErrors.takeIf { it.isNotEmpty() }?.joinToString(" ")
            val routeText = "system=" + successfulProviders.joinToString(",")
            DiagnosticLogStore.log(
                appContext, "MOCK",
                "Mock update accepted; " + routeText + "; accuracy≈" +
                    makeOutputLocation(source, LocationManager.GPS_PROVIDER).accuracy.toInt() + " m" +
                    (lastWarning?.let { "; warning=$it" } ?: "")
            )
            return true
        }

        val reasons = providerErrors
        return fail(
            "Не удалось опубликовать рассчитанное местоположение. " +
                reasons.joinToString(" ") +
                " Проверь, что Clear GPS выбрано приложением фиктивного местоположения.",
            IllegalStateException("No mock-location output provider accepted the fix")
        )
    }

    private fun publishToSystemProvider(provider: String, source: Location): String? =
        synchronized(providerLock) {
            try {
                if (provider !in registeredProviders) {
                    try {
                        addTestProvider(provider)
                    } catch (_: IllegalArgumentException) {
                        // A service restart can lose the local flag while Android retains a test provider.
                        try {
                            manager.removeTestProvider(provider)
                        } catch (_: IllegalArgumentException) {
                            // It was not actually registered; retry a clean add below.
                        }
                        addTestProvider(provider)
                    }
                    registeredProviders += provider
                    manager.setTestProviderEnabled(provider, true)
                }
                manager.setTestProviderLocation(provider, makeOutputLocation(source, provider))
                null
            } catch (error: SecurityException) {
                cleanupProviderLocked(provider)
                "Android запретил публикацию через " + provider + ": " +
                    (error.message ?: "SecurityException")
            } catch (error: IllegalArgumentException) {
                cleanupProviderLocked(provider)
                "Android отклонил test provider " + provider + ": " +
                    (error.message ?: "IllegalArgumentException")
            } catch (error: RuntimeException) {
                cleanupProviderLocked(provider)
                "Ошибка системного провайдера " + provider + ": " + error.javaClass.simpleName
            }
        }

    private fun addTestProvider(provider: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val properties = ProviderProperties.Builder()
                .setHasNetworkRequirement(false)
                .setHasSatelliteRequirement(false)
                .setHasCellRequirement(false)
                .setHasMonetaryCost(false)
                .setHasAltitudeSupport(true)
                .setHasSpeedSupport(true)
                .setHasBearingSupport(true)
                .setPowerUsage(ProviderProperties.POWER_USAGE_HIGH)
                .setAccuracy(ProviderProperties.ACCURACY_FINE)
                .build()
            manager.addTestProvider(provider, properties)
        } else {
            addLegacyTestProvider(provider)
        }
    }

    @Suppress("DEPRECATION")
    private fun addLegacyTestProvider(provider: String) {
        manager.addTestProvider(
            provider,
            false, false, false, false,
            true, true, true,
            Criteria.POWER_HIGH, Criteria.ACCURACY_FINE
        )
    }

    private fun makeOutputLocation(source: Location, provider: String): Location {
        val sourceAccuracy = source.accuracy.takeIf {
            source.hasAccuracy() && it.isFinite() && it > 0f
        } ?: DEFAULT_ACCURACY_METERS
        return Location(provider).apply {
            latitude = source.latitude
            longitude = source.longitude
            accuracy = sourceAccuracy.coerceIn(1f, MAX_ACCURACY_METERS)
            // The service supplies the timestamp of its measured or predicted estimate.
            // Re-stamping here would turn stale radio evidence into a falsely fresh location.
            time = source.time
            elapsedRealtimeNanos = source.elapsedRealtimeNanos
            copyAltitudeMetadata(source, this)
            if (source.hasSpeed() && source.speed.isFinite() && source.speed >= 0f) speed = source.speed
            if (source.hasBearing() && source.bearing.isFinite()) bearing = source.bearing
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (source.hasSpeedAccuracy() && source.speedAccuracyMetersPerSecond.isFinite() &&
                    source.speedAccuracyMetersPerSecond >= 0f
                ) speedAccuracyMetersPerSecond = source.speedAccuracyMetersPerSecond
                if (source.hasBearingAccuracy() && source.bearingAccuracyDegrees.isFinite() &&
                    source.bearingAccuracyDegrees >= 0f
                ) bearingAccuracyDegrees = source.bearingAccuracyDegrees
            }
        }
    }

    private fun persistSystemFusedProviderActive(active: Boolean) {
        appContext.getSharedPreferences(LocationMonitorService.PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(LocationMonitorService.KEY_SYSTEM_FUSED_MOCK_ACTIVE, active)
            .apply()
    }

    private fun cleanupProviderLocked(provider: String) {
        try {
            manager.removeTestProvider(provider)
        } catch (_: SecurityException) {
        } catch (_: IllegalArgumentException) {
        } catch (_: RuntimeException) {
        } finally {
            registeredProviders.remove(provider)
            lastPublishedProviders = lastPublishedProviders - provider
        }
    }

    private fun fail(prefix: String, error: Exception): Boolean {
        val detail = error.message?.take(180)?.takeIf { it.isNotBlank() }
        lastError = prefix + (detail?.let { " Подробности: " + it } ?: "")
        DiagnosticLogStore.log(appContext, "MOCK", lastError.orEmpty(), "ERROR")
        disable()
        return false
    }

    fun disable() {
        synchronized(providerLock) {
            val staleNames = registeredProviders + listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER) +
                (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) listOf("fused") else emptyList<String>())
            staleNames.toSet().forEach { cleanupProviderLocked(it) }
            registeredProviders.clear()
        }
        persistSystemFusedProviderActive(false)
        DiagnosticLogStore.log(appContext, "MOCK", "Системные mock-провайдеры удалены")
    }

    fun close() = disable()

    private companion object {
        const val DEFAULT_ACCURACY_METERS = 100f
        const val MAX_ACCURACY_METERS = 100_000f
    }
}
