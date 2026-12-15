package com.sanobld.nothingtools.ui.theme

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/** Vibrations on or off (a setting). */
val LocalHapticsOn = staticCompositionLocalOf { true }

/** Whether the screen turns red with a soft fade (a setting) or at once. */
val LocalRedFade = staticCompositionLocalOf { true }

/**
 * Vibrations in four strengths, the way Nothing OS uses its haptic motor:
 * - [tick]: the lightest, for dials and rulers passing a mark
 * - [tap]: a button, or a secondary mark (east, south, west)
 * - [confirm]: something reached (level flat, end of a measure)
 * - [landmark]: the strongest, a double knock for the main mark (north)
 */
class Haptics(private val view: android.view.View, private val on: Boolean) {
    private val vibrator: Vibrator? by lazy {
        val ctx = view.context
        if (Build.VERSION.SDK_INT >= 31) (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        else @Suppress("DEPRECATION") (ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
    }

    fun tap() = play(HapticFeedbackConstants.VIRTUAL_KEY)
    fun tick() = play(HapticFeedbackConstants.CLOCK_TICK)
    fun confirm() = play(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    fun toggle(on: Boolean) = play(
        if (Build.VERSION.SDK_INT >= 34) (if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF)
        else HapticFeedbackConstants.VIRTUAL_KEY,
    )

    /** A strong double knock: full click, then a softer one 70 ms later. */
    fun landmark() {
        if (!on) return
        val v = vibrator
        runCatching {
            when {
                v == null || !v.hasVibrator() -> view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                Build.VERSION.SDK_INT >= 31 && v.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK) ->
                    v.vibrate(
                        VibrationEffect.startComposition()
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f)
                            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 70)
                            .compose(),
                    )
                Build.VERSION.SDK_INT >= 29 -> v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK))
                else -> v.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 25, 60, 15), intArrayOf(0, 255, 0, 140), -1))
            }
        }
    }

    private fun play(type: Int) {
        if (on) view.performHapticFeedback(type)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    val on = LocalHapticsOn.current
    return remember(view, on) { Haptics(view, on) }
}
