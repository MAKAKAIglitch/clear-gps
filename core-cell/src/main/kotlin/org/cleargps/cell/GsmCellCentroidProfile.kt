package org.cleargps.cell

import kotlin.math.exp

/** GSM/2G-only profile. Uses GSM RSSI; timing advance stays in native symbol units. */
object GsmCellCentroidProfile {
    const val PROFILE_ID = "cell-gsm-2g-centroid"
    private const val RSSI_MIN_DBM = -113.0
    private const val RSSI_MAX_DBM = -51.0

    data class Anchor(
        val identity: CellIdentity,
        val siteId: Long,
        val latitude: Double,
        val longitude: Double,
        val coordinateUncertaintyMeters: Double,
        val siteConfidence: Double,
        val lockedByUser: Boolean,
        val rssiDbm: Int,
        /** Android GSM timing advance (0..219 symbols); retained, never treated as metres. */
        val timingAdvanceSymbols: Int? = null
    )

    fun estimate(input: List<Anchor>): CellTechnologyCentroidEstimate? {
        val geometryAnchors = input.mapNotNull { anchor ->
            if (anchor.identity.technology != CellTechnology.GSM ||
                anchor.rssiDbm !in -113..-51 ||
                (anchor.timingAdvanceSymbols != null && anchor.timingAdvanceSymbols !in 0..219)
            ) return@mapNotNull null

            val normalizedRssi = ((anchor.rssiDbm - RSSI_MIN_DBM) /
                (RSSI_MAX_DBM - RSSI_MIN_DBM)).coerceIn(0.0, 1.0)
            val signalWeight = 0.55 + 1.10 * normalizedRssi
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
            technology = CellTechnology.GSM,
            profileId = PROFILE_ID,
            anchors = geometryAnchors
        )
    }
}
