package org.cleargps

import android.Manifest
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.car.app.CarAppService
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.CarHardwareLocation
import androidx.car.app.hardware.info.CarSensors
import androidx.car.app.model.Action
import androidx.car.app.model.Header
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.car.app.validation.HostValidator
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

internal class AndroidAutoCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        // The DHU/host allow-all mode is restricted to debug builds.
        // Release builds deny hosts until the official Android Auto certificate allowlist is configured.
        return if ((applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0) HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
        else HostValidator.Builder(this)
            .addAllowedHosts(R.array.hosts_allowlist_sample_copy)
            .build()
    }

    override fun onCreateSession(): Session = object : Session() {
        override fun onCreateScreen(intent: Intent): Screen = AndroidAutoLocationScreen(carContext)
    }
}

private class AndroidAutoLocationScreen(carContext: androidx.car.app.CarContext) : Screen(carContext) {
    private var sensors: CarSensors? = null
    private var listening = false
    private val locationListener = OnCarDataAvailableListener<CarHardwareLocation> { data ->
        val value = data.location
        val location = value.value
        if (value.status == CarValue.STATUS_SUCCESS && location != null) {
            VehicleLocationRepository.publish(
                VehicleLocationFix(
                    location.latitude,
                    location.longitude,
                    location.takeIf { it.hasAccuracy() }?.accuracy?.toDouble(),
                    System.currentTimeMillis(),
                    android.os.SystemClock.elapsedRealtimeNanos()
                )
            )
        } else {
            VehicleLocationRepository.setStatus(when (value.status) {
                CarValue.STATUS_UNIMPLEMENTED -> carContext.getString(R.string.car_auto_unimplemented)
                CarValue.STATUS_UNAVAILABLE -> carContext.getString(R.string.car_auto_unavailable)
                else -> carContext.getString(R.string.car_auto_waiting)
            })
        }
        invalidate()
    }

    init {
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> startLocationStream()
                Lifecycle.Event.ON_DESTROY -> stopLocationStream()
                else -> Unit
            }
        })
    }

    private fun startLocationStream() {
        if (listening) return
        if (ContextCompat.checkSelfPermission(carContext, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            VehicleLocationRepository.setStatus(carContext.getString(R.string.car_auto_permission))
            invalidate()
            return
        }
        try {
            sensors = carContext.getCarService(CarHardwareManager::class.java).carSensors
            sensors?.addCarHardwareLocationListener(CarSensors.UPDATE_RATE_NORMAL, ContextCompat.getMainExecutor(carContext), locationListener)
            listening = true
            VehicleLocationRepository.setStatus(carContext.getString(R.string.car_auto_connected_waiting))
        } catch (error: Exception) {
            VehicleLocationRepository.setStatus(carContext.getString(R.string.car_auto_sensor_error, error.javaClass.simpleName))
        }
        invalidate()
    }

    private fun stopLocationStream() {
        if (listening) {
            try { sensors?.removeCarHardwareLocationListener(locationListener) } catch (_: Exception) { }
        }
        listening = false
        sensors = null
        VehicleLocationRepository.setStatus(carContext.getString(R.string.car_auto_session_ended))
    }

    override fun onGetTemplate(): Template {
        val state = VehicleLocationRepository.state.value
        val fix = state.fix
        val details = if (fix != null) {
            val accuracy = fix.accuracyMeters?.let { carContext.getString(R.string.car_auto_accuracy, it.toInt()) } ?: carContext.getString(R.string.car_auto_accuracy_missing)
            carContext.getString(R.string.car_auto_coordinates, String.format(java.util.Locale.US, "%.6f, %.6f", fix.latitude, fix.longitude), accuracy)
        } else state.status
        val pane = Pane.Builder()
            .addRow(Row.Builder().setTitle(carContext.getString(R.string.car_auto_location_title)).addText(details).build())
            .addRow(Row.Builder().setTitle("Clear GPS").addText(carContext.getString(R.string.car_auto_location_detail)).build())
            .build()
        return PaneTemplate.Builder(pane).setHeader(
            Header.Builder().setTitle("Clear GPS").setStartHeaderAction(Action.APP_ICON).build()
        ).build()
    }
}
