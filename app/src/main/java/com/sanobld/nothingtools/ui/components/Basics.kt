package com.sanobld.nothingtools.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.foundation.Image
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.ui.theme.NShape
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics

/** Colour of text and icons inside the current surface. */
val LocalContent = staticCompositionLocalOf { Color.Unspecified }

/** Text with the Nothing styles; the colour defaults to the content colour of the surface. */
@Composable
fun NText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) {
    val c = when {
        color != Color.Unspecified -> color
        LocalContent.current != Color.Unspecified -> LocalContent.current
        else -> NTheme.colors.ink
    }
    BasicText(text, modifier, style.copy(color = c), maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

/** An icon in the content colour (line icons, as Nothing OS). */
@Composable
fun NIcon(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color = Color.Unspecified) {
    val c = when {
        tint != Color.Unspecified -> tint
        LocalContent.current != Color.Unspecified -> LocalContent.current
        else -> NTheme.colors.ink
    }
    Image(rememberVectorPainter(icon), contentDescription = null, modifier = modifier.size(size), colorFilter = ColorFilter.tint(c))
}

/** A card: flat colour, 16 dp corners, no shadow, no border. */
@Composable
fun NCard(
    modifier: Modifier = Modifier,
    color: Color = NTheme.colors.card,
    corner: Dp = NShape.card,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    val haptics = rememberHaptics()
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(color)
            .then(if (onClick != null) Modifier.clickable { haptics.tap(); onClick() } else Modifier)
            .padding(padding),
    ) {
        CompositionLocalProvider(LocalContent provides NTheme.colors.ink) { content() }
    }
}

/** Section name above a group of rows ("Unités", "Détails de l'appareil"). */
@Composable
fun NSection(text: String, modifier: Modifier = Modifier) {
    NText(text, NTheme.type.section, modifier.padding(start = 4.dp, top = 20.dp, bottom = 10.dp))
}

/** Rows of a group: 16 dp outside, 4 dp between rows, 2 dp gaps (Nothing Settings). */
@Composable
fun NGroup(modifier: Modifier = Modifier, content: NGroupScope.() -> Unit) {
    val rows = remember(content) { NGroupScope().apply(content).rows }
    Column(modifier.fillMaxWidth()) {
        rows.forEachIndexed { i, row ->
            val top = if (i == 0) NShape.card else NShape.inner
            val bottom = if (i == rows.lastIndex) NShape.card else NShape.inner
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(top, top, bottom, bottom))
                    .background(NTheme.colors.card),
            ) {
                CompositionLocalProvider(LocalContent provides NTheme.colors.ink) { row() }
            }
            if (i < rows.lastIndex) Spacer(Modifier.height(NShape.gap))
        }
    }
}

class NGroupScope {
    val rows = mutableListOf<@Composable () -> Unit>()
    fun item(content: @Composable () -> Unit) { rows += content }
}

/** A row: optional icon, title, second line, and something at the end (value, switch, chevron). */
@Composable
fun NRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val haptics = rememberHaptics()
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable { haptics.tap(); onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            NIcon(icon, size = 20.dp)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            NText(title, NTheme.type.title)
            if (subtitle != null) NText(subtitle, NTheme.type.caption, color = NTheme.colors.text2)
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Value at the end of a row, in the secondary colour. */
@Composable
fun NValue(text: String) {
    NText(text, NTheme.type.body, color = NTheme.colors.text2, maxLines = 1)
}

/** A round icon button (#323232 on dark, as the filter button of Nothing X). */
@Composable
fun NIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    color: Color = NTheme.colors.raised,
    tint: Color = NTheme.colors.ink,
    contentDescription: String? = null,
) {
    val haptics = rememberHaptics()
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .clickable(onClickLabel = contentDescription) { haptics.tap(); onClick() },
        contentAlignment = Alignment.Center,
    ) {
        NIcon(icon, size = size * 0.46f, tint = tint)
    }
}

/** Pill buttons: ink (main action), raised (second action) or accent. */
enum class NButtonStyle { Ink, Raised, Accent }

@Composable
fun NButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: NButtonStyle = NButtonStyle.Ink,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
) {
    val haptics = rememberHaptics()
    val c = NTheme.colors
    val (bg, fg) = when (style) {
        NButtonStyle.Ink -> c.ink to c.onInk
        NButtonStyle.Raised -> c.raised to c.ink
        NButtonStyle.Accent -> c.accent to c.onAccent
    }
    Row(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = com.sanobld.nothingtools.ui.theme.DimIndication) { haptics.tap(); onClick() }
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        if (icon != null) {
            NIcon(icon, size = 20.dp, tint = fg)
            Spacer(Modifier.width(8.dp))
        }
        NText(text, NTheme.type.button, color = fg, maxLines = 1)
    }
}

/** A thin vertical gap. */
@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

/** Content of a full-width scrolling page, with the side margins of Nothing OS. */
@Composable
fun PageColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(horizontal = 16.dp), content = content)
}
