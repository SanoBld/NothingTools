package com.sanobld.nothingtools.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Colours of Nothing OS, measured on Nothing's own apps (Nothing X, Settings, Weather, Recorder).
 * Dark: black page, #1C1C1C cards, #323232 round buttons. Light: #F2F2F2 page, white cards.
 * The accent is used only for what is "on" or live (record button, needle, active state).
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
    /** The accent picked in the settings. */
    val accent: Color,
    /** Text drawn on the accent. */
    val onAccent: Color,
)

/** The accents. Red is the classic Nothing red; the others are taken from Nothing OS 5.0 and Playground. */
enum class Accent(val key: String, val color: Color, val onColor: Color) {
    Red("red", Color(0xFFD71921), Color.White),          // classic Nothing red
    Yellow("yellow", Color(0xFFFFC700), Color.Black),     // Playground / Glyph timer yellow
    Blue("blue", Color(0xFF3D7BE0), Color.White),         // Nothing OS 5.0 "Away" widget blue
    Green("green", Color(0xFF5B9E62), Color.White),       // Nothing OS 5.0 home screen green
    ;

    companion object {
        fun of(key: String?) = entries.firstOrNull { it.key == key } ?: Red
    }
}

fun nothingColors(dark: Boolean, accent: Accent): NColors = if (dark) {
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
        accent = accent.color,
        onAccent = accent.onColor,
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
        accent = accent.color,
        onAccent = accent.onColor,
    )
}

val LocalNColors = staticCompositionLocalOf { nothingColors(true, Accent.Red) }
