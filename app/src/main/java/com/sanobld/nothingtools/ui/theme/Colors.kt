package com.sanobld.nothingtools.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colours of Nothing OS, measured on Nothing's own apps (Nothing X, Settings, Weather, Recorder).
 * Dark: black page, #1C1C1C cards, #323232 round buttons. Light: #F2F2F2 page, white cards.
 * The red is used only for what is live (record button, north dot, low battery).
 */
@Immutable
data class NColors(
    val dark: Boolean,
    /** Page background. */
    val page: Color,
    /** Cards, list rows, widgets. */
    val card: Color,
    /** Round icon buttons, tracks, pressed rows. */
    val raised: Color,
    /** Main text and "ink" controls (white on dark, black on light). */
    val ink: Color,
    /** Text drawn on ink controls. */
    val onInk: Color,
    /** Secondary text. */
    val text2: Color,
    /** Faint text, unlit dots, ticks. */
    val text3: Color,
    /** Thin lines. */
    val line: Color,
    /** The Nothing red, used sparingly. */
    val accent: Color,
    /** Text drawn on the accent. */
    val onAccent: Color,
)

/** The Nothing red: the only colour of the app, for what is live or recording. */
val NothingRed = Color(0xFFD71921)

fun nothingColors(dark: Boolean): NColors = if (dark) {
    NColors(
        dark = true,
        page = Color(0xFF000000),
        card = Color(0xFF1C1C1C),
        raised = Color(0xFF323232),
        ink = Color(0xFFFFFFFF),
        onInk = Color(0xFF000000),
        text2 = Color(0xFFB7B7B7),
        text3 = Color(0xFF5A5A5A),
        line = Color(0xFF2A2A2A),
        accent = NothingRed,
        onAccent = Color.White,
    )
} else {
    NColors(
        dark = false,
        page = Color(0xFFF2F2F2),
        card = Color(0xFFFFFFFF),
        raised = Color(0xFFE6E6E6),
        ink = Color(0xFF000000),
        onInk = Color(0xFFFFFFFF),
        text2 = Color(0xFF585858),
        text3 = Color(0xFFB4B4B4),
        line = Color(0xFFE0E0E0),
        accent = NothingRed,
        onAccent = Color.White,
    )
}

val LocalNColors = staticCompositionLocalOf { nothingColors(true) }
