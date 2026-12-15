package com.sanobld.nothingtools.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import androidx.compose.runtime.mutableStateOf
import java.lang.reflect.Proxy

/**
 * The Glyph lights on the back of Nothing phones, through Nothing's Glyph SDK
 * (github.com/Nothing-Developer-Programme/Glyph-Developer-Kit).
 *
 * The SDK may not let anyone redistribute it, so it is not in the repository: the build downloads it
 * into app/libs. It is called by reflection, so the app builds and runs the same without it (then
 * [supported] stays false and the Glyph controls are hidden).
 *
 * - Phones with Glyph strips (1, 2, 2a, 3a, 4a...): every zone on, or a slow breathing.
 * - Phone (3) and others with a Glyph Matrix: the whole matrix lit in white.
 */
object GlyphController {
    enum class Mode { Off, On, Breathe }

    val mode = mutableStateOf(Mode.Off)
    /** True once the Glyph service answered and this phone is supported. */
    val ready = mutableStateOf(false)

    private var manager: Any? = null
    private var matrix = false
    private var device: String? = null
    private var appContext: Context? = null

    private fun cls(name: String): Class<*>? = runCatching { Class.forName("com.nothing.ketchum.$name") }.getOrNull()
    private fun common(method: String) = runCatching { cls("Common")!!.getMethod(method).invoke(null) as Boolean }.getOrDefault(false)
    private fun glyphField(name: String) = runCatching { cls("Glyph")!!.getField(name).get(null) as String }.getOrNull()

    /** The SDK is in the app, the phone is a Nothing on Android 13 or later. */
    val supported: Boolean by lazy {
        Build.VERSION.SDK_INT >= 33 && cls("GlyphManager") != null &&
            (Build.MANUFACTURER.equals("Nothing", true) || Build.BRAND.equals("Nothing", true)) && findDevice() != null
    }

    private fun findDevice(): String? {
        // Matrix phones first
        if (common("is23112")) { matrix = true; return glyphField("DEVICE_23112") }
        if (common("is25111p")) { matrix = true; return glyphField("DEVICE_25111p") }
        val strips = listOf("20111", "22111", "23111", "23113", "24111", "25111", "25131")
        for (code in strips) if (common("is$code")) { matrix = false; return glyphField("DEVICE_$code") }
        return null
    }

    /** Binds the Glyph service; call when the torch page opens. */
    fun connect(ctx: Context) {
        if (!supported || manager != null) return
        appContext = ctx.applicationContext
        runCatching {
            device = findDevice()
            val mgrName = if (matrix) "GlyphMatrixManager" else "GlyphManager"
            val mgrCls = cls(mgrName)!!
            val m = mgrCls.getMethod("getInstance", Context::class.java).invoke(null, ctx.applicationContext)
            val cbCls = cls("$mgrName\$Callback")!!
            val cb = Proxy.newProxyInstance(cbCls.classLoader, arrayOf(cbCls)) { _, method, _ ->
                when (method.name) {
                    "onServiceConnected" -> {
                        runCatching { mgrCls.getMethod("register", String::class.java).invoke(m, device) }
                        ready.value = true
                    }
                    "onServiceDisconnected" -> ready.value = false
                }
                null
            }
            mgrCls.getMethod("init", cbCls).invoke(m, cb)
            manager = m
        }
    }

    /** Unbinds the service and turns the lights off; call when the torch page closes. */
    fun disconnect() {
        val m = manager ?: return
        set(Mode.Off)
        runCatching { m.javaClass.getMethod("unInit").invoke(m) }
        manager = null
        ready.value = false
    }

    fun set(new: Mode) {
        val m = manager
        mode.value = new
        if (m == null) return
        runCatching {
            if (matrix) setMatrix(m, new) else setStrips(m, new)
        }
    }

    private fun setStrips(m: Any, new: Mode) {
        val c = m.javaClass
        if (new == Mode.Off) { c.getMethod("turnOff").invoke(m); return }
        var b = c.getMethod("getGlyphFrameBuilder").invoke(m)
        val bc = b.javaClass
        // Every zone of the phone: channels A to E (missing ones are skipped)
        for (ch in listOf("A", "B", "C", "D", "E")) runCatching { b = bc.getMethod("buildChannel$ch").invoke(b) }
        if (new == Mode.Breathe) {
            b = bc.getMethod("buildPeriod", Int::class.javaPrimitiveType).invoke(b, 2400)
            b = bc.getMethod("buildCycles", Int::class.javaPrimitiveType).invoke(b, 999)
            b = bc.getMethod("buildInterval", Int::class.javaPrimitiveType).invoke(b, 200)
        }
        val frame = bc.getMethod("build").invoke(b)
        c.getMethod(if (new == Mode.Breathe) "animate" else "toggle", frame.javaClass).invoke(m, frame)
    }

    private fun setMatrix(m: Any, new: Mode) {
        val c = m.javaClass
        if (new == Mode.Off) {
            runCatching { c.getMethod("closeAppMatrix").invoke(m) }.onFailure { c.getMethod("turnOff").invoke(m) }
            return
        }
        // A white square the size of the matrix, at full brightness (the matrix has no breathing mode)
        val size = runCatching { cls("Common")!!.getMethod("getDeviceMatrixLength").invoke(null) as Int }.getOrDefault(25).coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
        val ob = cls("GlyphMatrixObject\$Builder")!!.getConstructor().newInstance()
        val obc = ob.javaClass
        obc.getMethod("setImageSource", Bitmap::class.java).invoke(ob, bmp)
        obc.getMethod("setBrightness", Int::class.javaPrimitiveType).invoke(ob, 255)
        val obj = obc.getMethod("build").invoke(ob)
        val fb = cls("GlyphMatrixFrame\$Builder")!!.getConstructor().newInstance()
        fb.javaClass.getMethod("addTop", obj.javaClass).invoke(fb, obj)
        val frame = fb.javaClass.getMethod("build", Context::class.java).invoke(fb, appContext)
        val data = frame.javaClass.getMethod("render").invoke(frame) as IntArray
        runCatching { c.getMethod("setAppMatrixFrame", IntArray::class.java).invoke(m, data) }
            .onFailure { c.getMethod("setMatrixFrame", IntArray::class.java).invoke(m, data) }
    }

}
