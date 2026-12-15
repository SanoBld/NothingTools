package com.sanobld.nothingtools

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.sanobld.nothingtools.ui.screens.BatteryScreen
import com.sanobld.nothingtools.ui.screens.CompassScreen
import com.sanobld.nothingtools.ui.screens.DeviceScreen
import com.sanobld.nothingtools.ui.screens.HomeScreen
import com.sanobld.nothingtools.ui.screens.MemoryScreen
import com.sanobld.nothingtools.ui.screens.SettingsScreen
import com.sanobld.nothingtools.ui.screens.LightScreen
import com.sanobld.nothingtools.sensors.Demo
import com.sanobld.nothingtools.ui.screens.LevelScreen
import com.sanobld.nothingtools.ui.screens.TorchScreen
import com.sanobld.nothingtools.ui.screens.RulerScreen
import com.sanobld.nothingtools.ui.theme.NothingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the main screens to PNG files (build/outputs/roborazzi) to check the Nothing look. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    @get:Rule
    val rule = createComposeRule()

    private fun shot(name: String, dark: Boolean = true, content: @Composable () -> Unit) {
        Demo.on = true
        org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication())
            .grantPermissions(android.Manifest.permission.RECORD_AUDIO)
        rule.setContent { NothingTheme(if (dark) "dark" else "light") { content() } }
        rule.onRoot().captureRoboImage("build/outputs/roborazzi/$name.png")
    }

    @Test fun homeDark() = shot("home_dark") { HomeScreen {} }
    @Test fun homeLight() = shot("home_light", dark = false) { HomeScreen {} }
    @Test fun settingsDark() = shot("settings_dark") { SettingsScreen({}, "dark", true, "metric", {}, {}, {}) }
    @Test fun settingsLight() = shot("settings_light", dark = false) { SettingsScreen({}, "light", true, "metric", {}, {}, {}) }
    @Test fun level() = shot("level_dark") { LevelScreen {} }
    @Test fun levelLight() = shot("level_light", dark = false) { LevelScreen {} }
    @Test fun compassLight() = shot("compass_light", dark = false) { CompassScreen {} }
    @Test fun torch() = shot("torch_dark") { TorchScreen {} }
    @Test fun ruler() = shot("ruler_light", dark = false) { RulerScreen {} }
    @Test fun device() = shot("device_dark") { DeviceScreen({}, {}, {}) }
    @Test fun battery() = shot("battery_dark") { BatteryScreen {} }
    @Test fun memory() = shot("memory_light", dark = false) { MemoryScreen {} }
    @Test fun compass() = shot("compass_dark") { CompassScreen {} }
    @Test fun sound() = shot("sound_dark") { com.sanobld.nothingtools.ui.screens.SoundScreen {} }
    @Test fun cpu() = shot("cpu_dark") { com.sanobld.nothingtools.ui.screens.InfoScreen(com.sanobld.nothingtools.ui.screens.InfoSection.Cpu) {} }
    @Test fun thermal() = shot("thermal_light", dark = false) { com.sanobld.nothingtools.ui.screens.InfoScreen(com.sanobld.nothingtools.ui.screens.InfoSection.Thermal) {} }
    @Test fun network() = shot("network_dark") { com.sanobld.nothingtools.ui.screens.InfoScreen(com.sanobld.nothingtools.ui.screens.InfoSection.Network) {} }
    @Test fun light() = shot("light_dark") { LightScreen {} }
}
