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
import kotlin.math.abs

fun Context.sensorManager(): SensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager

/** True when the phone has a sensor of [type]. */
@Composable
fun hasSensor(type: Int): Boolean {
    val ctx = LocalContext.current
    return remember(type) { Demo.on || ctx.sensorManager().getDefaultSensor(type) != null }
}

/**
 * Live values of the sensor of [type] (or of the exact [sensor] given), or null before the first
 * reading. The sensor runs only while [active] and the app is on screen.
 */
@Composable
fun rememberSensorValues(
    type: Int,
    rate: Int = SensorManager.SENSOR_DELAY_UI,
    active: Boolean = true,
    sensor: Sensor? = null,
): State<FloatArray?> {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val state = remember(type, sensor) { mutableStateOf(if (Demo.on) Demo.values(type) else null) }
    DisposableEffect(type, sensor, rate, onScreen, active) {
        if (!onScreen || !active || Demo.on) return@DisposableEffect onDispose {}
        val sm = ctx.sensorManager()
        val s = sensor ?: sm.getDefaultSensor(type)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) { state.value = e.values.copyOf() }
            override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
        }
        if (s != null) runCatching { sm.registerListener(listener, s, rate) }
        onDispose { sm.unregisterListener(listener) }
    }
    return state
}

/**
 * Low-pass filter that follows fast moves at once and calms small shakes: the bigger the change,
 * the less it is smoothed. That keeps the latency low without jitter.
 */
class AdaptiveFilter(private val calm: Float = 0.08f, private val reach: Float = 25f) {
    private var value = Float.NaN
    fun push(x: Float): Float {
        value = if (value.isNaN()) x else value + (x - value) * (calm + abs(x - value) / reach).coerceAtMost(0.85f)
        return value
    }
}

/** Heading of the phone, in degrees from magnetic north (0..360), filtered; its accuracy; and how it is held. */
class Heading {
    val degrees = mutableFloatStateOf(0f)
    val accuracy = mutableIntStateOf(SensorManager.SENSOR_STATUS_UNRELIABLE)
    val available = mutableStateOf(true)
    /** True when the phone is held up (screen facing you): the heading is then the one of the camera. */
    val upright = mutableStateOf(false)
}

@Composable
fun rememberHeading(rate: Int = SensorManager.SENSOR_DELAY_GAME, active: Boolean = true): Heading {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val heading = remember {
        Heading().apply { if (Demo.on) { degrees.floatValue = Demo.HEADING; accuracy.intValue = SensorManager.SENSOR_STATUS_ACCURACY_HIGH } }
    }
    DisposableEffect(onScreen, rate, active) {
        if (!onScreen || !active || Demo.on) return@DisposableEffect onDispose {}
        val sm = ctx.sensorManager()
        val rotation = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val r = FloatArray(9)
        val remapped = FloatArray(9)
        val o = FloatArray(3)
        val g = FloatArray(3)
        val m = FloatArray(3)
        var hasG = false
        var smooth = Float.NaN

        fun fromMatrix() {
            // Held flat: heading of the top of the phone. Held up (tilted more than ~50°): heading of
            // the back camera, so the compass still works when you look at it like a photo.
            val tilt = Math.toDegrees(kotlin.math.acos(r[8].coerceIn(-1f, 1f).toDouble())).toFloat()
            val up = if (heading.upright.value) tilt > 40f else tilt > 50f
            heading.upright.value = up
            if (up) {
                SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Z, remapped)
                SensorManager.getOrientation(remapped, o)
            } else SensorManager.getOrientation(r, o)
            val deg = (Math.toDegrees(o[0].toDouble()).toFloat() + 360f) % 360f
            // Adaptive filter that understands the 359 -> 0 jump
            smooth = if (smooth.isNaN()) deg else {
                var d = deg - smooth
                if (d > 180f) d -= 360f
                if (d < -180f) d += 360f
                val k = (0.1f + abs(d) / 30f).coerceAtMost(0.8f)
                (smooth + d * k + 360f) % 360f
            }
            heading.degrees.floatValue = smooth
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                when (e.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> { SensorManager.getRotationMatrixFromVector(r, e.values); fromMatrix() }
                    Sensor.TYPE_ACCELEROMETER -> { System.arraycopy(e.values, 0, g, 0, 3); hasG = true }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(e.values, 0, m, 0, 3)
                        if (rotation == null && hasG && SensorManager.getRotationMatrix(r, null, g, m)) fromMatrix()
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
        if (magnet != null) sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
    return heading
}

/** Short name of a compass direction (N, NE, E...). */
fun cardinal(deg: Float, names: List<String>): String {
    val i = (((deg + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
    return names[i]
}
