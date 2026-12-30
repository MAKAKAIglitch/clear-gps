package org.cleargps

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import org.cleargps.fusion.PositionMotionState
import kotlin.math.hypot

/**
 * Low-power activity classifier for temporal position stabilization.
 * Steps and sustained linear acceleration are positive movement evidence. Stationary requires
 * a quiet linear-acceleration + gyroscope window. Gyroscope rotation alone is not translation.
 */
internal class AndroidMotionActivityReader(context: Context) : SensorEventListener {
    private val manager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerationSensor = runCatching {
        manager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    }.getOrNull()
    private val gyroscopeSensor = runCatching {
        manager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
    }.getOrNull()
    private val stepDetectorSensor = runCatching {
        manager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    }.getOrNull()
    private val stepCounterSensor = runCatching {
        manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    }.getOrNull()

    private val lock = Any()
    @Volatile private var registered = false
    private var lastAccelerationNanos = 0L
    private var lastGyroscopeNanos = 0L
    private var lastStepNanos = 0L
    private var movementEvidenceUntilNanos = 0L
    private var rotationActivityUntilNanos = 0L
    private var quietSinceNanos = 0L
    private var previousStepCount: Float? = null

    @Synchronized
    fun start(): Boolean {
        if (registered) return true
        val sensorManager = manager ?: return false
        val acceleration = accelerationSensor ?: return false
        val gyroscope = gyroscopeSensor ?: return false
        return try {
            val accelerationOk = sensorManager.registerListener(this, acceleration, SENSOR_PERIOD_MICROS)
            val gyroscopeOk = accelerationOk &&
                sensorManager.registerListener(this, gyroscope, SENSOR_PERIOD_MICROS)
            if (!accelerationOk || !gyroscopeOk) {
                sensorManager.unregisterListener(this)
                resetState()
                false
            } else {
                stepDetectorSensor?.let {
                    sensorManager.registerListener(this, it, SENSOR_PERIOD_MICROS)
                }
                stepCounterSensor?.let {
                    sensorManager.registerListener(this, it, SENSOR_PERIOD_MICROS)
                }
                registered = true
                resetState()
                true
            }
        } catch (_: RuntimeException) {
            runCatching { sensorManager.unregisterListener(this) }
            resetState()
            false
        }
    }

    @Synchronized
    fun stop() {
        registered = false
        runCatching { manager?.unregisterListener(this) }
        resetState()
    }

    fun state(nowElapsedRealtimeNanos: Long): PositionMotionState = synchronized(lock) {
        if (!registered || nowElapsedRealtimeNanos <= 0L) return@synchronized PositionMotionState.UNKNOWN
        if (lastAccelerationNanos <= 0L || lastGyroscopeNanos <= 0L ||
            nowElapsedRealtimeNanos < lastAccelerationNanos ||
            nowElapsedRealtimeNanos < lastGyroscopeNanos ||
            nowElapsedRealtimeNanos - lastAccelerationNanos > SENSOR_STALE_NANOS ||
            nowElapsedRealtimeNanos - lastGyroscopeNanos > SENSOR_STALE_NANOS
        ) return@synchronized PositionMotionState.UNKNOWN

        if (lastStepNanos > 0L && nowElapsedRealtimeNanos - lastStepNanos <= STEP_ACTIVE_NANOS) {
            return@synchronized PositionMotionState.MOVING
        }
        if (nowElapsedRealtimeNanos <= movementEvidenceUntilNanos) {
            return@synchronized PositionMotionState.MOVING
        }
        if (nowElapsedRealtimeNanos <= rotationActivityUntilNanos) {
            return@synchronized PositionMotionState.UNKNOWN
        }
        if (quietSinceNanos > 0L &&
            nowElapsedRealtimeNanos - quietSinceNanos >= STATIONARY_CONFIRMATION_NANOS
        ) return@synchronized PositionMotionState.STATIONARY
        PositionMotionState.UNKNOWN
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (!registered || event.timestamp <= 0L) return
        synchronized(lock) {
            if (!registered) return
            when (event.sensor.type) {
                Sensor.TYPE_LINEAR_ACCELERATION -> onAcceleration(event)
                Sensor.TYPE_GYROSCOPE -> onGyroscope(event)
                Sensor.TYPE_STEP_DETECTOR -> registerStep(event.timestamp)
                Sensor.TYPE_STEP_COUNTER -> onStepCounter(event)
            }
        }
    }

    private fun onAcceleration(event: SensorEvent) {
        if (event.values.size < 3 || event.values.take(3).any { !it.isFinite() }) return
        lastAccelerationNanos = event.timestamp
        val magnitude = hypot(hypot(event.values[0].toDouble(), event.values[1].toDouble()), event.values[2].toDouble())
        if (!magnitude.isFinite()) return
        if (magnitude >= MOVEMENT_ACCELERATION_THRESHOLD_MPS2) {
            movementEvidenceUntilNanos = maxOf(movementEvidenceUntilNanos, event.timestamp + MOVEMENT_HOLD_NANOS)
            quietSinceNanos = 0L
        } else {
            updateQuietWindow(event.timestamp)
        }
    }

    private fun onGyroscope(event: SensorEvent) {
        if (event.values.size < 3 || event.values.take(3).any { !it.isFinite() }) return
        lastGyroscopeNanos = event.timestamp
        val angularRate = hypot(hypot(event.values[0].toDouble(), event.values[1].toDouble()), event.values[2].toDouble())
        if (!angularRate.isFinite()) return
        if (angularRate >= ROTATION_ACTIVITY_THRESHOLD_RAD_PER_SECOND) {
            rotationActivityUntilNanos = maxOf(rotationActivityUntilNanos, event.timestamp + ROTATION_HOLD_NANOS)
            quietSinceNanos = 0L
        } else {
            updateQuietWindow(event.timestamp)
        }
    }

    private fun updateQuietWindow(timestampNanos: Long) {
        if (lastAccelerationNanos <= 0L || lastGyroscopeNanos <= 0L) return
        if (timestampNanos - minOf(lastAccelerationNanos, lastGyroscopeNanos) > SENSOR_PAIR_MAX_SKEW_NANOS) return
        if (timestampNanos > movementEvidenceUntilNanos &&
            timestampNanos > rotationActivityUntilNanos &&
            quietSinceNanos == 0L
        ) quietSinceNanos = timestampNanos
    }

    private fun registerStep(timestampNanos: Long) {
        lastStepNanos = timestampNanos
        movementEvidenceUntilNanos = maxOf(movementEvidenceUntilNanos, timestampNanos + MOVEMENT_HOLD_NANOS)
        quietSinceNanos = 0L
    }

    private fun onStepCounter(event: SensorEvent) {
        val count = event.values.firstOrNull()?.takeIf { it.isFinite() } ?: return
        val previous = previousStepCount
        previousStepCount = count
        if (previous != null && count > previous) registerStep(event.timestamp)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_GYROSCOPE && accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            synchronized(lock) { quietSinceNanos = 0L }
        }
    }

    private fun resetState() = synchronized(lock) {
        lastAccelerationNanos = 0L
        lastGyroscopeNanos = 0L
        lastStepNanos = 0L
        movementEvidenceUntilNanos = 0L
        rotationActivityUntilNanos = 0L
        quietSinceNanos = 0L
        previousStepCount = null
    }

    private companion object {
        const val SENSOR_PERIOD_MICROS = 100_000
        const val SENSOR_STALE_NANOS = 1_500_000_000L
        const val SENSOR_PAIR_MAX_SKEW_NANOS = 300_000_000L
        const val STEP_ACTIVE_NANOS = 3_000_000_000L
        const val MOVEMENT_HOLD_NANOS = 2_500_000_000L
        const val ROTATION_HOLD_NANOS = 1_000_000_000L
        const val STATIONARY_CONFIRMATION_NANOS = 4_000_000_000L
        const val MOVEMENT_ACCELERATION_THRESHOLD_MPS2 = 0.35
        const val ROTATION_ACTIVITY_THRESHOLD_RAD_PER_SECOND = 0.18
    }
}
