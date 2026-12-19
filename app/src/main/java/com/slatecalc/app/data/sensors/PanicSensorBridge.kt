package com.slatecalc.app.data.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Coordinates accelerometer panic-shake detection and background auto-lock countdowns.
 * Thresholds are conservative to prevent accidental locks during normal walking/handling.
 */
class PanicSensorBridge(
    context: Context,
    private val onPanicTriggered: () -> Unit,
    private val onAutoLockTimeout: () -> Unit,
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var autoLockJob: Job? = null
    private var isShakeListening = false
    private var lastShakeTimestampMs = 0L

    fun startShakeDetection() {
        if (isShakeListening || accelerometer == null) return
        sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
        isShakeListening = true
    }

    fun stopShakeDetection() {
        if (!isShakeListening) return
        sensorManager?.unregisterListener(this)
        isShakeListening = false
    }

    fun onAppBackgrounded(
        panicOnBackground: Boolean,
        autoLockTimeoutSeconds: Int,
    ) {
        autoLockJob?.cancel()
        if (!panicOnBackground) return

        val clamped = autoLockTimeoutSeconds.coerceIn(0, 3600)
        if (clamped == 0) {
            onAutoLockTimeout()
            return
        }

        autoLockJob = scope.launch {
            delay(clamped * 1000L)
            onAutoLockTimeout()
        }
    }

    fun onAppForegrounded() {
        autoLockJob?.cancel()
        autoLockJob = null
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
        if (gForce > SHAKE_G_THRESHOLD) {
            val now = System.currentTimeMillis()
            if (now - lastShakeTimestampMs > SHAKE_DEBOUNCE_MS) {
                lastShakeTimestampMs = now
                onPanicTriggered()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun release() {
        stopShakeDetection()
        autoLockJob?.cancel()
    }

    companion object {
        private const val SHAKE_G_THRESHOLD = 2.6
        private const val SHAKE_DEBOUNCE_MS = 1200L
    }
}
