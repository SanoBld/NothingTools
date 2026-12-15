package com.sanobld.nothingtools.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics

private val calm = tween<Float>(250, easing = androidx.compose.animation.core.FastOutSlowInEasing)

/**
 * The Nothing OS switch: on = ink track (white on dark, black on light) with a contrasting thumb,
 * off = raised grey track with a grey thumb. No icon in the thumb.
 */
@Composable
fun NSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    val h = rememberHaptics()
    val track by animateColorAsState(if (checked) c.ink else c.raised, tween(200), label = "track")
    val thumb by animateColorAsState(if (checked) c.onInk else c.text2, tween(200), label = "thumb")
    val x by animateDpAsState(if (checked) 22.dp else 4.dp, tween(200), label = "x")
    Box(
        modifier
            .size(48.dp, 28.dp)
            .clip(CircleShape)
            .background(track)
            .clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
                role = Role.Switch,
            ) { h.toggle(!checked); onChange(!checked) },
    ) {
        Box(Modifier.offset(x = x, y = 4.dp).size(20.dp).clip(CircleShape).background(thumb))
    }
}

/** Radio of Nothing Settings: a ring, with an ink dot when picked. */
@Composable
fun NRadio(selected: Boolean, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    val dot by animateFloatAsState(if (selected) 1f else 0f, calm, label = "radio")
    Box(
        modifier.size(20.dp).border(1.5.dp, if (selected) c.ink else c.text2, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(10.dp * dot).clip(CircleShape).background(c.ink))
    }
}

/**
 * Tabs of Nothing X ("SEM. / L / A", "Seconds / Minutes"): a pill track (#1C1C1C on dark, white on
 * light) and an ink pill under the picked option that slides.
 */
@Composable
fun NSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    val h = rememberHaptics()
    val pos by animateFloatAsState(selected.toFloat(), calm, label = "seg")
    BoxWithConstraints(
        modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(c.card).padding(4.dp),
    ) {
        val w = maxWidth / options.size
        Box(Modifier.offset(x = w * pos).width(w).fillMaxHeight().clip(CircleShape).background(c.ink))
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { i, label ->
                val on = i == selected
                val ink by animateColorAsState(if (on) c.onInk else c.text2, tween(200), label = "segInk")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .semantics { this.selected = on; role = Role.Tab }
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (i != selected) h.tick(); onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    NText(label, NTheme.type.body, color = ink, maxLines = 1)
                }
            }
        }
    }
}

/**
 * Mode tabs of the Nothing Recorder ("AU POINT VOCAL · NORMAL · ENVIRONNEMENT"): plain capital words,
 * the picked one in ink, the others faded.
 */
@Composable
fun NModeTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    val h = rememberHaptics()
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val ink by animateColorAsState(if (on) c.ink else c.text3, tween(200), label = "mode")
            NText(
                label.uppercase(), NTheme.type.tab, color = ink,
                modifier = Modifier
                    .clip(CircleShape)
                    .semantics { this.selected = on; role = Role.Tab }
                    .clickable { if (i != selected) h.tick(); onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    }
}

/** Search field of Nothing Settings and Weather: a pill with a search icon. */
@Composable
fun NSearchField(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    val c = NTheme.colors
    Row(
        modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(c.card).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NIcon(Icons.Outlined.Search, size = 20.dp, tint = c.text2)
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) NText(hint, NTheme.type.title, color = c.text2)
            BasicTextField(
                value = value,
                onValueChange = onChange,
                singleLine = true,
                textStyle = NTheme.type.title.copy(color = c.ink),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
