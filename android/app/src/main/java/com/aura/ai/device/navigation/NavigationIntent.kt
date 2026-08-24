package com.aura.ai.device.navigation

data class NavigationIntent(
    val intentType: NavigationIntentType,
    val destination: NavigationDestination? = null,
    val origin: NavigationDestination? = null,
    val routeOptions: NavigationRouteOptions = NavigationRouteOptions(),
    val nearbyQuery: String? = null
)