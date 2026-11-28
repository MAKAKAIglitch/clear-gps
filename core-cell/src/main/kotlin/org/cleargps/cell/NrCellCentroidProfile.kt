package org.cleargps.cell

/** NR/5G-only profile. Uses SS-RSRP, SS-RSRQ and SS-SINR metrics. */
object NrCellCentroidProfile {
    const val PROFILE_ID = "cell-nr-5g-centroid"

    data class Anchor(
        val identity: CellIdentity,
        val siteId: Long,
        val latitude: Double,
        val longitude: Double,
        val coordinateUncertaintyMeters: Double,
        val siteConfidence: Double,
        val lockedByUser: Boolean,
        val ssRsrpDbm: Int,
        val ssRsrqDb: Int? = null,
        val ssSinrDb: Int? = null,
        /** NR TA command index (0..3846); the Android method name says micros, not its unit. */
        val timingAdvanceCommandIndex: Int? = null
    )

    fun estimate(input: List<Anchor>): CellTechnologyCentroidEstimate? {
        val geometryAnchors = input.mapNotNull { anchor ->
            if (anchor.identity.technology != CellTechnology.NR ||
                anchor.ssRsrpDbm !in -156..-31 ||
                (anchor.ssRsrqDb != null && anchor.ssRsrqDb !in -43..20) ||
                (anchor.ssSinrDb != null && anchor.ssSinrDb !in -23..40) ||
                (anchor.timingAdvanceCommandIndex != null &&
                    anchor.timingAdvanceCommandIndex !in 0..3_846)
            ) return@mapNotNull null

            val rsrpQuality = ((anchor.ssRsrpDbm + 156.0) / 125.0).coerceIn(0.0, 1.0)
            val rsrqQuality = anchor.ssRsrqDb?.let {
                ((it + 43.0) / 63.0).coerceIn(0.0, 1.0)
            }
            val sinrQuality = anchor.ssSinrDb?.let {
                ((it + 23.0) / 63.0).coerceIn(0.0, 1.0)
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
            technology = CellTechnology.NR,
            profileId = PROFILE_ID,
            anchors = geometryAnchors
        )
    }
}
