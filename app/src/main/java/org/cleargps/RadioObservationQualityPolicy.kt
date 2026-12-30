package org.cleargps

import kotlin.math.*

enum class RadioObservationQualityStatus(val token: String) { TRUSTED("trusted"), SUSPECT("suspect"), OUTLIER("outlier"), SECONDARY_CLUSTER("secondary_cluster"), UNLOCATED("unlocated") }
data class RadioObservationQualitySample(val id: Long, val observedAtMillis: Long, val latitude: Double?, val longitude: Double?, val accuracyMeters: Double?)
data class RadioObservationQualityResult(val observationId: Long, val status: RadioObservationQualityStatus, val reason: String)

/** Conservative spatial classification. Independent UTC days corroborate clusters; a recurring distant cluster is retained. */
object RadioObservationQualityPolicy {
    private const val DAY = 86_400_000L
    private data class Located(val sample: RadioObservationQualitySample, val day: Long)
    private data class Cluster(val items: List<Located>, val lat: Double, val lon: Double) { val days get() = items.map { it.day }.distinct().size }

    fun classify(type: String, samples: List<RadioObservationQualitySample>): List<RadioObservationQualityResult> {
        if (samples.isEmpty()) return emptyList()
        val located = samples.mapNotNull { s ->
            val a=s.latitude; val b=s.longitude
            if (a == null || b == null || !a.isFinite() || !b.isFinite() || a !in -90.0..90.0 || b !in -180.0..180.0) null
            else Located(s, Math.floorDiv(s.observedAtMillis, DAY))
        }
        if (located.isEmpty()) return samples.map { RadioObservationQualityResult(it.id, RadioObservationQualityStatus.UNLOCATED, "Нет координат наблюдения") }
        val radius = if (type.equals("cell", true)) 2_000.0 else 500.0
        val clusters = cluster(located, radius).sortedWith(compareByDescending<Cluster>{it.items.size}.thenByDescending{it.days})
        val main=clusters.first()
        val mature=main.items.size >= 5 && main.days >= 2
        val mainIds=main.items.map { it.sample.id }.toSet()
        val locatedIds=located.map { it.sample.id }.toSet()
        return samples.map { s ->
            when {
                s.id !in locatedIds -> RadioObservationQualityResult(s.id, RadioObservationQualityStatus.UNLOCATED, "Нет достоверной пары координат")
                s.id in mainIds -> RadioObservationQualityResult(s.id, RadioObservationQualityStatus.TRUSTED, "Основной пространственный кластер")
                !mature -> RadioObservationQualityResult(s.id, RadioObservationQualityStatus.SUSPECT, "Основной кластер ещё не подтверждён в разные дни")
                else -> {
                    val group=clusters.first { c -> c.items.any { it.sample.id == s.id } }
                    if (group.items.size >= 2 && group.days >= 2)
                        RadioObservationQualityResult(s.id, RadioObservationQualityStatus.SECONDARY_CLUSTER, "Удалённый кластер повторяется в разные дни")
                    else {
                        val accuracy=s.accuracyMeters?.takeIf { it.isFinite() && it > 0 } ?: 100.0
                        val distance=distance(main.lat,main.lon,s.latitude!!,s.longitude!!)
                        if (distance > max(radius,accuracy*4))
                            RadioObservationQualityResult(s.id,RadioObservationQualityStatus.OUTLIER,"Одиночное удалённое наблюдение: "+distance.roundToInt()+" м")
                        else RadioObservationQualityResult(s.id,RadioObservationQualityStatus.SUSPECT,"Вне основного кластера; ожидается повторное подтверждение")
                    }
                }
            }
        }
    }

    private fun cluster(items: List<Located>, radius: Double): List<Cluster> {
        val groups= mutableListOf<MutableList<Located>>()
        items.sortedBy { it.sample.observedAtMillis }.forEach { item ->
            val target=groups.minByOrNull { g -> val c=center(g); distance(c.first,c.second,item.sample.latitude!!,item.sample.longitude!!) }
                ?.takeIf { g -> val c=center(g); distance(c.first,c.second,item.sample.latitude!!,item.sample.longitude!!) <= max(radius,(item.sample.accuracyMeters ?: 0.0).coerceAtLeast(0.0)*2) }
            if(target==null) groups.add(mutableListOf(item)) else target.add(item)
        }
        return groups.map { val c=center(it); Cluster(it.toList(),c.first,c.second) }
    }
    private fun center(g: List<Located>) = g.map { it.sample.latitude!! }.average() to g.map { it.sample.longitude!! }.average()
    private fun distance(a:Double,b:Double,c:Double,d:Double):Double {
        val p=Math.toRadians(a); val q=Math.toRadians(c); val dp=q-p
        val dl=Math.toRadians(((d-b+540.0)%360.0)-180.0)
        val h=sin(dp/2).pow(2)+cos(p)*cos(q)*sin(dl/2).pow(2)
        return 6_371_000.0*2*atan2(sqrt(h),sqrt(1-h))
    }
}
