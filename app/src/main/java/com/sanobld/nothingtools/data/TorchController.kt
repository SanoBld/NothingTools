package com.sanobld.nothingtools.data

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf

/** The flashlight, shared by the home widget and the torch page. */
object TorchController {
    val on = mutableStateOf(false)
    /** Brightness level (1..max) when the phone supports it (Android 13+). */
    val level = mutableIntStateOf(1)

    private fun camera(ctx: Context): Pair<CameraManager, String>? {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = runCatching {
            cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true }
        }.getOrNull() ?: return null
        return cm to id
    }

    fun available(ctx: Context) = com.sanobld.nothingtools.sensors.Demo.on || camera(ctx) != null

    /** Highest brightness level, 1 when the phone cannot dim the flash. */
    fun maxLevel(ctx: Context): Int {
        if (com.sanobld.nothingtools.sensors.Demo.on) return 5
        if (Build.VERSION.SDK_INT < 33) return 1
        val (cm, id) = camera(ctx) ?: return 1
        return runCatching { cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1 }.getOrDefault(1)
    }

    fun set(ctx: Context, value: Boolean) {
        val (cm, id) = camera(ctx) ?: return
        runCatching {
            if (value && Build.VERSION.SDK_INT >= 33 && maxLevel(ctx) > 1) cm.turnOnTorchWithStrengthLevel(id, level.intValue.coerceAtLeast(1))
            else cm.setTorchMode(id, value)
            on.value = value
        }
    }

    fun setLevel(ctx: Context, value: Int) {
        level.intValue = value
        if (on.value) set(ctx, true)
    }
}
