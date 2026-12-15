package com.sanobld.nothingtools.nav

import androidx.compose.runtime.mutableStateListOf

/** Every screen of the app. */
enum class Route { Home, Settings, Compass, Level, Light, Sensors, Ruler, Sound, Device, Memory, Battery, Torch, Location }

/** A simple back stack: the last route is on screen. */
class Nav {
    val stack = mutableStateListOf(Route.Home)
    val current: Route get() = stack.last()
    val canGoBack: Boolean get() = stack.size > 1

    fun open(route: Route) { stack.add(route) }
    fun back() { if (canGoBack) stack.removeAt(stack.lastIndex) }
}
