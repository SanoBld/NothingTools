package com.sanobld.nothingtools.ui.screens

import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import com.sanobld.nothingtools.ui.theme.NShape
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import com.sanobld.nothingtools.data.Tool
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * The tool box laid out as a Nothing OS home screen: widgets of different shapes (squares, circles,
 * pills, one wide card) over the whole width, each one showing its tool live. Sensors here run at the
 * slow "UI" rate and stop when the app leaves the screen.
 */
@Composable
fun HomeScreen(open: (Route) -> Unit) {
    val ctx = LocalContext.current
    val device = remember { deviceName(ctx) }
    val gap = 10.dp

    PageSurface {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
            Row(Modifier.statusBarsPadding().fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                NIconButton(Icons.Outlined.Settings, { open(Route.Settings) }, size = 44.dp, contentDescription = stringResource(R.string.settings))
            }
            // Title in the dot matrix, as "LIEUX" in Nothing Weather
            NText(stringResource(R.string.home_title), NTheme.type.dotTitle, Modifier.padding(start = 4.dp, top = 4.dp))
            NText(device, NTheme.type.body, Modifier.padding(start = 4.dp, top = 6.dp, bottom = 22.dp), color = NTheme.colors.text2)

            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                CompassWidget(Modifier.weight(1f)) { open(Route.Compass) }
                BatteryWidget(Modifier.weight(1f)) { open(Route.Battery) }
            }
            Spacer(Modifier.height(gap))
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                TorchWidget(Modifier.weight(1f))
                LevelWidget(Modifier.weight(1f)) { open(Route.Level) }
            }
            Spacer(Modifier.height(gap))
            PillWidget(Tool.Location, stringResource(R.string.lat_lon), "GPS") { open(Route.Location) }
            Spacer(Modifier.height(gap))
            MemoryWidget { open(Route.Memory) }
            Spacer(Modifier.height(gap))
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                LightWidget(Modifier.weight(1f)) { open(Route.Light) }
                SquareWidget(Tool.Sound, Modifier.weight(1f), { open(Route.Sound) }) {
                    Column(Modifier.align(Alignment.BottomStart)) {
                        NText("dB", NTheme.type.dotLarge)
                        NText(stringResource(R.string.tap_to_measure), NTheme.type.caption, color = NTheme.colors.text2)
                    }
                }
            }
            Spacer(Modifier.height(gap))
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                val dm = ctx.resources.displayMetrics
                CircleWidget(Tool.Ruler, "%.0f".format(dm.heightPixels / dm.ydpi * 2.54f) + "cm", Modifier.weight(1f)) { open(Route.Ruler) }
                val n = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).size }
                CircleWidget(Tool.Sensors, "$n", Modifier.weight(1f)) { open(Route.Sensors) }
            }
            Spacer(Modifier.height(gap))
            PillWidget(Tool.Device, device, "A" + android.os.Build.VERSION.RELEASE) { open(Route.Device) }
            Spacer(Modifier.height(28.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
        StatusBarScrim()
    }
}

// ── Widget shapes ────────────────────────────────────────────────────────────

/** Base of every widget: shape, colour, press, label for screen readers. */
@Composable
private fun Widget(
    label: String,
    shape: Shape,
    modifier: Modifier,
    onClick: () -> Unit,
    color: androidx.compose.ui.graphics.Color = NTheme.colors.card,
    content: @Composable BoxScope.() -> Unit,
) {
    val h = rememberHaptics()
    Box(
        modifier
            .clip(shape)
            .background(color)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable { h.tap(); onClick() },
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

/** Round widget, as the Nothing flashlight and quick-setting circles; the name sits below. */
@Composable
private fun CircleWidget(tool: Tool, value: String, modifier: Modifier, onClick: () -> Unit) {
    val name = stringResource(tool.title)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Widget(name, CircleShape, Modifier.fillMaxWidth().aspectRatio(1f), onClick) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                NIcon(tool.icon, size = 22.dp, tint = NTheme.colors.text2)
                Spacer(Modifier.height(8.dp))
                NText(value, NTheme.type.dotLarge, maxLines = 1)
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = NTheme.colors.text2)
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

@Composable
private fun CompassWidget(modifier: Modifier, onClick: () -> Unit) {
    val c = NTheme.colors
    val h = rememberHeading(SensorManager.SENSOR_DELAY_UI)
    val deg = h.degrees.floatValue
    SquareWidget(Tool.Compass, modifier, onClick) {
        Canvas(Modifier.fillMaxSize().padding(top = 22.dp, start = 18.dp)) {
            tickRing(c.text3, c.text2, count = 48, major = 12, rotation = -deg)
            rotate(-deg) { drawCircle(c.accent, 4.dp.toPx(), Offset(center.x, center.y - size.minDimension / 2f + 10.dp.toPx())) }
        }
        NText("${deg.roundToInt()}°", NTheme.type.dotLarge, Modifier.align(Alignment.BottomStart))
    }
}

@Composable
private fun BatteryWidget(modifier: Modifier, onClick: () -> Unit) {
    val b by rememberBattery()
    val c = NTheme.colors
    SquareWidget(Tool.Battery, modifier, onClick) {
        Column(Modifier.align(Alignment.BottomStart)) {
            NText("${b.level}%", NTheme.type.dotLarge)
            Spacer(Modifier.height(10.dp))
            DotBar(b.level / 100f, count = 10, height = 12.dp, color = if (b.level <= 15) c.accent else c.ink)
        }
    }
}

@Composable
private fun LightWidget(modifier: Modifier, onClick: () -> Unit) {
    val v by rememberSensorValues(Sensor.TYPE_LIGHT)
    SquareWidget(Tool.Light, modifier, onClick) {
        Column(Modifier.align(Alignment.BottomStart)) {
            NText(v?.let { "${it[0].roundToInt()}" } ?: "0", NTheme.type.dotLarge)
            NText("lux", NTheme.type.caption, color = NTheme.colors.text2)
        }
    }
}

/** Level as a round widget: a dot grid with the bubble moving live. */
@Composable
private fun LevelWidget(modifier: Modifier, onClick: () -> Unit) {
    val c = NTheme.colors
    val g by rememberSensorValues(Sensor.TYPE_ACCELEROMETER)
    val v = g ?: floatArrayOf(0f, 0f, 9.81f)
    val ax = Math.toDegrees(atan2(v[0].toDouble(), sqrt((v[1] * v[1] + v[2] * v[2]).toDouble()))).toFloat()
    val ay = Math.toDegrees(atan2(v[1].toDouble(), sqrt((v[0] * v[0] + v[2] * v[2]).toDouble()))).toFloat()
    val bx by animateFloatAsState(ax.coerceIn(-30f, 30f), spring(dampingRatio = 0.8f, stiffness = 120f), label = "bx")
    val by by animateFloatAsState(ay.coerceIn(-30f, 30f), spring(dampingRatio = 0.8f, stiffness = 120f), label = "by")
    val name = stringResource(Tool.Level.title)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Widget(name, CircleShape, Modifier.fillMaxWidth().aspectRatio(1f), onClick) {
            Canvas(Modifier.fillMaxSize()) {
                dotGrid(c.text3, 12.dp.toPx(), 1.2.dp.toPx())
                val k = size.minDimension * 0.38f / 30f
                drawCircle(c.ink, size.minDimension * 0.11f, Offset(center.x - bx * k, center.y + by * k))
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = NTheme.colors.text2)
    }
}

/** Torch as a round button: one tap turns the flash on or off, without opening a page. */
@Composable
private fun TorchWidget(modifier: Modifier) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val h = rememberHaptics()
    val on = TorchController.on.value
    // On: the white "active" circle of Nothing quick settings
    val bg by animateColorAsState(if (on) c.ink else c.card, label = "torchBg")
    val name = stringResource(Tool.Torch.title)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(CircleShape).background(bg)
                .semantics { contentDescription = name; role = Role.Switch }
                .clickable { h.toggle(!on); TorchController.set(ctx, !on) },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NIcon(Tool.Torch.icon, size = 30.dp, tint = if (on) c.onInk else c.ink)
                Spacer(Modifier.height(8.dp))
                NText(stringResource(if (on) R.string.on else R.string.off).uppercase(), NTheme.type.tab, color = if (on) c.onInk else c.text2)
            }
        }
        NText(name, NTheme.type.caption, Modifier.padding(top = 8.dp), color = NTheme.colors.text2)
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
            DotBar(f, count = 28, height = 10.dp)
        }
    }
}
