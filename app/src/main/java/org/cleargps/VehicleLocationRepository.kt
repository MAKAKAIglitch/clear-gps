package org.cleargps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class VehicleLocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double?,
    val receivedAtMillis: Long,
    val receivedAtElapsedRealtimeNanos: Long
)
internal data class VehicleLocationState(val fix: VehicleLocationFix? = null, val status: String = "Ожидание Android Auto")

internal object VehicleLocationRepository {
    private val mutableState = MutableStateFlow(VehicleLocationState())
    val state: StateFlow<VehicleLocationState> = mutableState.asStateFlow()

    fun publish(fix: VehicleLocationFix) {
        if (!fix.latitude.isFinite() || fix.latitude !in -90.0..90.0 ||
            !fix.longitude.isFinite() || fix.longitude !in -180.0..180.0) return
        mutableState.value = VehicleLocationState(
            fix.copy(accuracyMeters = fix.accuracyMeters?.takeIf { it.isFinite() && it > 0.0 }),
            "Поток Android Auto активен"
        )
    }

    fun setStatus(status: String) { mutableState.value = VehicleLocationState(status = status) }
}
