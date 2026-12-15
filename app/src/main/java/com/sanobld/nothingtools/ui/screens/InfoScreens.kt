package com.sanobld.nothingtools.ui.screens

import android.hardware.camera2.CameraMetadata
import android.os.Build
import android.os.PowerManager
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsSuggest
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.cameras
import com.sanobld.nothingtools.data.codecName
import com.sanobld.nothingtools.data.codecs
import com.sanobld.nothingtools.data.connectivity
import com.sanobld.nothingtools.data.deviceName
import com.sanobld.nothingtools.data.displayInfo
import com.sanobld.nothingtools.data.isNothingPhone
import com.sanobld.nothingtools.data.kernel
import com.sanobld.nothingtools.data.rememberBattery
import com.sanobld.nothingtools.data.rememberCpu
import com.sanobld.nothingtools.data.rememberNetwork
import com.sanobld.nothingtools.data.rememberThermal
import com.sanobld.nothingtools.data.socName
import com.sanobld.nothingtools.data.uptime
import com.sanobld.nothingtools.nav.Route
import com.sanobld.nothingtools.sensors.sensorManager
import com.sanobld.nothingtools.ui.components.AccentDot
import com.sanobld.nothingtools.ui.components.DotBar
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NCard
import com.sanobld.nothingtools.ui.components.NGroup
import com.sanobld.nothingtools.ui.components.NIcon
import com.sanobld.nothingtools.ui.components.NListPage
import com.sanobld.nothingtools.ui.components.NModeTabs
import com.sanobld.nothingtools.ui.components.NRow
import com.sanobld.nothingtools.ui.components.NSearchField
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NValue
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.theme.NShape
import com.sanobld.nothingtools.ui.theme.NTheme
import kotlin.math.roundToInt

/** The pages of "About phone", as in Device Info apps. */
enum class InfoSection(@StringRes val title: Int, val icon: ImageVector) {
    System(R.string.sec_system, Icons.Outlined.SettingsSuggest),
    Cpu(R.string.info_cpu, Icons.Outlined.DeveloperBoard),
    Display(R.string.sec_screen, Icons.Outlined.PhoneAndroid),
    Thermal(R.string.info_thermal, Icons.Outlined.Thermostat),
    Network(R.string.info_network, Icons.Outlined.Wifi),
    Connectivity(R.string.info_connectivity, Icons.Outlined.Bluetooth),
    Camera(R.string.info_camera, Icons.Outlined.CameraAlt),
    Codecs(R.string.info_codecs, Icons.Outlined.VideoLibrary),
}

@Composable
private fun InfoRows(rows: List<Pair<String, String>>) {
    PageColumn { NGroup { rows.forEach { (k, v) -> item { NRow(k, trailing = { NValue(v) }) } } } }
}

@Composable
private fun yesNo(b: Boolean) = stringResource(if (b) R.string.yes else R.string.no)

// ── Hub ──────────────────────────────────────────────────────────────────────

/** About phone: the phone in big, then a grid of square tiles, one per page. */
@Composable
fun DeviceScreen(onBack: () -> Unit, openSection: (InfoSection) -> Unit, open: (Route) -> Unit) {
    val ctx = LocalContext.current
    val name = remember { deviceName(ctx) }
    data class Tile(val title: Int, val icon: ImageVector, val value: String, val go: () -> Unit)
    val cpu by rememberCpu()
    val battery by rememberBattery()
    val sensors = remember { ctx.sensorManager().getSensorList(android.hardware.Sensor.TYPE_ALL).size }
    val disp = remember { displayInfo(ctx) }
    val cams = remember { cameras(ctx).size }
    val tiles = listOf(
        Tile(R.string.sec_system, InfoSection.System.icon, "A${Build.VERSION.RELEASE}") { openSection(InfoSection.System) },
        Tile(R.string.info_cpu, InfoSection.Cpu.icon, "${cpu.cores.size.takeIf { it > 0 } ?: Runtime.getRuntime().availableProcessors()}×") { openSection(InfoSection.Cpu) },
        Tile(R.string.sec_screen, InfoSection.Display.icon, "${disp.rates.maxOrNull()?.roundToInt() ?: disp.refresh.roundToInt()}Hz") { openSection(InfoSection.Display) },
        Tile(R.string.info_thermal, InfoSection.Thermal.icon, "${battery.tempC.roundToInt()}°") { openSection(InfoSection.Thermal) },
        Tile(R.string.info_network, InfoSection.Network.icon, "IP") { openSection(InfoSection.Network) },
        Tile(R.string.info_connectivity, InfoSection.Connectivity.icon, "BT") { openSection(InfoSection.Connectivity) },
        Tile(R.string.info_camera, InfoSection.Camera.icon, "$cams") { openSection(InfoSection.Camera) },
        Tile(R.string.info_codecs, InfoSection.Codecs.icon, "AV1") { openSection(InfoSection.Codecs) },
        Tile(R.string.tool_memory, Icons.Outlined.Memory, "RAM") { open(Route.Memory) },
        Tile(R.string.tool_battery, Icons.Outlined.BatteryStd, "${battery.level}%") { open(Route.Battery) },
        Tile(R.string.tool_sensors, Icons.Outlined.Sensors, "$sensors") { open(Route.Sensors) },
    )
    NListPage(stringResource(R.string.tool_device), onBack) {
        item {
            PageColumn {
                NCard(Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NText(name, NTheme.type.barTitle.copy(fontSize = NTheme.type.pageTitle.fontSize), Modifier.weight(1f), maxLines = 2)
                            if (isNothingPhone) AccentDot(10.dp)
                        }
                        NText(
                            listOfNotNull(Build.MANUFACTURER, Build.MODEL, socName().takeIf { it.isNotBlank() }).joinToString(" · "),
                            NTheme.type.body, Modifier.padding(top = 6.dp), color = NTheme.colors.text2,
                        )
                    }
                }
            }
        }
        item { Gap(10.dp) }
        // Two square tiles per row
        tiles.chunked(2).forEach { pair ->
            item {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { t -> InfoTile(stringResource(t.title), t.icon, t.value, Modifier.weight(1f), t.go) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun InfoTile(title: String, icon: ImageVector, value: String, modifier: Modifier, onClick: () -> Unit) {
    NCard(modifier.aspectRatio(1.35f), onClick = onClick, corner = NShape.widget) {
        Box(Modifier.fillMaxSize()) {
            NIcon(icon, size = 22.dp, tint = NTheme.colors.text2)
            Column(Modifier.align(Alignment.BottomStart)) {
                NText(value, NTheme.type.dotSmall, maxLines = 1)
                Gap(4.dp)
                NText(title, NTheme.type.caption, color = NTheme.colors.text2, maxLines = 1)
            }
        }
    }
}

// ── Pages ────────────────────────────────────────────────────────────────────

@Composable
fun InfoScreen(section: InfoSection, onBack: () -> Unit) {
    NListPage(stringResource(section.title), onBack) {
        when (section) {
            InfoSection.System -> item { SystemPage() }
            InfoSection.Cpu -> item { CpuPage() }
            InfoSection.Display -> item { DisplayPage() }
            InfoSection.Thermal -> item { ThermalPage() }
            InfoSection.Network -> item { NetworkPage() }
            InfoSection.Connectivity -> item { ConnectivityPage() }
            InfoSection.Camera -> item { CameraPage() }
            InfoSection.Codecs -> item { CodecsPage() }
        }
    }
}

@Composable
private fun SystemPage() {
    Column {
        PageColumn { NSection(stringResource(R.string.sec_phone)) }
        InfoRows(
            listOf(
                stringResource(R.string.manufacturer) to Build.MANUFACTURER,
                stringResource(R.string.model) to Build.MODEL,
                stringResource(R.string.code_name) to Build.DEVICE,
                stringResource(R.string.brand) to Build.BRAND,
            ),
        )
        PageColumn { NSection("Android") }
        InfoRows(
            listOf(
                stringResource(R.string.android_version) to Build.VERSION.RELEASE,
                "API" to Build.VERSION.SDK_INT.toString(),
                stringResource(R.string.security_patch) to Build.VERSION.SECURITY_PATCH,
                stringResource(R.string.build_number) to Build.DISPLAY,
                stringResource(R.string.kernel) to kernel(),
                "Bootloader" to Build.BOOTLOADER,
                stringResource(R.string.uptime) to uptime(),
            ),
        )
    }
}

@Composable
private fun CpuPage() {
    val cpu by rememberCpu()
    Column {
        PageColumn {
            NCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val known = cpu.cores.any { it.cur > 0 }
                    if (!known) NText(stringResource(R.string.freq_hidden), NTheme.type.body, color = NTheme.colors.text2)
                    cpu.cores.forEachIndexed { i, core ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NText(stringResource(R.string.core_n, i), NTheme.type.caption, Modifier.width(64.dp), color = NTheme.colors.text2)
                            Box(Modifier.weight(1f)) {
                                DotBar(if (core.max > 0) core.cur.toFloat() / core.max else 0f, count = 16, height = 8.dp, animate = true)
                            }
                            NText(if (core.cur > 0) "${core.cur} MHz" else "--", NTheme.type.caption, Modifier.width(78.dp).padding(start = 10.dp), maxLines = 1)
                        }
                    }
                }
            }
        }
        PageColumn { NSection(stringResource(R.string.details)) }
        val max = cpu.cores.maxOfOrNull { it.max } ?: 0
        val min = cpu.cores.filter { it.min > 0 }.minOfOrNull { it.min } ?: 0
        InfoRows(
            listOfNotNull(
                stringResource(R.string.chip) to socName(),
                cpu.hardware?.let { stringResource(R.string.hardware) to it },
                stringResource(R.string.cores) to Runtime.getRuntime().availableProcessors().toString(),
                (if (max > 0) stringResource(R.string.frequency) to "$min – $max MHz" else null),
                cpu.governor?.let { stringResource(R.string.governor) to it },
                "ABI" to cpu.abis,
            ),
        )
    }
}

@Composable
private fun DisplayPage() {
    val ctx = LocalContext.current
    val d = remember { displayInfo(ctx) }
    Column {
        InfoRows(
            listOf(
                stringResource(R.string.resolution) to "${d.width} × ${d.height}",
                stringResource(R.string.size) to "%.1f\"".format(d.inches),
                stringResource(R.string.density) to "${d.dpi} dpi",
                stringResource(R.string.refresh_rate) to "${d.refresh.roundToInt()} Hz",
                stringResource(R.string.supported_rates) to d.rates.joinToString(" · ") { "${it.roundToInt()}" } + " Hz",
                "HDR" to d.hdr.ifEmpty { listOf(stringResource(R.string.no)) }.joinToString(", "),
                stringResource(R.string.wide_color) to yesNo(d.wideColor),
            ),
        )
    }
}

@Composable
private fun ThermalPage() {
    val t by rememberThermal()
    val b by rememberBattery()
    Column {
        PageColumn {
            NCard(Modifier.fillMaxWidth()) {
                Column {
                    NText(stringResource(R.string.battery_temp), NTheme.type.caption, color = NTheme.colors.text2)
                    Gap(6.dp)
                    NText("%.1f °C".format(b.tempC), NTheme.type.dotLarge)
                    Gap(12.dp)
                    DotBar(((b.tempC - 15f) / 35f).coerceIn(0f, 1f), count = 20, height = 10.dp, color = if (b.tempC >= 42f) NTheme.colors.accent else NTheme.colors.ink, animate = true)
                }
            }
        }
        PageColumn { NSection(stringResource(R.string.system_state)) }
        InfoRows(
            listOfNotNull(
                t.status?.let { stringResource(R.string.thermal_status) to stringResource(thermalLabel(it)) },
                t.headroom?.let { stringResource(R.string.thermal_headroom) to "${(it * 100).roundToInt()} %" },
            ).ifEmpty { listOf(stringResource(R.string.thermal_status) to stringResource(R.string.unknown)) },
        )
        PageColumn { NSection(stringResource(R.string.sensors_zones)) }
        if (t.zones.isEmpty()) {
            PageColumn { NText(stringResource(R.string.zones_hidden), NTheme.type.body, Modifier.padding(4.dp), color = NTheme.colors.text2) }
        } else InfoRows(t.zones.map { (k, v) -> k to "%.1f °C".format(v) })
    }
}

private fun thermalLabel(s: Int) = when (s) {
    PowerManager.THERMAL_STATUS_NONE -> R.string.th_none
    PowerManager.THERMAL_STATUS_LIGHT -> R.string.th_light
    PowerManager.THERMAL_STATUS_MODERATE -> R.string.th_moderate
    PowerManager.THERMAL_STATUS_SEVERE -> R.string.th_severe
    else -> R.string.th_critical
}

@Composable
private fun NetworkPage() {
    val n by rememberNetwork()
    val net = n
    Column {
        if (net?.transport == null) {
            PageColumn { NCard(Modifier.fillMaxWidth()) { NText(stringResource(R.string.no_network), NTheme.type.body, color = NTheme.colors.text2) } }
            return@Column
        }
        PageColumn {
            NCard(Modifier.fillMaxWidth()) {
                Column {
                    NText(if (net.transport == "Mobile") stringResource(R.string.mobile_data) else net.transport, NTheme.type.dotLarge)
                    Gap(4.dp)
                    NText(stringResource(if (net.validated) R.string.internet_ok else R.string.internet_no), NTheme.type.body, color = NTheme.colors.text2)
                }
            }
        }
        if (net.wifiRssi != null) {
            PageColumn { NSection("Wi-Fi") }
            InfoRows(
                listOfNotNull(
                    stringResource(R.string.signal) to "${net.wifiRssi} dBm",
                    net.wifiSpeed?.let { stringResource(R.string.link_speed) to "$it Mb/s" },
                    net.wifiFreq?.let { stringResource(R.string.band) to (if (it > 5900) "6 GHz" else if (it > 4900) "5 GHz" else "2.4 GHz") + " · $it MHz" },
                    net.wifiStandard?.let { stringResource(R.string.standard) to it },
                ),
            )
        }
        PageColumn { NSection(stringResource(R.string.details)) }
        InfoRows(
            listOfNotNull(
                net.down?.let { stringResource(R.string.est_down) to "${it / 1000} Mb/s" },
                net.up?.let { stringResource(R.string.est_up) to "${it / 1000} Mb/s" },
                stringResource(R.string.metered) to yesNo(net.metered),
                net.iface?.let { "Interface" to it },
                net.ipv4.firstOrNull()?.let { "IPv4" to it },
                net.ipv6.firstOrNull()?.let { "IPv6" to it },
                net.dns.takeIf { it.isNotEmpty() }?.let { "DNS" to it.joinToString("\n") },
                net.operator?.let { stringResource(R.string.operator) to it },
                net.sim?.let { "SIM" to it },
            ),
        )
    }
}

@Composable
private fun ConnectivityPage() {
    val ctx = LocalContext.current
    val list = remember { connectivity(ctx) }
    val infrared = stringResource(R.string.infrared)
    Column {
        PageColumn {
            NGroup {
                list.forEach { (k, v) ->
                    item {
                        NRow(if (k == "Infrared") infrared else k, trailing = {
                            if (v is Boolean) {
                                // Dot: white when present, hollow grey when not
                                NText(if (v) "●" else "○", NTheme.type.title, color = if (v) NTheme.colors.ink else NTheme.colors.text3)
                            } else NValue(v.toString())
                        })
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPage() {
    val ctx = LocalContext.current
    val list = remember { cameras(ctx) }
    Column {
        if (list.isEmpty()) PageColumn { NText(stringResource(R.string.unknown), NTheme.type.body, color = NTheme.colors.text2) }
        list.forEach { cam ->
            PageColumn {
                NSection(
                    stringResource(
                        when (cam.facing) {
                            CameraMetadata.LENS_FACING_BACK -> R.string.cam_back
                            CameraMetadata.LENS_FACING_FRONT -> R.string.cam_front
                            else -> R.string.cam_external
                        },
                    ) + " · ${cam.id}",
                )
            }
            PageColumn {
                NCard(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        NText(cam.megapixels?.let { "%.0f".format(it) } ?: "--", NTheme.type.dotLarge)
                        NText(" MP", NTheme.type.title, Modifier.padding(bottom = 6.dp), color = NTheme.colors.text2)
                        Spacer(Modifier.weight(1f))
                        cam.apertures.firstOrNull()?.let { NText("f/%.1f".format(it), NTheme.type.dotSmall, Modifier.padding(bottom = 4.dp)) }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            InfoRows(
                listOfNotNull(
                    cam.resolution?.let { stringResource(R.string.resolution) to it },
                    cam.sensorMm?.let { stringResource(R.string.sensor_size) to it },
                    cam.focal.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.focal) to it.joinToString(" · ") { f -> "%.2f mm".format(f) } },
                    stringResource(R.string.flash) to yesNo(cam.flash),
                    stringResource(R.string.ois) to yesNo(cam.ois),
                    cam.zoom?.let { stringResource(R.string.digital_zoom) to "%.1f×".format(it) },
                    cam.maxFps?.let { stringResource(R.string.max_fps) to "$it" },
                    "RAW" to yesNo(cam.raw),
                    "Camera2" to cam.level,
                ),
            )
        }
    }
}

@Composable
private fun CodecsPage() {
    val all = remember { codecs() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    // One row per format: the codecs that decode or encode it
    val formats = remember(all, tab) {
        all.filter { it.encoder == (tab == 1) }
            .flatMap { c -> c.types.map { t -> t to c } }
            .groupBy({ it.first }, { it.second })
            .toSortedMap(compareBy<String> { !it.startsWith("video") }.thenBy { codecName(it) })
    }
    Column {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            NModeTabs(listOf(stringResource(R.string.decoders), stringResource(R.string.encoders)), tab, { tab = it })
        }
        Gap(8.dp)
        PageColumn { NSearchField(query, { query = it }, stringResource(R.string.search)) }
        Gap(8.dp)
        formats.filter { (mime, list) -> query.isBlank() || codecName(mime).contains(query, true) || mime.contains(query, true) || list.any { it.name.contains(query, true) } }
            .forEach { (mime, list) ->
                PageColumn { NSection(codecName(mime) + "  ·  " + mime) }
                PageColumn {
                    NGroup {
                        list.distinctBy { it.name }.forEach { c ->
                            item {
                                NRow(c.name, trailing = {
                                    c.hardware?.let { hw -> NValue(stringResource(if (hw) R.string.hardware_short else R.string.software)) }
                                })
                            }
                        }
                    }
                }
            }
    }
}
