package com.sanobld.nothingtools.data

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.ThreeDRotation
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Tonality
import androidx.compose.ui.graphics.vector.ImageVector
import com.sanobld.nothingtools.R
import com.sanobld.nothingtools.nav.Route

enum class Category(@StringRes val title: Int) {
    Sensors(R.string.cat_sensors),
    Measure(R.string.cat_measure),
    Device(R.string.cat_device),
    Utilities(R.string.cat_utilities),
}

/** One tool of the box: its page, name, icon and shelf. */
enum class Tool(val route: Route, @StringRes val title: Int, val icon: ImageVector, val category: Category) {
    Compass(Route.Compass, R.string.tool_compass, Icons.Outlined.Explore, Category.Sensors),
    Level(Route.Level, R.string.tool_level, Icons.Outlined.Tonality, Category.Sensors),
    Accelerometer(Route.Accelerometer, R.string.tool_accel, Icons.Outlined.Vibration, Category.Sensors),
    Gyroscope(Route.Gyroscope, R.string.tool_gyro, Icons.Outlined.ThreeDRotation, Category.Sensors),
    Barometer(Route.Barometer, R.string.tool_baro, Icons.Outlined.Speed, Category.Sensors),
    Proximity(Route.Proximity, R.string.tool_prox, Icons.Outlined.NearMe, Category.Sensors),
    Light(Route.Light, R.string.tool_light, Icons.Outlined.LightMode, Category.Sensors),
    Sensors(Route.Sensors, R.string.tool_sensors, Icons.Outlined.Sensors, Category.Sensors),
    Ruler(Route.Ruler, R.string.tool_ruler, Icons.Outlined.Straighten, Category.Measure),
    Sound(Route.Sound, R.string.tool_sound, Icons.Outlined.GraphicEq, Category.Measure),
    Device(Route.Device, R.string.tool_device, Icons.Outlined.PhoneAndroid, Category.Device),
    Memory(Route.Memory, R.string.tool_memory, Icons.Outlined.Memory, Category.Device),
    Battery(Route.Battery, R.string.tool_battery, Icons.Outlined.BatteryStd, Category.Device),
    Location(Route.Location, R.string.tool_location, Icons.Outlined.LocationOn, Category.Utilities),
    Torch(Route.Torch, R.string.tool_torch, Icons.Outlined.FlashlightOn, Category.Utilities),
}
