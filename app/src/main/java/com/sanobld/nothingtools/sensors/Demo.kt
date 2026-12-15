package com.sanobld.nothingtools.sensors

import android.hardware.Sensor

/**
 * Fixed sensor values for the store screenshots (the test machine has no sensors).
 * Only the screenshot tests turn it on; the app never does.
 */
object Demo {
    @Volatile var on = false

    fun values(type: Int): FloatArray? = when (type) {
        Sensor.TYPE_ACCELEROMETER -> floatArrayOf(0.9f, -0.6f, 9.7f)
        Sensor.TYPE_MAGNETIC_FIELD -> floatArrayOf(12f, -28f, -38f)
        Sensor.TYPE_LIGHT -> floatArrayOf(420f)
        Sensor.TYPE_PRESSURE -> floatArrayOf(1013f)
        Sensor.TYPE_PROXIMITY -> floatArrayOf(5f)
        Sensor.TYPE_GYROSCOPE -> floatArrayOf(0.05f, -0.12f, 0.31f)
        else -> floatArrayOf(0.12f, -0.4f, 9.81f)
    }

    const val HEADING = 312f
}
