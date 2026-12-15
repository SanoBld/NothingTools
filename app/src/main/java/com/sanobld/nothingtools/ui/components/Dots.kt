package com.sanobld.nothingtools.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.ui.theme.NTheme
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * A gauge made of dots, as the Glyph progress and the Nothing battery widget: [count] dots,
 * the first ones lit in [color], the rest faint.
 */
@Composable
fun DotBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    count: Int = 24,
    color: Color = NTheme.colors.ink,
    off: Color = NTheme.colors.text3,
    height: Dp = 10.dp,
    animate: Boolean = false,
) {
    // Animated: the value glides, and the dot at the edge fades in, so the gauge moves without steps
    val f = if (animate) animateFloatAsState(fraction.coerceIn(0f, 1f), spring(dampingRatio = 1f, stiffness = 120f), label = "dots").value
    else fraction.coerceIn(0f, 1f)
    Canvas(modifier.fillMaxWidth().height(height)) {
        val step = size.width / count
        val r = min(step * 0.36f, size.height / 2f)
        val exact = f * count
        val lit = exact.toInt()
        for (i in 0 until count) {
            val c = when {
                i < lit -> color
                i == lit && animate -> lerp(off, color, exact - lit)
                else -> off
            }
            drawCircle(c, r, Offset(step * (i + 0.5f), size.height / 2f))
        }
    }
}

/** Draws a fine dot grid (the background of Nothing visuals and of the level bubble). */
fun DrawScope.dotGrid(color: Color, step: Float, radius: Float) {
    var y = step / 2f
    while (y < size.height) {
        var x = step / 2f
        while (x < size.width) {
            drawCircle(color, radius, Offset(x, y))
            x += step
        }
        y += step
    }
}

/**
 * The tick ring of the Glyph timer and the Recorder: [count] short ticks around a circle,
 * every [major]-th one longer. The ring turns by [rotation] degrees.
 */
fun DrawScope.tickRing(
    color: Color,
    majorColor: Color,
    count: Int = 60,
    major: Int = 5,
    rotation: Float = 0f,
    inset: Float = 0f,
    accent: Color? = null,
    accentWithin: Float = 0f,
) {
    val c = center
    val r = min(size.width, size.height) / 2f - inset
    for (i in 0 until count) {
        val a = Math.toRadians((i * 360f / count + rotation - 90f).toDouble())
        val isMajor = i % major == 0
        val len = if (isMajor) r * 0.09f else r * 0.05f
        // Ticks within [accentWithin] degrees of the top of the dial (before the rotation) take the accent colour
        val world = i * 360f / count
        val lit = accent != null && minOf(world, 360f - world) <= accentWithin
        val start = Offset(c.x + (r - len) * cos(a).toFloat(), c.y + (r - len) * sin(a).toFloat())
        val end = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
        drawLine(if (lit && accent != null) accent else if (isMajor) majorColor else color, start, end, strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

/**
 * A grid of [n] x [n] dots where the dots near the tilt (x, y in m/s²) swell and light up, as a
 * Glyph Matrix: the lit spot slides over the grid when the phone leans.
 */
fun DrawScope.tiltDots(on: Color, off: Color, x: Float, y: Float, n: Int = 7) {
    val step = min(size.width, size.height) / n
    val small = step * 0.1f
    val big = step * 0.34f
    val bx = ((-x / 6f).coerceIn(-1f, 1f) * 0.5f + 0.5f) * (n - 1)
    val by = ((y / 6f).coerceIn(-1f, 1f) * 0.5f + 0.5f) * (n - 1)
    for (i in 0 until n) for (j in 0 until n) {
        val d = kotlin.math.hypot(i - bx, j - by)
        val k = (1f - d / 1.6f).coerceIn(0f, 1f)
        drawCircle(lerp(off, on, k), small + (big - small) * k, Offset(step * (i + 0.5f), step * (j + 0.5f)))
    }
}
