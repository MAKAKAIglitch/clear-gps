package org.cleargps

/** Conservative, bounded trust weighting for local data sources. */
internal object RadioSourceTrustPolicy {
    const val CELL_ONLY_LOCAL_FINGERPRINT_WEIGHT = 0.35
    const val CELL_ONLY_BEACONDB_WEIGHT = 0.30
    const val BEACONDB_MIXED_RADIO_WEIGHT = 0.85

    fun normalizeWeight(value: Double): Double =
        if (value.isFinite()) value.coerceIn(0.0, 1.0) else 0.0

    /**
     * A historical cell-only fingerprint is a handset-position sample, but it is still
     * weaker evidence than a multi-radio fingerprint. Keep it identifiable in fusion.
     */
    fun classifyLocalFingerprint(matchedRadioTypes: Set<String>): Pair<String, Double> =
        if (isCellOnly(matchedRadioTypes)) {
            "local-cell-fingerprint" to CELL_ONLY_LOCAL_FINGERPRINT_WEIGHT
        } else {
            "local" to 1.0
        }

    /**
     * BeaconDB may return a fix based only on cell identifiers. Do not give that result
     * the same trust as a response supported by multiple radio technologies.
     */
    fun beaconDbTrustWeight(matchedRadioTypes: Set<String>): Double =
        if (isCellOnly(matchedRadioTypes)) {
            CELL_ONLY_BEACONDB_WEIGHT
        } else {
            BEACONDB_MIXED_RADIO_WEIGHT
        }

    private fun isCellOnly(matchedRadioTypes: Set<String>): Boolean =
        matchedRadioTypes.isNotEmpty() && matchedRadioTypes.all { it == "cell" }

    /**
     * Converts a source's stated accuracy into effective accuracy.
     * A zero-weight source contributes no fix; callers must exclude it before calling this method.
     */
    fun effectiveAccuracy(accuracyMeters: Double, weight: Double): Double {
        require(accuracyMeters.isFinite() && accuracyMeters > 0.0)
        val normalized = normalizeWeight(weight)
        require(normalized > 0.0)
        return (accuracyMeters / normalized.coerceAtLeast(0.01)).coerceAtMost(1_000_000.0)
    }
}
