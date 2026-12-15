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

// ── Torch ────────────────────────────────────────────────────────────────────

/**
 * Torch: one big round button, as the round widgets of Nothing OS (#323232, white when on),
 * and a row of dots for the brightness when the phone can dim its flash.
 */
@Composable
fun TorchScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val c = NTheme.colors
    val available = remember { TorchController.available(ctx) }
    val max = remember { TorchController.maxLevel(ctx) }
    val haptics = rememberHaptics()
    val on = TorchController.on.value
    // On: the white "active" circle of Nothing quick settings
    val bg by animateColorAsState(if (on) c.ink else c.raised, label = "torch")

    NToolPage(stringResource(R.string.tool_torch), onBack) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (!available) {
                NText(stringResource(R.string.no_flash), NTheme.type.body, color = c.text2)
                return@Column
            }
            Box(
                Modifier.fillMaxWidth(0.66f).aspectRatio(1f).clip(CircleShape).background(bg)
                    .clickable(onClickLabel = stringResource(R.string.tool_torch)) { haptics.toggle(!on); TorchController.set(ctx, !on) },
                contentAlignment = Alignment.Center,
            ) {
                NIcon(if (on) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff, size = 56.dp, tint = if (on) c.onInk else c.ink)
            }
            Gap(24.dp)
            NText(stringResource(if (on) R.string.on else R.string.off).uppercase(), NTheme.type.dotSmall)
            if (max > 1) {
                Gap(40.dp)
                NText(stringResource(R.string.brightness), NTheme.type.caption, color = c.text2)
                Gap(12.dp)
                // One dot per brightness level; tap a dot to pick it
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in 1..max.coerceAtMost(10)) {
                        val level = if (max <= 10) i else (i * max / 10f).toInt().coerceAtLeast(1)
                        val lit = level <= TorchController.level.intValue
                        Box(Modifier.size(18.dp).clip(CircleShape).background(if (lit) c.ink else c.text3).clickable { haptics.tick(); TorchController.setLevel(ctx, level) })
                    }
                }
            }
        }
    }
}

// ── Settings ─────────────────────────────────────────────────────────────────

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
) {
    val ctx = LocalContext.current
    val c = NTheme.colors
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
