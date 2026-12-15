package com.sanobld.nothingtools.ui.theme

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView

/** Vibrations on or off (a setting). */
val LocalHapticsOn = staticCompositionLocalOf { true }

/**
 * Short vibrations, as Nothing OS uses them: a light tap for buttons, a tick for dials and rulers,
 * a firm confirm when something lands (level flat, north reached).
 */
class Haptics(private val view: android.view.View, private val on: Boolean) {
    fun tap() = play(HapticFeedbackConstants.VIRTUAL_KEY)
    fun tick() = play(HapticFeedbackConstants.CLOCK_TICK)
    fun confirm() = play(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    fun toggle(on: Boolean) = play(
        if (Build.VERSION.SDK_INT >= 34) (if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF)
        else HapticFeedbackConstants.VIRTUAL_KEY,
    )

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
