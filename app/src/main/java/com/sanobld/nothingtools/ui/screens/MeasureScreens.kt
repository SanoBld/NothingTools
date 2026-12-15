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
import androidx.compose.foundation.layout.height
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
    com.sanobld.nothingtools.sensors.Immersive()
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

/** What a level sounds like, for the line under the number. */
fun soundLabel(db: Float) = when {
    db < 35 -> R.string.snd_quiet
    db < 55 -> R.string.snd_room
    db < 70 -> R.string.snd_talk
    db < 85 -> R.string.snd_street
    else -> R.string.snd_loud
}

/**
 * Sound meter in the style of the Nothing Recorder, over the whole screen: the level in the dot
 * matrix (5 times a second), a ring of ticks that light up with a red peak mark, the start button in
 * the middle, and the last 12 seconds as columns of dots.
 */
@Composable
fun SoundScreen(onBack: () -> Unit) {
    com.sanobld.nothingtools.sensors.Immersive()
    val c = NTheme.colors
    val haptics = rememberHaptics()
    val perm = rememberPermission(Manifest.permission.RECORD_AUDIO)
    var running by remember { mutableStateOf(com.sanobld.nothingtools.sensors.Demo.on) }
    val level by rememberSoundLevel(running && perm.granted)
    var max by remember { mutableFloatStateOf(0f) }
    var sum by remember { mutableFloatStateOf(0f) }
    var n by remember { mutableIntStateOf(0) }
    // Peak that stays 2 seconds, then falls
    var peak by remember { mutableFloatStateOf(0f) }
    // Stats once per new reading (never while drawing)
    androidx.compose.runtime.LaunchedEffect(level) {
        level?.let { if (it > max) max = it; sum += it; n++; if (it > peak) peak = it }
    }
    val shown by com.sanobld.nothingtools.sensors.rememberPaced(level, 200)
    val ring by androidx.compose.animation.core.animateFloatAsState(
        (level ?: 0f) / 120f, androidx.compose.animation.core.spring(dampingRatio = 1f, stiffness = 400f), label = "ring",
    )
    val history = rememberHistory(level ?: 0f, 60, 200)
    androidx.compose.runtime.LaunchedEffect(running) {
        while (running) { kotlinx.coroutines.delay(2000); peak = level ?: 0f }
    }
    val button by androidx.compose.animation.animateColorAsState(if (running) c.ink else c.accent, label = "rec")

    NToolPage(stringResource(R.string.tool_sound), onBack) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Gap(8.dp)
            BigValue(shown?.roundToInt()?.toString() ?: "--", "dB")
            NText(
                if (shown != null) stringResource(soundLabel(shown!!)) else stringResource(R.string.sound_approx),
                NTheme.type.body, color = c.text2,
            )
            Spacer(Modifier.weight(0.4f))
            if (!perm.granted) {
                PageColumn { PermissionCard(stringResource(R.string.perm_mic), perm.request) }
            } else {
                Box(Modifier.fillMaxWidth().padding(horizontal = 6.dp).aspectRatio(1f), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = min(size.width, size.height) / 2f
                        val count = 72
                        val lit = ring * count
                        for (i in 0 until count) {
                            val a = Math.toRadians((i * 360f / count - 90f).toDouble())
                            val on = i < lit
                            val len = if (on) r * 0.12f else r * 0.06f
                            val col = when {
                                !on -> c.text3
                                i * 120f / count > 85f -> c.accent
                                else -> c.ink
                            }
                            val s0 = Offset(center.x + (r - len) * cos(a).toFloat(), center.y + (r - len) * sin(a).toFloat())
                            val e = Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
                            drawLine(col, s0, e, (if (on) 3f else 1.5f).dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                        // Peak mark
                        if (peak > 0f) {
                            val a = Math.toRadians((peak / 120f * 360f - 90f).toDouble())
                            drawCircle(c.accent, 4.dp.toPx(), Offset(center.x + r * 0.8f * cos(a).toFloat(), center.y + r * 0.8f * sin(a).toFloat()))
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth(0.36f).aspectRatio(1f).clip(CircleShape).background(button)
                            .clickable { running = !running; haptics.toggle(running); if (running) { max = 0f; sum = 0f; n = 0; peak = 0f } },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (running) Box(Modifier.size(24.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(5.dp)).background(c.onInk))
                        else Box(Modifier.size(24.dp).clip(CircleShape).background(c.onAccent))
                    }
                }
                Gap(12.dp)
                PageColumn {
                    // The last 12 s, as columns of dots (the Recorder waveform)
                    Canvas(Modifier.fillMaxWidth().height(56.dp)) {
                        val cols = history.values.size
                        val step = size.width / cols
                        val rows = 7
                        val dy = size.height / rows
                        history.values.forEachIndexed { i, v ->
                            val h = if (v.isNaN()) 0 else ((v - 30f) / 70f * rows).roundToInt().coerceIn(0, rows)
                            for (j in 0 until rows) {
                                val lit = j < h
                                drawCircle(if (lit) (if (v > 85f) c.accent else c.ink) else c.text3.copy(alpha = 0.5f), step * 0.28f,
                                    Offset(step * (i + 0.5f), size.height - dy * (j + 0.5f)))
                            }
                        }
                    }
                    Gap(12.dp)
                    StatPair(
                        stringResource(R.string.max) to (if (max > 0) "${max.roundToInt()} dB" else "--"),
                        stringResource(R.string.average) to (if (n > 0) "${(sum / n).roundToInt()} dB" else "--"),
                    )
                }
            }
            Spacer(Modifier.weight(0.6f))
            NText(stringResource(R.string.sound_approx), NTheme.type.caption, Modifier.padding(bottom = 12.dp), color = c.text3)
        }
    }
}
