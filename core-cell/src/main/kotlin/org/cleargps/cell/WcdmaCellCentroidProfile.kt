package org.cleargps.cell

/** WCDMA/3G-only profile. RSCP is primary; Ec/No contributes radio-quality weighting. */
object WcdmaCellCentroidProfile {
    const val PROFILE_ID = "cell-wcdma-3g-centroid"

    data class Anchor(
        val identity: CellIdentity,
        val siteId: Long,
        val latitude: Double,
        val longitude: Double,
        val coordinateUncertaintyMeters: Double,
        val siteConfidence: Double,
        val lockedByUser: Boolean,
        val rscpDbm: Int,
        val ecNoDb: Int? = null
    )

    fun estimate(input: List<Anchor>): CellTechnologyCentroidEstimate? {
        val geometryAnchors = input.mapNotNull { anchor ->
            if (anchor.identity.technology != CellTechnology.WCDMA ||
                anchor.rscpDbm !in -120..-24 ||
                (anchor.ecNoDb != null && anchor.ecNoDb !in -24..1)
            ) return@mapNotNull null

            val rscpQuality = ((anchor.rscpDbm + 120.0) / 96.0).coerceIn(0.0, 1.0)
            val ecNoQuality = anchor.ecNoDb?.let {
                ((it + 24.0) / 25.0).coerceIn(0.0, 1.0)
            }
            val signalWeight = 0.60 + 0.95 * rscpQuality +
                (ecNoQuality?.let { 0.45 * it } ?: 0.0)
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
            technology = CellTechnology.WCDMA,
            profileId = PROFILE_ID,
            anchors = geometryAnchors
        )
    }
}
