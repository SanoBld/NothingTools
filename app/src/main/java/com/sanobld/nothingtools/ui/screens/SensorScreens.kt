package com.sanobld.nothingtools.ui.screens

import android.Manifest
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.sanobld.nothingtools.ui.components.NSearchField
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NToolPage
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.StatPair
import com.sanobld.nothingtools.ui.components.rememberPermission
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.theme.NDot
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** A soft spring: values glide to their target instead of jumping (no jerks). */
private fun <T> glide() = spring<T>(dampingRatio = 0.85f, stiffness = 90f)

/** A message for a phone without the sensor. */
@Composable
private fun NoSensor() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        NText(stringResource(R.string.no_sensor), NTheme.type.body, color = NTheme.colors.text2)
    }
}

// ── Compass ──────────────────────────────────────────────────────────────────

/**
 * Compass in the style of the Glyph timer: a ring of ticks over the whole width that turns with the
 * phone, the red dot on north, a fixed tick at the top, the heading in the dot matrix in the middle.
 * A tick vibrates every 30°, a firm one when north is reached.
 */
@Composable
fun CompassScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val haptics = rememberHaptics()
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

    // Vibrate when the heading crosses a 30° mark (firm on north)
    val sector = ((deg + 15f) / 30f).toInt() % 12
    var lastSector by remember { mutableIntStateOf(-1) }
    LaunchedEffect(sector) {
        if (lastSector != -1 && sector != lastSector) { if (sector == 0) haptics.confirm() else haptics.tick() }
        lastSector = sector
    }

    NToolPage(stringResource(R.string.tool_compass), onBack) {
        if (!heading.available.value) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(8.dp)
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    tickRing(c.text3, c.text2, count = 72, major = 6, rotation = -deg)
                    listOf(0f to names[0], 90f to names[2], 180f to names[4], 270f to names[6]).forEach { (a, label) ->
                        val rad = Math.toRadians((a - deg - 90f).toDouble())
                        val p = Offset(center.x + r * 0.76f * cos(rad).toFloat(), center.y + r * 0.76f * sin(rad).toFloat())
                        drawLabel(measurer, label, p, if (a == 0f) c.accent else c.text2)
                    }
                    rotate(-deg) { drawCircle(c.accent, 7.dp.toPx(), Offset(center.x, center.y - r * 0.88f)) }
                    drawLine(c.ink, Offset(center.x, 0f), Offset(center.x, r * 0.13f), 3.dp.toPx())
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NText("${deg.roundToInt()}°", NTheme.type.dotHuge)
                    NText(cardinal(deg, names), NTheme.type.dotSmall, color = c.text2)
                }
            }
            Gap(16.dp)
            NModeTabs(listOf(stringResource(R.string.north_magnetic), stringResource(R.string.north_true)), mode, { mode = it; if (it == 1 && !perm.granted) perm.request() })
            Gap(8.dp)
            PageColumn {
                val strength = field?.let { sqrt(it[0] * it[0] + it[1] * it[1] + it[2] * it[2]) }
                StatPair(
                    stringResource(R.string.magnetic_field) to (strength?.let { "${it.roundToInt()} µT" } ?: "--"),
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

private fun DrawScope.drawLabel(m: TextMeasurer, text: String, at: Offset, color: Color) {
    val layout = m.measure(text, TextStyle(fontFamily = NDot, fontSize = 20.sp, color = color))
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
}

// ── Level ────────────────────────────────────────────────────────────────────

/**
 * Bubble level over the whole width: a dot grid in a circle, the bubble glides on a soft spring and
 * turns to ink with a firm vibration when the phone is level. On edge: a line that stays horizontal.
 */
@Composable
fun LevelScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val g by rememberSensorValues(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_GAME)
    var mode by rememberSaveable { mutableIntStateOf(0) }

    NToolPage(stringResource(R.string.tool_level), onBack) {
        if (!hasSensor(Sensor.TYPE_ACCELEROMETER)) { NoSensor(); return@NToolPage }
        val v = g ?: floatArrayOf(0f, 0f, 9.81f)
        val ax = Math.toDegrees(atan2(v[0].toDouble(), sqrt((v[1] * v[1] + v[2] * v[2]).toDouble()))).toFloat()
        val ay = Math.toDegrees(atan2(v[1].toDouble(), sqrt((v[0] * v[0] + v[2] * v[2]).toDouble()))).toFloat()
        val edge = Math.toDegrees(atan2(v[0].toDouble(), v[1].toDouble())).toFloat()
        // The springs filter the sensor noise and give the bubble its weight
        val sx by animateFloatAsState(ax, glide(), label = "sx")
        val sy by animateFloatAsState(ay, glide(), label = "sy")
        val se by animateFloatAsState(edge, glide(), label = "se")
        val level = if (mode == 0) abs(sx) < 0.6f && abs(sy) < 0.6f else abs(se) < 0.6f
        LaunchedEffect(level) { if (level) haptics.confirm() }
        val bubble by animateColorAsState(if (level) c.ink else c.accent, label = "bubble")

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(8.dp)
            Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    if (mode == 0) {
                        drawCircle(c.card, r)
                        circleDots(c.text3, r)
                        drawCircle(if (level) c.ink else c.text2, r * 0.17f, style = Stroke(1.5.dp.toPx()))
                        val k = (r * 0.78f) / 30f
                        val bx = (-sx * k).coerceIn(-r * 0.78f, r * 0.78f)
                        val by = (sy * k).coerceIn(-r * 0.78f, r * 0.78f)
                        drawCircle(bubble, r * 0.13f, Offset(center.x + bx, center.y + by))
                    } else {
                        tickRing(c.text3, c.text2, count = 72, major = 18)
                        rotate(-se) {
                            drawLine(bubble, Offset(center.x - r * 0.86f, center.y), Offset(center.x + r * 0.86f, center.y), 4.dp.toPx())
                        }
                        drawLine(c.text3, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.dp.toPx())
                    }
                }
            }
            Gap(16.dp)
            if (mode == 0) PageColumn { StatPair("X" to "%.1f°".format(abs(sx)), "Y" to "%.1f°".format(abs(sy))) }
            else NText("%.1f°".format(abs(se)), NTheme.type.dotHuge)
            Spacer(Modifier.weight(1f))
            NModeTabs(listOf(stringResource(R.string.level_flat), stringResource(R.string.level_edge)), mode, { mode = it })
            Gap(12.dp)
        }
    }
}

/** Dots inside a circle (the grid of the level). */
private fun DrawScope.circleDots(color: Color, r: Float) {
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
    val gauge by animateFloatAsState((kotlin.math.log10((lux ?: 0f) + 1f)) / 5f, glide(), label = "lux")

    NToolPage(stringResource(R.string.tool_light), onBack) {
        if (!hasSensor(Sensor.TYPE_LIGHT)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.6f))
            com.sanobld.nothingtools.ui.components.BigValue(lux?.roundToInt()?.toString() ?: "0", "lx")
            NText(stringResource(lightLabel(lux ?: 0f)), NTheme.type.body, color = c.text2)
            Gap(32.dp)
            PageColumn {
                DotBar(gauge, count = 20, height = 12.dp)
                Gap(24.dp)
                StatPair(
                    stringResource(R.string.min) to (if (min == Float.MAX_VALUE) "--" else "${min.roundToInt()} lx"),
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

/** Every sensor of the phone, with a search field; tap one to open its live page. */
@Composable
fun SensorsScreen(onBack: () -> Unit, openSensor: (Int) -> Unit) {
    val ctx = LocalContext.current
    val sensors = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = sensors.withIndex().filter { query.isBlank() || it.value.name.contains(query.trim(), true) || it.value.vendor.contains(query.trim(), true) }

    NListPage(stringResource(R.string.tool_sensors), onBack) {
        item { PageColumn { NSearchField(query, { query = it }, stringResource(R.string.search_sensors)) } }
        item { PageColumn { NSection(stringResource(R.string.sensors_count, shown.size)) } }
        item {
            PageColumn {
                NGroup {
                    shown.forEach { (i, s) -> item { NRow(s.name, subtitle = s.vendor, onClick = { openSensor(i) }) } }
                }
            }
        }
    }
}

/** One sensor live: each axis in the dot matrix and a moving line of its last values. */
@Composable
fun SensorDetailScreen(index: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val sensor = remember(index) { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).getOrNull(index) }
    if (sensor == null) { onBack(); return }
    val values by rememberSensorValues(sensor.type, SensorManager.SENSOR_DELAY_GAME)
    val history = remember { mutableStateListOf<Float>() }
    LaunchedEffect(values) {
        values?.firstOrNull()?.let { history.add(it); if (history.size > 150) history.removeAt(0) }
    }

    val rows = listOf(
        stringResource(R.string.vendor) to sensor.vendor,
        stringResource(R.string.sensor_type) to sensor.stringType.substringAfterLast('.'),
        stringResource(R.string.range) to "%.1f".format(sensor.maximumRange),
        stringResource(R.string.resolution) to "%.4f".format(sensor.resolution),
        stringResource(R.string.power) to "%.2f mA".format(sensor.power),
    )

    NListPage(sensor.name, onBack) {
        item {
            PageColumn {
                NCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val vs = values
                        if (vs == null) NText("--", NTheme.type.dotLarge)
                        else vs.take(3).forEachIndexed { i, x ->
                            Row(verticalAlignment = Alignment.Bottom) {
                                if (vs.size > 1) NText("${"XYZ"[i]}", NTheme.type.dotSmall, Modifier.padding(end = 14.dp, bottom = 6.dp), color = c.text2)
                                NText("%.2f".format(x), NTheme.type.dotLarge)
                            }
                        }
                    }
                }
                Gap(8.dp)
                // Live line of the first value
                NCard(Modifier.fillMaxWidth().height(160.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        if (history.size < 2) return@Canvas
                        val lo = history.min()
                        val hi = history.max().let { if (it - lo < 1e-3f) lo + 1f else it }
                        val path = Path()
                        history.forEachIndexed { i, y ->
                            val px = size.width * i / 149f
                            val py = size.height * (1f - (y - lo) / (hi - lo))
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(path, c.ink, style = Stroke(2.dp.toPx()))
                        drawCircle(c.accent, 4.dp.toPx(), Offset(size.width * (history.size - 1) / 149f, size.height * (1f - (history.last() - lo) / (hi - lo))))
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.details)) } }
        item {
            PageColumn {
                NGroup {
                    rows.forEach { (k, v) -> item { NRow(k, trailing = { com.sanobld.nothingtools.ui.components.NValue(v) }) } }
                }
            }
        }
    }
}
