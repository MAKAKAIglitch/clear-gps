package org.cleargps

/**
 * Policy helpers for radio fixes. Android limits Wi-Fi scan requests, so the app must not
 * hammer startScan() at the selected mock-update interval. A cached scan is usable only for
 * a bounded period and its uncertainty grows with age.
 */
internal object RadioFixReliability {
    // Match NeoStumbler's active-scan pacing: 22.5 s while Android throttling is enabled,
    // 3 s when the user has disabled system throttling, and a conservative 30 s if unknown.
    const val WIFI_MIN_REQUEST_INTERVAL_MS = 30_000L
    const val WIFI_MIN_REQUEST_INTERVAL_THROTTLED_MS = 22_500L
    const val WIFI_MIN_REQUEST_INTERVAL_UNTHROTTLED_MS = 3_000L
    const val WIFI_SCAN_THROTTLE_WINDOW_MS = 120_000L
    const val WIFI_SCAN_THROTTLE_MAX_REQUESTS = 4
    const val WIFI_MAX_CACHE_AGE_MS = 45_000L
    const val WIFI_FRESH_AGE_MS = 15_000L
    const val BLE_MIN_REQUEST_INTERVAL_MS = 6_000L
    const val BLE_MAX_CACHE_AGE_MS = 15_000L
    const val BLE_FRESH_AGE_MS = 6_000L
    const val CELL_INFO_MAX_AGE_MS = 5L * 60L * 1_000L
    const val CELL_INFO_FRESH_AGE_MS = 30_000L
    // Position-age uncertainty is separate from the stricter mock-provider hold policy below.
    // The previous 35/25/5 m/s values treated every cached scan as if the handset were
    // travelling at highway speed, producing 600-1,000 m accuracy jumps while stationary.
    // Use conservative ordinary-motion rates here; mockAccuracyWithAge keeps its 35 m/s cap.
    private const val WIFI_STALE_DRIFT_METERS_PER_SECOND = 5.0
    private const val BLE_STALE_DRIFT_METERS_PER_SECOND = 3.0
    private const val CELL_STALE_DRIFT_METERS_PER_SECOND = 1.0
    private const val MAX_MOCK_ACCURACY_METERS = 5_000f

    fun isCellInfoFresh(timestampElapsedMillis: Long, nowElapsedMillis: Long): Boolean {
        if (timestampElapsedMillis <= 0L || nowElapsedMillis < timestampElapsedMillis) return false
        return nowElapsedMillis - timestampElapsedMillis <= CELL_INFO_MAX_AGE_MS
    }

    /**
     * A radio-derived position is only publishable as a fresh Android Location when it carries
     * the original monotonic timestamp of its matched observations. Wall-clock time is not a
     * safe substitute because the wall clock may jump and elapsed realtime resets on reboot.
     */
    fun hasUsableRadioMeasurementTimestamp(
        measurementElapsedRealtimeNanos: Long?,
        nowElapsedRealtimeNanos: Long
    ): Boolean {
        val measuredAt = measurementElapsedRealtimeNanos ?: return false
        if (measuredAt <= 0L || nowElapsedRealtimeNanos <= 0L ||
            measuredAt > nowElapsedRealtimeNanos
        ) return false
        return nowElapsedRealtimeNanos - measuredAt <= WIFI_MAX_CACHE_AGE_MS * 1_000_000L
    }

    fun cellAgePenaltyMeters(ageMillis: Long?, cellSignalCount: Int, totalSignalCount: Int): Double =
        cachedRadioAgePenaltyMeters(
            ageMillis = ageMillis,
            cachedSignalCount = cellSignalCount,
            totalSignalCount = totalSignalCount,
            freshAgeMillis = CELL_INFO_FRESH_AGE_MS,
            driftMetersPerSecond = CELL_STALE_DRIFT_METERS_PER_SECOND
        ).coerceAtMost(1_000.0)

    fun wifiScanMinimumIntervalMillis(scanThrottlingEnabled: Boolean?): Long =
        when (scanThrottlingEnabled) {
            true -> WIFI_MIN_REQUEST_INTERVAL_THROTTLED_MS
            false -> WIFI_MIN_REQUEST_INTERVAL_UNTHROTTLED_MS
            null -> WIFI_MIN_REQUEST_INTERVAL_MS
        }

    fun shouldRequestWifiScan(
        nowElapsedMs: Long,
        lastRequestElapsedMs: Long,
        scanThrottlingEnabled: Boolean?,
        recentRequestTimesElapsedMs: List<Long>
    ): Boolean {
        if (lastRequestElapsedMs > 0L && nowElapsedMs >= lastRequestElapsedMs &&
            nowElapsedMs - lastRequestElapsedMs < wifiScanMinimumIntervalMillis(scanThrottlingEnabled)
        ) return false
        if (scanThrottlingEnabled != false) {
            val requestsInWindow = recentRequestTimesElapsedMs.count { requestedAt ->
                requestedAt > 0L && nowElapsedMs >= requestedAt &&
                    nowElapsedMs - requestedAt < WIFI_SCAN_THROTTLE_WINDOW_MS
            }
            if (requestsInWindow >= WIFI_SCAN_THROTTLE_MAX_REQUESTS) return false
        }
        return true
    }

    /** Backwards-compatible conservative policy for callers without throttle-state information. */
    fun shouldRequestWifiScan(nowElapsedMs: Long, lastRequestElapsedMs: Long): Boolean =
        shouldRequestWifiScan(nowElapsedMs, lastRequestElapsedMs, null, emptyList())

    /**
     * A combined radio fix is cached only when none of its contributing radio types has
     * fresh evidence. One aged source must not mark fresh Wi-Fi/BLE/cellular evidence as stale.
     */
    fun isAllRadioDataCached(
        wifiCount: Int,
        wifiAgeMillis: Long?,
        cellCount: Int,
        cellAgeMillis: Long?,
        bleCount: Int,
        bleAgeMillis: Long?
    ): Boolean {
        val hasAnySignals = wifiCount > 0 || cellCount > 0 || bleCount > 0
        if (!hasAnySignals) return true

        val freshWifi = wifiCount > 0 && wifiAgeMillis != null &&
            wifiAgeMillis in 0..WIFI_FRESH_AGE_MS
        val freshCells = cellCount > 0 && cellAgeMillis != null &&
            cellAgeMillis in 0..CELL_INFO_FRESH_AGE_MS
        val freshBle = bleCount > 0 && bleAgeMillis != null &&
            bleAgeMillis in 0..BLE_FRESH_AGE_MS
        return !(freshWifi || freshCells || freshBle)
    }

    fun shouldRequestBleScan(nowElapsedMs: Long, lastRequestElapsedMs: Long): Boolean =
        lastRequestElapsedMs <= 0L ||
            nowElapsedMs < lastRequestElapsedMs ||
            nowElapsedMs - lastRequestElapsedMs >= BLE_MIN_REQUEST_INTERVAL_MS

    fun wifiAgePenaltyMeters(ageMillis: Long?, wifiSignalCount: Int, totalSignalCount: Int): Double =
        cachedRadioAgePenaltyMeters(
            ageMillis = ageMillis,
            cachedSignalCount = wifiSignalCount,
            totalSignalCount = totalSignalCount,
            freshAgeMillis = WIFI_FRESH_AGE_MS,
            driftMetersPerSecond = WIFI_STALE_DRIFT_METERS_PER_SECOND
        )

    fun bleAgePenaltyMeters(ageMillis: Long?, bleSignalCount: Int, totalSignalCount: Int): Double =
        cachedRadioAgePenaltyMeters(
            ageMillis = ageMillis,
            cachedSignalCount = bleSignalCount,
            totalSignalCount = totalSignalCount,
            freshAgeMillis = BLE_FRESH_AGE_MS,
            driftMetersPerSecond = BLE_STALE_DRIFT_METERS_PER_SECOND
        )

    /**
     * Adds age uncertainty only for radio types that actually contributed to this estimate.
     * The per-type penalties are weighted by the share of matched identifiers, so unrelated
     * cached networks cannot inflate a fix and multiple radio types do not each receive full
     * credit for the same handset displacement.
     */
    fun contributingAgePenaltyMeters(
        matchedRadioTypes: Set<String>,
        matchedRadioIdentifiers: Set<String>,
        matchedCount: Int,
        wifiAgeMillis: Long?,
        cellAgeMillis: Long?,
        bleAgeMillis: Long?
    ): Double {
        val counts = matchedRadioTypes.associateWith { type ->
            matchedRadioIdentifiers.count { it.startsWith("$type|") }
                .takeIf { it > 0 } ?: 1
        }
        val totalMatched = counts.values.sum().coerceAtLeast(matchedCount.coerceAtLeast(1))
        return counts.entries.sumOf { (type, count) ->
            when (type) {
                "wifi" -> wifiAgePenaltyMeters(wifiAgeMillis, count, totalMatched)
                "cell" -> cellAgePenaltyMeters(cellAgeMillis, count, totalMatched)
                "ble" -> bleAgePenaltyMeters(bleAgeMillis, count, totalMatched)
                else -> 0.0
            }
        }
    }

    /** Oldest cache age among radio types that actually contributed to the estimate. */
    fun oldestContributingAgeMillis(
        matchedRadioTypes: Set<String>,
        wifiAgeMillis: Long?,
        cellAgeMillis: Long?,
        bleAgeMillis: Long?
    ): Long? = listOfNotNull(
        wifiAgeMillis?.takeIf { "wifi" in matchedRadioTypes },
        cellAgeMillis?.takeIf { "cell" in matchedRadioTypes },
        bleAgeMillis?.takeIf { "ble" in matchedRadioTypes }
    ).maxOrNull()?.coerceAtLeast(0L)

    private fun cachedRadioAgePenaltyMeters(
        ageMillis: Long?,
        cachedSignalCount: Int,
        totalSignalCount: Int,
        freshAgeMillis: Long,
        driftMetersPerSecond: Double
    ): Double {
        if (ageMillis == null || ageMillis <= freshAgeMillis || cachedSignalCount <= 0) return 0.0
        val total = totalSignalCount.coerceAtLeast(cachedSignalCount).coerceAtLeast(1)
        val cachedShare = (cachedSignalCount.toDouble() / total).coerceIn(0.0, 1.0)
        val staleSeconds = (ageMillis - freshAgeMillis).coerceAtLeast(0L) / 1_000.0
        return (staleSeconds * driftMetersPerSecond * cachedShare).coerceAtMost(50_000.0)
    }

    fun canRetainLastEstimate(
        estimateUpdatedAtMillis: Long,
        nowMillis: Long,
        matchedCount: Int,
        accuracyMeters: Double
    ): Boolean {
        val ageMillis = nowMillis - estimateUpdatedAtMillis
        // Keep the hold window short, but don't reject a coarse fix solely because
        // its reported uncertainty is wider than 1 km.
        return ageMillis in 0..45_000L && matchedCount >= 2 &&
            accuracyMeters.isFinite() && accuracyMeters in 1.0..50_000.0
    }

    /**
     * UI map policy is deliberately more permissive than mock-provider recovery.
     * Keep showing a stale approximate fix while radio matching recovers; the foreground
     * service still uses canRetainLastEstimate for short mock-output holds.
     */
    fun canDisplayLastRadioEstimateOnMap(
        estimateUpdatedAtMillis: Long,
        nowMillis: Long,
        matchedCount: Int,
        accuracyMeters: Double
    ): Boolean {
        val ageMillis = nowMillis - estimateUpdatedAtMillis
        return ageMillis in 0..MAP_ESTIMATE_MAX_AGE_MS && matchedCount >= 1 &&
            accuracyMeters.isFinite() && accuracyMeters in 1.0..50_000.0
    }

    private const val MAP_ESTIMATE_MAX_AGE_MS = 10L * 60L * 1_000L

    /**
     * A cached radio scan may repeat an old coordinate. It can be published to mock GPS only
     * while a previously confirmed fix is still inside its bounded hold window. The estimate's
     * evidence timestamp, not the time we read Android's cache, determines its age.
     */
    fun canPublishRadioEstimate(
        estimateUpdatedAtMillis: Long,
        nowWallMillis: Long,
        fromCache: Boolean,
        lastConfirmedAtElapsedMillis: Long,
        nowElapsedMillis: Long,
        updateIntervalMillis: Long
    ): Boolean {
        val evidenceAgeMillis = nowWallMillis - estimateUpdatedAtMillis
        if (evidenceAgeMillis !in 0..WIFI_MAX_CACHE_AGE_MS) return false
        if (!fromCache) return true
        return shouldHoldLastRadioMockFix(
            lastConfirmedAtElapsedMillis,
            nowElapsedMillis,
            updateIntervalMillis
        )
    }

    fun mockHoldWindowMillis(updateIntervalMillis: Long): Long {
        val interval = updateIntervalMillis.coerceIn(1_000L, 30_000L)
        return maxOf(15_000L, interval * 2L).coerceAtMost(60_000L)
    }

    /**
     * If the service stops receiving/publishing positions, do not leave the last mock coordinate
     * active indefinitely. Allow several update periods and a floor for Android provider jitter.
     */
    fun mockPublicationTimeoutMillis(updateIntervalMillis: Long): Long {
        val interval = updateIntervalMillis.coerceIn(1_000L, 30_000L)
        return maxOf(30_000L, interval * 3L).coerceAtMost(90_000L)
    }

    fun shouldHoldLastRadioMockFix(
        lastConfirmedAtMillis: Long,
        nowMillis: Long,
        updateIntervalMillis: Long
    ): Boolean {
        if (lastConfirmedAtMillis <= 0L || nowMillis < lastConfirmedAtMillis) return false
        return nowMillis - lastConfirmedAtMillis <= mockHoldWindowMillis(updateIntervalMillis)
    }

    fun mockAccuracyWithAge(baseAccuracyMeters: Float, ageMillis: Long): Float {
        val base = baseAccuracyMeters.takeIf { it.isFinite() && it > 0f } ?: 100f
        val ageSeconds = ageMillis.coerceAtLeast(0L) / 1_000f
        return (base + ageSeconds * (WIFI_STALE_DRIFT_METERS_PER_SECOND.toFloat()))
            .coerceIn(1f, MAX_MOCK_ACCURACY_METERS)
    }
}
