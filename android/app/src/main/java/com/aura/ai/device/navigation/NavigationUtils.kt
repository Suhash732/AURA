package com.aura.ai.device.navigation

import java.net.URLEncoder

object NavigationUtils {

    fun encodeUriComponent(component: String): String {
        return try {
            URLEncoder.encode(component, "UTF-8")
        } catch (e: Exception) {
            component
        }
    }

    fun parseCoordinates(text: String): Pair<Double, Double>? {
        // e.g. "12.9716, 77.5946" or "12.9716,77.5946"
        val regex = Regex("""^\s*(-?\d+\.\d+)\s*,\s*(-?\d+\.\d+)\s*$""")
        val match = regex.find(text)
        if (match != null) {
            val lat = match.groupValues[1].toDoubleOrNull()
            val lon = match.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null) {
                if (lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }
        }
        return null
    }
}
