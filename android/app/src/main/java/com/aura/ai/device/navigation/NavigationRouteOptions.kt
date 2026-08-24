package com.aura.ai.device.navigation

data class NavigationRouteOptions(
    val avoidTolls: Boolean = false,
    val avoidHighways: Boolean = false,
    val avoidFerries: Boolean = false,
    val travelMode: TravelMode? = null
)

enum class TravelMode {
    DRIVING,
    WALKING,
    BICYCLING,
    TRANSIT
}