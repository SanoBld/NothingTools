package com.sanobld.nothingtools.data

import com.sanobld.nothingtools.sensors.Demo

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Looper
import android.os.StatFs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.sqrt

// ── Battery ──────────────────────────────────────────────────────────────────

data class BatteryInfo(
    val level: Int = 0,
    val charging: Boolean = false,
    val plugged: Int = 0,
    val tempC: Float = 0f,
    val voltageMv: Int = 0,
    val health: Int = BatteryManager.BATTERY_HEALTH_UNKNOWN,
    val technology: String = "",
    val currentMa: Int? = null,
    val capacityMah: Int? = null,
)

/** Live battery state, from the sticky battery broadcast. */
@Composable
fun rememberBattery(): State<BatteryInfo> {
    val ctx = LocalContext.current
    val state = remember {
        mutableStateOf(if (Demo.on) BatteryInfo(78, false, 0, 29.5f, 3980, BatteryManager.BATTERY_HEALTH_GOOD, "Li-ion", -240, 5000) else BatteryInfo())
    }
    DisposableEffect(Unit) {
        if (Demo.on) return@DisposableEffect onDispose {}
        val bm = ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        fun read(i: Intent?) {
            if (i == null) return
            val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            val status = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val now = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
            // Some phones give microamps, others milliamps
            val ma = if (now == Int.MIN_VALUE || now == 0) null else if (kotlin.math.abs(now) > 20_000) now / 1000 else now
            val charge = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
            state.value = BatteryInfo(
                level = level * 100 / scale,
                charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL,
                plugged = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0),
                tempC = i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f,
                voltageMv = i.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0),
                health = i.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN),
                technology = i.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY).orEmpty(),
                currentMa = ma,
                capacityMah = if (charge > 0 && level > 0) (charge / 1000L * 100 / level).toInt() else null,
            )
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, i: Intent?) = read(i)
        }
        read(ContextCompat.registerReceiver(ctx, receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED))
        onDispose { ctx.unregisterReceiver(receiver) }
    }
    return state
}

// ── Memory and storage ───────────────────────────────────────────────────────

data class MemoryInfo(
    val ramTotal: Long = 0,
    val ramFree: Long = 0,
    val lowMemory: Boolean = false,
    val storageTotal: Long = 0,
    val storageFree: Long = 0,
)

/** RAM and internal storage, read again every 2 seconds while the app is on screen. */
@Composable
fun rememberMemory(): State<MemoryInfo> {
    val ctx = LocalContext.current
    val onScreen = com.sanobld.nothingtools.sensors.rememberOnScreen()
    val demo = MemoryInfo(12L shl 30, (47L shl 30) / 10, false, 256L shl 30, 141L shl 30)
    return produceState(if (Demo.on) demo else MemoryInfo(), onScreen) {
        if (!onScreen || Demo.on) return@produceState
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        while (isActive) {
            value = withContext(Dispatchers.IO) {
                val mi = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
                val fs = StatFs(Environment.getDataDirectory().path)
                MemoryInfo(mi.totalMem, mi.availMem, mi.lowMemory, fs.totalBytes, fs.availableBytes)
            }
            delay(2000)
        }
    }
}

/** "5,1 Go" style size. */
fun bytes(b: Long): String {
    val gb = b / 1_073_741_824.0
    return if (gb >= 1) String.format("%.1f GB", gb) else String.format("%.0f MB", b / 1_048_576.0)
}

// ── Device ───────────────────────────────────────────────────────────────────

/** True on a Nothing or CMF phone. */
val isNothingPhone: Boolean get() = Build.MANUFACTURER.equals("Nothing", true) || Build.BRAND.equals("Nothing", true) || Build.BRAND.equals("CMF", true)

/** The name the phone gives itself ("Nothing Phone (2a)"), else the model. */
fun deviceName(ctx: Context): String = if (Demo.on) "Phone (3)" else
    runCatching { android.provider.Settings.Global.getString(ctx.contentResolver, android.provider.Settings.Global.DEVICE_NAME) }
        .getOrNull()?.takeIf { it.isNotBlank() } ?: Build.MODEL

fun socName(): String = (if (Build.VERSION.SDK_INT >= 31) listOf(Build.SOC_MANUFACTURER, Build.SOC_MODEL) else listOf(Build.HARDWARE))
    .filter { it.isNotBlank() && !it.equals("unknown", true) }.joinToString(" ").ifEmpty { Build.HARDWARE }

// ── Location ─────────────────────────────────────────────────────────────────

data class Fix(val location: Location? = null, val satellitesUsed: Int = 0, val satellitesSeen: Int = 0)

fun hasLocationPermission(ctx: Context) =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** Live position from GPS and network (no Google services needed), with the satellites in view. */
@SuppressLint("MissingPermission")
@Composable
fun rememberFix(granted: Boolean): State<Fix> {
    val ctx = LocalContext.current
    val onScreen = com.sanobld.nothingtools.sensors.rememberOnScreen()
    val state = remember { mutableStateOf(Fix()) }
    DisposableEffect(granted, onScreen) {
        if (!granted || !onScreen || !hasLocationPermission(ctx)) return@DisposableEffect onDispose {}
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = LocationListener { loc ->
            val old = state.value.location
            // Keep the better fix: newer, or more precise
            if (old == null || loc.time - old.time > 5000 || loc.accuracy <= old.accuracy) state.value = state.value.copy(location = loc)
        }
        val gnss = object : GnssStatus.Callback() {
            override fun onSatelliteStatusChanged(status: GnssStatus) {
                var used = 0
                for (i in 0 until status.satelliteCount) if (status.usedInFix(i)) used++
                state.value = state.value.copy(satellitesUsed = used, satellitesSeen = status.satelliteCount)
            }
        }
        val last = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
        if (last != null) state.value = state.value.copy(location = last)
        for (p in listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
            if (lm.allProviders.contains(p)) runCatching { lm.requestLocationUpdates(p, 1000L, 0f, listener, Looper.getMainLooper()) }
        }
        runCatching { lm.registerGnssStatusCallback(ContextCompat.getMainExecutor(ctx), gnss) }
        onDispose {
            lm.removeUpdates(listener)
            lm.unregisterGnssStatusCallback(gnss)
        }
    }
    return state
}

// ── Sound level ──────────────────────────────────────────────────────────────

/**
 * Approximate sound level from the microphone, in dB. Phones are not calibrated: the value is
 * dBFS + 90, a usual rough match to dB SPL. Null when not recording.
 */
@SuppressLint("MissingPermission")
@Composable
fun rememberSoundLevel(running: Boolean): State<Float?> {
    val state = remember { mutableStateOf<Float?>(null) }
    val onScreen = com.sanobld.nothingtools.sensors.rememberOnScreen()
    LaunchedEffect(running, onScreen) {
        if (!running || !onScreen) { state.value = null; return@LaunchedEffect }
        if (Demo.on) { state.value = 64f; return@LaunchedEffect }
        withContext(Dispatchers.IO) {
            val rate = 44100
            val size = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
            val rec = runCatching {
                AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, size)
            }.getOrNull() ?: return@withContext
            if (rec.state != AudioRecord.STATE_INITIALIZED) { rec.release(); return@withContext }
            // Small reads (~23 ms of sound each): the meter answers quickly
            val buf = ShortArray(1024)
            var smooth = 0f
            try {
                rec.startRecording()
                while (isActive) {
                    val n = rec.read(buf, 0, buf.size)
                    if (n > 0) {
                        var sum = 0.0
                        for (i in 0 until n) sum += buf[i].toDouble() * buf[i]
                        val rms = sqrt(sum / n).coerceAtLeast(1.0)
                        val db = (20 * log10(rms / 32768.0) + 90).toFloat().coerceIn(0f, 130f)
                        // Rises fast, falls slower, as a real sound level meter
                        smooth = if (smooth == 0f) db else if (db > smooth) smooth + (db - smooth) * 0.6f else smooth + (db - smooth) * 0.2f
                        state.value = smooth
                    }
                }
            } finally {
                runCatching { rec.stop() }
                rec.release()
            }
        }
    }
    return state
}
