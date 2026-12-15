package com.sanobld.nothingtools.ui.screens

import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.sensors.hasSensor
import com.sanobld.nothingtools.sensors.rememberPaced
import com.sanobld.nothingtools.sensors.rememberSensorValues
import com.sanobld.nothingtools.sensors.sensorManager
import com.sanobld.nothingtools.ui.components.BigValue
import com.sanobld.nothingtools.ui.components.DotBar
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NCard
import com.sanobld.nothingtools.ui.components.NModeTabs
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NToolPage
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.PermissionCard
import com.sanobld.nothingtools.ui.components.StatPair
import com.sanobld.nothingtools.ui.components.tiltDots
import com.sanobld.nothingtools.ui.theme.NTheme
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val G = 9.80665f

/** X, Y and Z side by side, each with the colour of its line in the graph. */
@Composable
private fun AxisCards(values: List<String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEachIndexed { i, v ->
            NCard(Modifier.weight(1f), padding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(axisColor(i)))
                        NText("XYZ"[i].toString(), NTheme.type.caption, Modifier.padding(start = 6.dp), color = NTheme.colors.text2)
                    }
                    NText(v, NTheme.type.dotSmall, Modifier.padding(top = 6.dp), maxLines = 1)
                }
            }
        }
    }
}

/** Three-axis graph of the last ~10 seconds. */
@Composable
private fun AxesGraph(x: Float, y: Float, z: Float, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    val hx = rememberHistory(x, 120, 80)
    val hy = rememberHistory(y, 120, 80)
    val hz = rememberHistory(z, 120, 80)
    NCard(modifier.fillMaxWidth().height(120.dp)) {
        LineGraph(listOf(hx.values, hy.values, hz.values), List(3) { axisColor(it) }, c.accent, Modifier.fillMaxSize())
    }
}

// ── Accelerometer ────────────────────────────────────────────────────────────

/**
 * Accelerometer, with three tabs at the bottom: with gravity (a Glyph-like dot grid where the lit
 * spot follows the lean of the phone, the force in g, the axes, a graph), motion only (gravity
 * removed) and speed. Speed is read from the GPS: an accelerometer alone cannot tell how fast you
 * go, as its error adds up in a few seconds.
 */
@Composable
fun AccelerometerScreen(onBack: () -> Unit, metric: Boolean = true) {
    val c = NTheme.colors
    // 0 with gravity, 1 motion only, 2 speed
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val hasLinear = hasSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    val type = if (mode == 1 && hasLinear) Sensor.TYPE_LINEAR_ACCELERATION else Sensor.TYPE_ACCELEROMETER
    val raw by rememberSensorValues(type, SensorManager.SENSOR_DELAY_GAME)
    val tilt by rememberSensorValues(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_GAME)
    val v = raw ?: floatArrayOf(0f, 0f, if (type == Sensor.TYPE_ACCELEROMETER) G else 0f)
    val t = tilt ?: floatArrayOf(0f, 0f, G)
    val total = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) / G
    var peak by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(total, mode) { if (total > peak) peak = total }
    LaunchedEffect(mode) { peak = 0f }
    val shownTotal by rememberPaced(total, 120)
    val shown by rememberPaced(v, 120)

    // Speed tab: the GPS runs only while this tab is open
    val perm = com.sanobld.nothingtools.ui.components.rememberPermission(
        android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION,
    )
    val fix by com.sanobld.nothingtools.data.rememberFix(mode == 2 && perm.granted)
    val loc = fix.location
    val ms = if (loc != null && loc.hasSpeed()) loc.speed else null
    val speed = ms?.let { if (metric) it * 3.6f else it * 2.23694f }
    val unit = if (metric) "km/h" else "mph"
    val shownSpeed by rememberPaced(speed, 500)
    val speedHistory = rememberHistory(speed ?: Float.NaN, 60, 1000)
    var topSpeed by remember { mutableFloatStateOf(0f) }
    var speedSum by remember { mutableFloatStateOf(0f) }
    var speedN by remember { mutableIntStateOf(0) }
    LaunchedEffect(speed) { speed?.let { if (it > topSpeed) topSpeed = it; speedSum += it; speedN++ } }

    NToolPage(stringResource(R.string.tool_accel), onBack) {
        if (!hasSensor(Sensor.TYPE_ACCELEROMETER)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (mode == 2) {
                Spacer(Modifier.weight(0.5f))
                BigValue(shownSpeed?.roundToInt()?.toString() ?: "--", unit)
                if (perm.granted && shownSpeed == null) NText(stringResource(R.string.speed_wait), NTheme.type.body, Modifier.padding(horizontal = 24.dp), color = c.text2)
                Gap(28.dp)
                PageColumn {
                    if (!perm.granted) PermissionCard(stringResource(R.string.perm_location), perm.request)
                    else {
                        NCard(Modifier.fillMaxWidth().height(140.dp)) {
                            LineGraph(listOf(speedHistory.values), listOf(c.ink), c.accent, Modifier.fillMaxSize())
                        }
                        Gap(8.dp)
                        StatPair(
                            stringResource(R.string.max) to (if (speedN > 0) "${topSpeed.roundToInt()} $unit" else "--"),
                            stringResource(R.string.average) to (if (speedN > 0) "${(speedSum / speedN).roundToInt()} $unit" else "--"),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(0.25f))
                Canvas(Modifier.fillMaxWidth(0.5f).aspectRatio(1f)) { tiltDots(c.ink, c.text3, t[0], t[1], 9) }
                Gap(12.dp)
                BigValue("%.2f".format(shownTotal), "g")
                Spacer(Modifier.weight(0.2f))
                PageColumn {
                    AxisCards(shown.take(3).map { "%.1f".format(it) })
                    Gap(8.dp)
                    AxesGraph(v[0], v[1], v[2])
                    Gap(8.dp)
                    StatPair(
                        stringResource(R.string.accel_total) to "%.2f m/s²".format(shownTotal * G),
                        stringResource(R.string.accel_peak) to "%.2f g".format(peak),
                    )
                }
                Spacer(Modifier.weight(0.4f))
            }
            val labels = buildList {
                add(stringResource(R.string.accel_gravity))
                if (hasLinear) add(stringResource(R.string.accel_motion))
                add(stringResource(R.string.speed))
            }
            NModeTabs(
                labels, if (!hasLinear && mode == 2) 1 else mode,
                {
                    mode = if (!hasLinear && it == 1) 2 else it
                    if (mode == 2) { if (!perm.granted) perm.request(); topSpeed = 0f; speedSum = 0f; speedN = 0 }
                },
            )
            Gap(12.dp)
        }
    }
}

// ── Gyroscope ────────────────────────────────────────────────────────────────

/** Gyroscope: the speed of rotation in degrees per second, a dot gauge, the three axes and a graph. */
@Composable
fun GyroscopeScreen(onBack: () -> Unit) {
    val g by rememberSensorValues(Sensor.TYPE_GYROSCOPE, SensorManager.SENSOR_DELAY_GAME)
    val v = g ?: floatArrayOf(0f, 0f, 0f)
    val deg = v.map { Math.toDegrees(it.toDouble()).toFloat() }
    val speed = sqrt(deg[0] * deg[0] + deg[1] * deg[1] + deg[2] * deg[2])
    val shownSpeed by rememberPaced(speed, 120)
    val shown by rememberPaced(deg, 120)

    NToolPage(stringResource(R.string.tool_gyro), onBack) {
        if (!hasSensor(Sensor.TYPE_GYROSCOPE)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.5f))
            BigValue(shownSpeed.roundToInt().toString(), "°/s")
            NText(stringResource(R.string.gyro_speed), NTheme.type.body, color = NTheme.colors.text2)
            Gap(28.dp)
            PageColumn {
                DotBar((shownSpeed / 360f).coerceIn(0f, 1f), count = 24, height = 14.dp, animate = true)
                Gap(20.dp)
                AxisCards(shown.take(3).map { "%.0f".format(it) })
                Gap(8.dp)
                AxesGraph(deg[0], deg[1], deg[2])
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

// ── Barometer ────────────────────────────────────────────────────────────────

/** Barometer: pressure in hPa, the altitude it suggests, and the last minutes as a line. */
@Composable
fun BarometerScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val p by rememberSensorValues(Sensor.TYPE_PRESSURE, SensorManager.SENSOR_DELAY_UI)
    val hpa = p?.get(0)
    val shown by rememberPaced(hpa ?: 0f, 500)
    val history = rememberHistory(hpa ?: Float.NaN, 240, 500)
    val altitude = if (shown > 0f) SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, shown) else 0f

    NToolPage(stringResource(R.string.tool_baro), onBack) {
        if (!hasSensor(Sensor.TYPE_PRESSURE)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.5f))
            BigValue(if (hpa == null) "--" else "%.0f".format(shown), "hPa")
            NText("%.1f hPa".format(shown), NTheme.type.body, color = c.text2)
            Gap(28.dp)
            PageColumn {
                DotBar(((shown - 950f) / 110f).coerceIn(0f, 1f), count = 24, height = 14.dp, animate = true)
                Gap(20.dp)
                NCard(Modifier.fillMaxWidth().height(140.dp)) {
                    LineGraph(listOf(history.values), listOf(c.ink), c.accent, Modifier.fillMaxSize())
                }
                Gap(8.dp)
                StatPair(stringResource(R.string.baro_altitude) to "${altitude.roundToInt()} m", "hPa" to "%.2f".format(shown))
                NText(stringResource(R.string.baro_hint), NTheme.type.caption, Modifier.padding(top = 10.dp, start = 4.dp), color = c.text2)
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

// ── Proximity ────────────────────────────────────────────────────────────────

/** Proximity: NEAR or FAR in the dot matrix, with a big dot that is lit when something is close. */
@Composable
fun ProximityScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val v by rememberSensorValues(Sensor.TYPE_PROXIMITY, SensorManager.SENSOR_DELAY_UI)
    val range = remember { ctx.sensorManager().getDefaultSensor(Sensor.TYPE_PROXIMITY)?.maximumRange ?: 5f }
    val cm = v?.get(0)
    val near = cm != null && cm < range.coerceAtMost(5f)

    NToolPage(stringResource(R.string.tool_prox), onBack) {
        if (!hasSensor(Sensor.TYPE_PROXIMITY)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.fillMaxWidth(0.5f).aspectRatio(1f).clip(CircleShape).background(if (near) c.ink else c.card),
                contentAlignment = Alignment.Center,
            ) {
                NText(
                    stringResource(if (near) R.string.prox_near else R.string.prox_far), NTheme.type.dotSmall,
                    color = if (near) c.onInk else c.text2,
                )
            }
            Gap(28.dp)
            BigValue(if (cm == null) "--" else "%.1f".format(cm), "cm")
            Spacer(Modifier.weight(1f))
        }
    }
}
