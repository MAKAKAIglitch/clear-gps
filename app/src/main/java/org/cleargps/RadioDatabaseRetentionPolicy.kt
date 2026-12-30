package org.cleargps

/** Detailed observation history cap. Unlimited removes the app-level cap, not device limits. */
internal object RadioDatabaseRetentionPolicy {
    const val DEFAULT_LIMIT = 450_000
    const val UNLIMITED_LIMIT = -1
    const val MAX_LIMIT = DEFAULT_LIMIT
    val LIMIT_OPTIONS = listOf(DEFAULT_LIMIT, UNLIMITED_LIMIT)

    fun normalizeLimit(requested: Int): Int = when (requested) {
        UNLIMITED_LIMIT -> UNLIMITED_LIMIT
        DEFAULT_LIMIT -> DEFAULT_LIMIT
        else -> DEFAULT_LIMIT
    }

    fun isUnlimited(requestedLimit: Int): Boolean = normalizeLimit(requestedLimit) == UNLIMITED_LIMIT

    fun recordsToDelete(currentCount: Int, requestedLimit: Int): Int {
        if (isUnlimited(requestedLimit)) return 0
        return (currentCount.coerceAtLeast(0) - DEFAULT_LIMIT).coerceAtLeast(0)
    }

    fun label(requestedLimit: Int): String =
        if (isUnlimited(requestedLimit)) "Без лимита" else "450 тыс."
}
