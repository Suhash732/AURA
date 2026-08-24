package com.aura.ai.device.navigation

interface NavigationProvider {
    fun isInstalled(): Boolean
    fun navigate(destination: NavigationDestination, origin: NavigationDestination?, options: NavigationRouteOptions): Boolean
    fun showDirections(destination: NavigationDestination, origin: NavigationDestination?, options: NavigationRouteOptions): Boolean
    fun searchPlace(destination: NavigationDestination): Boolean
    fun searchNearby(query: String, latitude: Double?, longitude: Double?): Boolean
    fun stopNavigation(): Boolean
}