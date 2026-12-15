package com.sanobld.nothingtools.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.ConsumerIrManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.media.MediaCodecList
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.telephony.TelephonyManager
import android.view.Display
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.sanobld.nothingtools.sensors.Demo
import com.sanobld.nothingtools.sensors.rememberOnScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.net.Inet4Address
import java.net.Inet6Address
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Small reader for /sys and /proc files (null when Android does not let the app read them). */
private fun read(path: String): String? = runCatching { File(path).readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }

// ── CPU ──────────────────────────────────────────────────────────────────────

/** One core: current, minimum and maximum frequency in MHz (0 when unknown). */
data class Core(val cur: Int, val min: Int, val max: Int)

data class CpuInfo(
    val cores: List<Core> = emptyList(),
    val governor: String? = null,
    val abis: String = Build.SUPPORTED_ABIS.joinToString(", "),
    val hardware: String? = null,
)

private fun mhz(path: String) = read(path)?.toLongOrNull()?.let { (it / 1000).toInt() } ?: 0

private fun cpuSnapshot(): CpuInfo {
    val n = Runtime.getRuntime().availableProcessors()
    val cores = (0 until n).map {
        val base = "/sys/devices/system/cpu/cpu$it/cpufreq"
        Core(mhz("$base/scaling_cur_freq"), mhz("$base/cpuinfo_min_freq"), mhz("$base/cpuinfo_max_freq"))
    }
    val hw = read("/proc/cpuinfo")?.lineSequence()?.firstOrNull { it.startsWith("Hardware") }?.substringAfter(':')?.trim()
    return CpuInfo(cores, read("/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"), hardware = hw)
}

/** CPU cores and their frequencies, read again every second while on screen. */
@Composable
fun rememberCpu(): State<CpuInfo> {
    val onScreen = rememberOnScreen()
    val demo = CpuInfo(List(8) { Core(if (it < 3) 1210 else if (it < 7) 2200 else 3010, 300, if (it < 3) 2000 else if (it < 7) 2800 else 3200) })
    return produceState(if (Demo.on) demo else CpuInfo(), onScreen) {
        if (!onScreen || Demo.on) return@produceState
        while (isActive) {
            value = withContext(Dispatchers.IO) { cpuSnapshot() }
            delay(1000)
        }
    }
}

// ── Temperatures ─────────────────────────────────────────────────────────────

data class Thermal(val status: Int?, val headroom: Float?, val zones: List<Pair<String, Float>>)

private fun thermalSnapshot(ctx: Context): Thermal {
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
    val status = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else null
    val headroom = if (Build.VERSION.SDK_INT >= 30) pm.getThermalHeadroom(0).takeIf { !it.isNaN() } else null
    // Thermal zones the system lets apps read (often none on recent Android versions)
    val zones = (File("/sys/class/thermal").listFiles { f -> f.name.startsWith("thermal_zone") } ?: emptyArray())
        .mapNotNull { z ->
            val type = read("${z.path}/type") ?: return@mapNotNull null
            val raw = read("${z.path}/temp")?.toFloatOrNull() ?: return@mapNotNull null
            val c = if (raw > 1000) raw / 1000f else raw
            if (c in 5f..130f) type to c else null
        }
        .distinctBy { it.first }
        .sortedBy { it.first }
    return Thermal(status, headroom, zones)
}

@Composable
fun rememberThermal(): State<Thermal> {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val demo = Thermal(0, 0.42f, listOf("cpu-0" to 41.2f, "gpu" to 38.6f, "skin" to 33.1f))
    return produceState(if (Demo.on) demo else Thermal(null, null, emptyList()), onScreen) {
        if (!onScreen || Demo.on) return@produceState
        while (isActive) {
            value = withContext(Dispatchers.IO) { thermalSnapshot(ctx) }
            delay(2000)
        }
    }
}

// ── Display ──────────────────────────────────────────────────────────────────

data class DisplayInfo(
    val width: Int, val height: Int, val dpi: Int, val inches: Float,
    val refresh: Float, val rates: List<Float>, val hdr: List<String>, val wideColor: Boolean,
)

@Suppress("DEPRECATION")
fun displayInfo(ctx: Context): DisplayInfo {
    val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val d: Display = wm.defaultDisplay
    val mode = d.mode
    val dm = ctx.resources.displayMetrics
    val w = mode.physicalWidth
    val h = mode.physicalHeight
    val inches = hypot(w / dm.xdpi, h / dm.ydpi)
    val rates = d.supportedModes.map { (it.refreshRate * 10).roundToInt() / 10f }.distinct().sorted()
    val hdr = d.hdrCapabilities?.supportedHdrTypes?.map {
        when (it) {
            Display.HdrCapabilities.HDR_TYPE_DOLBY_VISION -> "Dolby Vision"
            Display.HdrCapabilities.HDR_TYPE_HDR10 -> "HDR10"
            Display.HdrCapabilities.HDR_TYPE_HLG -> "HLG"
            Display.HdrCapabilities.HDR_TYPE_HDR10_PLUS -> "HDR10+"
            else -> "HDR"
        }
    }.orEmpty()
    return DisplayInfo(w, h, dm.densityDpi, inches, d.refreshRate, rates, hdr, ctx.resources.configuration.isScreenWideColorGamut)
}

// ── Network ──────────────────────────────────────────────────────────────────

data class NetInfo(
    val transport: String?, val validated: Boolean, val metered: Boolean,
    val down: Int?, val up: Int?, val iface: String?, val ipv4: List<String>, val ipv6: List<String>, val dns: List<String>,
    val wifiRssi: Int?, val wifiSpeed: Int?, val wifiFreq: Int?, val wifiStandard: String?,
    val operator: String?, val sim: String?,
)

@SuppressLint("MissingPermission")
private fun netSnapshot(ctx: Context): NetInfo {
    val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val n = cm.activeNetwork
    val caps = n?.let { cm.getNetworkCapabilities(it) }
    val lp = n?.let { cm.getLinkProperties(it) }
    val transport = caps?.let {
        when {
            it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            it.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            it.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            it.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
            else -> "?"
        }
    }
    val addrs = lp?.linkAddresses?.map { it.address }.orEmpty()
    val wifi = if (transport == "Wi-Fi") runCatching {
        @Suppress("DEPRECATION")
        (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager).connectionInfo
    }.getOrNull() else null
    val std = if (Build.VERSION.SDK_INT >= 30) wifi?.wifiStandard?.let {
        when (it) {
            4 -> "Wi-Fi 4 (n)"; 5 -> "Wi-Fi 5 (ac)"; 6 -> "Wi-Fi 6 (ax)"; 7 -> "Wi-Fi 7 (be)"; 8 -> "Wi-Fi 7 (be)"
            1 -> "802.11a/b/g"; else -> null
        }
    } else null
    val tm = ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
    return NetInfo(
        transport,
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true,
        caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == false,
        caps?.linkDownstreamBandwidthKbps, caps?.linkUpstreamBandwidthKbps,
        lp?.interfaceName,
        addrs.filterIsInstance<Inet4Address>().mapNotNull { it.hostAddress },
        addrs.filterIsInstance<Inet6Address>().mapNotNull { it.hostAddress?.substringBefore('%') },
        lp?.dnsServers?.mapNotNull { it.hostAddress?.substringBefore('%') }.orEmpty(),
        wifi?.rssi?.takeIf { it > -127 && it != 0 }, wifi?.linkSpeed?.takeIf { it > 0 }, wifi?.frequency?.takeIf { it > 0 }, std,
        tm?.networkOperatorName?.takeIf { it.isNotBlank() }, tm?.simOperatorName?.takeIf { it.isNotBlank() },
    )
}

@Composable
fun rememberNetwork(): State<NetInfo?> {
    val ctx = LocalContext.current
    val onScreen = rememberOnScreen()
    val demo = NetInfo("Wi-Fi", true, false, 480000, 120000, "wlan0", listOf("192.168.1.24"), listOf("fe80::1c2b:3aff:fe4d"), listOf("192.168.1.1"),
        -54, 866, 5180, "Wi-Fi 6 (ax)", "Orange F", "Orange F")
    return produceState(if (Demo.on) demo else null, onScreen) {
        if (!onScreen || Demo.on) return@produceState
        while (isActive) {
            value = withContext(Dispatchers.IO) { runCatching { netSnapshot(ctx) }.getOrNull() }
            delay(2000)
        }
    }
}

// ── Connectivity (what the phone can do) ─────────────────────────────────────

/** Name and state: true / false, or a text. */
@SuppressLint("MissingPermission")
fun connectivity(ctx: Context): List<Pair<String, Any>> {
    val pm = ctx.packageManager
    fun f(name: String) = pm.hasSystemFeature(name)
    val bt = runCatching { (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter }.getOrNull()
    val nfc = runCatching { NfcAdapter.getDefaultAdapter(ctx) }.getOrNull()
    @Suppress("DEPRECATION")
    val wifi = ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val ir = runCatching { (ctx.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager)?.hasIrEmitter() }.getOrNull() == true
    val out = mutableListOf<Pair<String, Any>>()
    out += "Wi-Fi" to f(PackageManager.FEATURE_WIFI)
    if (wifi != null) {
        out += "Wi-Fi 5 GHz" to wifi.is5GHzBandSupported
        if (Build.VERSION.SDK_INT >= 30) {
            out += "Wi-Fi 6 GHz" to wifi.is6GHzBandSupported
            out += "Wi-Fi 6 (ax)" to wifi.isWifiStandardSupported(6)
        }
        if (Build.VERSION.SDK_INT >= 33) out += "Wi-Fi 7 (be)" to wifi.isWifiStandardSupported(8)
    }
    out += "Wi-Fi Direct" to f(PackageManager.FEATURE_WIFI_DIRECT)
    out += "Wi-Fi Aware" to f(PackageManager.FEATURE_WIFI_AWARE)
    out += "Bluetooth" to f(PackageManager.FEATURE_BLUETOOTH)
    out += "Bluetooth LE" to f(PackageManager.FEATURE_BLUETOOTH_LE)
    if (Build.VERSION.SDK_INT >= 26 && bt != null) runCatching { out += "Bluetooth 5 (2M PHY)" to bt.isLe2MPhySupported }
    out += "NFC" to (nfc != null)
    out += "UWB" to (Build.VERSION.SDK_INT >= 31 && f(PackageManager.FEATURE_UWB))
    out += "USB host" to f(PackageManager.FEATURE_USB_HOST)
    out += "Infrared" to ir
    out += "GPS" to f(PackageManager.FEATURE_LOCATION_GPS)
    out += "eSIM" to (Build.VERSION.SDK_INT >= 28 && f(PackageManager.FEATURE_TELEPHONY_EUICC))
    out += "5G" to (Build.VERSION.SDK_INT >= 31 && runCatching {
        (ctx.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager).supportedRadioAccessFamily and TelephonyManager.NETWORK_TYPE_BITMASK_NR != 0L
    }.getOrDefault(false))
    return out
}

// ── Cameras ──────────────────────────────────────────────────────────────────

data class CameraInfo(
    val id: String, val facing: Int?, val megapixels: Float?, val resolution: String?,
    val focal: List<Float>, val apertures: List<Float>, val flash: Boolean, val ois: Boolean,
    val zoom: Float?, val level: String, val raw: Boolean, val maxFps: Int?, val sensorMm: String?,
)

fun cameras(ctx: Context): List<CameraInfo> = runCatching {
    val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    cm.cameraIdList.map { id ->
        val ch = cm.getCameraCharacteristics(id)
        val px = ch.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val phys = ch.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val caps = ch.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toList().orEmpty()
        CameraInfo(
            id,
            ch.get(CameraCharacteristics.LENS_FACING),
            px?.let { it.width * it.height / 1_000_000f },
            px?.let { "${it.width} × ${it.height}" },
            ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.toList().orEmpty(),
            ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)?.toList().orEmpty(),
            ch.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
            ch.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)?.any { it == CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON } == true,
            ch.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM),
            when (ch.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
                CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "Legacy"
                CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "Limited"
                CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "Full"
                CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "Level 3"
                CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "External"
                else -> "?"
            },
            CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps,
            ch.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)?.maxOfOrNull { it.upper },
            phys?.let { "%.1f × %.1f mm".format(it.width, it.height) },
        )
    }
}.getOrDefault(emptyList())

// ── Codecs ───────────────────────────────────────────────────────────────────

data class Codec(val name: String, val encoder: Boolean, val types: List<String>, val hardware: Boolean?)

fun codecs(): List<Codec> = runCatching {
    MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.map {
        Codec(
            it.name, it.isEncoder, it.supportedTypes.toList(),
            if (Build.VERSION.SDK_INT >= 29) it.isHardwareAccelerated else null,
        )
    }
}.getOrDefault(emptyList())

/** Friendly name of a MIME type ("video/hevc" -> "HEVC (H.265)"). */
fun codecName(mime: String): String = when (mime.lowercase()) {
    "video/avc" -> "H.264 (AVC)"
    "video/hevc" -> "H.265 (HEVC)"
    "video/av01" -> "AV1"
    "video/x-vnd.on2.vp8" -> "VP8"
    "video/x-vnd.on2.vp9" -> "VP9"
    "video/dolby-vision" -> "Dolby Vision"
    "video/mp4v-es" -> "MPEG-4"
    "video/3gpp" -> "H.263"
    "audio/mp4a-latm" -> "AAC"
    "audio/opus" -> "Opus"
    "audio/vorbis" -> "Vorbis"
    "audio/flac" -> "FLAC"
    "audio/mpeg" -> "MP3"
    "audio/raw" -> "PCM"
    "audio/3gpp" -> "AMR-NB"
    "audio/amr-wb" -> "AMR-WB"
    "audio/ac3" -> "Dolby Digital"
    "audio/eac3" -> "Dolby Digital Plus"
    "audio/ac4" -> "Dolby AC-4"
    "audio/g711-alaw" -> "G.711 A-law"
    "audio/g711-mlaw" -> "G.711 µ-law"
    else -> mime.substringAfter('/').uppercase()
}

// ── System ───────────────────────────────────────────────────────────────────

fun kernel(): String = System.getProperty("os.version") ?: "?"

/** "3 d 4 h" style uptime. */
fun uptime(): String {
    val m = SystemClock.elapsedRealtime() / 60000
    val d = m / 1440
    val h = (m % 1440) / 60
    return if (d > 0) "$d d $h h" else "$h h ${m % 60} min"
}
