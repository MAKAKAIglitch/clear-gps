package org.cleargps

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Bounded, rebuildable RAM projection of the existing SQLite Cell Intelligence data.
 * SQLite remains the source of truth; this cache never owns or duplicates the database file.
 */
internal enum class CellIntelligenceMemoryMode(
    val key: String,
    val title: String,
    val description: String,
    internal val siteLimit: Int,
    internal val sectorLimit: Int,
    internal val osmLimit: Int,
    internal val targetBudgetBytes: Long
) {
    FAST_START(
        "fast_start", "Быстрый старт",
        "Быстро загружает небольшой индекс площадок и секторов. Минимальный расход RAM.",
        400, 300, 250, 33_554_432L
    ),
    CELL_INTELLIGENCE(
        "cell_intelligence", "Cell Intelligence",
        "Рабочий режим: основные площадки, сектора и свежие OSM-свидетельства.",
        2_000, 2_000, 1_000, 100_663_296L
    ),
    FULL_WARMUP(
        "full_warmup", "Полный прогрев",
        "Загружает максимально доступный локальный набор Cell Intelligence в пределах RAM-бюджета.",
        5_000, 5_000, 5_000, 201_326_592L
    );

    companion object {
        fun fromKey(key: String?): CellIntelligenceMemoryMode =
            values().firstOrNull { it.key == key } ?: CELL_INTELLIGENCE

        const val HARD_MAX_BUDGET_BYTES: Long = 268_435_456L
        private const val MIB = 1_048_576L

        fun effectiveBudgetBytes(mode: CellIntelligenceMemoryMode, memoryClassMb: Int): Long {
            val heapShare = memoryClassMb.coerceAtLeast(32).toLong() * MIB / 4L
            return minOf(mode.targetBudgetBytes, heapShare, HARD_MAX_BUDGET_BYTES)
                .coerceAtLeast(8L * MIB)
        }
    }
}

internal data class CellIntelligenceMemoryStats(
    val mode: CellIntelligenceMemoryMode,
    val siteCount: Int,
    val sectorCount: Int,
    val osmObjectCount: Int,
    val estimatedBytes: Long,
    val budgetBytes: Long
) {
    val estimatedMegabytes: Int get() = ((estimatedBytes + 1_048_575L) / 1_048_576L).toInt()
    val budgetMegabytes: Int get() = (budgetBytes / (1024L * 1024L)).toInt()
}

/** Coarse geographic index; exact distance is always checked after bucket lookup. */
internal class CellSiteSpatialIndex(
    private val sites: List<CellSiteRecord>,
    private val cellSizeDegrees: Double = 0.05
) {
    private val longitudeCellCount = (360.0 / cellSizeDegrees).toInt()
    private val buckets: Map<Long, List<Int>> = run {
        val mutable = LinkedHashMap<Long, MutableList<Int>>()
        sites.forEachIndexed { index, site ->
            if (!site.latitude.isFinite() || site.latitude !in -90.0..90.0 ||
                !site.longitude.isFinite() || site.longitude !in -180.0..180.0
            ) return@forEachIndexed
            mutable.getOrPut(keyFor(site.latitude, site.longitude)) { ArrayList() }.add(index)
        }
        mutable.mapValues { (_, indexes) -> indexes.toList() }
    }

    fun nearby(latitude: Double, longitude: Double, radiusMeters: Double): List<CellSiteRecord> {
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            !radiusMeters.isFinite() || radiusMeters < 0.0
        ) return emptyList()

        val latitudeDelta = radiusMeters / METERS_PER_DEGREE
        val cosine = cos(Math.toRadians(latitude)).let { abs(it) }
        val longitudeDelta = if (cosine < 1e-6) 180.0 else
            (radiusMeters / (METERS_PER_DEGREE * cosine)).coerceAtMost(180.0)
        val minY = floor(((latitude - latitudeDelta).coerceAtLeast(-90.0) + 90.0) / cellSizeDegrees).toInt()
        val maxY = floor(((latitude + latitudeDelta).coerceAtMost(90.0) + 90.0) / cellSizeDegrees).toInt()
        val xRadius = (longitudeDelta / cellSizeDegrees).toInt() + 1
        val centerX = floor((longitude + 180.0) / cellSizeDegrees).toInt().mod(longitudeCellCount)
        val candidateIndexes = LinkedHashSet<Int>()
        if (longitudeDelta >= 180.0) {
            for (indexes in buckets.values) candidateIndexes.addAll(indexes)
        } else {
            for (y in minY..maxY) {
                for (offset in -xRadius..xRadius) {
                    val x = (centerX + offset).mod(longitudeCellCount)
                    buckets[key(x, y)].orEmpty().forEach(candidateIndexes::add)
                }
            }
        }
        return candidateIndexes.mapNotNull { index ->
            sites.getOrNull(index)?.takeIf {
                distanceMeters(latitude, longitude, it.latitude, it.longitude) <= radiusMeters
            }
        }
    }

    private fun keyFor(latitude: Double, longitude: Double): Long {
        val x = floor((longitude + 180.0) / cellSizeDegrees).toInt().mod(longitudeCellCount)
        val y = floor((latitude + 90.0) / cellSizeDegrees).toInt()
        return key(x, y)
    }

    private fun key(x: Int, y: Int): Long =
        (y.toLong() shl 32) or (x.toLong() and 0xffffffffL)

    private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val p1 = Math.toRadians(lat1)
        val p2 = Math.toRadians(lat2)
        val dLat = p2 - p1
        val dLon = Math.toRadians(((lon2 - lon1 + 540.0) % 360.0) - 180.0)
        val a = sin(dLat / 2.0).pow(2.0) + cos(p1) * cos(p2) * sin(dLon / 2.0).pow(2.0)
        return EARTH_RADIUS_METERS * 2.0 * kotlin.math.atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    }

    companion object {
        private const val METERS_PER_DEGREE = 111_320.0
        private const val EARTH_RADIUS_METERS = 6_371_008.8
    }
}

internal class CellIntelligenceMemoryCache(
    private val database: LocalRadioDatabase,
    private val memoryClassMb: Int
) {
    private data class Snapshot(
        val mode: CellIntelligenceMemoryMode,
        val sites: List<CellSiteRecord>,
        val sectors: List<CellSiteSectorRecord>,
        val osmObjects: List<OpenStreetMapCellSiteObject>,
        val spatialIndex: CellSiteSpatialIndex,
        val stats: CellIntelligenceMemoryStats,
        val loadedAtNanos: Long
    )

    @Volatile private var snapshot: Snapshot? = null

    @Synchronized
    fun warmUp(mode: CellIntelligenceMemoryMode): CellIntelligenceMemoryStats {
        val budget = CellIntelligenceMemoryMode.effectiveBudgetBytes(mode, memoryClassMb)
        var sites = database.listCellSites(mode.siteLimit)
        var sectors = database.listCellSiteSectors(mode.sectorLimit)
        var osmObjects = database.listCachedOpenStreetMapCellSiteObjects(limit = mode.osmLimit)

        // Estimate retained Kotlin object-graph size conservatively; this is a budget estimate,
        // not a claim about exact ART heap accounting.
        fun estimate(): Long =
            sites.sumOf { 420L + it.stableKey.length * 2L + it.members.sumOf { member -> 180L + member.stableKey.length * 2L } } +
                sectors.sumOf { 320L + it.frequencyKeys.size * 16L + it.identity.stableKey.length * 2L } +
                osmObjects.sumOf { 440L + (it.operator.orEmpty().length + it.name.orEmpty().length + it.telecom.orEmpty().length) * 2L } +
                (sites.size + sectors.size + osmObjects.size) * 48L

        var estimated = estimate()
        if (estimated > budget) {
            // Evict the least essential projection first. Sites are the primary Cell Intelligence
            // result; sector rows without a retained site are discarded as well.
            while (estimated > budget && osmObjects.isNotEmpty()) {
                osmObjects = osmObjects.take((osmObjects.size - (osmObjects.size / 4).coerceAtLeast(1)).coerceAtLeast(0))
                estimated = estimate()
            }
            while (estimated > budget && sectors.isNotEmpty()) {
                sectors = sectors.take((sectors.size - (sectors.size / 4).coerceAtLeast(1)).coerceAtLeast(0))
                estimated = estimate()
            }
            while (estimated > budget && sites.isNotEmpty()) {
                sites = sites.take((sites.size - (sites.size / 4).coerceAtLeast(1)).coerceAtLeast(0))
                val siteIds = sites.mapTo(HashSet()) { it.id }
                sectors = sectors.filter { it.siteId in siteIds }
                estimated = estimate()
            }
        }

        val index = CellSiteSpatialIndex(sites)
        estimated += sites.size * 32L // approximate spatial bucket/index overhead
        val stats = CellIntelligenceMemoryStats(
            mode = mode,
            siteCount = sites.size,
            sectorCount = sectors.size,
            osmObjectCount = osmObjects.size,
            estimatedBytes = estimated,
            budgetBytes = budget
        )
        snapshot = Snapshot(mode, sites, sectors, osmObjects, index, stats, System.nanoTime())
        return stats
    }

    fun cachedSites(limit: Int): List<CellSiteRecord>? =
        snapshot?.sites?.take(limit.coerceIn(1, 5_000))

    fun cachedSectors(limit: Int): List<CellSiteSectorRecord>? =
        snapshot?.sectors?.take(limit.coerceIn(1, 5_000))

    fun cachedOsmObjects(nowNanos: Long = System.nanoTime()): List<OpenStreetMapCellSiteObject>? {
        val current = snapshot ?: return null
        // OSM can be refreshed by a background worker outside RadioRepository.
        if (nowNanos - current.loadedAtNanos > OSM_CACHE_TTL_NANOS) return null
        return current.osmObjects
    }

    fun nearbySites(latitude: Double, longitude: Double, radiusMeters: Double): List<CellSiteRecord>? =
        snapshot?.spatialIndex?.nearby(latitude, longitude, radiusMeters)

    fun stats(): CellIntelligenceMemoryStats? = snapshot?.stats

    @Synchronized
    fun invalidate() {
        snapshot = null
    }

    companion object {
        private const val OSM_CACHE_TTL_NANOS = 5L * 60L * 1_000_000_000L
    }
}
