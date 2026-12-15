package com.sanobld.nothingtools

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sanobld.nothingtools.data.Settings
import com.sanobld.nothingtools.data.TorchController
import com.sanobld.nothingtools.nav.Nav
import com.sanobld.nothingtools.nav.Route
import com.sanobld.nothingtools.ui.screens.AccelerometerScreen
import com.sanobld.nothingtools.ui.screens.BarometerScreen
import com.sanobld.nothingtools.ui.screens.BatteryScreen
import com.sanobld.nothingtools.ui.screens.GyroscopeScreen
import com.sanobld.nothingtools.ui.screens.ProximityScreen
import com.sanobld.nothingtools.ui.screens.CompassScreen
import com.sanobld.nothingtools.ui.screens.DeviceScreen
import com.sanobld.nothingtools.ui.screens.HomeScreen
import com.sanobld.nothingtools.ui.screens.LevelScreen
import com.sanobld.nothingtools.ui.screens.LightScreen
import com.sanobld.nothingtools.ui.screens.LocationScreen
import com.sanobld.nothingtools.ui.screens.MemoryScreen
import com.sanobld.nothingtools.ui.screens.RulerScreen
import com.sanobld.nothingtools.ui.screens.SensorsScreen
import com.sanobld.nothingtools.ui.screens.SensorDetailScreen
import com.sanobld.nothingtools.ui.screens.SettingsScreen
import com.sanobld.nothingtools.ui.screens.SoundScreen
import com.sanobld.nothingtools.ui.screens.TorchScreen
import com.sanobld.nothingtools.ui.theme.NTheme
import com.sanobld.nothingtools.ui.theme.NothingTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.sanobld.nothingtools.data.Language.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = Settings(applicationContext)
        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle("system")
            val haptics by settings.haptics.collectAsStateWithLifecycle(true)
            val units by settings.units.collectAsStateWithLifecycle("metric")
            val redFade by settings.redFade.collectAsStateWithLifecycle(true)
            val showAll by settings.showUnavailable.collectAsStateWithLifecycle(false)
            val scope = rememberCoroutineScope()
            NothingTheme(theme, haptics) {
                SystemBars()
                androidx.compose.runtime.CompositionLocalProvider(com.sanobld.nothingtools.ui.theme.LocalRedFade provides redFade) {
                App(
                    theme, haptics, units, showAll, redFade,
                    setTheme = { scope.launch { settings.setTheme(it) } },
                    setHaptics = { scope.launch { settings.setHaptics(it) } },
                    setUnits = { scope.launch { settings.setUnits(it) } },
                    setShowAll = { scope.launch { settings.setShowUnavailable(it) } },
                    setRedFade = { scope.launch { settings.setRedFade(it) } },
                )
                }
            }
        }
    }

    override fun onDestroy() {
        // Never leave the flash on when the app is closed
        if (isFinishing && TorchController.on.value) TorchController.set(this, false)
        if (isFinishing) com.sanobld.nothingtools.data.GlyphController.disconnect()
        super.onDestroy()
    }

    /** Transparent bars with icons that match the page. */
    @Composable
    private fun SystemBars() {
        val dark = NTheme.colors.dark
        val page = NTheme.colors.page.toArgb()
        DisposableEffect(dark) {
            val style = if (dark) SystemBarStyle.dark(page) else SystemBarStyle.light(page, page)
            enableEdgeToEdge(style, style)
            onDispose {}
        }
    }
}

@Composable
private fun App(
    theme: String,
    haptics: Boolean,
    units: String,
    showAll: Boolean,
    redFade: Boolean,
    setTheme: (String) -> Unit,
    setHaptics: (Boolean) -> Unit,
    setUnits: (String) -> Unit,
    setShowAll: (Boolean) -> Unit,
    setRedFade: (Boolean) -> Unit,
) {
    val nav = remember { Nav() }
    BackHandler(nav.canGoBack) { nav.back() }
    val back = { nav.back() }
    // Calm Nothing transition: a short fade with a small shift, no bounce
    AnimatedContent(
        targetState = nav.stack.toList(),
        transitionSpec = {
            val forward = targetState.size >= initialState.size
            val dir = if (forward) 1 else -1
            (fadeIn(tween(220, 60)) + slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { dir * it / 14 }) togetherWith
                (fadeOut(tween(120)) + slideOutHorizontally(tween(300, easing = FastOutSlowInEasing)) { -dir * it / 14 })
        },
        contentKey = { it.last() to it.size },
        label = "nav",
    ) { stack ->
        when (stack.last()) {
            Route.Home -> HomeScreen(showAll, nav::open)
            Route.Settings -> SettingsScreen(back, theme, haptics, units, setTheme, setHaptics, setUnits, showAll, setShowAll, redFade, setRedFade)
            Route.Compass -> CompassScreen(back)
            Route.Level -> LevelScreen(back)
            Route.Accelerometer -> AccelerometerScreen(back, units == "metric")
            Route.Gyroscope -> GyroscopeScreen(back)
            Route.Barometer -> BarometerScreen(back)
            Route.Proximity -> ProximityScreen(back)
            Route.Light -> LightScreen(back)
            Route.Sensors -> SensorsScreen(back) { nav.sensorIndex.intValue = it; nav.open(Route.SensorDetail) }
            Route.SensorDetail -> SensorDetailScreen(nav.sensorIndex.intValue, back)
            Route.Ruler -> RulerScreen(back)
            Route.Sound -> SoundScreen(back)
            Route.Device -> DeviceScreen(back, { nav.infoSection.value = it; nav.open(Route.Info) }, nav::open)
            Route.Info -> com.sanobld.nothingtools.ui.screens.InfoScreen(nav.infoSection.value, back)
            Route.Memory -> MemoryScreen(back)
            Route.Battery -> BatteryScreen(back)
            Route.Torch -> TorchScreen(back)
            Route.Location -> LocationScreen(back, units == "metric")
        }
    }
}
