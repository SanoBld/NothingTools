package com.sanobld.nothingtools.nav

import androidx.compose.runtime.mutableStateListOf

/** Every screen of the app. */
enum class Route { Home, Settings, Compass, Level, Accelerometer, Gyroscope, Barometer, Proximity, Light, Sensors, SensorDetail, Info, Ruler, Sound, Device, Memory, Battery, Torch, Location }

/** A simple back stack: the last route is on screen. */
class Nav {
    val stack = mutableStateListOf(Route.Home)
    /** Index of the sensor shown by [Route.SensorDetail] in the phone's sensor list. */
    val sensorIndex = androidx.compose.runtime.mutableIntStateOf(0)
    /** Page shown by [Route.Info]. */
    val infoSection = androidx.compose.runtime.mutableStateOf(com.sanobld.nothingtools.ui.screens.InfoSection.System)
    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun open(route: Route) { stack.add(route) }
    fun back() { if (canGoBack) stack.removeAt(stack.lastIndex) }
}
