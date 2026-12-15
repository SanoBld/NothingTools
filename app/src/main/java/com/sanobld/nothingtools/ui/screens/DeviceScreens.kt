package com.sanobld.nothingtools.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.bytes
import com.sanobld.nothingtools.data.deviceName
import com.sanobld.nothingtools.data.isNothingPhone
import com.sanobld.nothingtools.data.rememberBattery
import com.sanobld.nothingtools.data.rememberFix
import com.sanobld.nothingtools.data.rememberMemory
import com.sanobld.nothingtools.data.socName
import com.sanobld.nothingtools.ui.components.AccentDot
import com.sanobld.nothingtools.ui.components.DotBar
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NButton
import com.sanobld.nothingtools.ui.components.NButtonStyle
import com.sanobld.nothingtools.ui.components.NCard
import com.sanobld.nothingtools.ui.components.NGroup
import com.sanobld.nothingtools.ui.components.NListPage
import com.sanobld.nothingtools.ui.components.NRow
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NValue
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.PermissionCard
import com.sanobld.nothingtools.ui.components.rememberPermission
import com.sanobld.nothingtools.ui.theme.NTheme
import kotlin.math.roundToInt

/** Label + value rows in a Nothing group. */
@Composable
private fun InfoGroup(rows: List<Pair<String, String>>) {
    PageColumn {
        NGroup { rows.forEach { (k, v) -> item { NRow(k, trailing = { NValue(v) }) } } }
    }
}

// ── Device ───────────────────────────────────────────────────────────────────

/** "À propos du téléphone": the phone, the system, the chip and the screen. */
@Composable
fun DeviceScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val name = remember { deviceName(ctx) }
    val screen = remember {
        val dm = ctx.resources.displayMetrics
        @Suppress("DEPRECATION")
        val hz = (ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.refreshRate
        Triple("${dm.widthPixels} × ${dm.heightPixels}", "${dm.densityDpi} dpi", "${hz.roundToInt()} Hz")
    }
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
                            if (isNothingPhone) stringResource(R.string.nothing_detected) else "${Build.MANUFACTURER} · ${Build.MODEL}",
                            NTheme.type.body, Modifier.padding(top = 6.dp), color = NTheme.colors.text2,
                        )
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.sec_phone)) } }
        item { InfoGroup(listOf(stringResource(R.string.manufacturer) to Build.MANUFACTURER, stringResource(R.string.model) to Build.MODEL, stringResource(R.string.code_name) to Build.DEVICE)) }
        item { PageColumn { NSection(stringResource(R.string.sec_system)) } }
        item {
            InfoGroup(
                listOf(
                    stringResource(R.string.android_version) to Build.VERSION.RELEASE,
                    "API" to Build.VERSION.SDK_INT.toString(),
                    stringResource(R.string.security_patch) to Build.VERSION.SECURITY_PATCH,
                    stringResource(R.string.build_number) to Build.DISPLAY,
                ),
            )
        }
        item { PageColumn { NSection(stringResource(R.string.sec_hardware)) } }
        item {
            InfoGroup(
                listOf(
                    stringResource(R.string.chip) to socName(),
                    stringResource(R.string.cores) to Runtime.getRuntime().availableProcessors().toString(),
                    "ABI" to Build.SUPPORTED_ABIS.firstOrNull().orEmpty(),
                ),
            )
        }
        item { PageColumn { NSection(stringResource(R.string.sec_screen)) } }
        item { InfoGroup(listOf(stringResource(R.string.resolution) to screen.first, stringResource(R.string.density) to screen.second, stringResource(R.string.refresh_rate) to screen.third)) }
    }
}

// ── Memory ───────────────────────────────────────────────────────────────────

@Composable
fun MemoryScreen(onBack: () -> Unit) {
    val m by rememberMemory()
    val ramUsed = (m.ramTotal - m.ramFree).coerceAtLeast(0)
    val stUsed = (m.storageTotal - m.storageFree).coerceAtLeast(0)
    NListPage(stringResource(R.string.tool_memory), onBack) {
        item { UsageCard(stringResource(R.string.ram), ramUsed, m.ramTotal) }
        item { Gap(8.dp) }
        item { UsageCard(stringResource(R.string.storage), stUsed, m.storageTotal) }
        item { PageColumn { NSection(stringResource(R.string.details)) } }
        item {
            InfoGroup(
                listOf(
                    stringResource(R.string.ram_free) to bytes(m.ramFree),
                    stringResource(R.string.storage_free) to bytes(m.storageFree),
                    stringResource(R.string.low_memory) to stringResource(if (m.lowMemory) R.string.yes else R.string.no),
                ),
            )
        }
    }
}

/** Used / total in the dot matrix, with a dot gauge. */
@Composable
private fun UsageCard(title: String, used: Long, total: Long) {
    val f = if (total > 0) used.toFloat() / total else 0f
    PageColumn {
        NCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NText(title, NTheme.type.title)
                NText(bytes(used), NTheme.type.dotLarge)
                DotBar(f, count = 24, color = if (f > 0.9f) NTheme.colors.accent else NTheme.colors.ink)
                NText(stringResource(R.string.used_of, "${(f * 100).roundToInt()}%", bytes(total)), NTheme.type.caption, color = NTheme.colors.text2)
            }
        }
    }
}

// ── Battery ──────────────────────────────────────────────────────────────────

@Composable
fun BatteryScreen(onBack: () -> Unit) {
    val b by rememberBattery()
    NListPage(stringResource(R.string.tool_battery), onBack) {
        item {
            PageColumn {
                NCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        NText("${b.level}%", NTheme.type.dotHuge)
                        // Battery gauge of Nothing OS: thick dots, accent when low
                        DotBar(b.level / 100f, count = 20, height = 14.dp, color = if (b.level <= 15) NTheme.colors.accent else NTheme.colors.ink)
                        NText(stringResource(if (b.charging) R.string.charging else R.string.discharging), NTheme.type.body, color = NTheme.colors.text2)
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.details)) } }
        item {
            InfoGroup(
                buildList {
                    add(stringResource(R.string.temperature) to "%.1f °C".format(b.tempC))
                    add(stringResource(R.string.voltage) to "${b.voltageMv} mV")
                    b.currentMa?.let { add(stringResource(R.string.current) to "$it mA") }
                    b.capacityMah?.let { add(stringResource(R.string.capacity) to "≈ $it mAh") }
                    add(stringResource(R.string.health) to stringResource(healthLabel(b.health)))
                    if (b.technology.isNotEmpty()) add(stringResource(R.string.technology) to b.technology)
                    add(stringResource(R.string.source) to stringResource(plugLabel(b.plugged)))
                },
            )
        }
    }
}

private fun healthLabel(h: Int) = when (h) {
    BatteryManager.BATTERY_HEALTH_GOOD -> R.string.health_good
    BatteryManager.BATTERY_HEALTH_OVERHEAT -> R.string.health_hot
    BatteryManager.BATTERY_HEALTH_DEAD -> R.string.health_dead
    BatteryManager.BATTERY_HEALTH_COLD -> R.string.health_cold
    else -> R.string.unknown
}

private fun plugLabel(p: Int) = when (p) {
    BatteryManager.BATTERY_PLUGGED_AC -> R.string.plug_ac
    BatteryManager.BATTERY_PLUGGED_USB -> R.string.plug_usb
    BatteryManager.BATTERY_PLUGGED_WIRELESS -> R.string.plug_wireless
    else -> R.string.plug_none
}

// ── Location ─────────────────────────────────────────────────────────────────

/** Position from GPS and network, with the satellites; copy it or open it in a map app. */
@Composable
fun LocationScreen(onBack: () -> Unit, metric: Boolean) {
    val ctx = LocalContext.current
    val perm = rememberPermission(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
    val fix by rememberFix(perm.granted)
    val loc = fix.location
    NListPage(stringResource(R.string.tool_location), onBack) {
        if (!perm.granted) {
            item { PageColumn { PermissionCard(stringResource(R.string.perm_location), perm.request) } }
            return@NListPage
        }
        item {
            PageColumn {
                NCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (loc == null) {
                            NText(stringResource(R.string.searching), NTheme.type.dotSmall)
                        } else {
                            NText("%.5f".format(loc.latitude), NTheme.type.dotLarge)
                            NText("%.5f".format(loc.longitude), NTheme.type.dotLarge)
                        }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.details)) } }
        item {
            val m2ft = 3.28084
            InfoGroup(
                listOf(
                    stringResource(R.string.altitude) to (loc?.takeIf { it.hasAltitude() }?.let { if (metric) "${it.altitude.roundToInt()} m" else "${(it.altitude * m2ft).roundToInt()} ft" } ?: "—"),
                    stringResource(R.string.precision) to (loc?.let { if (metric) "± ${it.accuracy.roundToInt()} m" else "± ${(it.accuracy * m2ft).roundToInt()} ft" } ?: "—"),
                    stringResource(R.string.speed) to (loc?.takeIf { it.hasSpeed() }?.let { if (metric) "${(it.speed * 3.6f).roundToInt()} km/h" else "${(it.speed * 2.237f).roundToInt()} mph" } ?: "—"),
                    stringResource(R.string.satellites) to "${fix.satellitesUsed} / ${fix.satellitesSeen}",
                    stringResource(R.string.provider) to (loc?.provider ?: "—"),
                ),
            )
        }
        if (loc != null) item {
            PageColumn {
                Gap(16.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val text = "%.6f, %.6f".format(java.util.Locale.US, loc.latitude, loc.longitude)
                    NButton(stringResource(R.string.copy), {
                        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("location", text))
                    }, Modifier.weight(1f), style = NButtonStyle.Raised)
                    NButton(stringResource(R.string.open_map), {
                        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${loc.latitude},${loc.longitude}?q=${loc.latitude},${loc.longitude}"))) }
                    }, Modifier.weight(1f))
                }
            }
        }
    }
}
