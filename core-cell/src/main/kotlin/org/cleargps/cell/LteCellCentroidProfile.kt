package org.cleargps.cell

/** LTE/4G-only profile. Uses LTE RSRP, RSRQ and SINR scales, not GSM/WCDMA metrics. */
object LteCellCentroidProfile {
    const val PROFILE_ID = "cell-lte-4g-centroid"

    data class Anchor(
        val identity: CellIdentity,
        val siteId: Long,
        val latitude: Double,
        val longitude: Double,
        val coordinateUncertaintyMeters: Double,
        val siteConfidence: Double,
        val lockedByUser: Boolean,
        val rsrpDbm: Int,
        val rsrqDb: Int? = null,
        val sinrDb: Int? = null,
        /** LTE TA command index (0..1282); retained in native units, not converted here. */
        val timingAdvanceCommandIndex: Int? = null
    )

    fun estimate(input: List<Anchor>): CellTechnologyCentroidEstimate? {
        val geometryAnchors = input.mapNotNull { anchor ->
            if (anchor.identity.technology != CellTechnology.LTE ||
                anchor.rsrpDbm !in -140..-43 ||
                (anchor.rsrqDb != null && anchor.rsrqDb !in -60..30) ||
                (anchor.sinrDb != null && anchor.sinrDb !in -20..30) ||
                (anchor.timingAdvanceCommandIndex != null &&
                    anchor.timingAdvanceCommandIndex !in 0..1_282)
            ) return@mapNotNull null

            val rsrpQuality = ((anchor.rsrpDbm + 140.0) / 97.0).coerceIn(0.0, 1.0)
            val rsrqQuality = anchor.rsrqDb?.let {
                ((it + 20.0) / 17.0).coerceIn(0.0, 1.0)
            }
            val sinrQuality = anchor.sinrDb?.let {
                ((it + 20.0) / 50.0).coerceIn(0.0, 1.0)
            }
            val signalWeight = 0.60 + 0.85 * rsrpQuality +
                (rsrqQuality?.let { 0.35 * it } ?: 0.0) +
                (sinrQuality?.let { 0.25 * it } ?: 0.0)
            CellCentroidAnchor(
                identity = anchor.identity,
                siteId = anchor.siteId,
                latitude = anchor.latitude,
                longitude = anchor.longitude,
                coordinateUncertaintyMeters = anchor.coordinateUncertaintyMeters,
                siteConfidence = anchor.siteConfidence,
                lockedByUser = anchor.lockedByUser,
                signalWeight = signalWeight
            )
        }
        return CellCentroidGeometry.estimate(
            technology = CellTechnology.LTE,
            profileId = PROFILE_ID,
            anchors = geometryAnchors
        )
    }
}
