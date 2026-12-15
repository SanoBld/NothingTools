package com.sanobld.nothingtools.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The "reached" animation: a ring that leaves the centre and fades out, as a Glyph flash.
 * [trigger] starts it; [value] goes 0 → 1 (or stays at 1 when idle).
 */
class Pulse(private val scope: CoroutineScope) {
    private val anim = Animatable(1f)
    val value: Float get() = anim.value
    fun trigger() {
        scope.launch {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
        }
    }
}

@Composable
fun rememberPulse(): Pulse {
    val scope = rememberCoroutineScope()
    return remember { Pulse(scope) }
}

/** Draws the pulse ring between radii [from] and [to]. */
fun DrawScope.pulseRing(p: Float, color: Color, from: Float, to: Float, width: Float) {
    if (p >= 1f) return
    val r = from + (to - from) * p
    drawCircle(color.copy(alpha = (1f - p) * 0.9f), r, style = Stroke(width * (1f - p * 0.6f)))
}
