package org.cleargps

/**
 * Conservative helpers for partial CellInfo fingerprints. Physical cell IDs are reusable,
 * so operator inference is allowed only from one unambiguous registered PLMN in this snapshot.
 */
internal object CellEnvironmentIdentityPolicy {
    fun inferUniqueRegisteredPlmn(plmns: Collection<Pair<String, String>>): String? {
        val valid = plmns.mapNotNull { (rawMcc, rawMnc) ->
            val mcc = rawMcc.trim()
            val mnc = rawMnc.trim()
            if (mcc.matches(Regex("^[0-9]{3}$")) && mnc.matches(Regex("^[0-9]{2,3}$"))) {
                "$mcc:$mnc"
            } else null
        }.distinct()
        return valid.singleOrNull()
    }

    fun resolveUnknownOperator(identifier: String, inferredPlmn: String?): String {
        if (inferredPlmn == null || !identifier.startsWith("env:")) return identifier
        return identifier.replace(":operator-unknown:", ":$inferredPlmn:")
    }

    /**
     * Weak partial-cell RSSI is noisy and should contribute less to a fingerprint score.
     * It is not discarded: even at -130 dBm it retains a 0.25 identity-evidence floor.
     */
    fun rssiReliability(type: String, identifier: String, rssi: Int): Double {
        if (type != "cell" || !identifier.startsWith("env:", ignoreCase = true)) return 1.0
        if (rssi !in -160..0) return 0.25
        return (0.25 + ((rssi + 125.0) / 15.0) * 0.75).coerceIn(0.25, 1.0)
    }
}
