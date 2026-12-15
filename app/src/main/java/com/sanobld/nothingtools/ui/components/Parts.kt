package com.sanobld.nothingtools.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.ui.theme.NTheme

/** A permission: whether it is granted, and a way to ask for it. */
class PermissionState(val granted: Boolean, val request: () -> Unit)

@Composable
fun rememberPermission(vararg permissions: String): PermissionState {
    val ctx = LocalContext.current
    fun check() = permissions.any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }
    var granted by remember { mutableStateOf(check()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        granted = res.values.any { it } || check()
    }
    return PermissionState(granted) { launcher.launch(arrayOf(*permissions)) }
}

/** Card asking for a permission, with the reason and one button. */
@Composable
fun PermissionCard(reason: String, onAllow: () -> Unit, modifier: Modifier = Modifier) {
    NCard(modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            NText(reason, NTheme.type.body, color = NTheme.colors.text2)
            NButton(stringResource(R.string.allow), onAllow)
        }
    }
}

/** Two small stat cards side by side ("Max 51", "Min 33" in Nothing X). */
@Composable
fun StatPair(a: Pair<String, String>, b: Pair<String, String>, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(a, b).forEach { (label, value) ->
            NCard(Modifier.weight(1f)) {
                Column {
                    NText(label, NTheme.type.caption, color = NTheme.colors.text2)
                    NText(value, NTheme.type.dotSmall, Modifier.padding(top = 6.dp), maxLines = 1)
                }
            }
        }
    }
}

/** A big value with its unit, centred (the "5°C" of Nothing Weather). */
@Composable
fun BigValue(value: String, unit: String?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Top) {
        NText(value, NTheme.type.dotHuge, maxLines = 1)
        if (unit != null) NText(unit, NTheme.type.title, Modifier.padding(start = 8.dp, top = 14.dp), color = NTheme.colors.text2)
    }
}

/** The small accent dot that marks what is live or picked (as the red dot of Nothing widgets). */
@Composable
fun AccentDot(size: androidx.compose.ui.unit.Dp = 8.dp) {
    androidx.compose.foundation.layout.Box(
        Modifier
            .padding(4.dp)
            .then(Modifier.size(size))
            .then(Modifier.clipCircleBackground(NTheme.colors.accent)),
    )
}

private fun Modifier.clipCircleBackground(color: androidx.compose.ui.graphics.Color) =
    this.then(Modifier.background(color, androidx.compose.foundation.shape.CircleShape))
