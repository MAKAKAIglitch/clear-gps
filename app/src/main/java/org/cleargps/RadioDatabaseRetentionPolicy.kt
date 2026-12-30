package org.cleargps

/** Detailed observation history cap. Unlimited removes the app-level cap, not device limits. */
internal object RadioDatabaseRetentionPolicy {
    const val DEFAULT_LIMIT = 450_000
    const val UNLIMITED_LIMIT = -1
    const val MAX_LIMIT = DEFAULT_LIMIT
    // Retain legacy custom caps for API/backward compatibility; the UI exposes the two requested modes.
    val LIMIT_OPTIONS = listOf(5_000, 10_000, 20_000, 50_000, 100_000, 250_000, DEFAULT_LIMIT, UNLIMITED_LIMIT)
    val MODE_OPTIONS = listOf(DEFAULT_LIMIT, UNLIMITED_LIMIT)

    fun normalizeLimit(requested: Int): Int =
        LIMIT_OPTIONS.firstOrNull { it == requested } ?: DEFAULT_LIMIT

    fun isUnlimited(requestedLimit: Int): Boolean = normalizeLimit(requestedLimit) == UNLIMITED_LIMIT

    fun recordsToDelete(currentCount: Int, requestedLimit: Int): Int {
        if (isUnlimited(requestedLimit)) return 0
        return (currentCount.coerceAtLeast(0) - normalizeLimit(requestedLimit)).coerceAtLeast(0)
    }

    fun label(requestedLimit: Int): String = when (normalizeLimit(requestedLimit)) {
        5_000 -> "5 тыс."
        10_000 -> "10 тыс."
        20_000 -> "20 тыс."
        50_000 -> "50 тыс."
        100_000 -> "100 тыс."
        250_000 -> "250 тыс."
        UNLIMITED_LIMIT -> "Без лимита"
        else -> "450 тыс."
    }
}
