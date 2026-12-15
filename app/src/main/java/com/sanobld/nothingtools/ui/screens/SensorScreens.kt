package com.sanobld.nothingtools.ui.screens

import android.Manifest
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import com.sanobld.nothingtools.sensors.AdaptiveFilter
import com.sanobld.nothingtools.sensors.Demo
import com.sanobld.nothingtools.sensors.Immersive
import com.sanobld.nothingtools.sensors.cardinal
import com.sanobld.nothingtools.sensors.hasSensor
import com.sanobld.nothingtools.sensors.rememberHeading
import com.sanobld.nothingtools.sensors.rememberPaced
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
import com.sanobld.nothingtools.ui.components.NValue
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.PermissionCard
import com.sanobld.nothingtools.ui.components.StatPair
import com.sanobld.nothingtools.ui.components.pulseRing
import com.sanobld.nothingtools.ui.components.rememberPermission
import com.sanobld.nothingtools.ui.components.rememberPulse
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.theme.NDot
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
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

/** Angle distance on a circle, 0..180. */
private fun angleTo(a: Float, b: Float): Float { val d = abs((a - b + 540f) % 360f - 180f); return d }

// ── Compass ──────────────────────────────────────────────────────────────────

/**
 * Compass over the whole screen, in the style of the Glyph timer. The ring turns with the phone, the
 * red dot is north. Vibrations: a light tick every 15°, a tap on east, south and west, and a strong
 * double knock when north is reached, with a red pulse, the top mark in red and "NORTH" written.
 * Held up like a camera, it gives the direction of the back of the phone.
 */
@Composable
fun CompassScreen(onBack: () -> Unit) {
    Immersive()
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val heading = rememberHeading()
    var mode by rememberSaveable { mutableIntStateOf(0) }
    val perm = rememberPermission(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    val fix by rememberFix(mode == 1 && perm.granted)
    val field by rememberSensorValues(Sensor.TYPE_MAGNETIC_FIELD)
    val names = stringArrayResource(R.array.cardinals).toList()
    val measurer = rememberTextMeasurer()
    val pulse = rememberPulse()

    val declination = fix.location?.let {
        GeomagneticField(it.latitude.toFloat(), it.longitude.toFloat(), it.altitude.toFloat(), System.currentTimeMillis()).declination
    } ?: 0f
    val deg = ((heading.degrees.floatValue + if (mode == 1) declination else 0f) + 360f) % 360f
    // The number changes ~12 times a second: readable, while the dial moves at full rate
    val shown by rememberPaced(deg, 80)

    // North reached, with a margin so it does not flicker on the edge
    var atNorth by remember { mutableStateOf(Demo.on && angleTo(deg, 0f) < 3f) }
    val currentDeg by rememberUpdatedState(deg)
    LaunchedEffect(Unit) {
        var lastStep = -1
        var lastCardinal = -1
        while (isActive) {
            val d = currentDeg
            val n = angleTo(d, 0f)
            if (!atNorth && n < 2.5f) { atNorth = true; haptics.landmark(); pulse.trigger() }
            else if (atNorth && n > 7f) atNorth = false
            // East, south, west
            val card = listOf(90f, 180f, 270f).indexOfFirst { angleTo(d, it) < 2.5f }
            if (card >= 0 && card != lastCardinal) haptics.tap()
            lastCardinal = if (card >= 0) card else if (listOf(90f, 180f, 270f).all { angleTo(d, it) > 7f }) -1 else lastCardinal
            // Light tick every 15°
            val step = ((d + 7.5f) / 15f).toInt() % 24
            if (lastStep != -1 && step != lastStep && n > 7f && card < 0) haptics.tick()
            lastStep = step
            delay(16)
        }
    }
    val northInk by animateColorAsState(if (atNorth) c.accent else c.ink, tween(250), label = "north")
    val northLabel by animateFloatAsState(if (atNorth) 1f else 0f, tween(250), label = "northLabel")

    NToolPage(stringResource(R.string.tool_compass), onBack) {
        if (!heading.available.value) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.4f))
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    pulseRing(pulse.value, c.accent, r * 0.35f, r * 1.0f, 6.dp.toPx())
                    tickRing(c.text3, c.text2, count = 72, major = 6, rotation = -deg)
                    listOf(0f to names[0], 90f to names[2], 180f to names[4], 270f to names[6]).forEach { (a, label) ->
                        val rad = Math.toRadians((a - deg - 90f).toDouble())
                        val p = Offset(center.x + r * 0.76f * cos(rad).toFloat(), center.y + r * 0.76f * sin(rad).toFloat())
                        drawLabel(measurer, label, p, if (a == 0f) c.accent else c.text2, 22.sp)
                    }
                    rotate(-deg) { drawCircle(c.accent, (if (atNorth) 9 else 7).dp.toPx(), Offset(center.x, center.y - r * 0.88f)) }
                    // Fixed mark at the top: red when it points north
                    drawLine(northInk, Offset(center.x, 0f), Offset(center.x, r * 0.14f), 3.5.dp.toPx(), cap = StrokeCap.Round)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NText("${shown.roundToInt() % 360}°", NTheme.type.dotHuge, color = northInk)
                    Box(contentAlignment = Alignment.Center) {
                        NText(cardinal(shown, names), NTheme.type.dotSmall, Modifier.alpha(1f - northLabel), color = c.text2)
                        NText(stringResource(R.string.north_reached), NTheme.type.dotSmall, Modifier.alpha(northLabel), color = c.accent)
                    }
                }
            }
            Spacer(Modifier.weight(0.3f))
            NModeTabs(listOf(stringResource(R.string.north_magnetic), stringResource(R.string.north_true)), mode, { mode = it; if (it == 1 && !perm.granted) perm.request() })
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
                val hint = when {
                    heading.accuracy.intValue <= SensorManager.SENSOR_STATUS_ACCURACY_LOW && !Demo.on -> R.string.calibrate_hint
                    mode == 1 && fix.location == null && !Demo.on -> R.string.true_north_wait
                    heading.upright.value -> R.string.compass_upright
                    else -> null
                }
                if (hint != null) NText(stringResource(hint), NTheme.type.caption, Modifier.fillMaxWidth().padding(top = 10.dp, start = 4.dp), color = c.text2)
            }
            Gap(16.dp)
        }
    }
}

private fun DrawScope.drawLabel(m: TextMeasurer, text: String, at: Offset, color: Color, size: androidx.compose.ui.unit.TextUnit = 20.sp) {
    val layout = m.measure(text, TextStyle(fontFamily = NDot, fontSize = size, color = color))
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f))
}

// ── Level ────────────────────────────────────────────────────────────────────

/**
 * Bubble level over the whole screen. It picks the mode by itself: flat on a table it is a bubble,
 * held on its edge it is a line (tap a tab to lock a mode). When level: the bubble turns to ink,
 * a ring pulses out, "LEVEL" is written and the phone gives a firm vibration.
 */
@Composable
fun LevelScreen(onBack: () -> Unit) {
    Immersive()
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val g by rememberSensorValues(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_GAME)
    var locked by rememberSaveable { mutableIntStateOf(-1) }
    val pulse = rememberPulse()
    val fx = remember { AdaptiveFilter(0.12f, 6f) }
    val fy = remember { AdaptiveFilter(0.12f, 6f) }
    val fz = remember { AdaptiveFilter(0.12f, 6f) }

    NToolPage(stringResource(R.string.tool_level), onBack) {
        if (!hasSensor(Sensor.TYPE_ACCELEROMETER)) { NoSensor(); return@NToolPage }
        val raw = g ?: floatArrayOf(0f, 0f, 9.81f)
        val v = remember(raw) { floatArrayOf(fx.push(raw[0]), fy.push(raw[1]), fz.push(raw[2])) }
        // Flat when gravity is mostly on z
        val autoMode = if (abs(v[2]) > 6.5f) 0 else 1
        val mode = if (locked >= 0) locked else autoMode
        val ax = Math.toDegrees(atan2(v[0].toDouble(), sqrt((v[1] * v[1] + v[2] * v[2]).toDouble()))).toFloat()
        val ay = Math.toDegrees(atan2(v[1].toDouble(), sqrt((v[0] * v[0] + v[2] * v[2]).toDouble()))).toFloat()
        val edge = Math.toDegrees(atan2(v[0].toDouble(), v[1].toDouble())).toFloat().let { e ->
            // The nearest of the 4 sides: 0, 90, 180, -90 all count as level
            val q = (e / 90f).roundToInt() * 90f; e - q
        }
        val stiff = spring<Float>(dampingRatio = 0.82f, stiffness = 240f)
        val sx by animateFloatAsState(ax, stiff, label = "sx")
        val sy by animateFloatAsState(ay, stiff, label = "sy")
        val se by animateFloatAsState(edge, stiff, label = "se")
        val off = if (mode == 0) maxOf(abs(ax), abs(ay)) else abs(edge)
        var level by remember { mutableStateOf(false) }
        LaunchedEffect(off < 0.5f, off > 1.2f) {
            if (!level && off < 0.5f) { level = true; haptics.confirm(); pulse.trigger() }
            else if (level && off > 1.2f) level = false
        }
        val bubble by animateColorAsState(if (level) c.ink else c.accent, tween(200), label = "bubble")
        val label by animateFloatAsState(if (level) 1f else 0f, tween(200), label = "levelLabel")
        val shownX by rememberPaced(abs(sx), 100)
        val shownY by rememberPaced(abs(sy), 100)
        val shownE by rememberPaced(abs(se), 100)

        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.3f))
            Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = min(size.width, size.height) / 2f
                    if (mode == 0) {
                        drawCircle(c.card, r)
                        circleDots(c.text3, r)
                        drawCircle(if (level) c.ink else c.text2, r * 0.17f, style = Stroke(1.5.dp.toPx()))
                        pulseRing(pulse.value, c.ink, r * 0.17f, r, 4.dp.toPx())
                        val k = (r * 0.8f) / 25f
                        val bx = (-sx * k).coerceIn(-r * 0.8f, r * 0.8f)
                        val by = (sy * k).coerceIn(-r * 0.8f, r * 0.8f)
                        drawCircle(bubble, r * 0.13f, Offset(center.x + bx, center.y + by))
                    } else {
                        tickRing(c.text3, c.text2, count = 72, major = 18)
                        pulseRing(pulse.value, c.ink, r * 0.2f, r, 4.dp.toPx())
                        rotate(-se) {
                            drawLine(bubble, Offset(center.x - r * 0.86f, center.y), Offset(center.x + r * 0.86f, center.y), 5.dp.toPx(), cap = StrokeCap.Round)
                            drawCircle(bubble, 8.dp.toPx(), center)
                        }
                        drawLine(c.text3, Offset(center.x - r, center.y), Offset(center.x + r, center.y), 1.dp.toPx())
                    }
                }
                if (mode == 1) {
                    Column(Modifier.padding(top = 160.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        NText("%.1f°".format(shownE), NTheme.type.dotLarge)
                    }
                }
            }
            Gap(10.dp)
            Box(contentAlignment = Alignment.Center) {
                NText(stringResource(R.string.level_reached), NTheme.type.dotSmall, Modifier.alpha(label))
            }
            Gap(10.dp)
            if (mode == 0) PageColumn { StatPair("X" to "%.1f°".format(shownX), "Y" to "%.1f°".format(shownY)) }
            Spacer(Modifier.weight(1f))
            NModeTabs(
                listOf(stringResource(R.string.level_flat), stringResource(R.string.level_edge)), mode,
                { locked = if (locked == it) -1 else it },
            )
            NText(
                stringResource(if (locked < 0) R.string.level_auto else R.string.level_locked), NTheme.type.caption,
                Modifier.padding(bottom = 12.dp), color = c.text3,
            )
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

/** Light in lux: the number 4 times a second, a gauge, and the last minute as a line. */
@Composable
fun LightScreen(onBack: () -> Unit) {
    Immersive()
    val c = NTheme.colors
    val v by rememberSensorValues(Sensor.TYPE_LIGHT, SensorManager.SENSOR_DELAY_GAME)
    var min by remember { mutableFloatStateOf(Float.MAX_VALUE) }
    var max by remember { mutableFloatStateOf(0f) }
    val lux = v?.get(0)
    LaunchedEffect(lux) { if (lux != null) { if (lux < min) min = lux; if (lux > max) max = lux } }
    val shown by rememberPaced(lux ?: 0f, 250)
    val history = rememberHistory(lux ?: 0f, 240, 250)

    NToolPage(stringResource(R.string.tool_light), onBack) {
        if (!hasSensor(Sensor.TYPE_LIGHT)) { NoSensor(); return@NToolPage }
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(0.5f))
            com.sanobld.nothingtools.ui.components.BigValue(shown.roundToInt().toString(), "lx")
            NText(stringResource(lightLabel(shown)), NTheme.type.body, color = c.text2)
            Gap(28.dp)
            PageColumn {
                DotBar(kotlin.math.log10(shown + 1f) / 5f, count = 24, height = 14.dp, animate = true)
                Gap(20.dp)
                NCard(Modifier.fillMaxWidth().height(140.dp)) {
                    LineGraph(listOf(history.values.map { kotlin.math.log10(it + 1f) }), listOf(c.ink), c.accent, Modifier.fillMaxSize())
                }
                Gap(8.dp)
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

// ── History and graph ────────────────────────────────────────────────────────

/** The last [count] readings of [value], one every [periodMs] (it keeps moving even when the value does not). */
class History(count: Int) {
    val values = androidx.compose.runtime.mutableStateListOf<Float>().apply { repeat(count) { add(Float.NaN) } }
}

@Composable
fun rememberHistory(value: Float, count: Int, periodMs: Long): History {
    val h = remember { History(count) }
    val latest by rememberUpdatedState(value)
    LaunchedEffect(periodMs) {
        while (isActive) {
            h.values.removeAt(0); h.values.add(latest)
            delay(periodMs)
        }
    }
    return h
}

/** Lines of several series on a shared scale, newest on the right, with a dot on the last value. */
@Composable
fun LineGraph(series: List<List<Float>>, colors: List<Color>, dot: Color, modifier: Modifier) {
    Canvas(modifier) {
        val all = series.flatten().filter { !it.isNaN() }
        if (all.size < 2) return@Canvas
        var lo = all.min()
        var hi = all.max()
        if (hi - lo < 1e-3f) { lo -= 0.5f; hi += 0.5f }
        val pad = (hi - lo) * 0.12f
        lo -= pad; hi += pad
        // Faint middle line
        drawLine(Color.Gray.copy(alpha = 0.18f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx())
        series.forEachIndexed { si, s ->
            val n = s.size
            val path = Path()
            var started = false
            var last: Offset? = null
            s.forEachIndexed { i, y ->
                if (y.isNaN()) return@forEachIndexed
                val p = Offset(size.width * i / (n - 1).coerceAtLeast(1), size.height * (1f - (y - lo) / (hi - lo)))
                if (!started) { path.moveTo(p.x, p.y); started = true } else path.lineTo(p.x, p.y)
                last = p
            }
            drawPath(path, colors[si % colors.size], style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            if (si == 0) last?.let { drawCircle(dot, 4.dp.toPx(), it) }
        }
    }
}

// ── All sensors ──────────────────────────────────────────────────────────────

/** Every sensor of the phone, with a search field; tap one to open its live page. */
@Composable
fun SensorsScreen(onBack: () -> Unit, openSensor: (Int) -> Unit) {
    val ctx = LocalContext.current
    val sensors = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL) }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = sensors.withIndex().filter { query.isBlank() || it.value.name.contains(query.trim(), true) || it.value.vendor.contains(query.trim(), true) || it.value.stringType.contains(query.trim(), true) }

    NListPage(stringResource(R.string.tool_sensors), onBack) {
        item { PageColumn { NSearchField(query, { query = it }, stringResource(R.string.search_sensors)) } }
        item { PageColumn { NSection(stringResource(R.string.sensors_count, shown.size)) } }
        item {
            PageColumn {
                NGroup {
                    shown.forEach { (i, s) -> item { NRow(s.name, subtitle = "${typeName(s)} · ${s.vendor}", onClick = { openSensor(i) }) } }
                }
            }
        }
    }
}

private fun typeName(s: Sensor) = s.stringType.substringAfterLast('.').replace('_', ' ').replaceFirstChar { it.uppercase() }

/** Unit of the values of a sensor type, when known. */
private fun unitOf(type: Int) = when (type) {
    Sensor.TYPE_ACCELEROMETER, Sensor.TYPE_LINEAR_ACCELERATION, Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER_UNCALIBRATED -> "m/s²"
    Sensor.TYPE_MAGNETIC_FIELD, Sensor.TYPE_MAGNETIC_FIELD_UNCALIBRATED -> "µT"
    Sensor.TYPE_GYROSCOPE, Sensor.TYPE_GYROSCOPE_UNCALIBRATED -> "rad/s"
    Sensor.TYPE_LIGHT -> "lx"
    Sensor.TYPE_PRESSURE -> "hPa"
    Sensor.TYPE_PROXIMITY -> "cm"
    Sensor.TYPE_RELATIVE_HUMIDITY -> "%"
    Sensor.TYPE_AMBIENT_TEMPERATURE -> "°C"
    Sensor.TYPE_HEART_RATE -> "bpm"
    Sensor.TYPE_STEP_COUNTER -> ""
    else -> ""
}

/**
 * One sensor live: each value in the dot matrix and a graph that scrolls 20 times a second, with one
 * line per axis. Sensors that only send a value on change (proximity, steps) still move along.
 */
@Composable
fun SensorDetailScreen(index: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val sensor = remember(index) { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).getOrNull(index) }
    if (sensor == null) { LaunchedEffect(Unit) { onBack() }; return }
    val needsActivity = Build.VERSION.SDK_INT >= 29 && sensor.type in listOf(Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_STEP_DETECTOR)
    val perm = rememberPermission(if (needsActivity) Manifest.permission.ACTIVITY_RECOGNITION else Manifest.permission.VIBRATE)
    val oneShot = sensor.reportingMode == Sensor.REPORTING_MODE_ONE_SHOT
    val values by rememberSensorValues(sensor.type, SensorManager.SENSOR_DELAY_GAME, active = !oneShot && (!needsActivity || perm.granted), sensor = sensor)
    val vs = values
    val axes = (vs?.size ?: 1).coerceIn(1, 3)
    val hx = rememberHistory(vs?.getOrNull(0) ?: Float.NaN, 120, 50)
    val hy = rememberHistory(vs?.getOrNull(1) ?: Float.NaN, 120, 50)
    val hz = rememberHistory(vs?.getOrNull(2) ?: Float.NaN, 120, 50)
    val shown by rememberPaced(vs, 120)
    val unit = unitOf(sensor.type)

    val rows = listOf(
        stringResource(R.string.vendor) to sensor.vendor,
        stringResource(R.string.sensor_type) to typeName(sensor),
        stringResource(R.string.range) to "%.2f %s".format(sensor.maximumRange, unit).trim(),
        stringResource(R.string.resolution) to "%.4f".format(sensor.resolution),
        stringResource(R.string.power) to "%.2f mA".format(sensor.power),
        stringResource(R.string.wake_up) to stringResource(if (sensor.isWakeUpSensor) R.string.yes else R.string.no),
    )

    NListPage(sensor.name, onBack) {
        item {
            PageColumn {
                when {
                    oneShot -> NCard(Modifier.fillMaxWidth()) { NText(stringResource(R.string.one_shot), NTheme.type.body, color = c.text2) }
                    needsActivity && !perm.granted -> PermissionCard(stringResource(R.string.perm_activity), perm.request)
                    else -> {
                        NCard(Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val s = shown
                                if (s == null) NText(stringResource(R.string.waiting_value), NTheme.type.body, color = c.text2)
                                else s.take(3).forEachIndexed { i, x ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (axes > 1) {
                                            Box(Modifier.size(8.dp).clip(CircleShape).background(axisColor(i)))
                                            NText("${"XYZ"[i]}", NTheme.type.dotSmall, Modifier.padding(start = 8.dp).width(28.dp), color = c.text2)
                                        }
                                        NText("%.2f".format(x), NTheme.type.dotLarge)
                                        if (unit.isNotEmpty()) NText(" $unit", NTheme.type.title, color = c.text2)
                                    }
                                }
                            }
                        }
                        Gap(8.dp)
                        NCard(Modifier.fillMaxWidth().height(180.dp)) {
                            LineGraph(listOf(hx.values, hy.values, hz.values).take(axes), List(3) { axisColor(it) }, c.accent, Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.details)) } }
        item { PageColumn { NGroup { rows.forEach { (k, v) -> item { NRow(k, trailing = { NValue(v) }) } } } } }
    }
}

/** X in ink, Y in grey, Z in red. */
@Composable
private fun axisColor(i: Int) = when (i) {
    0 -> NTheme.colors.ink
    1 -> NTheme.colors.text2
    else -> NTheme.colors.accent
}
