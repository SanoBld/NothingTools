package com.sanobld.nothingtools.ui.screens

import android.Manifest
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.rememberSoundLevel
import com.sanobld.nothingtools.ui.components.BigValue
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NModeTabs
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NToolPage
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.components.PermissionCard
import com.sanobld.nothingtools.ui.components.StatPair
import com.sanobld.nothingtools.ui.components.rememberPermission
import com.sanobld.nothingtools.ui.components.tickRing
import com.sanobld.nothingtools.ui.theme.NDot
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// ── Ruler ────────────────────────────────────────────────────────────────────

/**
 * A ruler along the left edge of the screen, in real size (from the screen density). Drag to place
 * the accent line; the length from the top edge shows in the dot matrix.
 */
@Composable
fun RulerScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val dm = ctx.resources.displayMetrics
    var inches by rememberSaveable { mutableIntStateOf(0) }
    var mark by remember { mutableFloatStateOf(0f) }
    val measurer = rememberTextMeasurer()
    // Pixels per millimetre along the height of the screen
    val pxPerMm = dm.ydpi / 25.4f
    // A tick each centimetre (or half inch) passed while dragging
    val step = if (inches == 1) dm.ydpi / 2f else pxPerMm * 10f
    val notch = (mark / step).toInt()
    var lastNotch by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(notch) { if (notch != lastNotch) haptics.tick(); lastNotch = notch }

    NToolPage(stringResource(R.string.tool_ruler), onBack) {
        Box(Modifier.fillMaxSize()) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { mark = it.y } }
                    .pointerInput(Unit) { detectDragGestures { ch, _ -> mark = ch.position.y } },
            ) {
                val unit = if (inches == 1) dm.ydpi / 16f else pxPerMm // 1/16 inch or 1 mm
                val count = (size.height / unit).toInt()
                for (i in 0..count) {
                    val y = i * unit
                    val major = if (inches == 1) i % 16 == 0 else i % 10 == 0
                    val half = if (inches == 1) i % 8 == 0 else i % 5 == 0
                    val len = when { major -> 36.dp.toPx(); half -> 24.dp.toPx(); else -> 14.dp.toPx() }
                    drawLine(if (major) c.ink else c.text2, Offset(0f, y), Offset(len, y), if (major) 2.dp.toPx() else 1.dp.toPx())
                    if (major && i > 0) {
                        val n = if (inches == 1) i / 16 else i / 10
                        val layout = measurer.measure("$n", TextStyle(fontFamily = NDot, fontSize = 16.sp, color = c.text2))
                        drawText(layout, topLeft = Offset(44.dp.toPx(), y - layout.size.height / 2f))
                    }
                }
                if (mark > 0f) drawLine(c.accent, Offset(0f, mark), Offset(size.width, mark), 2.dp.toPx())
            }
            Column(Modifier.align(Alignment.CenterEnd).padding(end = 24.dp), horizontalAlignment = Alignment.End) {
                val v = if (inches == 1) mark / dm.ydpi else mark / pxPerMm / 10f
                NText(if (mark > 0f) "%.1f".format(v) else "0", NTheme.type.dotLarge)
                NText(if (inches == 1) "in" else "cm", NTheme.type.dotSmall, color = c.text2)
            }
            Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) {
                NModeTabs(listOf("cm", stringResource(R.string.inches)), inches, { inches = it })
            }
        }
    }
}

// ── Sound meter ──────────────────────────────────────────────────────────────

/**
 * Sound meter in the style of the Nothing Recorder: the level in the dot matrix, a tick ring whose
 * ticks light up with the level, and the big accent button in the middle to start and stop.
 */
@Composable
fun SoundScreen(onBack: () -> Unit) {
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val perm = rememberPermission(Manifest.permission.RECORD_AUDIO)
    var running by remember { mutableStateOf(false) }
    val level by rememberSoundLevel(running && perm.granted)
    var max by remember { mutableFloatStateOf(0f) }
    var sum by remember { mutableFloatStateOf(0f) }
    var n by remember { mutableIntStateOf(0) }
    level?.let { if (it > max) max = it; sum += it; n++ }

    NToolPage(stringResource(R.string.tool_sound), onBack) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(24.dp)
            BigValue(level?.roundToInt()?.toString() ?: "--", "dB")
            NText(stringResource(R.string.sound_approx), NTheme.type.caption, color = c.text2)
            Spacer(Modifier.weight(1f))
            if (!perm.granted) {
                PageColumn { PermissionCard(stringResource(R.string.perm_mic), perm.request) }
            } else {
                Box(Modifier.fillMaxWidth(0.78f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        tickRing(c.text3, c.text2, count = 60, major = 15)
                        // Ticks lit in the accent up to the level (0..120 dB)
                        val lit = (((level ?: 0f) / 120f) * 60).toInt().coerceIn(0, 60)
                        val r = min(size.width, size.height) / 2f
                        for (i in 0 until lit) {
                            val a = Math.toRadians((i * 6f - 90f).toDouble())
                            val s = Offset(center.x + r * 0.9f * cos(a).toFloat(), center.y + r * 0.9f * sin(a).toFloat())
                            val e = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                            drawLine(c.accent, s, e, 2.dp.toPx())
                        }
                    }
                    // Record button: accent disc, a square when running
                    Box(
                        Modifier.fillMaxWidth(0.34f).aspectRatio(1f).clip(CircleShape).background(c.accent)
                            .clickable { running = !running; haptics.toggle(running); if (running) { max = 0f; sum = 0f; n = 0 } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (running) Box(Modifier.size(22.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).background(c.onAccent))
                    }
                }
                Gap(32.dp)
                PageColumn {
                    StatPair(
                        stringResource(R.string.max) to (if (max > 0) "${max.roundToInt()} dB" else "—"),
                        stringResource(R.string.average) to (if (n > 0) "${(sum / n).roundToInt()} dB" else "—"),
                    )
                }
            }
            Gap(24.dp)
        }
    }
}
