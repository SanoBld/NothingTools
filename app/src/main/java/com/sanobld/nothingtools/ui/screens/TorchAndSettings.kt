package com.sanobld.nothingtools.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sanobld.nothingtools.BuildConfigProxy
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.data.TorchController
import com.sanobld.nothingtools.ui.components.Gap
import com.sanobld.nothingtools.ui.components.NGroup
import com.sanobld.nothingtools.ui.components.NIcon
import com.sanobld.nothingtools.ui.components.NListPage
import com.sanobld.nothingtools.ui.components.NRadio
import com.sanobld.nothingtools.ui.components.NRow
import com.sanobld.nothingtools.ui.components.NSection
import com.sanobld.nothingtools.ui.components.NText
import com.sanobld.nothingtools.ui.components.NToolPage
import com.sanobld.nothingtools.ui.components.NValue
import com.sanobld.nothingtools.ui.components.PageColumn
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.rememberHaptics
import com.sanobld.nothingtools.ui.components.NSwitch
import com.sanobld.nothingtools.ui.components.NCard

// ── Torch ────────────────────────────────────────────────────────────────────

/**
 * Torch over the whole screen: one big round button (#323232, white when on), dots for the brightness
 * when the phone can dim its flash, and on Nothing phones the Glyph lights of the back as a second,
 * softer lamp (all on, or breathing).
 */
@Composable
fun TorchScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val available = remember { TorchController.available(ctx) }
    val max = remember { TorchController.maxLevel(ctx) }
    val glyph = remember { com.sanobld.nothingtools.data.GlyphController.supported }
    androidx.compose.runtime.LaunchedEffect(glyph) { if (glyph) com.sanobld.nothingtools.data.GlyphController.connect(ctx) }
    val haptics = rememberHaptics()
    val on = TorchController.on.value
    val bg by animateColorAsState(if (on) c.ink else c.raised, label = "torch")
    val scale by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0.94f, androidx.compose.animation.core.spring(dampingRatio = 0.6f, stiffness = 300f), label = "torchScale")

    NToolPage(stringResource(R.string.tool_torch), onBack) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.weight(1f))
            if (!available) {
                NText(stringResource(R.string.no_flash), NTheme.type.body, color = c.text2)
            } else {
                Box(
                    Modifier.fillMaxWidth(0.78f).aspectRatio(1f)
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .clip(CircleShape).background(bg)
                        .clickable(onClickLabel = stringResource(R.string.tool_torch)) { haptics.toggle(!on); TorchController.set(ctx, !on) },
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        NIcon(if (on) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff, size = 64.dp, tint = if (on) c.onInk else c.ink)
                        Gap(14.dp)
                        NText(stringResource(if (on) R.string.on else R.string.off).uppercase(), NTheme.type.dotSmall, color = if (on) c.onInk else c.text2)
                    }
                }
                if (max > 1) {
                    Gap(36.dp)
                    NText(stringResource(R.string.brightness), NTheme.type.caption, color = c.text2)
                    Gap(12.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (i in 1..max.coerceAtMost(10)) {
                            val level = if (max <= 10) i else (i * max / 10f).toInt().coerceAtLeast(1)
                            val lit = level <= TorchController.level.intValue
                            val dot by animateColorAsState(if (lit) c.ink else c.text3, label = "lvl")
                            Box(Modifier.size(22.dp).clip(CircleShape).background(dot).clickable { haptics.tick(); TorchController.setLevel(ctx, level) })
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (glyph) {
                val mode = com.sanobld.nothingtools.data.GlyphController.mode.value
                PageColumn {
                    NCard(Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NText("Glyph", NTheme.type.dotSmall, Modifier.weight(1f))
                                if (mode != com.sanobld.nothingtools.data.GlyphController.Mode.Off) com.sanobld.nothingtools.ui.components.AccentDot()
                            }
                            NText(stringResource(R.string.glyph_sub), NTheme.type.caption, Modifier.padding(top = 4.dp, bottom = 14.dp), color = c.text2)
                            com.sanobld.nothingtools.ui.components.NSegmented(
                                listOf(stringResource(R.string.off), stringResource(R.string.glyph_on), stringResource(R.string.glyph_breathe)),
                                mode.ordinal,
                                { com.sanobld.nothingtools.data.GlyphController.set(com.sanobld.nothingtools.data.GlyphController.Mode.entries[it]) },
                            )
                            if (!com.sanobld.nothingtools.data.GlyphController.ready.value) {
                                NText(stringResource(R.string.glyph_wait), NTheme.type.caption, Modifier.padding(top = 10.dp), color = c.text3)
                            }
                        }
                    }
                }
                Gap(12.dp)
            }
        }
    }
}

/** Settings as Nothing Settings and Weather: radio rows, vibrations, units, about. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    theme: String,
    haptics: Boolean,
    units: String,
    setTheme: (String) -> Unit,
    setHaptics: (Boolean) -> Unit,
    setUnits: (String) -> Unit,
    showUnavailable: Boolean = false,
    setShowUnavailable: (Boolean) -> Unit = {},
    redFade: Boolean = true,
    setRedFade: (Boolean) -> Unit = {},
) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val lang = remember { com.sanobld.nothingtools.data.Language.get(ctx) }
    NListPage(stringResource(R.string.settings), onBack) {
        item { PageColumn { NSection(stringResource(R.string.theme)) } }
        item {
            PageColumn {
                NGroup {
                    listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark).forEach { (k, label) ->
                        item { NRow(stringResource(label), onClick = { setTheme(k) }, trailing = { NRadio(theme == k) }) }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.language)) } }
        item {
            PageColumn {
                NGroup {
                    listOf("system" to R.string.lang_system, "en" to R.string.lang_en, "fr" to R.string.lang_fr).forEach { (k, label) ->
                        item {
                            NRow(stringResource(label), onClick = {
                                var a: android.content.Context = ctx
                                while (a is android.content.ContextWrapper && a !is android.app.Activity) a = a.baseContext
                                (a as? android.app.Activity)?.let { com.sanobld.nothingtools.data.Language.set(it, k) }
                            }, trailing = { NRadio(lang == k) })
                        }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.feedback)) } }
        item {
            PageColumn {
                NGroup {
                    item {
                        NRow(
                            stringResource(R.string.vibrations), subtitle = stringResource(R.string.vibrations_sub),
                            onClick = { setHaptics(!haptics) }, trailing = { NSwitch(haptics, setHaptics) },
                        )
                    }
                    item {
                        NRow(
                            stringResource(R.string.red_fade), subtitle = stringResource(R.string.red_fade_sub),
                            onClick = { setRedFade(!redFade) }, trailing = { NSwitch(redFade, setRedFade) },
                        )
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.units)) } }
        item {
            PageColumn {
                NGroup {
                    listOf("metric" to R.string.units_metric, "imperial" to R.string.units_imperial).forEach { (k, label) ->
                        item { NRow(stringResource(label), onClick = { setUnits(k) }, trailing = { NRadio(units == k) }) }
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.settings_tools)) } }
        item {
            PageColumn {
                NGroup {
                    item {
                        NRow(
                            stringResource(R.string.show_unavailable), subtitle = stringResource(R.string.show_unavailable_sub),
                            onClick = { setShowUnavailable(!showUnavailable) }, trailing = { NSwitch(showUnavailable, setShowUnavailable) },
                        )
                    }
                }
            }
        }
        item { PageColumn { NSection(stringResource(R.string.about)) } }
        item {
            PageColumn {
                NGroup {
                    item { NRow(stringResource(R.string.version), icon = Icons.Outlined.Info, trailing = { NValue(BuildConfigProxy.versionName(ctx)) }) }
                    item {
                        NRow(stringResource(R.string.source_code), icon = Icons.Outlined.Code, subtitle = "github.com/SanoBld/NothingTools", onClick = {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/SanoBld/NothingTools"))) }
                        })
                    }
                    item {
                        NRow(stringResource(R.string.website), icon = Icons.Outlined.Public, subtitle = "sanobld.github.io/NothingTools", onClick = {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sanobld.github.io/NothingTools/"))) }
                        })
                    }
                }
            }
        }
        item { PageColumn { NText(stringResource(R.string.disclaimer), NTheme.type.caption, Modifier.padding(4.dp, 16.dp), color = c.text2) } }
    }
}
