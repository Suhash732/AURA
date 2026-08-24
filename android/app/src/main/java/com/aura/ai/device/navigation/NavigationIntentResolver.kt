package com.aura.ai.device.navigation

import android.content.Context

class NavigationIntentResolver(private val historyStorage: NavigationHistoryStorage) {

    fun resolveDestination(rawDestination: String?): NavigationDestination? {
        if (rawDestination == null) return null

        val destLower = rawDestination.lowercase()
        
        // 1. Resolve context destinations
        if (destLower == "home" || destLower == "my home" || destLower == "to my home") {
            return historyStorage.getHome() ?: NavigationDestination(rawQuery = "Home")
        }
        if (destLower == "work" || destLower == "my office" || destLower == "my work") {
            return historyStorage.getWork() ?: NavigationDestination(rawQuery = "Work")
        }
        if (destLower == "there" || destLower == "that place") {
            val last = historyStorage.getLastDestinationQuery()
            if (last != null) {
                return NavigationDestination(rawQuery = last)
            } else {
                return null // Need to handle this as an error in Handler
            }
        }

        // 2. Resolve coordinates
        val coords = NavigationUtils.parseCoordinates(rawDestination)
        if (coords != null) {
            return NavigationDestination(latitude = coords.first, longitude = coords.second)
        }

        // 3. Keep as raw text
        return NavigationDestination(rawQuery = rawDestination)
    }
}
