package com.sanobld.nothingtools.ui.screens

import android.hardware.Sensor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.Category
import com.sanobld.nothingtools.data.Tool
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
import com.sanobld.nothingtools.ui.components.NCard
import com.sanobld.nothingtools.ui.components.NIcon
import com.sanobld.nothingtools.ui.components.NIconButton
import com.sanobld.nothingtools.ui.components.NSearchField
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.PageSurface
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.theme.NShape
import com.sanobld.nothingtools.ui.theme.NTheme
import kotlin.math.roundToInt

/** The tool box: a dot-matrix title, a search field and the tools as Nothing widgets, by shelf. */
@Composable
fun HomeScreen(open: (Route) -> Unit) {
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    val names = Tool.entries.associateWith { stringResource(it.title) }
    val shown = Tool.entries.filter { query.isBlank() || names[it]!!.contains(query.trim(), ignoreCase = true) }
    val device = remember { deviceName(ctx) }

    PageSurface {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp)) {
            item {
                Column(Modifier.statusBarsPadding()) {
                    Row(Modifier.fillMaxWidth().height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.weight(1f))
                        NIconButton(Icons.Outlined.Settings, { open(Route.Settings) }, size = 44.dp, contentDescription = stringResource(R.string.settings))
                    }
                    // Big title in the dot matrix, as "LIEUX" in Nothing Weather
                    NText(stringResource(R.string.home_title), NTheme.type.dotTitle, Modifier.padding(start = 4.dp, top = 8.dp))
                    NText(device, NTheme.type.body, Modifier.padding(start = 4.dp, top = 6.dp, bottom = 20.dp), color = NTheme.colors.text2)
                    NSearchField(query, { query = it }, stringResource(R.string.search_tools))
                }
            }
            for (cat in Category.entries) {
                val tools = shown.filter { it.category == cat }
                if (tools.isEmpty()) continue
                item(key = cat.name) { NSection(stringResource(cat.title)) }
                items(tools.chunked(2), key = { row -> row.joinToString { it.name } }) { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { tool -> ToolWidget(tool, names[tool]!!, Modifier.weight(1f)) { open(tool.route) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            if (shown.isEmpty()) item {
                NText(stringResource(R.string.no_result), NTheme.type.body, Modifier.padding(24.dp), color = NTheme.colors.text2)
            }
            item { Spacer(Modifier.height(16.dp)); Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

/**
 * A tool as a Nothing widget: square card, small icon at the top, a live value in the dot matrix,
 * the name below the card (as in the Nothing widget picker).
 */
@Composable
private fun ToolWidget(tool: Tool, name: String, modifier: Modifier, onClick: () -> Unit) {
    val c = NTheme.colors
    val torchOn = tool == Tool.Torch && TorchController.on.value
    Column(modifier) {
        NCard(
            Modifier.fillMaxWidth().aspectRatio(1f),
            color = if (torchOn) c.accent else c.card,
            corner = NShape.widget,
            onClick = onClick,
        ) {
            NIcon(tool.icon, Modifier.align(Alignment.TopStart), size = 20.dp, tint = if (torchOn) c.onAccent else c.text2)
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth()) { WidgetValue(tool) }
        }
        NText(name, NTheme.type.caption, Modifier.fillMaxWidth().padding(top = 8.dp), maxLines = 1)
    }
}

/** The live value shown on each widget. */
@Composable
private fun WidgetValue(tool: Tool) {
    val t = NTheme.type
    val c = NTheme.colors
    when (tool) {
        Tool.Compass -> {
            val h = rememberHeading()
            val deg = h.degrees.floatValue
            Box(Modifier.fillMaxWidth().aspectRatio(1.6f)) {
                Canvas(Modifier.size(72.dp).align(Alignment.TopEnd)) {
                    tickRing(c.text3, c.text2, count = 36, major = 9, rotation = -deg)
                    rotate(-deg) { drawCircle(c.accent, 4.dp.toPx(), Offset(center.x, 7.dp.toPx())) }
                }
                NText("${deg.roundToInt()}°", t.dotLarge, Modifier.align(Alignment.BottomStart))
            }
        }
        Tool.Battery -> {
            val b by rememberBattery()
            Column {
                NText("${b.level}%", t.dotLarge)
                Spacer(Modifier.height(8.dp))
                DotBar(b.level / 100f, count = 12, color = if (b.level <= 15) c.accent else c.ink)
            }
        }
        Tool.Memory -> {
            val m by rememberMemory()
            val used = (m.ramTotal - m.ramFree).coerceAtLeast(0)
            Column {
                NText(bytes(used).substringBefore(' '), t.dotLarge)
                NText(stringResource(R.string.ram_used_of, bytes(m.ramTotal)), t.caption, color = c.text2)
            }
        }
        Tool.Light -> {
            val v by rememberSensorValues(Sensor.TYPE_LIGHT)
            Column {
                NText(v?.let { "${it[0].roundToInt()}" } ?: "0", t.dotLarge)
                NText("lux", t.caption, color = c.text2)
            }
        }
        Tool.Sensors -> {
            val ctx = LocalContext.current
            val n = remember { ctx.sensorManager().getSensorList(Sensor.TYPE_ALL).size }
            Column {
                NText("$n", t.dotLarge)
                NText(stringResource(R.string.sensors_short), t.caption, color = c.text2)
            }
        }
        Tool.Ruler -> {
            // Height of this screen in centimetres
            val dm = LocalContext.current.resources.displayMetrics
            Column {
                NText("%.1f".format(dm.heightPixels / dm.ydpi * 2.54f), t.dotLarge)
                NText(stringResource(R.string.cm_screen), t.caption, color = c.text2)
            }
        }
        Tool.Sound -> Column {
            NText("dB", t.dotLarge)
            NText(stringResource(R.string.tap_to_measure), t.caption, color = c.text2)
        }
        Tool.Device -> Column {
            NText(android.os.Build.VERSION.RELEASE, t.dotLarge)
            NText("Android", t.caption, color = c.text2)
        }
        Tool.Location -> Column {
            NText("GPS", t.dotLarge)
            NText(stringResource(R.string.lat_lon), t.caption, color = c.text2)
        }
        Tool.Level -> {
            val g by rememberSensorValues(Sensor.TYPE_ACCELEROMETER)
            val angle = g?.let { Math.toDegrees(kotlin.math.atan2(it[0].toDouble(), it[2].toDouble())).toFloat() } ?: 0f
            NText("${angle.roundToInt()}°", t.dotLarge)
        }
        Tool.Torch -> NText(stringResource(if (TorchController.on.value) R.string.on else R.string.off).uppercase(), t.dotSmall, color = if (TorchController.on.value) c.onAccent else c.ink)
    }
}
