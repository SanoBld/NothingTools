package com.sanobld.nothingtools.ui.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp

/** Shapes of Nothing OS, measured on Nothing X and Settings. */
object NShape {
    /** Outer corners of a card or a group of rows. */
    val card = 16.dp
    /** Corners between two rows of a group. */
    val inner = 4.dp
    /** Gap between two rows of a group. */
    val gap = 2.dp
    /** Widgets of the home screen. */
    val widget = 22.dp
}

object NTheme {
    val colors: NColors
        @Composable @ReadOnlyComposable get() = LocalNColors.current
    val type: NTypography
        @Composable @ReadOnlyComposable get() = LocalNType.current
}

/** [mode] is "system", "light" or "dark"; [haptics] turns the vibrations on or off. */
@Composable
fun NothingTheme(mode: String, haptics: Boolean = true, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val colors = remember(dark) { nothingColors(dark) }
    val selection = remember(colors) { TextSelectionColors(colors.accent, colors.accent.copy(alpha = 0.3f)) }
    CompositionLocalProvider(
        LocalNColors provides colors,
        LocalNType provides NTypography(),
        // Press feedback: a quiet dim, no Material ripple wave
        LocalIndication provides DimIndication,
        LocalTextSelectionColors provides selection,
        LocalHapticsOn provides haptics,
        content = content,
    )
}
