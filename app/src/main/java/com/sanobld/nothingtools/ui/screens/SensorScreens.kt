package com.sanobld.nothingtools.ui.screens

import android.Manifest
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.rememberFix
import com.sanobld.nothingtools.sensors.cardinal
import com.sanobld.nothingtools.sensors.hasSensor
import com.sanobld.nothingtools.sensors.rememberHeading
import com.sanobld.nothingtools.sensors.rememberSensorValues
import com.sanobld.nothingtools.sensors.sensorManager
import com.sanobld.nothingtools.ui.components.DotBar
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NCard
import com.sanobld.nothingtools.ui.components.NGroup
import com.sanobld.nothingtools.ui.components.NListPage
import com.sanobld.nothingtools.ui.components.NModeTabs
import com.sanobld.nothingtools.ui.components.NRow
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NToolPage
import com.sanobld.nothingtools.ui.components.NValue
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.StatPair
import com.sanobld.nothingtools.ui.components.dotGrid
import com.sanobld.nothingtools.ui.components.rememberPermission
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.theme.NDot
import com.sanobld.nothingtools.ui.theme.NTheme
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A message for a phone without the sensor. */
@Composable
private fun NoSensor() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        NText(stringResource(R.string.no_sensor), NTheme.type.body, color = NTheme.colors.text2)
    }
}

// ── Compass ──────────────────────────────────────────────────────────────────

/**
 * Compass in the style of the Glyph timer: a ring of ticks that turns with the phone, a red dot on
 * north, a fixed ink tick at the top, the heading in the dot matrix in the middle.
 */
@Composable
fun CompassScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val heading = rememberHeading()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val perm = rememberPermission(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    val fix by rememberFix(mode == 1 && perm.granted)
    val field by rememberSensorValues(Sensor.TYPE_MAGNETIC_FIELD)
    val names = stringArrayResource(R.array.cardinals).toList()
    val measurer = rememberTextMeasurer()

    // True north = magnetic heading + declination at the current place
    val declination = fix.location?.let {
        GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), it.altitude.toFloat(), System.currentTimeMillis()).declination
    } ?: 0f
    val deg = ((heading.degrees.floatValue + if (mode == 1) declination else 0f) + 360f) % 360f

    NToolPage(stringResource(R.string.tool_compass), onBack) {
        if (!heading.available.value) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(16.dp)
            Box(Modifier.fillMaxWidth(0.86f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    tickRing(c.text3, c.text2, count = 72, major = 6, rotation = -deg)
                    // Cardinal letters on the turning ring
                    listOf(0f to names[0], 90f to names[2], 180f to names[4], 270f to names[6]).forEach { (a, label) ->
                        val rad = Math.toRadians((a - deg - 90f).toDouble())
                        val p = Offset(center.x + r * 0.74f * cos(rad).toFloat(), center.y + r * 0.74f * sin(rad).toFloat())
                        drawLabel(measurer, label, p, if (a == 0f) c.accent else c.text2)
                    }
                    // North dot, in the accent
                    rotate(-deg) { drawCircle(c.accent, 6.dp.toPx(), Offset(center.x, center.y - r * 0.86f)) }
                    // Fixed tick at the top: where the phone points
                    drawLine(c.ink, Offset(center.x, 0f), Offset(center.x, r * 0.12f), 3.dp.toPx())
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NText("${deg.roundToInt()}°", NTheme.type.dotHuge)
                    NText(cardinal(deg, names), NTheme.type.dotSmall, color = c.text2)
                }
            }
            Gap(24.dp)
            NModeTabs(listOf(stringResource(R.string.north_magnetic), stringResource(R.string.north_true)), mode, { mode = it; if (it == 1 && !perm.granted) perm.request() })
            Gap(8.dp)
            PageColumn {
                val strength = field?.let { sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2]) }
                StatPair(
                    stringResource(R.string.magnetic_field) to (strength?.let { "${it.roundToInt()} µT" } ?: "—"),
                    stringResource(R.string.accuracy) to stringResource(
                        when (heading.accuracy.intValue) {
                            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> R.string.acc_high
                            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> R.string.acc_medium
                            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> R.string.acc_low
                            else -> R.string.acc_unreliable
                        },
                    ),
                )
                if (heading.accuracy.intValue <= SensorManager.SENSOR_STATUS_ACCURACY_LOW) {
                    Gap(8.dp)
                    NCard(Modifier.fillMaxWidth()) { NText(stringResource(R.string.calibrate_hint), NTheme.type.body, color = c.text2) }
                }
                if (mode == 1 && fix.location == null) {
                    Gap(8.dp)
                    NCard(Modifier.fillMaxWidth()) { NText(stringResource(R.string.true_north_wait), NTheme.type.body, color = c.text2) }
                }
                Gap(24.dp)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLabel(m: TextMeasurer, text: String, at: Offset, color: androidx.compose.ui.graphics.Color) {
    val layout = m.measure(text, TextStyle(fontFamily = NDot, fontSize = 18.sp, color = color))
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
}

// ── Level ────────────────────────────────────────────────────────────────────

/** Bubble level: a dot grid in a circle, the bubble in the accent, the two angles in the dot matrix. */
@Composable
fun LevelScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val g by rememberSensorValues(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_GAME)
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val sx = remember { mutableFloatStateOf(0f) }
    val sy = remember { mutableFloatStateOf(0f) }

    NToolPage(stringResource(R.string.tool_level), onBack) {
        if (!hasSensor(Sensor.TYPE_ACCELEROMETER)) { NoSensor(); return@NToolPage }
        val v = g ?: floatArrayOf(0f, 0f, 9.81f)
        // Angles around the two axes of the screen, smoothed
        val ax = Math.toDegrees(atan2(v[0].toDouble(), sqrt((v[1] * v[1] + v[2] * v[2]).toDouble()))).toFloat()
        val ay = Math.toDegrees(atan2(v[1].toDouble(), sqrt((v[0] * v[0] + v[2] * v[2]).toDouble()))).toFloat()
        sx.floatValue += (ax - sx.floatValue) * 0.2f
        sy.floatValue += (ay - sy.floatValue) * 0.2f
        // On edge: angle of the long side against the horizon
        val edge = Math.toDegrees(atan2(v[0].toDouble(), v[1].toDouble())).toFloat()
        val flat = abs(sx.floatValue) < 0.5f && abs(sy.floatValue) < 0.5f
        val edgeLevel = abs(edge) < 0.5f

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(16.dp)
            Box(Modifier.fillMaxWidth(0.86f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    if (mode == 0) {
                        drawCircle(c.card, r)
                        clipCircleGrid(c.text3, r)
                        drawCircle(c.text2, r * 0.18f, style = Stroke(1.5.dp.toPx()))
                        // Bubble moves opposite to the tilt, as in a real level
                        val k = (r * 0.8f) / 30f
                        val bx = (-sx.floatValue * k).coerceIn(-r * 0.8f, r * 0.8f)
                        val by = (sy.floatValue * k).coerceIn(-r * 0.8f, r * 0.8f)
                        drawCircle(if (flat) c.ink else c.accent, r * 0.14f, Offset(center.x + bx, center.y + by))
                    } else {
                        // A horizontal line that stays level, and the phone's own axis
                        rotate(-edge) {
                            drawLine(if (edgeLevel) c.ink else c.accent, Offset(0f, center.y), Offset(size.width, center.y), 3.dp.toPx())
                        }
                        drawLine(c.text3, Offset(0f, center.y), Offset(size.width, center.y), 1.dp.toPx())
                    }
                }
            }
            Gap(24.dp)
            if (mode == 0) {
                StatPairCentered("X", "${sx.floatValue.roundToInt()}°", "Y", "${sy.floatValue.roundToInt()}°")
            } else {
                NText("${abs(edge).roundToInt()}°", NTheme.type.dotHuge)
            }
            Spacer(Modifier.weight(1f))
            NModeTabs(listOf(stringResource(R.string.level_flat), stringResource(R.string.level_edge)), mode, { mode = it })
            Gap(12.dp)
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.clipCircleGrid(color: androidx.compose.ui.graphics.Color, r: Float) {
    val step = 14.dp.toPx()
    var y = center.y - r
    while (y < center.y + r) {
        var x = center.x - r
        while (x < center.x + r) {
            val dx = x - center.x
            val dy = y - center.y
            if (dx * dx + dy * dy < (r - step) * (r - step)) drawCircle(color, 1.2.dp.toPx(), Offset(x, y))
            x += step
        }
        y += step
    }
}

@Composable
private fun StatPairCentered(l1: String, v1: String, l2: String, v2: String) {
    PageColumn { StatPair(l1 to v1, l2 to v2) }
}

// ── Light meter ──────────────────────────────────────────────────────────────

/** Light in lux, a dot gauge on a log scale, and the min / max since opening. */
@Composable
fun LightScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val v by rememberSensorValues(Sensor.TYPE_LIGHT)
    var min by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var max by remember { mutableFloatStateOf(0f) }
    val lux = v?.get(0)
    if (lux != null) { if (lux < min) min = lux; if (lux > max) max = lux }

    NToolPage(stringResource(R.string.tool_light), onBack) {
        if (!hasSensor(Sensor.TYPE_LIGHT)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.6f))
            com.sanobld.nothingtools.ui.components.BigValue(lux?.roundToInt()?.toString() ?: "--", "lx")
            NText(stringResource(lightLabel(lux ?: 0f)), NTheme.type.body, color = c.text2)
            Gap(32.dp)
            PageColumn {
                // 0 lx .. 100 000 lx on a log scale
                DotBar(((kotlin.math.log10((lux ?: 0f) + 1f)) / 5f), count = 20, height = 12.dp)
                Gap(24.dp)
                StatPair(
                    stringResource(R.string.min) to (if (min == Float.MAX_VALUE) "—" else "${min.roundToInt()} lx"),
                    stringResource(R.string.max) to "${max.roundToInt()} lx",
                )
            }
            Spacer(Modifier.weight(1f))
        }
    }
}

private fun lightLabel(lux: Float) = when {
    lux < 10 -> R.string.light_dark
    lux < 200 -> R.string.light_dim
    lux < 1000 -> R.string.light_indoor
    lux < 10000 -> R.string.light_shade
    else -> R.string.light_sun
}

// ── All sensors ──────────────────────────────────────────────────────────────

/** Every sensor of the phone; tap one to see its live values at the top. */
@Composable
fun SensorsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val sensors = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).sortedBy { it.type } }
    var picked by remember { mutableStateOf(sensors.firstOrNull()) }

    NListPage(stringResource(R.string.tool_sensors), onBack) {
        picked?.let { s ->
            item {
                PageColumn {
                    val values by rememberSensorValues(s.type)
                    NCard(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            NText(s.name, NTheme.type.title, maxLines = 2)
                            val vs = values
                            if (vs == null) NText("--", NTheme.type.dotLarge)
                            else vs.take(3).forEachIndexed { i, x ->
                                NText("${"XYZ"[i]}  ${"%.2f".format(x)}", NTheme.type.dotSmall)
                            }
                        }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.sensors_count, sensors.size)) } }
        item {
            PageColumn {
                NGroup {
                    sensors.forEach { s ->
                        item {
                            NRow(
                                s.name, subtitle = s.vendor, onClick = { picked = s },
                                trailing = { if (picked == s) com.sanobld.nothingtools.ui.components.AccentDot() },
                            )
                        }
                    }
                }
            }
        }
    }
}
