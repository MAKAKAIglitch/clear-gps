package org.cleargps

import org.cleargps.core.SavedRiskZone
import org.cleargps.core.ZoneGeometry
import org.cleargps.core.ZonePoint
import org.cleargps.core.ZonePurpose

/** Blocks BeaconDB lookups and cached results in privacy zones. Unknown position fails closed. */
internal object BeaconDbPrivacyZonePolicy {
    fun blocksLookup(
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Double?,
        enabledZones: List<SavedRiskZone>
    ): Boolean {
        if (enabledZones.isEmpty()) return false
        if (latitude == null || longitude == null ||
            !latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return true
        if (enabledZones.any { zone ->
                zone.purpose != ZonePurpose.PRIVACY || zone.points.size < 3 ||
                    zone.points.any {
                        !it.latitude.isFinite() || it.latitude !in -90.0..90.0 ||
                            !it.longitude.isFinite() || it.longitude !in -180.0..180.0
                    }
            }
        ) return true
        if (accuracyMeters != null &&
            (!accuracyMeters.isFinite() || accuracyMeters !in 0.0..50_000.0)
        ) return true
        val accuracy = accuracyMeters ?: 0.0
        val point = ZonePoint(latitude, longitude)
        return enabledZones.any { ZoneGeometry.contains(point, it.points, accuracy) }
    }
}
