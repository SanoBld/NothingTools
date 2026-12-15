package com.sanobld.nothingtools.ui.screens

import android.Manifest
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import com.sanobld.nothingtools.data.rememberSoundLevel
import com.sanobld.nothingtools.sensors.Demo
import com.sanobld.nothingtools.sensors.rememberPaced
import com.sanobld.nothingtools.sensors.rememberVisibility
import com.sanobld.nothingtools.ui.components.rememberPermission
import kotlinx.coroutines.delay
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.TorchController
import com.sanobld.nothingtools.data.bytes
import com.sanobld.nothingtools.data.deviceName
import com.sanobld.nothingtools.data.rememberBattery
import com.sanobld.nothingtools.data.rememberMemory
import com.sanobld.nothingtools.nav.Route
import com.sanobld.nothingtools.sensors.rememberHeading
import com.sanobld.nothingtools.sensors.rememberSensorValues
import com.sanobld.nothingtools.sensors.sensorManager
import com.sanobld.nothingtools.ui.components.DotBar
import com.sanobld.nothingtools.ui.components.NIcon
import com.sanobld.nothingtools.ui.components.NIconButton
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.PageSurface
import com.sanobld.nothingtools.ui.components.StatusBarScrim
import com.sanobld.nothingtools.ui.components.dotGrid
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.components.tiltDots
import com.sanobld.nothingtools.ui.theme.NShape
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import com.sanobld.nothingtools.data.Tool
import com.sanobld.nothingtools.data.isAvailable
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The tool box laid out as a Nothing OS home screen: widgets of different shapes over the whole width,
 * each one showing its tool live. To save battery, a widget's sensor starts only once the page has
 * settled and only while the widget is visible; the sound meter listens only when you tap it.
 * The level has no live widget: held in the hand, the phone is never flat, so it would show nothing useful.
 */
@Composable
fun HomeScreen(open: (Route) -> Unit, showUnavailable: Boolean = false) {
    val ctx = LocalContext.current
    val device = remember { deviceName(ctx) }
    val gap = 10.dp
    // Sensors wait for the page transition to end (smoother, and nothing starts for a quick pass)
    val settled by produceState(Demo.on) { delay(350); value = true }

    PageSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Row(Modifier.statusBarsPadding().fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                NIconButton(Icons.Outlined.Settings, { open(Route.Settings) }, size = 44.dp, contentDescription = stringResource(R.string.settings))
            }
            NText(stringResource(R.string.home_title), NTheme.type.dotTitle, Modifier.padding(start = 4.dp, top = 4.dp))
            NText(device, NTheme.type.body, Modifier.padding(start = 4.dp, top = 6.dp, bottom = 22.dp), color = NTheme.colors.text2)

            // A tool whose sensor this phone lacks is left out (Settings can show it anyway)
            fun shown(t: Tool) = showUnavailable || t.isAvailable(ctx)
            Rows(listOfNotNull(
                slot(shown(Tool.Compass)) { m -> CompassWidget(m, settled) { open(Route.Compass) } },
                slot(shown(Tool.Accelerometer)) { m -> AccelWidget(m, settled) { open(Route.Accelerometer) } },
            ), 2, gap)
            Rows(listOfNotNull(
                slot(shown(Tool.Torch)) { m -> TorchWidget(m) { open(Route.Torch) } },
                slot(true) { m -> SoundWidget(m) { open(Route.Sound) } },
            ), 2, gap)
            PillWidget(Tool.Location, stringResource(R.string.lat_lon), "GPS") { open(Route.Location) }
            Spacer(Modifier.height(gap))
            MemoryWidget { open(Route.Memory) }
            Spacer(Modifier.height(gap))
            BatteryWide { open(Route.Battery) }
            Spacer(Modifier.height(gap))
            Rows(listOfNotNull(
                slot(shown(Tool.Light)) { m -> LightWidget(m, settled) { open(Route.Light) } },
                slot(true) { m -> TempWidget(m) { open(Route.Device) } },
            ), 2, gap)
            // Tools without a live value: small circles, three by row
            val dm = ctx.resources.displayMetrics
            val n = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).size }
            Rows(listOfNotNull(
                slot(shown(Tool.Level)) { m -> CircleWidget(Tool.Level, null, m) { open(Route.Level) } },
                slot(true) { m -> CircleWidget(Tool.Ruler, "%.0f".format(dm.heightPixels / dm.ydpi * 2.54f), m) { open(Route.Ruler) } },
                slot(true) { m -> CircleWidget(Tool.Sensors, "$n", m) { open(Route.Sensors) } },
                slot(shown(Tool.Gyroscope)) { m -> CircleWidget(Tool.Gyroscope, null, m) { open(Route.Gyroscope) } },
                slot(shown(Tool.Barometer)) { m -> CircleWidget(Tool.Barometer, null, m) { open(Route.Barometer) } },
                slot(shown(Tool.Proximity)) { m -> CircleWidget(Tool.Proximity, null, m) { open(Route.Proximity) } },
            ), 3, gap)
            PillWidget(Tool.Device, device, "A" + android.os.Build.VERSION.RELEASE) { open(Route.Device) }
            Spacer(Modifier.height(28.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
        StatusBarScrim()
    }
}

// ── Widget shapes ────────────────────────────────────────────────────────────

private typealias WidgetSlot = @Composable (Modifier) -> Unit

private fun slot(show: Boolean, content: WidgetSlot): WidgetSlot? = if (show) content else null

/** Widgets in rows of [perRow]; a last row that is not full keeps the size of the others. */
@Composable
private fun Rows(items: List<WidgetSlot>, perRow: Int, gap: androidx.compose.ui.unit.Dp) {
    items.chunked(perRow).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
            row.forEach { it(Modifier.weight(1f)) }
            repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
        }
        Spacer(Modifier.height(gap))
    }
}

/** Base of every widget: shape, colour, press, label for screen readers. */
@Composable
private fun Widget(
    label: String,
    shape: Shape,
    modifier: Modifier,
    onClick: () -> Unit,
    color: androidx.compose.ui.graphics.Color = NTheme.colors.card,
    onLongClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val h = rememberHaptics()
    Box(
        modifier
            .clip(shape)
            .background(color)
            .semantics { contentDescription = label; role = Role.Button }
            .combinedClickable(onLongClick = onLongClick?.let { { h.confirm(); it() } }) { h.tap(); onClick() },
        content = content,
    )
}

/** Square widget: icon and name at the top, the live value at the bottom. */
@Composable
private fun SquareWidget(tool: Tool, modifier: Modifier, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
    val name = stringResource(tool.title)
    Widget(name, RoundedCornerShape(NShape.widget), modifier.aspectRatio(1f), onClick) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NIcon(tool.icon, size = 18.dp, tint = NTheme.colors.text2)
                Spacer(Modifier.width(8.dp))
                NText(name, NTheme.type.caption, color = NTheme.colors.text2, maxLines = 1)
            }
            content()
        }
    }
}

/** Small round widget for a tool without a live value; the name sits below. */
@Composable
private fun CircleWidget(tool: Tool, value: String?, modifier: Modifier, onClick: () -> Unit) {
    val name = stringResource(tool.title)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Widget(name, CircleShape, Modifier.fillMaxWidth().aspectRatio(1f), onClick) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                NIcon(tool.icon, size = 24.dp, tint = if (value == null) NTheme.colors.ink else NTheme.colors.text2)
                if (value != null) {
                    Spacer(Modifier.height(6.dp))
                    NText(value, NTheme.type.dotSmall, maxLines = 1)
                }
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = NTheme.colors.text2, maxLines = 1)
    }
}

/** Pill widget over the whole width, as the Nothing weather pill. */
@Composable
private fun PillWidget(tool: Tool, subtitle: String, value: String, onClick: () -> Unit) {
    val name = stringResource(tool.title)
    Widget(name, CircleShape, Modifier.fillMaxWidth().height(88.dp), onClick) {
        Row(Modifier.fillMaxSize().padding(horizontal = 28.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                NText(name, NTheme.type.title, maxLines = 1)
                NText(subtitle, NTheme.type.caption, color = NTheme.colors.text2, maxLines = 1)
            }
            NText(value, NTheme.type.dotLarge, maxLines = 1)
        }
    }
}

// ── The widgets ──────────────────────────────────────────────────────────────

/** Compass as a small watch face: the ring turns, the red dot is north, the degrees in the middle. */
@Composable
private fun CompassWidget(modifier: Modifier, settled: Boolean, onClick: () -> Unit) {
    val c = NTheme.colors
    val vis = rememberVisibility()
    val h = rememberHeading(SensorManager.SENSOR_DELAY_UI, active = settled && vis.visible)
    val deg = h.degrees.floatValue
    val shown by rememberPaced(deg, 150)
    SquareWidget(Tool.Compass, modifier.then(vis.modifier), onClick) {
        Box(Modifier.fillMaxSize().padding(top = 26.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) {
                tickRing(c.text3, c.text2, count = 48, major = 12, rotation = -deg)
                rotate(-deg) { drawCircle(c.accent, 4.dp.toPx(), Offset(center.x, center.y - size.minDimension / 2f + 11.dp.toPx())) }
            }
            NText("${shown.roundToInt() % 360}°", NTheme.type.dotSmall)
        }
    }
}

/** Accelerometer as a small Glyph Matrix: the lit dot follows the lean of the phone, the force in g below. */
@Composable
private fun AccelWidget(modifier: Modifier, settled: Boolean, onClick: () -> Unit) {
    val c = NTheme.colors
    val vis = rememberVisibility()
    val v by rememberSensorValues(Sensor.TYPE_ACCELEROMETER, SensorManager.SENSOR_DELAY_UI, active = settled && vis.visible)
    val shown by rememberPaced(v, 150)
    SquareWidget(Tool.Accelerometer, modifier.then(vis.modifier), onClick) {
        val a = shown ?: floatArrayOf(0f, 0f, 9.81f)
        val g = sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]) / 9.80665f
        Box(Modifier.fillMaxSize().padding(top = 26.dp, bottom = 22.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) { tiltDots(c.ink, c.text3, a[0], a[1], 7) }
        }
        NText("%.2f g".format(g), NTheme.type.dotSmall, Modifier.align(Alignment.BottomStart), maxLines = 1)
    }
}

/** Wide battery card, under the memory: level in the dot matrix and a long dot gauge. */
@Composable
private fun BatteryWide(onClick: () -> Unit) {
    val b by rememberBattery()
    val c = NTheme.colors
    val name = stringResource(Tool.Battery.title)
    Widget(name, RoundedCornerShape(NShape.widget), Modifier.fillMaxWidth(), onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NIcon(Tool.Battery.icon, size = 18.dp, tint = c.text2)
                Spacer(Modifier.width(8.dp))
                NText(name, NTheme.type.caption, Modifier.weight(1f), color = c.text2)
            }
            Spacer(Modifier.height(14.dp))
            NText("${b.level}%", NTheme.type.dotLarge)
            Spacer(Modifier.height(12.dp))
            DotBar(b.level / 100f, count = 28, height = 10.dp, color = if (b.level <= 15) c.accent else c.ink, animate = true)
        }
    }
}

@Composable
private fun LightWidget(modifier: Modifier, settled: Boolean, onClick: () -> Unit) {
    val vis = rememberVisibility()
    val v by rememberSensorValues(Sensor.TYPE_LIGHT, active = settled && vis.visible)
    val shown by rememberPaced(v?.get(0) ?: 0f, 400)
    SquareWidget(Tool.Light, modifier.then(vis.modifier), onClick) {
        Column(Modifier.align(Alignment.BottomStart)) {
            NText("${shown.roundToInt()}", NTheme.type.dotLarge, maxLines = 1)
            NText("lux", NTheme.type.caption, color = NTheme.colors.text2)
        }
    }
}

/** Battery temperature, the one every phone lets apps read. */
@Composable
private fun TempWidget(modifier: Modifier, onClick: () -> Unit) {
    val b by rememberBattery()
    val c = NTheme.colors
    val name = stringResource(R.string.info_thermal)
    Widget(name, RoundedCornerShape(NShape.widget), modifier.aspectRatio(1f), onClick) {
        Box(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NIcon(Icons.Outlined.Thermostat, size = 18.dp, tint = c.text2)
                Spacer(Modifier.width(8.dp))
                NText(name, NTheme.type.caption, color = c.text2, maxLines = 1)
            }
            Column(Modifier.align(Alignment.BottomStart)) {
                NText("${b.tempC.roundToInt()}°", NTheme.type.dotLarge, color = if (b.tempC >= 42f) c.accent else c.ink)
                NText(stringResource(R.string.tool_battery), NTheme.type.caption, color = c.text2, maxLines = 1)
            }
        }
    }
}

/**
 * Torch as a round button: tap turns the flash on or off, hold opens the torch page (brightness,
 * Glyph lights).
 */
@Composable
private fun TorchWidget(modifier: Modifier, openPage: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val on = TorchController.on.value
    val bg by animateColorAsState(if (on) c.ink else c.card, label = "torchBg")
    val name = stringResource(Tool.Torch.title)
    val h = rememberHaptics()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Widget(name, CircleShape, Modifier.fillMaxWidth().aspectRatio(1f), onClick = {
            h.toggle(!on); TorchController.set(ctx, !on)
        }, color = bg, onLongClick = openPage) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                NIcon(Tool.Torch.icon, size = 30.dp, tint = if (on) c.onInk else c.ink)
                Spacer(Modifier.height(8.dp))
                NText(stringResource(if (on) R.string.on else R.string.off).uppercase(), NTheme.type.tab, color = if (on) c.onInk else c.text2)
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = c.text2)
        NText(stringResource(R.string.hold_to_open), NTheme.type.caption.copy(fontSize = 10.sp), color = c.text3)
    }
}

/**
 * Sound meter as a round widget: tap to listen right here (the ring lights up with the level), tap
 * again to stop; hold to open the full meter. The microphone is never on unless you tap.
 */
@Composable
private fun SoundWidget(modifier: Modifier, openPage: () -> Unit) {
    val c = NTheme.colors
    val perm = rememberPermission(Manifest.permission.RECORD_AUDIO)
    var listening by remember { mutableStateOf(Demo.on) }
    val level by rememberSoundLevel(listening && perm.granted)
    val shown by rememberPaced(level, 250)
    val ring by animateFloatAsState((level ?: 0f) / 120f, spring(dampingRatio = 1f, stiffness = 400f), label = "sndRing")
    val name = stringResource(Tool.Sound.title)
    val h = rememberHaptics()
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Widget(name, CircleShape, Modifier.fillMaxWidth().aspectRatio(1f), onClick = {
            if (!perm.granted) perm.request() else { listening = !listening; h.toggle(listening) }
        }, onLongClick = { listening = false; openPage() }) {
            Canvas(Modifier.fillMaxSize().padding(10.dp)) {
                val count = 48
                val lit = ring * count
                val r = size.minDimension / 2f
                for (i in 0 until count) {
                    val a = Math.toRadians((i * 360f / count - 90f).toDouble())
                    val on = listening && i < lit
                    val len = if (on) r * 0.14f else r * 0.07f
                    val s0 = Offset(center.x + (r - len) * kotlin.math.cos(a).toFloat(), center.y + (r - len) * kotlin.math.sin(a).toFloat())
                    val e = Offset(center.x + r * kotlin.math.cos(a).toFloat(), center.y + r * kotlin.math.sin(a).toFloat())
                    drawLine(if (on) (if (i * 120f / count > 85f) c.accent else c.ink) else c.text3, s0, e, (if (on) 2.5f else 1.5f).dp.toPx())
                }
            }
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                if (listening && perm.granted) {
                    NText(shown?.roundToInt()?.toString() ?: "--", NTheme.type.dotLarge)
                    NText("dB", NTheme.type.caption, color = c.text2)
                } else {
                    NIcon(Tool.Sound.icon, size = 28.dp, tint = c.ink)
                    Spacer(Modifier.height(6.dp))
                    NText(stringResource(R.string.tap_short).uppercase(), NTheme.type.tab.copy(fontSize = 10.sp), color = c.text2)
                }
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = c.text2)
        NText(stringResource(R.string.hold_to_open), NTheme.type.caption.copy(fontSize = 10.sp), color = c.text3)
    }
}

/** Wide card: RAM used in the dot matrix and a long dot gauge. */
@Composable
private fun MemoryWidget(onClick: () -> Unit) {
    val m by rememberMemory()
    val used = (m.ramTotal - m.ramFree).coerceAtLeast(0)
    val f = if (m.ramTotal > 0) used.toFloat() / m.ramTotal else 0f
    val name = stringResource(Tool.Memory.title)
    Widget(name, RoundedCornerShape(NShape.widget), Modifier.fillMaxWidth(), onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NIcon(Tool.Memory.icon, size = 18.dp, tint = NTheme.colors.text2)
                Spacer(Modifier.width(8.dp))
                NText(name, NTheme.type.caption, Modifier.weight(1f), color = NTheme.colors.text2)
                NText(stringResource(R.string.ram_used_of, bytes(m.ramTotal)), NTheme.type.caption, color = NTheme.colors.text2)
            }
            Spacer(Modifier.height(14.dp))
            NText(bytes(used), NTheme.type.dotLarge)
            Spacer(Modifier.height(12.dp))
            DotBar(f, count = 28, height = 10.dp, animate = true)
        }
    }
}
