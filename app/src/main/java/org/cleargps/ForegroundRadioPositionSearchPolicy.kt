package org.cleargps

/**
 * Controls foreground radio discovery and position refresh.
 * Radio-only positioning and active Auto fallback remain owned by the foreground service.
 */
internal object ForegroundRadioPositionSearchPolicy {
    fun intervalMillis(
        configuredSeconds: Int,
        speedKmh: Float?,
        adaptive: Boolean,
        profile: BatteryProfile
    ): Long = BatteryProfilePolicy.intervalSeconds(
        configuredSeconds, speedKmh, adaptive, profile
    ) * 1_000L

    private const val AUTO_MODE = "auto"
    private const val RADIO_MODE = "radio"
    private const val LEGACY_RADIO_MODE = "radio_obd2"

    fun shouldRefreshMapCenter(
        positionModeKey: String,
        hasActiveAndroidLocation: Boolean,
        autoRadioFallbackActive: Boolean = false
    ): Boolean = when (positionModeKey) {
        RADIO_MODE, LEGACY_RADIO_MODE -> true
        AUTO_MODE -> autoRadioFallbackActive || !hasActiveAndroidLocation
        else -> false
    }

    fun shouldSearch(
        appVisible: Boolean,
        monitoring: Boolean,
        positionModeKey: String,
        hasActiveAndroidLocation: Boolean,
        hasLocationPermission: Boolean,
        autoRadioFallbackActive: Boolean = false
    ): Boolean {
        if (!appVisible || !hasLocationPermission) return false
        return when (positionModeKey) {
            RADIO_MODE, LEGACY_RADIO_MODE -> !monitoring
            AUTO_MODE -> !(monitoring && autoRadioFallbackActive)
            else -> false
        }
    }

    fun shouldUseOpenCellIdFallback(
        hasCurrentEstimate: Boolean,
        useCells: Boolean,
        sourceEnabled: Boolean,
        networkEnabled: Boolean,
        apiKeyAvailable: Boolean,
        fineLocationGranted: Boolean,
        safeMode: Boolean
    ): Boolean =
        !hasCurrentEstimate &&
            useCells &&
            sourceEnabled &&
            networkEnabled &&
            apiKeyAvailable &&
            fineLocationGranted &&
            !safeMode
}
