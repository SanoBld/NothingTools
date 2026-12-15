package com.sanobld.nothingtools.sensors

import android.app.Activity
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import kotlinx.coroutines.delay

/**
 * True while the app is on screen. Sensors, GPS, the microphone and polling stop as soon as it is
 * false, so nothing runs in the background (battery).
 */
@Composable
fun rememberOnScreen(): Boolean {
    val state by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    return state.isAtLeast(Lifecycle.State.STARTED)
}

/**
 * Tracks whether a widget is visible in the window: put [modifier] on it and read [visible].
 * Widgets scrolled out of sight stop their sensor.
 */
class Visibility {
    var visible by mutableStateOf(false)
        private set
    val modifier: Modifier = Modifier.onGloballyPositioned { c ->
        val b = c.boundsInWindow()
        visible = b.height > 1f && b.width > 1f
    }
}

@Composable
fun rememberVisibility(): Visibility = remember { Visibility() }

/**
 * [value] read at most every [periodMs] milliseconds. Numbers that change on every sensor event
 * become readable this way, while the drawings keep moving at full rate.
 */
@Composable
fun <T> rememberPaced(value: T, periodMs: Long): State<T> {
    val latest by rememberUpdatedState(value)
    val paced = remember { mutableStateOf(value) }
    LaunchedEffect(periodMs) {
        while (true) {
            paced.value = latest
            delay(periodMs)
        }
    }
    return paced
}

/** Hides the status bar while the screen is shown (swipe from the top shows it again). */
@Composable
fun Immersive() {
    if (Demo.on) return
    val view = LocalView.current
    val ctx = LocalContext.current
    DisposableEffect(Unit) {
        var c = ctx
        while (c is ContextWrapper && c !is Activity) c = c.baseContext
        val window = (c as? Activity)?.window ?: return@DisposableEffect onDispose {}
        val ctrl = WindowCompat.getInsetsController(window, view)
        ctrl.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        ctrl.hide(WindowInsetsCompat.Type.statusBars())
        onDispose { ctrl.show(WindowInsetsCompat.Type.statusBars()) }
    }
}
