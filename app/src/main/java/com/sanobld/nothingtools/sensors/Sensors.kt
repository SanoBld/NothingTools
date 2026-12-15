package com.sanobld.nothingtools.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

fun Context.sensorManager(): SensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

/** True when the phone has a sensor of [type]. */
@Composable
fun hasSensor(type: Int): Boolean {
    val ctx = LocalContext.current
    return remember(type) { Demo.on || ctx.sensorManager().getDefaultSensor(type) != null }
}

/** Live values of the sensor of [type], or null before the first reading (or without the sensor). */
@Composable
fun rememberSensorValues(type: Int, rate: Int = SensorManager.SENSOR_DELAY_UI): State<FloatArray?> {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val state = remember(type) { mutableStateOf(if (Demo.on) Demo.values(type) else null) }
    DisposableEffect(type, rate, onScreen) {
        if (!onScreen || Demo.on) return@DisposableEffect onDispose {}
        val sm = ctx.sensorManager()
        val sensor = sm.getDefaultSensor(type)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { state.value = e.values.copyOf() }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        if (sensor != null) sm.registerListener(listener, sensor, rate)
        onDispose { sm.unregisterListener(listener) }
    }
    return state
}

/** Heading of the phone, in degrees from magnetic north (0..360), smoothed; and the accuracy. */
class Heading {
    val degrees = mutableFloatStateOf(0f)
    val accuracy = mutableIntStateOf(SensorManager.SENSOR_STATUS_UNRELIABLE)
    val available = mutableStateOf(true)
}

@Composable
fun rememberHeading(rate: Int = SensorManager.SENSOR_DELAY_GAME): Heading {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val heading = remember {
        Heading().apply { if (Demo.on) { degrees.floatValue = Demo.HEADING; accuracy.intValue = SensorManager.SENSOR_STATUS_ACCURACY_HIGH } }
    }
    DisposableEffect(onScreen, rate) {
        if (!onScreen || Demo.on) return@DisposableEffect onDispose {}
        val sm = ctx.sensorManager()
        val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val r = FloatArray(9)
        val o = FloatArray(3)
        val g = FloatArray(3)
        val m = FloatArray(3)
        var hasG = false
        var hasM = false
        var smooth = Float.NaN

        fun push(azimuthRad: Float) {
            val deg = ((Math.toDegrees(azimuthRad.toDouble()).toFloat() + 360f) % 360f)
            // Low-pass filter that understands the 359 -> 0 jump
            smooth = if (smooth.isNaN()) deg else {
                var d = deg - smooth
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                (smooth + d * 0.15f + 360f) % 360f
            }
            heading.degrees.floatValue = smooth
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(r, e.values)
                        SensorManager.getOrientation(r, o)
                        push(o[0])
                    }
                    Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(e.values, 0, g, 0, 3); hasG = true }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(e.values, 0, m, 0, 3); hasM = true
                        if (rotation == null && hasG && SensorManager.getRotationMatrix(r, null, g, m)) {
                            SensorManager.getOrientation(r, o)
                            push(o[0])
                        }
                    }
                }
            }

            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {
                if (s?.type == Sensor.TYPE_MAGNETIC_FIELD) heading.accuracy.intValue = accuracy
            }
        }
        heading.available.value = rotation != null || (accel != null && magnet != null)
        if (rotation != null) sm.registerListener(listener, rotation, rate)
        else if (accel != null) sm.registerListener(listener, accel, rate)
        if (magnet != null) sm.registerListener(listener, magnet, rate)
        onDispose { sm.unregisterListener(listener) }
    }
    return heading
}

/** Short name of a compass direction (N, NE, E...). */
fun cardinal(deg: Float, names: List<String>): String {
    val i = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return names[i]
}
