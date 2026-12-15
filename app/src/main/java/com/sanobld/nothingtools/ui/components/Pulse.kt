package com.sanobld.nothingtools.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The "reached" signal, as a Glyph light: two sharp blinks, on and off with no easing and nothing
 * that spreads or fades. [trigger] starts it; [on] is true while a blink is lit.
 */
class Blink(private val scope: CoroutineScope) {
    var on by mutableStateOf(false)
        private set
    private var job: kotlinx.coroutines.Job? = null

    fun trigger() {
        job?.cancel()
        job = scope.launch {
            repeat(2) { on = true; delay(110); on = false; delay(110) }
        }
    }
}

@Composable
fun rememberBlink(): Blink {
    val scope = rememberCoroutineScope()
    return remember { Blink(scope) }
}
