package org.cleargps

import android.content.Context
import android.content.SharedPreferences
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Process-wide and restart-persistent guard for every BeaconDB HTTP lookup path.
 * It stores request timestamps, cooldown deadlines and failure counters; no radio identifiers or coordinates.
 */
internal object BeaconDbRequestThrottle {
    const val MAX_REQUESTS_PER_MINUTE = 4
    const val WINDOW_MILLIS = 60_000L
    const val MIN_INTERVAL_MILLIS = 15_000L

    private const val PREFS_NAME = "beacondb_request_throttle"
    private const val KEY_REQUEST_TIMESTAMPS = "request_timestamps"
    private const val KEY_RATE_LIMIT_UNTIL = "rate_limit_until"
    private const val KEY_RATE_LIMIT_STREAK = "rate_limit_streak"
    private const val KEY_TRANSIENT_UNTIL = "transient_until"
    private const val KEY_TRANSIENT_STREAK = "transient_streak"
    private val fallbackBackoffMillis = longArrayOf(60_000L, 5L * 60_000L, 15L * 60_000L)

    data class Decision(
        val allowed: Boolean,
        val retryAfterMillis: Long = 0L,
        val reason: String = ""
    )

    @Synchronized
    fun tryAcquire(context: Context, nowMillis: Long = System.currentTimeMillis()): Decision {
        if (nowMillis <= 0L) return Decision(false, MIN_INTERVAL_MILLIS, "invalid_clock")
        val preferences = preferences(context)
        val timestamps = readTimestamps(preferences)
        val futureTimestamp = timestamps.filter { it > nowMillis }.maxOrNull()
        if (futureTimestamp != null) {
            return Decision(
                false,
                safeAdd(safeDifference(futureTimestamp, nowMillis), MIN_INTERVAL_MILLIS),
                "clock_changed"
            )
        }

        val recent = timestamps
            .filter { it <= nowMillis && nowMillis - it < WINDOW_MILLIS }
            .sorted()
        val cooldownUntil = maxOf(
            preferences.getLong(KEY_RATE_LIMIT_UNTIL, 0L),
            preferences.getLong(KEY_TRANSIENT_UNTIL, 0L)
        )
        if (cooldownUntil > nowMillis) {
            return Decision(false, cooldownUntil - nowMillis, "server_or_network_cooldown")
        }

        val nextByInterval = recent.lastOrNull()?.let { safeAdd(it, MIN_INTERVAL_MILLIS) } ?: 0L
        val nextByWindow = if (recent.size >= MAX_REQUESTS_PER_MINUTE) {
            safeAdd(recent.first(), WINDOW_MILLIS)
        } else 0L
        val nextAllowedAt = maxOf(nextByInterval, nextByWindow)
        if (nextAllowedAt > nowMillis) {
            return Decision(false, nextAllowedAt - nowMillis, "request_rate")
        }

        val updated = (recent + nowMillis).takeLast(MAX_REQUESTS_PER_MINUTE)
        val saved = preferences.edit()
            .putString(KEY_REQUEST_TIMESTAMPS, updated.joinToString(","))
            .commit()
        return if (saved) Decision(true) else {
            Decision(false, MIN_INTERVAL_MILLIS, "persistence_failed")
        }
    }

    @Synchronized
    fun recordRateLimit(
        context: Context,
        retryAfterHeader: String?,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val preferences = preferences(context)
        val providerDelay = parseRetryAfterMillis(retryAfterHeader, nowMillis)
        val streak = preferences.getInt(KEY_RATE_LIMIT_STREAK, 0) + 1
        val waitMillis = if (providerDelay != null) {
            providerDelay
        } else {
            fallbackBackoffMillis[(streak - 1).coerceIn(0, fallbackBackoffMillis.lastIndex)]
        }
        val editor = preferences.edit()
            .putLong(KEY_RATE_LIMIT_UNTIL, safeAdd(nowMillis, waitMillis))
        editor.putInt(KEY_RATE_LIMIT_STREAK, if (providerDelay != null) 0 else streak).commit()
    }

    @Synchronized
    fun recordTransientFailure(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val preferences = preferences(context)
        val streak = preferences.getInt(KEY_TRANSIENT_STREAK, 0) + 1
        val waitMillis = fallbackBackoffMillis[(streak - 1).coerceIn(0, fallbackBackoffMillis.lastIndex)]
        preferences.edit()
            .putInt(KEY_TRANSIENT_STREAK, streak)
            .putLong(KEY_TRANSIENT_UNTIL, safeAdd(nowMillis, waitMillis))
            .commit()
    }

    @Synchronized
    fun recordSuccess(context: Context) {
        preferences(context).edit()
            .remove(KEY_RATE_LIMIT_UNTIL)
            .remove(KEY_RATE_LIMIT_STREAK)
            .remove(KEY_TRANSIENT_UNTIL)
            .remove(KEY_TRANSIENT_STREAK)
            .commit()
    }

    internal fun parseRetryAfterMillis(header: String?, nowMillis: Long): Long? {
        val value = header?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val seconds = value.toLongOrNull()
        if (seconds != null) {
            if (seconds < 0L) return null
            return if (seconds > Long.MAX_VALUE / 1_000L) Long.MAX_VALUE else seconds * 1_000L
        }
        val targetMillis = runCatching {
            ZonedDateTime.parse(value, DateTimeFormatter.RFC_1123_DATE_TIME)
                .toInstant()
                .toEpochMilli()
        }.getOrNull() ?: return null
        return (targetMillis - nowMillis).coerceAtLeast(0L)
    }

    @Synchronized
    internal fun clearForTests(context: Context) {
        preferences(context).edit().clear().commit()
    }

    private fun preferences(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun readTimestamps(preferences: SharedPreferences): List<Long> =
        preferences.getString(KEY_REQUEST_TIMESTAMPS, null)
            ?.split(',')
            ?.mapNotNull { it.toLongOrNull()?.takeIf { timestamp -> timestamp > 0L } }
            .orEmpty()

    private fun safeAdd(left: Long, right: Long): Long =
        if (right > 0L && left > Long.MAX_VALUE - right) Long.MAX_VALUE else left + right

    private fun safeDifference(later: Long, earlier: Long): Long =
        if (later < earlier) 0L else later - earlier
}
