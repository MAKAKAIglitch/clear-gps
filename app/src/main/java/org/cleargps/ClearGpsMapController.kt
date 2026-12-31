package org.cleargps

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.RectF
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.location.Location
import android.net.Uri
import android.view.animation.DecelerateInterpolator
import org.cleargps.core.SavedRiskZone
import org.cleargps.core.ZonePurpose
import org.cleargps.core.ZonePoint
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.TransitionOptions
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.abs

data class MapCoordinate(val latitude: Double, val longitude: Double)
enum class MapTapMode { NONE, PLACE_ANCHOR, PLACE_TRANSMITTER, DRAW_ZONE }

class ClearGpsMapController {
    private var attachedMapView: MapView? = null
    private var map: MapLibreMap? = null
    private var mapClickListener: MapLibreMap.OnMapClickListener? = null
    private var locationSource: GeoJsonSource? = null
    private var vehicleLocationSource: GeoJsonSource? = null
    private var vehicleAccuracySource: GeoJsonSource? = null
    private var calculatedLocationSource: GeoJsonSource? = null
    private var calculatedAccuracySource: GeoJsonSource? = null
    private var accuracySource: GeoJsonSource? = null
    private var anchorSource: GeoJsonSource? = null
    private var polygonSource: GeoJsonSource? = null
    private var privacyPolygonSource: GeoJsonSource? = null
    private var privacyLineSource: GeoJsonSource? = null
    private var lineSource: GeoJsonSource? = null
    private var inertialTrailSource: GeoJsonSource? = null
    private var inertialTrailCoordinates: List<MapCoordinate> = emptyList()
    private var zonePointsSource: GeoJsonSource? = null
    private var zoneLabelsSource: GeoJsonSource? = null
    private var selectedPointCenterSource: GeoJsonSource? = null
    private var selectedPointAccuracySource: GeoJsonSource? = null
    private var observationPointsSource: GeoJsonSource? = null
    private var selectedObservationSource: GeoJsonSource? = null
    private var radioPointsSource: GeoJsonSource? = null
    /** Cached map-only marker data; excludes scan fields that do not affect map geometry. */
    private var radioMapMarkers: List<WifiMapMarker> = emptyList()
    private data class CellSiteMapFeatureKey(
        val id: Long,
        val latitude: Double,
        val longitude: Double,
        val memberCount: Int,
        val confidenceScore: Double,
        val lockedByUser: Boolean
    )
    private var cellSiteMapFeatureKeys: List<CellSiteMapFeatureKey> = emptyList()
    private var cachedRadioMapFeatures: List<Feature> = emptyList()
    private var allRadioMapFeatures: List<Feature> = emptyList()
    private var cachedCellSiteMapFeatures: List<Feature> = emptyList()
    private var radioFeaturesDirty = true
    private var cellSiteFeaturesDirty = true
    private var radioSourceNeedsUpdate = true
    private var beaconDbSource: GeoJsonSource? = null
    private var beaconDbAccuracySource: GeoJsonSource? = null
    private var openCellIdSource: GeoJsonSource? = null
    private var cellSiteUncertaintySource: GeoJsonSource? = null
    private var cellSiteSectorsSource: GeoJsonSource? = null
    private var openStreetMapStructuresSource: GeoJsonSource? = null
    private var layerVisibility: MapLayerVisibility = MapLayerVisibility()
    private var beaconDbCoordinate: MapCoordinate? = null
    private var beaconDbAccuracyMeters: Double? = null
    private var openCellIdCoordinates: List<MapCoordinate> = emptyList()
    private var primaryLocation: MapCoordinate? = null
    private var vehicleLocation: MapCoordinate? = null
    private var vehicleAccuracyMeters: Double? = null
    private var calculatedLocation: MapCoordinate? = null
    /** Radio-estimate position and uncertainty currently displayed by the map animator. */
    private var displayedCalculatedLocation: MapCoordinate? = null
    private var calculatedAccuracyMeters: Double? = null
    private var displayedCalculatedAccuracyMeters: Double? = null
    private var calculatedLocationAnimator: ValueAnimator? = null
    /** Latest Android-reported horizontal accuracy, in metres. */
    private var primaryAccuracyMeters: Double? = null
    /** Displayed radius is animated toward the latest measured accuracy. */
    private var displayedAccuracyMeters: Double? = null
    private var accuracyAnimator: ValueAnimator? = null
    private var manualAnchor: ManualAnchor? = null
    private var savedZones: List<SavedRiskZone> = emptyList()
    private var draftZone: List<ZonePoint> = emptyList()
    private var radioPoints: List<RadioPointRecord> = emptyList()
    private var cellSites: List<CellSiteRecord> = emptyList()
    private var cellSiteSectors: List<CellSiteSectorRecord> = emptyList()
    private var openStreetMapStructures: List<OpenStreetMapCellSiteObject> = emptyList()
    private var selectedObservations: List<RadioPointObservation> = emptyList()
    private var selectedObservationId: Long? = null
    private var selectedEvidenceCenter: RadioPointCenter? = null
    private var zoneAnimator: ValueAnimator? = null
    private var animatingZoneId: String? = null
    private var zoneAnimationProgress = 1f
    private var tapMode: MapTapMode = MapTapMode.NONE
    private var mapReady = false
    private var cameraInitialized = false
    private data class PendingCameraFocus(val coordinate: MapCoordinate, val zoom: Double)
    private data class PendingCameraFit(
        val coordinates: List<MapCoordinate>,
        val paddingPx: Int,
        val durationMs: Int
    )
    private var pendingCameraFocus: PendingCameraFocus? = null
    private var pendingCameraFit: PendingCameraFit? = null
    private var viewportTopPaddingPx = 0
    private var viewportBottomPaddingPx = 0
    private var darkMode = false
    private var offlineMode = false
    private var satelliteMode = false
    private var esriApiKey: String? = null
    private var hybridMode = false
    private var showRadioPoints = true
    var onMapTap: ((Double, Double) -> Boolean)? = null
    var onPrimaryLocationTap: ((MapCoordinate, Double?) -> Unit)? = null
    /** Multi-hit callback for overlapping radio records; the legacy callback remains supported. */
    var onRadioPointsTap: ((List<Long>) -> Unit)? = null
    var onRadioPointTap: ((Long) -> Unit)? = null
    var onObservationTap: ((Long) -> Unit)? = null
    var onZoneTap: ((String) -> Unit)? = null
    var onCellSiteTap: ((Long) -> Unit)? = null

    fun attach(
        mapView: MapView, context: Context,
        initialDarkMode: Boolean = false, initialOfflineMode: Boolean = false
    ) {
        attachedMapView = mapView
        mapView.isVerticalScrollBarEnabled = false
        mapView.isHorizontalScrollBarEnabled = false
        mapReady = false
        darkMode = initialDarkMode
        offlineMode = initialOfflineMode
        // MapLibre initializes asynchronously; paint the native surface before its first frame.
        mapView.setBackgroundColor(
            Color.parseColor(if (darkMode) MAP_BACKGROUND_DARK else MAP_BACKGROUND_LIGHT)
        )
        mapView.addOnDidFinishLoadingStyleListener {
            DiagnosticLogStore.log(context, "MAP", "MapLibre style loaded successfully")
        }
        mapView.addOnDidFailLoadingMapListener {
            // MapLibre's error may contain complete resource URLs, so never persist it.
            DiagnosticLogStore.log(
                context,
                "MAP",
                "MapLibre reported a map/style loading failure; error details redacted",
                "WARN"
            )
        }
        mapView.getMapAsync { mapObject ->
            if (attachedMapView !== mapView) return@getMapAsync
            map = mapObject
            applyStyle()
            val clickListener = MapLibreMap.OnMapClickListener { point ->
                if (tapMode != MapTapMode.NONE) {
                    onMapTap?.invoke(point.latitude, point.longitude) ?: false
                } else {
                    val screenPoint = mapObject.projection.toScreenLocation(point)
                    val density = context.resources.displayMetrics.density
                        .takeIf { it.isFinite() && it > 0f } ?: 1f
                    val hitRadiusPx = MapPointHitTestPolicy.MIN_TARGET_SIZE_DP * density / 2f
                    val hitBounds = RectF(
                        screenPoint.x - hitRadiusPx,
                        screenPoint.y - hitRadiusPx,
                        screenPoint.x + hitRadiusPx,
                        screenPoint.y + hitRadiusPx
                    )

                    val positionMarkerHit = run {
                        val markerFeatures = try {
                            mapObject.queryRenderedFeatures(
                                hitBounds,
                                LOCATION_DOT_LAYER, LOCATION_HALO_LAYER, CALCULATED_DOT_LAYER
                            )
                        } catch (_: Exception) {
                            emptyList()
                        }
                        markerFeatures.mapNotNull { feature ->
                            val geometry = feature.geometry() as? Point ?: return@mapNotNull null
                            val coordinate = MapCoordinate(geometry.latitude(), geometry.longitude())
                            val projected = mapObject.projection.toScreenLocation(
                                LatLng(coordinate.latitude, coordinate.longitude)
                            )
                            val dx = projected.x - screenPoint.x
                            val dy = projected.y - screenPoint.y
                            if (abs(dx) > hitRadiusPx || abs(dy) > hitRadiusPx) return@mapNotNull null
                            val accuracy = when {
                                primaryLocation == coordinate -> primaryAccuracyMeters
                                else -> calculatedAccuracyMeters
                            }
                            Triple(coordinate, accuracy, dx * dx + dy * dy)
                        }.minByOrNull { it.third }?.let { hit ->
                            onPrimaryLocationTap?.invoke(hit.first, hit.second)
                            true
                        } ?: false
                    }
                    if (positionMarkerHit) {
                        true
                    } else {
                    // Clusters take priority over individual features and expand around the
                    // cluster's actual center, not around the user's finger offset.
                    val clusterLayers = listOf(
                        radioPointsSource to RADIO_CLUSTERS_LAYER,
                        openCellIdSource to OPENCELLID_CLUSTERS_LAYER,
                        observationPointsSource to OBSERVATION_CLUSTERS_LAYER,
                        openStreetMapStructuresSource to OPENSTREETMAP_STRUCTURES_CLUSTERS_LAYER
                    )
                    var nearestClusterSource: GeoJsonSource? = null
                    var nearestClusterFeature: Feature? = null
                    var nearestClusterCoordinate: LatLng? = null
                    var nearestClusterDistanceSquared = Float.POSITIVE_INFINITY
                    for ((source, layerId) in clusterLayers) {
                        if (source == null) continue
                        val renderedClusters = try {
                            mapObject.queryRenderedFeatures(hitBounds, layerId)
                        } catch (_: Exception) {
                            emptyList()
                        }
                        for (feature in renderedClusters) {
                            val geometry = feature.geometry() as? Point ?: continue
                            val coordinate = LatLng(geometry.latitude(), geometry.longitude())
                            val projected = mapObject.projection.toScreenLocation(coordinate)
                            val dx = projected.x - screenPoint.x
                            val dy = projected.y - screenPoint.y
                            val distanceSquared = dx * dx + dy * dy
                            if (abs(dx) <= hitRadiusPx && abs(dy) <= hitRadiusPx &&
                                distanceSquared < nearestClusterDistanceSquared
                            ) {
                                nearestClusterSource = source
                                nearestClusterFeature = feature
                                nearestClusterCoordinate = coordinate
                                nearestClusterDistanceSquared = distanceSquared
                            }
                        }
                    }

                    if (nearestClusterFeature != null && nearestClusterCoordinate != null) {
                        val expansionZoom = try {
                            nearestClusterSource?.getClusterExpansionZoom(nearestClusterFeature!!)
                        } catch (_: Exception) {
                            null
                        }
                        if (expansionZoom != null) {
                            mapObject.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(
                                    nearestClusterCoordinate!!,
                                    (expansionZoom.toDouble() + 0.5).coerceAtMost(20.0)
                                )
                            )
                        }
                        true
                    } else {
                        val cellSiteFeatures = try {
                            mapObject.queryRenderedFeatures(hitBounds, CELL_SITES_LAYER)
                        } catch (_: Exception) { emptyList() }
                        val nearestCellSite = cellSiteFeatures.mapNotNull { feature ->
                            val siteId = feature.getStringProperty("siteId")?.toLongOrNull()
                                ?: return@mapNotNull null
                            val geometry = feature.geometry() as? Point ?: return@mapNotNull null
                            val projected = mapObject.projection.toScreenLocation(
                                LatLng(geometry.latitude(), geometry.longitude())
                            )
                            val dx = projected.x - screenPoint.x
                            val dy = projected.y - screenPoint.y
                            if (abs(dx) > hitRadiusPx || abs(dy) > hitRadiusPx) null
                            else siteId to (dx * dx + dy * dy)
                        }.minByOrNull { it.second }
                        if (nearestCellSite != null) {
                            onCellSiteTap?.invoke(nearestCellSite.first)
                            true
                        } else {
                        val observationFeatures = try {
                            mapObject.queryRenderedFeatures(hitBounds, OBSERVATION_POINTS_LAYER, SELECTED_OBSERVATION_LAYER)
                        } catch (_: Exception) { emptyList() }
                        val nearestObservation = observationFeatures.mapNotNull { feature ->
                            val id = feature.getStringProperty("observationId")?.toLongOrNull()
                                ?: return@mapNotNull null
                            val geometry = feature.geometry() as? Point ?: return@mapNotNull null
                            val projected = mapObject.projection.toScreenLocation(LatLng(geometry.latitude(), geometry.longitude()))
                            val dx = projected.x - screenPoint.x
                            val dy = projected.y - screenPoint.y
                            if (abs(dx) > hitRadiusPx || abs(dy) > hitRadiusPx) null else id to (dx * dx + dy * dy)
                        }.minByOrNull { it.second }
                        if (nearestObservation != null) {
                            onObservationTap?.invoke(nearestObservation.first)
                            true
                        } else {
                            val renderedPoints = try {
                                mapObject.queryRenderedFeatures(hitBounds, WIFI_POINTS_LAYER, CELL_POINTS_LAYER, BLE_POINTS_LAYER)
                            } catch (_: Exception) { emptyList() }
                            val candidates = renderedPoints.flatMap { feature ->
                                val pointIds = feature.getStringProperty("pointIds")
                                    ?.split(",")
                                    ?.mapNotNull { it.toLongOrNull() }
                                    ?.filter { it > 0L }
                                    ?.distinct()
                                    ?.takeIf { it.isNotEmpty() }
                                    ?: feature.getStringProperty("pointId")?.toLongOrNull()
                                        ?.takeIf { it > 0L }?.let(::listOf)
                                    ?: return@flatMap emptyList()
                                val geometry = feature.geometry() as? Point ?: return@flatMap emptyList()
                                val projected = mapObject.projection.toScreenLocation(
                                    LatLng(geometry.latitude(), geometry.longitude())
                                )
                                pointIds.map { pointId ->
                                    MapPointHitCandidate(pointId, projected.x, projected.y)
                                }
                            }
                            val selection = MapPointHitTestPolicy.selectNearest(candidates, screenPoint.x, screenPoint.y, density)
                            val ids = selection?.pointIds.orEmpty()
                            if (ids.isNotEmpty()) {
                                val multiHit = onRadioPointsTap
                                if (multiHit != null) multiHit(ids) else onRadioPointTap?.invoke(ids.first())
                                true
                            } else {
                                val zoneFeatures = try {
                                    mapObject.queryRenderedFeatures(hitBounds, ZONE_LABEL_LAYER, POLYGON_LAYER)
                                } catch (_: Exception) { emptyList() }
                                val zoneId = zoneFeatures.firstNotNullOfOrNull {
                                    it.getStringProperty("zoneId")?.takeIf(String::isNotBlank)
                                }
                                if (zoneId != null) {
                                    onZoneTap?.invoke(zoneId)
                                    true
                                } else false
                            }
                        }
                        }
                    }
                    }
                }
            }
            mapClickListener = clickListener
            mapObject.addOnMapClickListener(clickListener)
        }
    }

    fun detach(mapView: MapView) {
        if (attachedMapView !== mapView) return
        cancelCalculatedLocationAnimation()
        cancelAccuracyAnimation()
        cancelZoneAnimation()
        val mapObject = map
        val clickListener = mapClickListener
        if (mapObject != null && clickListener != null) {
            try {
                mapObject.removeOnMapClickListener(clickListener)
            } catch (_: RuntimeException) {
                // The MapView may already be in its platform teardown path.
            }
        }
        mapClickListener = null
        map = null
        attachedMapView = null
        mapReady = false
        cameraInitialized = false
        viewportTopPaddingPx = 0
        viewportBottomPaddingPx = 0
        tapMode = MapTapMode.NONE
        onMapTap = null
        onPrimaryLocationTap = null
        onRadioPointsTap = null
        onRadioPointTap = null
        onObservationTap = null
        onZoneTap = null
        onCellSiteTap = null
        locationSource = null
        vehicleLocationSource = null
        vehicleAccuracySource = null
        calculatedLocationSource = null
        calculatedAccuracySource = null
        accuracySource = null
        anchorSource = null
        polygonSource = null
        privacyPolygonSource = null
        privacyLineSource = null
        lineSource = null
        inertialTrailSource = null
        zonePointsSource = null
        zoneLabelsSource = null
        selectedPointCenterSource = null
        selectedPointAccuracySource = null
        observationPointsSource = null
        selectedObservationSource = null
        radioPointsSource = null
        radioSourceNeedsUpdate = true
        beaconDbSource = null
        beaconDbAccuracySource = null
        openCellIdSource = null
        cellSiteUncertaintySource = null
        cellSiteSectorsSource = null
        openStreetMapStructuresSource = null
    }

    fun setDarkMode(dark: Boolean) {
        if (darkMode == dark) return
        darkMode = dark
        attachedMapView?.setBackgroundColor(
            Color.parseColor(if (darkMode) MAP_BACKGROUND_DARK else MAP_BACKGROUND_LIGHT)
        )
        if (map != null) applyStyle()
    }

    fun setShowRadioPoints(show: Boolean) {
        if (showRadioPoints == show) return
        showRadioPoints = show
        radioFeaturesDirty = true
        radioSourceNeedsUpdate = true
        renderRadioPoints()
    }

    fun setLayerVisibility(value: MapLayerVisibility) {
        if (layerVisibility == value) return
        val previousVisibility = layerVisibility
        layerVisibility = value
        if (previousVisibility.showWifiPoints != value.showWifiPoints ||
            previousVisibility.showCellPoints != value.showCellPoints ||
            previousVisibility.showBlePoints != value.showBlePoints
        ) radioFeaturesDirty = true
        if (previousVisibility.showCellSites != value.showCellSites) cellSiteFeaturesDirty = true
        if (radioFeaturesDirty || cellSiteFeaturesDirty) radioSourceNeedsUpdate = true
        renderPrimaryLayers()
        renderCalculatedLocation()
        renderAnchor()
        renderZones()
        renderRadioPoints()
        renderCellSites()
        renderLookupLayers()
    }

    fun updateBeaconDbEstimate(coordinate: MapCoordinate?, accuracyMeters: Double?) {
        beaconDbCoordinate = coordinate?.takeIf(::isValidCoordinate)
        beaconDbAccuracyMeters = accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }
        renderLookupLayers()
    }

    fun updateOpenCellIdPoints(points: List<MapCoordinate>) {
        openCellIdCoordinates = points.asSequence()
            .filter(::isValidCoordinate)
            .distinct()
            .take(MAX_OPEN_CELL_ID_MAP_POINTS)
            .toList()
        renderLookupLayers()
    }

    fun updateCellSites(sites: List<CellSiteRecord>) {
        cellSites = sites.asSequence()
            .filter { site ->
                // Missing/zero uncertainty hides only the uncertainty ring, not the site marker.
                isValidCoordinate(MapCoordinate(site.latitude, site.longitude))
            }
            .take(MAX_CELL_SITES_ON_MAP)
            .toList()
        val nextFeatureKeys = cellSites.map { site ->
            CellSiteMapFeatureKey(
                id = site.id,
                latitude = site.latitude,
                longitude = site.longitude,
                memberCount = site.members.size,
                confidenceScore = site.confidenceScore,
                lockedByUser = site.lockedByUser
            )
        }
        if (nextFeatureKeys != cellSiteMapFeatureKeys) {
            cellSiteMapFeatureKeys = nextFeatureKeys
            cellSiteFeaturesDirty = true
            radioSourceNeedsUpdate = true
        }
        renderRadioPoints()
        if (!cameraInitialized && mapReady) {
            cellSites.firstOrNull()?.let { site ->
                map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(site.latitude, site.longitude), 14.0))
                cameraInitialized = true
            }
        }
        renderCellSites()
    }

    fun updateOpenStreetMapCellSiteObjects(objects: List<OpenStreetMapCellSiteObject>) {
        openStreetMapStructures = objects.asSequence()
            .filter { it.mobilePhoneCapable != false && isValidCoordinate(MapCoordinate(it.latitude, it.longitude)) }
            .distinctBy { it.stableKey }
            .take(MAX_OPENSTREETMAP_STRUCTURES_ON_MAP)
            .toList()
        renderCellSites()
    }

    fun updateCellSiteSectors(sectors: List<CellSiteSectorRecord>) {
        cellSiteSectors = sectors.asSequence()
            .filter { sector ->
                sector.azimuthDegrees.isFinite() && sector.azimuthDegrees in 0.0..<360.0 &&
                    sector.widthDegrees.isFinite() && sector.widthDegrees in 1.0..180.0 &&
                    sector.confidenceScore >= 0.60 && sector.sampleCount >= 18 &&
                    sector.modelDirectionSpreadDegrees in 0.0..30.0 &&
                    sector.receiverProfileId.isNotBlank() && sector.frequencyKeys.isNotEmpty()
            }
            .take(MAX_CELL_SECTORS_ON_MAP)
            .toList()
        renderCellSites()
    }

    private fun isValidCoordinate(coordinate: MapCoordinate): Boolean =
        coordinate.latitude.isFinite() && coordinate.latitude in -90.0..90.0 &&
            coordinate.longitude.isFinite() && coordinate.longitude in -180.0..180.0

    fun setOfflineMode(offline: Boolean) {
        if (offlineMode == offline) return
        offlineMode = offline
        if (map != null) applyStyle()
    }

    fun setSatelliteMode(satellite: Boolean) {
        setBaseMapMode(offlineMode, satellite, false)
    }

    fun setHybridMode(hybrid: Boolean) {
        setBaseMapMode(offlineMode, false, hybrid)
    }

    fun setEsriApiKey(apiKey: String?) {
        val normalized = apiKey?.trim()?.takeIf { it.isNotEmpty() }
        if (esriApiKey == normalized) return
        esriApiKey = normalized
        if (map != null && (satelliteMode || hybridMode)) applyStyle()
    }

    fun setBaseMapMode(offline: Boolean, satellite: Boolean, hybrid: Boolean) {
        val normalizedSatellite = satellite && !offline
        val normalizedHybrid = hybrid && !offline && !normalizedSatellite
        if (offlineMode == offline &&
            satelliteMode == normalizedSatellite &&
            hybridMode == normalizedHybrid
        ) return
        offlineMode = offline
        satelliteMode = normalizedSatellite
        hybridMode = normalizedHybrid
        if (map != null) applyStyle()
    }

    private fun applyStyle() {
        val mapObject = map ?: return
        mapReady = false
        val background = if (darkMode) "#101318" else "#F5F3EE"
        val offlineStyle = """{"version":8,"name":"Clear GPS private offline canvas","sources":{},"layers":[{"id":"background","type":"background","paint":{"background-color":"$background"}}]}"""
        val tokenQuery = esriApiKey?.let { "?token=${Uri.encode(it)}" }.orEmpty()
        val esriAvailable = !esriApiKey.isNullOrBlank()
        val satelliteStyle = if (!esriAvailable) offlineStyle else """{"version":8,"name":"Clear GPS Esri World Imagery","sources":{"esri-world-imagery":{"type":"raster","tiles":["https://ibasemaps-api.arcgis.com/arcgis/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}$tokenQuery"],"tileSize":256,"attribution":"Sources: Esri, Maxar, Earthstar Geographics, and the GIS User Community"}},"layers":[{"id":"esri-world-imagery-layer","type":"raster","source":"esri-world-imagery"}]}"""
        val hybridStyle = if (!esriAvailable) offlineStyle else """{"version":8,"name":"Clear GPS Esri Imagery Hybrid","sources":{"esri-world-imagery":{"type":"raster","tiles":["https://ibasemaps-api.arcgis.com/arcgis/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}$tokenQuery"],"tileSize":256,"attribution":"Sources: Esri, Maxar, Earthstar Geographics, and the GIS User Community"},"esri-world-labels":{"type":"raster","tiles":["https://static-map-tiles-api.arcgis.com/arcgis/rest/services/static-basemap-tiles-service/v1/arcgis/imagery/labels/static/tile/{z}/{y}/{x}$tokenQuery"],"tileSize":512,"attribution":"Powered by Esri | Sources: Esri, TomTom, Garmin, FAO, NOAA, USGS, OpenStreetMap contributors, and the GIS User Community"}},"layers":[{"id":"esri-world-imagery-layer","type":"raster","source":"esri-world-imagery"},{"id":"esri-world-labels-layer","type":"raster","source":"esri-world-labels"}]}"""
        val builder = when {
            offlineMode -> Style.Builder().fromJson(offlineStyle)
            hybridMode -> Style.Builder().fromJson(hybridStyle)
            satelliteMode -> Style.Builder().fromJson(satelliteStyle)
            else -> Style.Builder().fromUri(if (darkMode) DARK_STYLE_URI else LIGHT_STYLE_URI)
        }
        mapObject.setStyle(builder) { style ->
            if (map !== mapObject) return@setStyle
            installLayers(style)
            mapReady = true
            renderAll()
            val queuedFocus = pendingCameraFocus
            val queuedFit = pendingCameraFit
            if (!cameraInitialized) {
                val fitCenter = queuedFit?.let { request ->
                    MapObservationBoundsPolicy.calculate(request.coordinates)?.let {
                        MapCoordinate(it.centerLatitude, it.centerLongitude)
                    }
                }
                val start = queuedFocus?.coordinate
                    ?: fitCenter
                    ?: primaryLocation
                    ?: calculatedLocation
                    ?: manualAnchor?.let { MapCoordinate(it.latitude, it.longitude) }
                    ?: radioPoints.firstOrNull()?.let { MapCoordinate(it.latitude!!, it.longitude!!) }
                if (start != null) {
                    val startZoom = queuedFocus?.zoom ?: if (queuedFit != null) 10.0 else 14.0
                    mapObject.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(start.latitude, start.longitude))
                        .zoom(startZoom)
                        .build()
                    cameraInitialized = true
                } else {
                    mapObject.cameraPosition = CameraPosition.Builder().target(LatLng(20.0, 0.0)).zoom(2.2).build()
                }
            }
            applyViewportPadding(mapObject)
            if (queuedFocus != null && pendingCameraFocus == queuedFocus) {
                pendingCameraFocus = null
                mapObject.easeCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(queuedFocus.coordinate.latitude, queuedFocus.coordinate.longitude),
                        queuedFocus.zoom
                    ),
                    460
                )
            } else if (queuedFit != null && pendingCameraFit == queuedFit) {
                if (applyCameraFit(mapObject, queuedFit)) pendingCameraFit = null
            }
        }
    }

    private fun applyViewportPadding(mapObject: MapLibreMap) {
        mapObject.moveCamera(
            CameraUpdateFactory.paddingTo(
                0.0,
                viewportTopPaddingPx.toDouble(),
                0.0,
                viewportBottomPaddingPx.toDouble()
            )
        )
    }

    fun setViewportPadding(topInsetPx: Int, bottomInsetPx: Int) {
        val top = topInsetPx.coerceAtLeast(0)
        val bottom = bottomInsetPx.coerceAtLeast(0)
        if (viewportTopPaddingPx == top && viewportBottomPaddingPx == bottom) return
        viewportTopPaddingPx = top
        viewportBottomPaddingPx = bottom
        if (mapReady) map?.let(::applyViewportPadding)
    }

    fun setTapMode(mode: MapTapMode) { tapMode = mode }

    /** Current geographic target under the fixed centre reticle. */
    fun cameraTargetCoordinate(): MapCoordinate? {
        val target = map?.cameraPosition?.target ?: return null
        val coordinate = MapCoordinate(target.latitude, target.longitude)
        return coordinate.takeIf(::isValidCoordinate)
    }

    fun updateInertialTrail(coordinates: List<MapCoordinate>) {
        val normalized = coordinates.asSequence()
            .filter(::isValidCoordinate)
            .toList()
            .takeLast(MAX_INERTIAL_TRAIL_POINTS)
        if (normalized == inertialTrailCoordinates) return
        inertialTrailCoordinates = normalized
        renderInertialTrail()
    }

    fun updateVehicleLocation(coordinate: MapCoordinate?, accuracyMeters: Double?) {
        vehicleLocation = coordinate?.takeIf(::isValidCoordinate)
        vehicleAccuracyMeters = if (vehicleLocation != null) accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }?.coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS) else null
        renderVehicleLocation()
    }

    fun updatePrimary(location: Location?) {
        val coordinate = location?.let { MapCoordinate(it.latitude, it.longitude) }
        val accuracy = location?.takeIf {
            it.hasAccuracy() && it.accuracy.isFinite() && it.accuracy > 0f
        }?.accuracy?.toDouble()
        updatePrimary(coordinate, accuracy)
    }

    fun updatePrimary(coordinate: MapCoordinate?, accuracyMeters: Double?) {
        val previousCoordinate = primaryLocation
        val previousTargetAccuracy = primaryAccuracyMeters
        primaryLocation = coordinate
        val targetAccuracy = if (coordinate != null) {
            accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }
                ?.coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS)
        } else null
        primaryAccuracyMeters = targetAccuracy

        if (!mapReady) {
            cancelAccuracyAnimation()
            displayedAccuracyMeters = targetAccuracy
            return
        }

        if (!cameraInitialized && coordinate != null) {
            map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(coordinate.latitude, coordinate.longitude), 14.0))
            cameraInitialized = true
        }

        when {
            coordinate == null || targetAccuracy == null -> {
                cancelAccuracyAnimation()
                displayedAccuracyMeters = null
                updateAccuracySource()
            }
            displayedAccuracyMeters == null || previousTargetAccuracy == null || previousCoordinate == null -> {
                // First good fix: show its actual accuracy immediately, without a misleading grow-in.
                cancelAccuracyAnimation()
                displayedAccuracyMeters = targetAccuracy
                updateAccuracySource()
            }
            abs(targetAccuracy - previousTargetAccuracy) >= ACCURACY_ANIMATION_THRESHOLD_METERS -> {
                animateAccuracyRadius(targetAccuracy)
            }
            accuracyAnimator?.isRunning != true -> {
                // Track small changes too, so the ring never gets stuck on a stale radius.
                val changed = displayedAccuracyMeters != targetAccuracy
                displayedAccuracyMeters = targetAccuracy
                if (changed || previousCoordinate != coordinate) updateAccuracySource()
            }
            previousCoordinate != coordinate -> updateAccuracySource()
        }
        renderPrimaryLocation()
    }

    private fun cancelAccuracyAnimation() {
        val animator = accuracyAnimator
        accuracyAnimator = null
        animator?.cancel()
    }

    private fun animateAccuracyRadius(targetMeters: Double) {
        cancelAccuracyAnimation()
        val startMeters = displayedAccuracyMeters ?: targetMeters
        if (!startMeters.isFinite() || abs(targetMeters - startMeters) < ACCURACY_ANIMATION_THRESHOLD_METERS) {
            displayedAccuracyMeters = targetMeters
            updateAccuracySource()
            return
        }

        val animator = ValueAnimator.ofFloat(startMeters.toFloat(), targetMeters.toFloat()).apply {
            duration = ACCURACY_ANIMATION_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                if (accuracyAnimator === this) {
                    displayedAccuracyMeters = (animation.animatedValue as Float).toDouble()
                        .coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS)
                    updateAccuracySource()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (accuracyAnimator === this@apply) {
                        // Use the most recent target in case a tiny change arrived during animation.
                        displayedAccuracyMeters = primaryAccuracyMeters ?: targetMeters
                        accuracyAnimator = null
                        updateAccuracySource()
                    }
                }
            })
        }
        accuracyAnimator = animator
        animator.start()
    }

    private fun updateAccuracySource() {
        val position = primaryLocation.takeIf { layerVisibility.showPositionCenters }
        val radius = displayedAccuracyMeters
        accuracySource?.setGeoJson(
            if (position != null && radius != null) accuracyCollection(position, radius) else emptyCollection()
        )
        map?.triggerRepaint()
    }

    fun updateManualAnchor(anchor: ManualAnchor?) {
        if (manualAnchor == anchor) return
        manualAnchor = anchor
        renderAnchor()
    }

    fun updateCalculatedLocation(location: MapCoordinate?, accuracyMeters: Double? = null) {
        val targetAccuracy = if (location != null) {
            accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }
                ?.coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS)
        } else null
        if (calculatedLocation == location && calculatedAccuracyMeters == targetAccuracy) return

        calculatedLocation = location
        calculatedAccuracyMeters = targetAccuracy

        if (location == null) {
            cancelCalculatedLocationAnimation()
            displayedCalculatedLocation = null
            displayedCalculatedAccuracyMeters = null
            renderCalculatedLocation()
            return
        }
        if (!mapReady) {
            cancelCalculatedLocationAnimation()
            displayedCalculatedLocation = location
            displayedCalculatedAccuracyMeters = targetAccuracy
            return
        }
        if (!cameraInitialized) {
            map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(location.latitude, location.longitude), 14.0))
            cameraInitialized = true
        }

        val currentPosition = displayedCalculatedLocation
        if (currentPosition == null) {
            // First radio fix appears with its actual estimated uncertainty, not a fake grow-in.
            cancelCalculatedLocationAnimation()
            displayedCalculatedLocation = location
            displayedCalculatedAccuracyMeters = targetAccuracy
            renderCalculatedLocation()
            return
        }

        val currentRadius = displayedCalculatedAccuracyMeters
        if (currentPosition == location && currentRadius == targetAccuracy) return
        animateCalculatedLocation(location, targetAccuracy)
    }

    private fun cancelCalculatedLocationAnimation() {
        val animator = calculatedLocationAnimator
        calculatedLocationAnimator = null
        animator?.cancel()
    }

    private fun animateCalculatedLocation(target: MapCoordinate, targetRadius: Double?) {
        cancelCalculatedLocationAnimation()
        val start = displayedCalculatedLocation ?: target
        val startRadius = displayedCalculatedAccuracyMeters ?: targetRadius ?: 0.0
        val endRadius = targetRadius ?: 0.0

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = RADIO_ACCURACY_ANIMATION_DURATION_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                if (calculatedLocationAnimator === this) {
                    val fraction = (animation.animatedValue as Float).toDouble().coerceIn(0.0, 1.0)
                    displayedCalculatedLocation = interpolateCoordinate(start, target, fraction)
                    val radius = startRadius + (endRadius - startRadius) * fraction
                    displayedCalculatedAccuracyMeters = if (targetRadius == null && fraction >= 1.0) {
                        null
                    } else {
                        radius.coerceIn(0.0, MAX_ACCURACY_RADIUS_METERS).takeIf { it > 0.0 }
                    }
                    renderCalculatedLocation()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (calculatedLocationAnimator === this@apply) {
                        displayedCalculatedLocation = target
                        displayedCalculatedAccuracyMeters = targetRadius
                        calculatedLocationAnimator = null
                        renderCalculatedLocation()
                    }
                }
            })
        }
        calculatedLocationAnimator = animator
        animator.start()
    }

    private fun interpolateCoordinate(from: MapCoordinate, to: MapCoordinate, fraction: Double): MapCoordinate {
        val longitudeDelta = ((to.longitude - from.longitude + 540.0) % 360.0) - 180.0
        val longitude = ((from.longitude + longitudeDelta * fraction + 540.0) % 360.0) - 180.0
        return MapCoordinate(
            latitude = from.latitude + (to.latitude - from.latitude) * fraction,
            longitude = longitude
        )
    }

    fun updateZones(zones: List<SavedRiskZone>, draft: List<ZonePoint>) {
        if (savedZones == zones && draftZone == draft) return
        val changed = zones.firstOrNull { zone ->
            val old = savedZones.firstOrNull { it.id == zone.id }
            old == null || old.points != zone.points
        }
        savedZones = zones.toList()
        draftZone = draft.toList()
        when {
            zones.isEmpty() -> cancelZoneAnimation()
            changed != null && mapReady && changed.enabled -> animateZoneInstall(changed)
            else -> renderZones()
        }
    }

    fun updateSelectedPointEvidence(
        observations: List<RadioPointObservation>,
        selectedId: Long?,
        center: RadioPointCenter?
    ) {
        if (selectedObservations == observations && selectedObservationId == selectedId &&
            selectedEvidenceCenter == center
        ) return
        selectedObservations = observations.toList()
        selectedObservationId = selectedId
        selectedEvidenceCenter = center
        renderSelectedPointEvidence()
    }

    private fun cancelZoneAnimation() {
        val old = zoneAnimator
        zoneAnimator = null
        animatingZoneId = null
        zoneAnimationProgress = 1f
        old?.cancel()
    }

    private fun animateZoneInstall(zone: SavedRiskZone) {
        cancelZoneAnimation()
        animatingZoneId = zone.id
        zoneAnimationProgress = 0f
        val animator = ValueAnimator.ofFloat(0f, 1f)
        animator.duration = ZONE_INSTALL_ANIMATION_DURATION_MS
        animator.interpolator = DecelerateInterpolator()
        animator.addUpdateListener { animation ->
            if (zoneAnimator === animator) {
                zoneAnimationProgress = (animation.animatedValue as Float).coerceIn(0f, 1f)
                renderZones()
            }
        }
        animator.addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (zoneAnimator === animator) {
                    zoneAnimationProgress = 1f
                    animatingZoneId = null
                    zoneAnimator = null
                    renderZones()
                }
            }
        })
        zoneAnimator = animator
        animator.start()
    }

    private fun zoneCenter(points: List<ZonePoint>): MapCoordinate? {
        if (points.size < 3) return null
        var x = 0.0
        var y = 0.0
        var z = 0.0
        points.forEach { point ->
            val lat = Math.toRadians(point.latitude)
            val lon = Math.toRadians(point.longitude)
            x += kotlin.math.cos(lat) * kotlin.math.cos(lon)
            y += kotlin.math.cos(lat) * kotlin.math.sin(lon)
            z += kotlin.math.sin(lat)
        }
        val horizontal = kotlin.math.sqrt(x * x + y * y)
        if (!horizontal.isFinite() || (horizontal < 1e-12 && abs(z) < 1e-12)) return null
        return MapCoordinate(Math.toDegrees(kotlin.math.atan2(z, horizontal)), Math.toDegrees(kotlin.math.atan2(y, x)))
    }

    private fun renderSelectedPointEvidence() {
        if (!mapReady) return
        val features = selectedObservations.asSequence()
            .filter { observation ->
                val lat = observation.latitude
                val lon = observation.longitude
                lat != null && lon != null && lat.isFinite() && lat in -90.0..90.0 &&
                    lon.isFinite() && lon in -180.0..180.0
            }
            .take(MAX_SELECTED_OBSERVATIONS_ON_MAP)
            .map { observation ->
                Feature.fromGeometry(Point.fromLngLat(observation.longitude!!, observation.latitude!!)).apply {
                    addStringProperty("observationId", observation.id.toString())
                }
            }.toList()
        observationPointsSource?.setGeoJson(FeatureCollection.fromFeatures(features.toTypedArray()))
        val selected = selectedObservations.firstOrNull { it.id == selectedObservationId }
        val selectedFeature = selected?.let { observation ->
            val lat = observation.latitude
            val lon = observation.longitude
            if (lat != null && lon != null && lat.isFinite() && lat in -90.0..90.0 &&
                lon.isFinite() && lon in -180.0..180.0
            ) Feature.fromGeometry(Point.fromLngLat(lon, lat)).apply {
                addStringProperty("observationId", observation.id.toString())
            } else null
        }
        selectedObservationSource?.setGeoJson(
            selectedFeature?.let { FeatureCollection.fromFeatures(arrayOf(it)) } ?: emptyCollection()
        )
        val center = selectedEvidenceCenter?.let { MapCoordinate(it.latitude, it.longitude) }
        selectedPointCenterSource?.setGeoJson(center?.let { pointCollection(it) } ?: emptyCollection())
        selectedPointAccuracySource?.setGeoJson(
            if (center != null) accuracyCollection(center, selectedEvidenceCenter?.accuracyMeters) else emptyCollection()
        )
        map?.triggerRepaint()
    }

    internal fun updateRadioPoints(prepared: PreparedRadioMapPoints) {
        radioPoints = prepared.points
        // Filtering and marker grouping are already complete off the UI thread.
        // Marker equality covers only fields that affect rendered geometry and properties.
        // RSSI/history-only updates therefore avoid rebuilding MapLibre Feature objects.
        val nextMarkers = prepared.markers
        if (nextMarkers != radioMapMarkers) {
            radioMapMarkers = nextMarkers
            allRadioMapFeatures = prepared.features
            radioFeaturesDirty = true
            radioSourceNeedsUpdate = true
        }
        if (!cameraInitialized && mapReady) {
            val first = radioPoints.firstOrNull { !it.type.equals("cell", ignoreCase = true) }
            if (first != null) {
                map?.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(first.latitude!!, first.longitude!!), 14.0))
                cameraInitialized = true
            }
        }
        renderRadioPoints()
    }

    fun focusCellSites() {
        fitCoordinates(
            cellSites.map { site -> MapCoordinate(site.latitude, site.longitude) },
            paddingPx = 56,
            durationMs = CAMERA_FIT_ANIMATION_DURATION_MS
        )
    }

    fun focusPrimary() {
        val point = primaryLocation ?: calculatedLocation ?: manualAnchor?.let { MapCoordinate(it.latitude, it.longitude) }
        if (point != null) map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(point.latitude, point.longitude), 16.0))
    }

    fun focus(coordinate: MapCoordinate, zoom: Double = 15.5) {
        if (!isValidCoordinate(coordinate) || !zoom.isFinite()) return
        pendingCameraFit = null
        val mapObject = map
        if (!mapReady || mapObject == null) {
            // A newly opened MapView may still be loading its style; keep the most recent target.
            pendingCameraFocus = PendingCameraFocus(coordinate, zoom)
            return
        }
        pendingCameraFocus = null
        // newLatLngZoom accounts for the persistent padding of the visible map area.
        mapObject.easeCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(coordinate.latitude, coordinate.longitude), zoom),
            460
        )
    }

    /**
     * Fits all supplied measurement coordinates into the map viewport. Unlike centre
     * estimation, this intentionally includes spatial outliers so no recorded place
     * is clipped. The easing duration is longer than a point focus to make zoom changes
     * readable instead of snapping to a fixed zoom level.
     */
    fun fitCoordinates(
        coordinates: List<MapCoordinate>,
        paddingPx: Int = 24,
        durationMs: Int = CAMERA_FIT_ANIMATION_DURATION_MS
    ) {
        val validCoordinates = coordinates.asSequence()
            .filter(::isValidCoordinate)
            .distinct()
            .toList()
        if (validCoordinates.isEmpty()) return

        pendingCameraFocus = null
        val request = PendingCameraFit(
            coordinates = validCoordinates,
            paddingPx = paddingPx.coerceAtLeast(0),
            durationMs = durationMs.coerceAtLeast(1)
        )
        pendingCameraFit = request
        val mapObject = map
        if (!mapReady || mapObject == null) return
        if (applyCameraFit(mapObject, request) && pendingCameraFit == request) {
            pendingCameraFit = null
        }
    }

    private fun applyCameraFit(mapObject: MapLibreMap, request: PendingCameraFit): Boolean {
        val mapView = attachedMapView ?: return false
        if (mapView.width <= 0 || mapView.height <= 0) return false
        val bounds = MapObservationBoundsPolicy.calculate(request.coordinates) ?: return false
        val mapBounds = try {
            LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west)
        } catch (_: IllegalArgumentException) {
            return false
        }
        val padding = request.paddingPx
        // getCameraForLatLngBounds writes these values into the resulting CameraPosition.
        // Include the persistent header/sheet insets here as well, otherwise the fit would
        // calculate against the full screen and place observations underneath the sheet.
        val cameraPadding = intArrayOf(
            padding,
            viewportTopPaddingPx + padding,
            padding,
            viewportBottomPaddingPx + padding
        )
        val fittedCamera = try {
            mapObject.getCameraForLatLngBounds(
                mapBounds,
                cameraPadding
            )
        } catch (_: IllegalArgumentException) {
            null
        } ?: return false

        mapObject.easeCamera(
            CameraUpdateFactory.newCameraPosition(fittedCamera),
            request.durationMs,
            true
        )
        return true
    }

    fun clearPendingFocus() {
        pendingCameraFocus = null
        pendingCameraFit = null
    }

    private fun installLayers(style: Style) {
        // Fade symbol placement during cluster split/merge; paint expressions below
        // interpolate bubble size/opacity continuously as the camera zooms.
        style.setTransition(TransitionOptions(220L, 0L, true))
        val clusterPointCount = Expression.toNumber(Expression.get("point_count"))
        val clusterBubbleBaseRadius = Expression.interpolate(
            Expression.linear(),
            clusterPointCount,
            Expression.stop(2, 15f),
            Expression.stop(10, 17f),
            Expression.stop(50, 21f),
            Expression.stop(200, 26f)
        )
        val clusterBubbleZoomScale = Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0, 1f),
            Expression.stop(15.6, 1.08f),
            Expression.stop(16, 1.16f)
        )
        val clusterBubbleRadius = Expression.product(
            clusterBubbleBaseRadius,
            clusterBubbleZoomScale
        )
        val clusterBubbleOpacity = Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0, 0.98f),
            Expression.stop(15.6, 0.98f),
            Expression.stop(16, 0f)
        )
        val singlePointOpacity = Expression.interpolate(
            Expression.linear(),
            Expression.zoom(),
            Expression.stop(0, 0.95f),
            Expression.stop(16, 0.55f),
            Expression.stop(16.25, 0.95f)
        )
        accuracySource = GeoJsonSource(ACCURACY_SOURCE, emptyCollection())
        locationSource = GeoJsonSource(LOCATION_SOURCE, emptyCollection())
        vehicleLocationSource = GeoJsonSource(VEHICLE_LOCATION_SOURCE, emptyCollection())
        vehicleAccuracySource = GeoJsonSource(VEHICLE_ACCURACY_SOURCE, emptyCollection())
        anchorSource = GeoJsonSource(ANCHOR_SOURCE, emptyCollection())
        calculatedLocationSource = GeoJsonSource(CALCULATED_SOURCE, emptyCollection())
        calculatedAccuracySource = GeoJsonSource(CALCULATED_ACCURACY_SOURCE, emptyCollection())
        polygonSource = GeoJsonSource(POLYGON_SOURCE, emptyCollection())
        privacyPolygonSource = GeoJsonSource(PRIVACY_POLYGON_SOURCE, emptyCollection())
        privacyLineSource = GeoJsonSource(PRIVACY_LINE_SOURCE, emptyCollection())
        lineSource = GeoJsonSource(LINE_SOURCE, emptyCollection())
        inertialTrailSource = GeoJsonSource(INERTIAL_TRAIL_SOURCE, emptyCollection())
        zonePointsSource = GeoJsonSource(ZONE_POINTS_SOURCE, emptyCollection())
        zoneLabelsSource = GeoJsonSource(ZONE_LABELS_SOURCE, emptyCollection())
        selectedPointCenterSource = GeoJsonSource(SELECTED_POINT_CENTER_SOURCE, emptyCollection())
        selectedPointAccuracySource = GeoJsonSource(SELECTED_POINT_ACCURACY_SOURCE, emptyCollection())
        val auxiliaryPointSourceOptions = GeoJsonOptions()
            .withCluster(true)
            .withClusterMaxZoom(14)
            .withMaxZoom(22)
            .withClusterRadius(48)
        observationPointsSource = GeoJsonSource(
            OBSERVATION_POINTS_SOURCE, emptyCollection(), auxiliaryPointSourceOptions
        )
        selectedObservationSource = GeoJsonSource(SELECTED_OBSERVATION_SOURCE, emptyCollection())
        val pointSourceOptions = GeoJsonOptions()
            .withCluster(true)
            .withClusterMaxZoom(14)
            .withMaxZoom(22)
            .withClusterRadius(48)
        radioPointsSource = GeoJsonSource(RADIO_POINTS_SOURCE, emptyCollection(), pointSourceOptions)
        radioSourceNeedsUpdate = true
        beaconDbSource = GeoJsonSource(BEACONDB_SOURCE, emptyCollection())
        beaconDbAccuracySource = GeoJsonSource(BEACONDB_ACCURACY_SOURCE, emptyCollection())
        openCellIdSource = GeoJsonSource(OPENCELLID_SOURCE, emptyCollection(), pointSourceOptions)
        cellSiteUncertaintySource = GeoJsonSource(CELL_SITE_UNCERTAINTY_SOURCE, emptyCollection())
        cellSiteSectorsSource = GeoJsonSource(CELL_SITE_SECTORS_SOURCE, emptyCollection())
        openStreetMapStructuresSource = GeoJsonSource(
            OPENSTREETMAP_STRUCTURES_SOURCE, emptyCollection(), auxiliaryPointSourceOptions
        )
        listOf(locationSource, vehicleLocationSource, vehicleAccuracySource, calculatedLocationSource, calculatedAccuracySource, accuracySource, anchorSource,
            polygonSource, privacyPolygonSource, privacyLineSource, lineSource, inertialTrailSource, zonePointsSource, zoneLabelsSource, selectedPointCenterSource,
            selectedPointAccuracySource, observationPointsSource, selectedObservationSource,
            radioPointsSource, beaconDbSource, beaconDbAccuracySource, openCellIdSource,
            cellSiteUncertaintySource, cellSiteSectorsSource, openStreetMapStructuresSource)
            .forEach { style.addSource(it!!) }

        style.addLayer(FillLayer(POLYGON_LAYER, POLYGON_SOURCE).withProperties(
            PropertyFactory.fillColor("#E85D75"), PropertyFactory.fillOpacity(0.17f)
        ))
        style.addLayer(FillLayer(PRIVACY_POLYGON_LAYER, PRIVACY_POLYGON_SOURCE).withProperties(
            PropertyFactory.fillColor("#2EAD68"), PropertyFactory.fillOpacity(0.16f)
        ))
        style.addLayer(LineLayer(PRIVACY_LINE_LAYER, PRIVACY_LINE_SOURCE).withProperties(
            PropertyFactory.lineColor("#218A50"), PropertyFactory.lineWidth(3.0f), PropertyFactory.lineOpacity(0.95f)
        ))
        style.addLayer(LineLayer(LINE_LAYER, LINE_SOURCE).withProperties(
            PropertyFactory.lineColor("#D94B68"), PropertyFactory.lineWidth(3.0f), PropertyFactory.lineOpacity(0.95f)
        ))
        style.addLayer(LineLayer(INERTIAL_TRAIL_LAYER, INERTIAL_TRAIL_SOURCE).withProperties(
            PropertyFactory.lineColor("#8AA8C8"), PropertyFactory.lineWidth(3.0f),
            PropertyFactory.lineOpacity(0.62f), PropertyFactory.lineCap("round"),
            PropertyFactory.lineJoin("round"), PropertyFactory.lineDasharray(arrayOf(1.0f, 1.6f))
        ))
        style.addLayer(CircleLayer(ZONE_POINTS_LAYER, ZONE_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(4.5f), PropertyFactory.circleColor("#FFFFFF"),
            PropertyFactory.circleStrokeColor("#D63B56"), PropertyFactory.circleStrokeWidth(2f)
        ))
        style.addLayer(SymbolLayer(ZONE_LABEL_LAYER, ZONE_LABELS_SOURCE).withProperties(
            PropertyFactory.textField("{zoneName}"), PropertyFactory.textSize(12f),
            PropertyFactory.textColor("#8F1D35"), PropertyFactory.textHaloColor("#FFFFFF"),
            PropertyFactory.textHaloWidth(2f), PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        ))
        style.addLayer(FillLayer(SELECTED_POINT_ACCURACY_LAYER, SELECTED_POINT_ACCURACY_SOURCE).withProperties(
            PropertyFactory.fillColor("#0EA5E9"), PropertyFactory.fillOpacity(0.10f)
        ))
        style.addLayer(LineLayer(SELECTED_POINT_ACCURACY_OUTLINE_LAYER, SELECTED_POINT_ACCURACY_SOURCE).withProperties(
            PropertyFactory.lineColor("#0284C7"), PropertyFactory.lineWidth(2.2f), PropertyFactory.lineOpacity(0.9f)
        ))
        style.addLayer(CircleLayer(OBSERVATION_POINTS_LAYER, OBSERVATION_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(5.5f), PropertyFactory.circleColor("#0D9488"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f)
        ).withFilter(Expression.not(Expression.has("point_count"))))
        style.addLayer(CircleLayer(OBSERVATION_CLUSTERS_LAYER, OBSERVATION_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(14f), PropertyFactory.circleColor("#0D9488"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(0.98f)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(SymbolLayer(OBSERVATION_CLUSTER_COUNT_LAYER, OBSERVATION_POINTS_SOURCE).withProperties(
            PropertyFactory.textField("{point_count_abbreviated}"), PropertyFactory.textSize(10f),
            PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(CircleLayer(SELECTED_OBSERVATION_LAYER, SELECTED_OBSERVATION_SOURCE).withProperties(
            PropertyFactory.circleRadius(9f), PropertyFactory.circleColor("#F59E0B"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f)
        ))
        style.addLayer(CircleLayer(SELECTED_POINT_CENTER_LAYER, SELECTED_POINT_CENTER_SOURCE).withProperties(
            PropertyFactory.circleRadius(9f), PropertyFactory.circleColor("#2563EB"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(3f)
        ))
        // All radio technologies share one clustered source. Separate sources produced
        // independent clusters at the same coordinates, so later layers covered earlier ones.
        style.addLayer(CircleLayer(WIFI_POINTS_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(6.5f), PropertyFactory.circleColor("#16A34A"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleOpacity(singlePointOpacity)
        ).withFilter(Expression.all(
            Expression.not(Expression.has("point_count")),
            Expression.eq(Expression.get("type"), "wifi")
        )))
        style.addLayer(CircleLayer(CELL_POINTS_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(7f), PropertyFactory.circleColor("#A855F7"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleOpacity(singlePointOpacity)
        ).withFilter(Expression.all(
            Expression.not(Expression.has("point_count")),
            Expression.eq(Expression.get("type"), "cell")
        )))
        style.addLayer(CircleLayer(BLE_POINTS_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(6f), PropertyFactory.circleColor("#F59E0B"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleOpacity(singlePointOpacity)
        ).withFilter(Expression.all(
            Expression.not(Expression.has("point_count")),
            Expression.eq(Expression.get("type"), "ble")
        )))
        style.addLayer(CircleLayer(RADIO_CLUSTERS_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(clusterBubbleRadius), PropertyFactory.circleColor("#334155"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(clusterBubbleOpacity)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(SymbolLayer(RADIO_CLUSTER_COUNT_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.textField("{point_count_abbreviated}"), PropertyFactory.textSize(10f),
            PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true),
            PropertyFactory.textOpacity(clusterBubbleOpacity)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(CircleLayer(OPENCELLID_LAYER, OPENCELLID_SOURCE).withProperties(
            PropertyFactory.circleRadius(6.5f), PropertyFactory.circleColor("#F97316"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleOpacity(0.95f)
        ).withFilter(Expression.not(Expression.has("point_count"))))
        style.addLayer(CircleLayer(OPENCELLID_CLUSTERS_LAYER, OPENCELLID_SOURCE).withProperties(
            PropertyFactory.circleRadius(13f), PropertyFactory.circleColor("#F97316"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(0.98f)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(SymbolLayer(OPENCELLID_CLUSTER_COUNT_LAYER, OPENCELLID_SOURCE).withProperties(
            PropertyFactory.textField("{point_count_abbreviated}"), PropertyFactory.textSize(10f),
            PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(CircleLayer(OPENSTREETMAP_STRUCTURES_LAYER, OPENSTREETMAP_STRUCTURES_SOURCE).withProperties(
            PropertyFactory.circleRadius(5.5f), PropertyFactory.circleColor("#F97316"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(1.5f),
            PropertyFactory.circleOpacity(0.82f)
        ).withFilter(Expression.not(Expression.has("point_count"))))
        style.addLayer(CircleLayer(OPENSTREETMAP_STRUCTURES_CLUSTERS_LAYER, OPENSTREETMAP_STRUCTURES_SOURCE).withProperties(
            PropertyFactory.circleRadius(14f), PropertyFactory.circleColor("#F97316"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f),
            PropertyFactory.circleOpacity(0.98f)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(SymbolLayer(OPENSTREETMAP_STRUCTURES_CLUSTER_COUNT_LAYER, OPENSTREETMAP_STRUCTURES_SOURCE).withProperties(
            PropertyFactory.textField("{point_count_abbreviated}"), PropertyFactory.textSize(10f),
            PropertyFactory.textColor("#FFFFFF"), PropertyFactory.textAllowOverlap(true),
            PropertyFactory.textIgnorePlacement(true)
        ).withFilter(Expression.has("point_count")))
        style.addLayer(FillLayer(CELL_SITE_UNCERTAINTY_LAYER, CELL_SITE_UNCERTAINTY_SOURCE).withProperties(
            PropertyFactory.fillColor("#2563EB"), PropertyFactory.fillOpacity(0.08f)
        ))
        style.addLayer(LineLayer(CELL_SITE_UNCERTAINTY_OUTLINE_LAYER, CELL_SITE_UNCERTAINTY_SOURCE).withProperties(
            PropertyFactory.lineColor("#2563EB"), PropertyFactory.lineWidth(1.5f), PropertyFactory.lineOpacity(0.8f)
        ))
        style.addLayer(FillLayer(CELL_SITE_SECTORS_LAYER, CELL_SITE_SECTORS_SOURCE).withProperties(
            PropertyFactory.fillColor("#0D9488"), PropertyFactory.fillOpacity(0.16f)
        ))
        style.addLayer(LineLayer(CELL_SITE_SECTORS_OUTLINE_LAYER, CELL_SITE_SECTORS_SOURCE).withProperties(
            PropertyFactory.lineColor("#0F766E"), PropertyFactory.lineWidth(1.8f), PropertyFactory.lineOpacity(0.88f)
        ))
        style.addImage(CELL_SITE_ICON_IMAGE, createCellSiteIcon())
        style.addLayer(CircleLayer(CELL_SITES_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(8f), PropertyFactory.circleColor("#2563EB"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleOpacity(singlePointOpacity)
        ).withFilter(Expression.all(
            Expression.not(Expression.has("point_count")),
            Expression.eq(Expression.get("type"), "cell_site")
        )))
        style.addLayer(SymbolLayer(CELL_SITE_ICONS_LAYER, RADIO_POINTS_SOURCE).withProperties(
            PropertyFactory.iconImage(CELL_SITE_ICON_IMAGE),
            PropertyFactory.iconSize(0.58f),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconAnchor("center"),
            PropertyFactory.iconOpacity(singlePointOpacity)
        ).withFilter(Expression.all(
            Expression.not(Expression.has("point_count")),
            Expression.eq(Expression.get("type"), "cell_site")
        )))
        style.addLayer(FillLayer(BEACONDB_ACCURACY_LAYER, BEACONDB_ACCURACY_SOURCE).withProperties(
            PropertyFactory.fillColor("#8B5CF6"), PropertyFactory.fillOpacity(0.12f)
        ))
        style.addLayer(LineLayer(BEACONDB_ACCURACY_OUTLINE_LAYER, BEACONDB_ACCURACY_SOURCE).withProperties(
            PropertyFactory.lineColor("#8B5CF6"), PropertyFactory.lineWidth(1.8f), PropertyFactory.lineOpacity(0.72f)
        ))
        style.addLayer(CircleLayer(BEACONDB_LAYER, BEACONDB_SOURCE).withProperties(
            PropertyFactory.circleRadius(9f), PropertyFactory.circleColor("#8B5CF6"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleOpacity(0.98f)
        ))
        style.addLayer(CircleLayer(ANCHOR_HALO_LAYER, ANCHOR_SOURCE).withProperties(
            PropertyFactory.circleRadius(14f), PropertyFactory.circleColor("#F9AB00"), PropertyFactory.circleOpacity(0.22f)
        ))
        style.addLayer(CircleLayer(ANCHOR_DOT_LAYER, ANCHOR_SOURCE).withProperties(
            PropertyFactory.circleRadius(6.5f), PropertyFactory.circleColor("#F9AB00"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2f)
        ))
        // A translucent geodesic footprint represents horizontal accuracy in metres.
        // The radius is animated as reported accuracy changes; it is not a fixed pixel halo.
        style.addLayer(FillLayer(ACCURACY_LAYER, ACCURACY_SOURCE).withProperties(
            PropertyFactory.fillColor("#4285F4"), PropertyFactory.fillOpacity(0.18f)
        ))
        style.addLayer(LineLayer(ACCURACY_OUTLINE_LAYER, ACCURACY_SOURCE).withProperties(
            PropertyFactory.lineColor("#4285F4"), PropertyFactory.lineWidth(1.75f), PropertyFactory.lineOpacity(0.82f)
        ))
        style.addLayer(CircleLayer(LOCATION_HALO_LAYER, LOCATION_SOURCE).withProperties(
            PropertyFactory.circleRadius(12f), PropertyFactory.circleColor("#4285F4"), PropertyFactory.circleOpacity(0.36f)
        ))
        style.addLayer(CircleLayer(LOCATION_DOT_LAYER, LOCATION_SOURCE).withProperties(
            PropertyFactory.circleRadius(6f), PropertyFactory.circleColor("#1A73E8"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f)
        ))
        // The radio estimate has its own geodesic uncertainty circle, coloured red to match
        // the calculated marker. It is drawn below the marker, not as a fixed-pixel halo.
        style.addLayer(FillLayer(CALCULATED_ACCURACY_LAYER, CALCULATED_ACCURACY_SOURCE).withProperties(
            PropertyFactory.fillColor("#DC2626"), PropertyFactory.fillOpacity(0.055f)
        ))
        style.addLayer(LineLayer(CALCULATED_ACCURACY_OUTLINE_LAYER, CALCULATED_ACCURACY_SOURCE).withProperties(
            PropertyFactory.lineColor("#DC2626"), PropertyFactory.lineWidth(2.5f), PropertyFactory.lineOpacity(0.95f)
        ))
        style.addLayer(CircleLayer(CALCULATED_DOT_LAYER, CALCULATED_SOURCE).withProperties(
            PropertyFactory.circleRadius(8f), PropertyFactory.circleColor("#DC2626"),
            PropertyFactory.circleStrokeColor("#FFFFFF"), PropertyFactory.circleStrokeWidth(2.5f),
            PropertyFactory.circleOpacity(0.98f)
        ))
        // Draw the vehicle marker last so other position layers cannot obscure it.
        style.addLayer(FillLayer(VEHICLE_ACCURACY_LAYER, VEHICLE_ACCURACY_SOURCE).withProperties(
            PropertyFactory.fillColor("#FFFFFF"), PropertyFactory.fillOpacity(0.10f)
        ))
        style.addLayer(LineLayer(VEHICLE_ACCURACY_OUTLINE_LAYER, VEHICLE_ACCURACY_SOURCE).withProperties(
            PropertyFactory.lineColor("#FFFFFF"), PropertyFactory.lineWidth(1.8f), PropertyFactory.lineOpacity(0.85f)
        ))
        style.addLayer(CircleLayer(VEHICLE_LOCATION_LAYER, VEHICLE_LOCATION_SOURCE).withProperties(
            PropertyFactory.circleRadius(7f), PropertyFactory.circleColor("#FFFFFF"),
            PropertyFactory.circleStrokeColor("#202124"), PropertyFactory.circleStrokeWidth(2.2f)
        ))
    }

    private fun renderAll() {
        if (!mapReady) return
        renderPrimaryLayers()
        renderInertialTrail()
        renderVehicleLocation()
        renderCalculatedLocation()
        renderAnchor()
        renderZones()
        renderSelectedPointEvidence()
        renderRadioPoints()
        renderCellSites()
        renderLookupLayers()
    }

    private fun renderPrimaryLayers() {
        if (!mapReady) return
        val position = primaryLocation.takeIf { layerVisibility.showPositionCenters }
        locationSource?.setGeoJson(position?.let { pointCollection(it) } ?: emptyCollection())
        accuracySource?.setGeoJson(
            if (position != null) accuracyCollection(position, displayedAccuracyMeters) else emptyCollection()
        )
        map?.triggerRepaint()
    }

    private fun renderPrimaryLocation() {
        if (!mapReady) return
        val position = primaryLocation.takeIf { layerVisibility.showPositionCenters }
        locationSource?.setGeoJson(position?.let { pointCollection(it) } ?: emptyCollection())
        map?.triggerRepaint()
    }

    private fun renderInertialTrail() {
        if (!mapReady) return
        val coordinates = inertialTrailCoordinates
        val collection = if (coordinates.size >= 2) {
            val points = coordinates.map { Point.fromLngLat(it.longitude, it.latitude) }
            FeatureCollection.fromFeatures(arrayOf(Feature.fromGeometry(LineString.fromLngLats(points))))
        } else emptyCollection()
        inertialTrailSource?.setGeoJson(collection)
        map?.triggerRepaint()
    }

    private fun renderVehicleLocation() {
        if (!mapReady) return
        val position = vehicleLocation.takeIf { layerVisibility.showPositionCenters }
        vehicleLocationSource?.setGeoJson(position?.let { pointCollection(it) } ?: emptyCollection())
        vehicleAccuracySource?.setGeoJson(if (position != null) accuracyCollection(position, vehicleAccuracyMeters) else emptyCollection())
        map?.triggerRepaint()
    }

    private fun renderCalculatedLocation() {
        if (!mapReady) return
        val position = (displayedCalculatedLocation ?: calculatedLocation)
            .takeIf { layerVisibility.showPositionCenters }
        calculatedLocationSource?.setGeoJson(position?.let { pointCollection(it) } ?: emptyCollection())
        calculatedAccuracySource?.setGeoJson(
            if (position != null) accuracyCollection(position, displayedCalculatedAccuracyMeters) else emptyCollection()
        )
        map?.triggerRepaint()
    }

    private fun renderAnchor() {
        if (!mapReady) return
        anchorSource?.setGeoJson(
            if (layerVisibility.showManualAnchor) {
                manualAnchor?.let { pointCollection(MapCoordinate(it.latitude, it.longitude)) } ?: emptyCollection()
            } else emptyCollection()
        )
        map?.triggerRepaint()
    }

    private fun renderZones() {
        if (!mapReady) return
        val polygons = ArrayList<Feature>()
        val privacyPolygons = ArrayList<Feature>()
        val zoneLines = ArrayList<Feature>()
        val privacyLines = ArrayList<Feature>()
        val labels = ArrayList<Feature>()
        savedZones.filter { zone ->
            zone.enabled && ((zone.purpose == ZonePurpose.SPOOF && layerVisibility.showRiskZones) ||
                (zone.purpose == ZonePurpose.PRIVACY && layerVisibility.showPrivacyZones))
        }.forEach { zone ->
            val progress = if (zone.id == animatingZoneId) zoneAnimationProgress else 1f
            val center = zoneCenter(zone.points)
            val animated = if (center != null && progress < 1f) zone.points.map { point ->
                interpolateCoordinate(center, MapCoordinate(point.latitude, point.longitude), progress.toDouble())
                    .let { ZonePoint(it.latitude, it.longitude) }
            } else zone.points
            val points = animated.map { Point.fromLngLat(it.longitude, it.latitude) }
            if (points.size >= 3) {
                val ring = points.toMutableList()
                if (ring.first() != ring.last()) ring.add(ring.first())
                val polygon = Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))).apply {
                    addStringProperty("zoneId", zone.id)
                    addStringProperty("zoneName", zone.name)
                }
                val line = Feature.fromGeometry(LineString.fromLngLats(ring))
                if (zone.purpose == ZonePurpose.PRIVACY) {
                    privacyPolygons.add(polygon)
                    privacyLines.add(line)
                } else {
                    polygons.add(polygon)
                    zoneLines.add(line)
                    center?.let { labels.add(Feature.fromGeometry(Point.fromLngLat(it.longitude, it.latitude)).apply {
                        addStringProperty("zoneId", zone.id)
                        addStringProperty("zoneName", zone.name)
                    }) }
                }
            } else if (points.size >= 2) {
                val line = Feature.fromGeometry(LineString.fromLngLats(points))
                if (zone.purpose == ZonePurpose.PRIVACY) privacyLines.add(line) else zoneLines.add(line)
            }
        }
        polygonSource?.setGeoJson(FeatureCollection.fromFeatures(polygons.toTypedArray()))
        privacyPolygonSource?.setGeoJson(FeatureCollection.fromFeatures(privacyPolygons.toTypedArray()))
        privacyLineSource?.setGeoJson(FeatureCollection.fromFeatures(privacyLines.toTypedArray()))
        zoneLabelsSource?.setGeoJson(FeatureCollection.fromFeatures(labels.toTypedArray()))
        val draftPoints = draftZone.map { Point.fromLngLat(it.longitude, it.latitude) }
        if (draftPoints.size >= 2) zoneLines.add(Feature.fromGeometry(LineString.fromLngLats(draftPoints)))
        lineSource?.setGeoJson(FeatureCollection.fromFeatures(zoneLines.toTypedArray()))
        zonePointsSource?.setGeoJson(
            FeatureCollection.fromFeatures(draftPoints.map { Feature.fromGeometry(it) }.toTypedArray())
        )
        map?.triggerRepaint()
    }

    private fun renderRadioPoints() {
        if (!mapReady) return
        if (!radioSourceNeedsUpdate) return

        if (radioFeaturesDirty) {
            // Feature geometry/properties were prepared on Dispatchers.Default.
            // Main only selects the cached objects that belong to currently visible layers.
            cachedRadioMapFeatures = if (showRadioPoints) {
                radioMapMarkers.mapIndexedNotNull { index, marker ->
                    if (MapLayerVisibilityPolicy.isRadioTypeVisible(marker.type, layerVisibility)) {
                        allRadioMapFeatures.getOrNull(index)
                    } else null
                }
            } else emptyList()
            radioFeaturesDirty = false
        }

        if (cellSiteFeaturesDirty) {
            // Cell-site towers share the clustered source with Wi-Fi and BLE.
            cachedCellSiteMapFeatures = if (layerVisibility.showCellSites) cellSites.map { site ->
                Feature.fromGeometry(Point.fromLngLat(site.longitude, site.latitude)).apply {
                    addStringProperty("type", "cell_site")
                    addStringProperty("siteId", site.id.toString())
                    addStringProperty("memberCount", site.members.size.toString())
                    addStringProperty("confidence", site.confidenceScore.toString())
                    addStringProperty("locked", site.lockedByUser.toString())
                }
            } else emptyList()
            cellSiteFeaturesDirty = false
        }

        val source = radioPointsSource ?: return
        val features = ArrayList<Feature>(cachedRadioMapFeatures.size + cachedCellSiteMapFeatures.size)
        features.addAll(cachedRadioMapFeatures)
        features.addAll(cachedCellSiteMapFeatures)
        source.setGeoJson(FeatureCollection.fromFeatures(features.toTypedArray()))
        radioSourceNeedsUpdate = false
        map?.triggerRepaint()
        // Wi-Fi, BLE, radio-cell points and cell-site towers share one clustering index.
        // No full GeoJSON string is created just to compare the previous render.
    }

    private fun createCellSiteIcon(): Bitmap {
        val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val background = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(37, 99, 235)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(32f, 32f, 29f, background)
        val mast = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 4.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawLine(32f, 22f, 32f, 49f, mast)
        canvas.drawLine(21f, 49f, 43f, 49f, mast)
        canvas.drawLine(26f, 40f, 38f, 40f, mast)
        canvas.drawLine(28f, 31f, 36f, 31f, mast)
        canvas.drawLine(32f, 22f, 24f, 13f, mast)
        canvas.drawLine(32f, 22f, 40f, 13f, mast)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(32f, 22f, 3f, dot)
        return bitmap
    }

    private fun renderCellSites() {
        if (!mapReady) return
        val visible = layerVisibility.showCellSites
        val uncertainty = if (visible) cellSites.mapNotNull(::cellSiteUncertaintyFeature) else emptyList()
        val osmStructures = if (visible) openStreetMapStructures.map { structure ->
            Feature.fromGeometry(Point.fromLngLat(structure.longitude, structure.latitude)).apply {
                addStringProperty("osmId", structure.osmId.toString())
                addStringProperty("osmType", structure.elementType.name.lowercase())
                structure.name?.let { addStringProperty("name", it) }
                structure.operator?.let { addStringProperty("operator", it) }
            }
        } else emptyList()
        val siteById = cellSites.associateBy { it.id }
        val sectors = if (visible && layerVisibility.showCellSectors) {
            cellSiteSectors.mapNotNull { sector ->
                siteById[sector.siteId]?.let { site -> cellSiteSectorFeature(site, sector) }
            }
        } else emptyList()
        cellSiteUncertaintySource?.setGeoJson(FeatureCollection.fromFeatures(uncertainty.toTypedArray()))
        cellSiteSectorsSource?.setGeoJson(FeatureCollection.fromFeatures(sectors.toTypedArray()))
        openStreetMapStructuresSource?.setGeoJson(FeatureCollection.fromFeatures(osmStructures.toTypedArray()))
        map?.triggerRepaint()
    }

    private fun cellSiteSectorFeature(site: CellSiteRecord, sector: CellSiteSectorRecord): Feature? {
        if (sector.sampleCount < 18 || sector.confidenceScore < 0.60 ||
            sector.modelDirectionSpreadDegrees > 30.0 || sector.receiverProfileId.isBlank()
        ) return null
        val width = sector.widthDegrees.takeIf { it.isFinite() && it in 1.0..180.0 } ?: return null
        val radiusMeters = CELL_SECTOR_DRAW_LENGTH_METERS.toDouble()
        val halfWidth = width / 2.0
        val segments = (width / 4.0).toInt().coerceIn(8, 36)
        val ring = ArrayList<Point>(segments + 3)
        ring.add(Point.fromLngLat(site.longitude, site.latitude))
        for (step in 0..segments) {
            val bearing = Math.toRadians(sector.azimuthDegrees - halfWidth + width * step / segments)
            val angular = radiusMeters / EARTH_RADIUS_METERS
            val lat0 = Math.toRadians(site.latitude)
            val lon0 = Math.toRadians(site.longitude)
            val latitude = kotlin.math.asin(
                kotlin.math.sin(lat0) * kotlin.math.cos(angular) +
                    kotlin.math.cos(lat0) * kotlin.math.sin(angular) * kotlin.math.cos(bearing)
            )
            val longitude = lon0 + kotlin.math.atan2(
                kotlin.math.sin(bearing) * kotlin.math.sin(angular) * kotlin.math.cos(lat0),
                kotlin.math.cos(angular) - kotlin.math.sin(lat0) * kotlin.math.sin(latitude)
            )
            ring.add(Point.fromLngLat(
                ((Math.toDegrees(longitude) + 540.0) % 360.0) - 180.0,
                Math.toDegrees(latitude)
            ))
        }
        ring.add(ring.first())
        return Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))).apply {
            addStringProperty("siteId", site.id.toString())
            addStringProperty("identity", sector.identity.stableKey)
            addStringProperty("azimuth", sector.azimuthDegrees.toString())
            addStringProperty("width", sector.widthDegrees.toString())
            addStringProperty("samples", sector.sampleCount.toString())
        }
    }

    private fun cellSiteUncertaintyFeature(site: CellSiteRecord): Feature? {
        val radius = site.uncertaintyMeters.takeIf { it.isFinite() && it > 0.0 }
            ?.coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS) ?: return null
        val lat0 = Math.toRadians(site.latitude)
        val lon0 = Math.toRadians(site.longitude)
        val angular = radius / EARTH_RADIUS_METERS
        val ring = ArrayList<Point>(ACCURACY_RING_SEGMENTS + 1)
        for (step in 0..ACCURACY_RING_SEGMENTS) {
            val bearing = 2.0 * Math.PI * step / ACCURACY_RING_SEGMENTS
            val lat = kotlin.math.asin(kotlin.math.sin(lat0) * kotlin.math.cos(angular) +
                kotlin.math.cos(lat0) * kotlin.math.sin(angular) * kotlin.math.cos(bearing))
            val lon = lon0 + kotlin.math.atan2(
                kotlin.math.sin(bearing) * kotlin.math.sin(angular) * kotlin.math.cos(lat0),
                kotlin.math.cos(angular) - kotlin.math.sin(lat0) * kotlin.math.sin(lat)
            )
            ring.add(Point.fromLngLat(((Math.toDegrees(lon) + 540.0) % 360.0) - 180.0, Math.toDegrees(lat)))
        }
        return Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))).apply {
            addStringProperty("siteId", site.id.toString())
        }
    }

    private fun renderLookupLayers() {
        if (!mapReady) return
        val beaconPoint = beaconDbCoordinate.takeIf { layerVisibility.showBeaconDbEstimate }
        beaconDbSource?.setGeoJson(
            beaconPoint?.let { pointCollection(it) } ?: emptyCollection()
        )
        beaconDbAccuracySource?.setGeoJson(
            beaconPoint?.let { accuracyCollection(it, beaconDbAccuracyMeters) } ?: emptyCollection()
        )
        // Historic OpenCellID coordinates are retained in SQLite but are not rendered.
        openCellIdSource?.setGeoJson(emptyCollection())
        map?.triggerRepaint()
    }

    private fun pointCollection(point: MapCoordinate) =
        FeatureCollection.fromFeatures(arrayOf(Feature.fromGeometry(Point.fromLngLat(point.longitude, point.latitude))))

    private fun accuracyCollection(center: MapCoordinate, accuracyMeters: Double?): FeatureCollection {
        val radius = (accuracyMeters ?: return emptyCollection())
            .takeIf { it.isFinite() && it > 0.0 }
            ?.coerceIn(1.0, MAX_ACCURACY_RADIUS_METERS)
            ?: return emptyCollection()
        val lat0 = Math.toRadians(center.latitude)
        val lon0 = Math.toRadians(center.longitude)
        val angular = radius / EARTH_RADIUS_METERS
        val ring = ArrayList<Point>(ACCURACY_RING_SEGMENTS + 1)
        for (step in 0..ACCURACY_RING_SEGMENTS) {
            val bearing = 2.0 * Math.PI * step / ACCURACY_RING_SEGMENTS
            val lat = kotlin.math.asin(kotlin.math.sin(lat0) * kotlin.math.cos(angular) +
                kotlin.math.cos(lat0) * kotlin.math.sin(angular) * kotlin.math.cos(bearing))
            val lon = lon0 + kotlin.math.atan2(
                kotlin.math.sin(bearing) * kotlin.math.sin(angular) * kotlin.math.cos(lat0),
                kotlin.math.cos(angular) - kotlin.math.sin(lat0) * kotlin.math.sin(lat)
            )
            ring.add(Point.fromLngLat(((Math.toDegrees(lon) + 540.0) % 360.0) - 180.0, Math.toDegrees(lat)))
        }
        return FeatureCollection.fromFeatures(arrayOf(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring)))))
    }

    private fun emptyCollection() = FeatureCollection.fromFeatures(emptyArray<Feature>())

    companion object {
        private const val MAP_BACKGROUND_LIGHT = "#F5F3EE"
        private const val MAP_BACKGROUND_DARK = "#101318"
        private const val RADIO_CLUSTERS_LAYER = "cleargps-radio-clusters-layer"
        private const val RADIO_CLUSTER_COUNT_LAYER = "cleargps-radio-cluster-count-layer"
        private const val OBSERVATION_CLUSTERS_LAYER = "cleargps-observation-clusters-layer"
        private const val OBSERVATION_CLUSTER_COUNT_LAYER = "cleargps-observation-cluster-count-layer"
        private const val OPENSTREETMAP_STRUCTURES_CLUSTERS_LAYER = "cleargps-osm-cell-structures-clusters-layer"
        private const val OPENSTREETMAP_STRUCTURES_CLUSTER_COUNT_LAYER = "cleargps-osm-cell-structures-cluster-count-layer"
        private const val EARTH_RADIUS_METERS = 6_371_000.0
        private const val MAX_ACCURACY_RADIUS_METERS = 100_000.0
        private const val ACCURACY_RING_SEGMENTS = 64
        private const val ACCURACY_ANIMATION_DURATION_MS = 320L
        private const val ACCURACY_ANIMATION_THRESHOLD_METERS = 0.5
        private const val LIGHT_STYLE_URI = "https://tiles.openfreemap.org/styles/liberty"
        private const val DARK_STYLE_URI = "https://tiles.openfreemap.org/styles/dark"
        private const val LOCATION_SOURCE = "cleargps-location"
        private const val VEHICLE_LOCATION_SOURCE = "cleargps-vehicle-location"
        private const val VEHICLE_ACCURACY_SOURCE = "cleargps-vehicle-accuracy"
        private const val CALCULATED_SOURCE = "cleargps-calculated-location"
        private const val ACCURACY_SOURCE = "cleargps-accuracy"
        private const val ANCHOR_SOURCE = "cleargps-anchor"
        private const val POLYGON_SOURCE = "cleargps-risk-polygon"
        private const val PRIVACY_POLYGON_SOURCE = "cleargps-privacy-polygon"
        private const val PRIVACY_LINE_SOURCE = "cleargps-privacy-line"
        private const val LINE_SOURCE = "cleargps-risk-line"
        private const val ZONE_POINTS_SOURCE = "cleargps-zone-points"
        private const val ZONE_LABELS_SOURCE = "cleargps-zone-labels"
        private const val SELECTED_POINT_CENTER_SOURCE = "cleargps-selected-point-center"
        private const val SELECTED_POINT_ACCURACY_SOURCE = "cleargps-selected-point-accuracy"
        private const val OBSERVATION_POINTS_SOURCE = "cleargps-observation-points"
        private const val SELECTED_OBSERVATION_SOURCE = "cleargps-selected-observation"
        private const val RADIO_POINTS_SOURCE = "cleargps-radio-points"
        private const val BEACONDB_SOURCE = "cleargps-beacondb-estimate"
        private const val BEACONDB_ACCURACY_SOURCE = "cleargps-beacondb-accuracy"
        private const val OPENCELLID_SOURCE = "cleargps-opencellid-cells"
        private const val CELL_SITE_UNCERTAINTY_SOURCE = "cleargps-cell-site-uncertainty"
        private const val CELL_SITE_SECTORS_SOURCE = "cleargps-cell-site-sectors"
        private const val OPENSTREETMAP_STRUCTURES_SOURCE = "cleargps-osm-cell-structures"
        private const val BEACONDB_LAYER = "cleargps-beacondb-estimate-layer"
        private const val BEACONDB_ACCURACY_LAYER = "cleargps-beacondb-accuracy-layer"
        private const val BEACONDB_ACCURACY_OUTLINE_LAYER = "cleargps-beacondb-accuracy-outline-layer"
        private const val OPENCELLID_LAYER = "cleargps-opencellid-cells-layer"
        private const val OPENCELLID_CLUSTERS_LAYER = "cleargps-opencellid-clusters-layer"
        private const val OPENCELLID_CLUSTER_COUNT_LAYER = "cleargps-opencellid-cluster-count-layer"
        private const val CELL_SITES_LAYER = "cleargps-cell-sites-layer"
        private const val CELL_SITE_ICONS_LAYER = "cleargps-cell-site-icons-layer"
        private const val CELL_SITE_ICON_IMAGE = "cleargps-cell-site-tower-icon"
        private const val CELL_SITE_UNCERTAINTY_LAYER = "cleargps-cell-site-uncertainty-layer"
        private const val CELL_SITE_UNCERTAINTY_OUTLINE_LAYER = "cleargps-cell-site-uncertainty-outline-layer"
        private const val CELL_SITE_SECTORS_LAYER = "cleargps-cell-site-sectors-layer"
        private const val CELL_SITE_SECTORS_OUTLINE_LAYER = "cleargps-cell-site-sectors-outline-layer"
        private const val OPENSTREETMAP_STRUCTURES_LAYER = "cleargps-osm-cell-structures-layer"
        private const val MAX_CELL_SECTORS_ON_MAP = 4_000
        private const val CELL_SECTOR_DRAW_LENGTH_METERS = 500
        private const val MAX_CELL_SITES_ON_MAP = 2_000
        private const val MAX_OPENSTREETMAP_STRUCTURES_ON_MAP = 2_000
        private const val MAX_OPEN_CELL_ID_MAP_POINTS = 2_000
        private const val LOCATION_HALO_LAYER = "cleargps-location-halo"
        private const val LOCATION_DOT_LAYER = "cleargps-location-dot"
        private const val VEHICLE_LOCATION_LAYER = "cleargps-vehicle-location-dot"
        private const val VEHICLE_ACCURACY_LAYER = "cleargps-vehicle-accuracy-area"
        private const val VEHICLE_ACCURACY_OUTLINE_LAYER = "cleargps-vehicle-accuracy-outline"
        private const val CALCULATED_DOT_LAYER = "cleargps-calculated-location-dot"
        private const val ACCURACY_LAYER = "cleargps-accuracy-area"
        private const val ACCURACY_OUTLINE_LAYER = "cleargps-accuracy-outline"
        private const val CALCULATED_ACCURACY_SOURCE = "cleargps-calculated-accuracy"
        private const val CALCULATED_ACCURACY_LAYER = "cleargps-calculated-accuracy-area"
        private const val CALCULATED_ACCURACY_OUTLINE_LAYER = "cleargps-calculated-accuracy-outline"
        private const val RADIO_ACCURACY_ANIMATION_DURATION_MS = 420L
        private const val ANCHOR_HALO_LAYER = "cleargps-anchor-halo"
        private const val ANCHOR_DOT_LAYER = "cleargps-anchor-dot"
        private const val POLYGON_LAYER = "cleargps-risk-polygon-layer"
        private const val PRIVACY_POLYGON_LAYER = "cleargps-privacy-polygon-layer"
        private const val PRIVACY_LINE_LAYER = "cleargps-privacy-line-layer"
        private const val LINE_LAYER = "cleargps-risk-line-layer"
        private const val INERTIAL_TRAIL_SOURCE = "cleargps-inertial-trail-source"
        private const val INERTIAL_TRAIL_LAYER = "cleargps-inertial-trail-layer"
        private const val MAX_INERTIAL_TRAIL_POINTS = 80
        private const val ZONE_POINTS_LAYER = "cleargps-zone-points-layer"
        private const val ZONE_LABEL_LAYER = "cleargps-zone-label-layer"
        private const val SELECTED_POINT_CENTER_LAYER = "cleargps-selected-point-center-layer"
        private const val SELECTED_POINT_ACCURACY_LAYER = "cleargps-selected-point-accuracy-layer"
        private const val SELECTED_POINT_ACCURACY_OUTLINE_LAYER = "cleargps-selected-point-accuracy-outline-layer"
        private const val OBSERVATION_POINTS_LAYER = "cleargps-observation-points-layer"
        private const val SELECTED_OBSERVATION_LAYER = "cleargps-selected-observation-layer"
        private const val MAX_SELECTED_OBSERVATIONS_ON_MAP = 2_000
        private const val ZONE_INSTALL_ANIMATION_DURATION_MS = 460L
        private const val CAMERA_FIT_ANIMATION_DURATION_MS = 950
        private const val WIFI_POINTS_LAYER = "cleargps-wifi-points-layer"
        private const val CELL_POINTS_LAYER = "cleargps-cell-points-layer"
        private const val BLE_POINTS_LAYER = "cleargps-ble-points-layer"
    }
}
