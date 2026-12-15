package com.sanobld.nothingtools.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.sanobld.nothingtools.ui.theme.LocalRedFade
import com.sanobld.nothingtools.ui.theme.NTheme

/** Colours of a tool page that turns red when its goal is reached (north, level). */
class ReachColors(val bg: Color, val fg: Color, val dim: Color, val faint: Color)

/**
 * When [hit], the page goes red and what is drawn on it goes white. The change is a soft fade, so
 * the red does not hit the eyes at once, unless the setting is off (then it is instant).
 */
@Composable
fun rememberReachColors(hit: Boolean): ReachColors {
    val c = NTheme.colors
    val spec: AnimationSpec<Color> = if (LocalRedFade.current) tween(450) else snap()
    val bg by animateColorAsState(if (hit) c.accent else c.page, spec, label = "reachBg")
    val fg by animateColorAsState(if (hit) c.onAccent else c.ink, spec, label = "reachFg")
    val dim by animateColorAsState(if (hit) c.onAccent.copy(alpha = 0.75f) else c.text2, spec, label = "reachDim")
    val faint by animateColorAsState(if (hit) c.onAccent.copy(alpha = 0.4f) else c.text3, spec, label = "reachFaint")
    return ReachColors(bg, fg, dim, faint)
}
