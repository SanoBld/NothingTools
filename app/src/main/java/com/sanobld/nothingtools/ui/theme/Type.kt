package com.sanobld.nothingtools.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sanobld.nothingtools.R

/** NType 82: page titles ("Paramètres", "Rapports d'exercices"). Always regular, never bold. */
val NType = FontFamily(Font(R.font.ntype82_regular, FontWeight.Normal), Font(R.font.ntype82_headline, FontWeight.Bold))

/** Ndot 55: the dot matrix, for big numbers and short capital titles ("LIEUX", "5°C"). */
val NDot = FontFamily(Font(R.font.ndot55_regular, FontWeight.Normal))

/** Text uses the phone's own font, as Nothing's apps do (Roboto, or the font picked in Nothing OS). */
val NSans = FontFamily.Default

@Immutable
data class NTypography(
    /** Big page title in NType 82. */
    val pageTitle: TextStyle = TextStyle(fontFamily = NType, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.01).em),
    /** Title of a small top bar. */
    val barTitle: TextStyle = TextStyle(fontFamily = NType, fontSize = 22.sp, lineHeight = 28.sp),
    /** Capital title in the dot matrix ("TOOLS", "LIEUX"). */
    val dotTitle: TextStyle = TextStyle(fontFamily = NDot, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = 0.02.em),
    /** Huge live value ("245°", "5°C"). */
    val dotHuge: TextStyle = TextStyle(fontFamily = NDot, fontSize = 88.sp, lineHeight = 92.sp),
    /** Big value in a card or widget. */
    val dotLarge: TextStyle = TextStyle(fontFamily = NDot, fontSize = 40.sp, lineHeight = 44.sp),
    /** Small value in the dot matrix. */
    val dotSmall: TextStyle = TextStyle(fontFamily = NDot, fontSize = 20.sp, lineHeight = 24.sp),
    /** Section name above a group ("Unités", "Assistance"). */
    val section: TextStyle = TextStyle(fontFamily = NSans, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    /** Row and card titles. */
    val title: TextStyle = TextStyle(fontFamily = NSans, fontSize = 16.sp, lineHeight = 21.sp),
    /** Body text. */
    val body: TextStyle = TextStyle(fontFamily = NSans, fontSize = 14.sp, lineHeight = 20.sp),
    /** Second line of a row. */
    val caption: TextStyle = TextStyle(fontFamily = NSans, fontSize = 12.sp, lineHeight = 16.sp),
    /** Mode tabs of the Recorder ("NORMAL", "ENVIRONNEMENT"). */
    val tab: TextStyle = TextStyle(fontFamily = NSans, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.04.em, fontWeight = FontWeight.Medium),
    /** Button labels. */
    val button: TextStyle = TextStyle(fontFamily = NSans, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
)

val LocalNType = staticCompositionLocalOf { NTypography() }
