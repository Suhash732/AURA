package com.aura.ai.device.navigation

import android.content.Context
import android.content.SharedPreferences

class NavigationHistoryStorage(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("navigation_history", Context.MODE_PRIVATE)

    fun saveLastDestination(query: String) {
        prefs.edit().putString("last_destination_query", query).apply()
    }

    fun getLastDestinationQuery(): String? {
        return prefs.getString("last_destination_query", null)
    }

    fun saveHomeCoordinates(lat: Double, lon: Double, displayName: String = "Home") {
        prefs.edit()
            .putFloat("home_lat", lat.toFloat())
            .putFloat("home_lon", lon.toFloat())
            .putString("home_name", displayName)
            .apply()
    }

    fun getHome(): NavigationDestination? {
        val lat = prefs.getFloat("home_lat", Float.NaN)
        val lon = prefs.getFloat("home_lon", Float.NaN)
        val name = prefs.getString("home_name", "Home")
        if (!lat.isNaN() && !lon.isNaN()) {
            return NavigationDestination(latitude = lat.toDouble(), longitude = lon.toDouble(), displayName = name)
        }
        return null
    }

    fun saveWorkCoordinates(lat: Double, lon: Double, displayName: String = "Work") {
        prefs.edit()
            .putFloat("work_lat", lat.toFloat())
            .putFloat("work_lon", lon.toFloat())
            .putString("work_name", displayName)
            .apply()
    }

    fun getWork(): NavigationDestination? {
        val lat = prefs.getFloat("work_lat", Float.NaN)
        val lon = prefs.getFloat("work_lon", Float.NaN)
        val name = prefs.getString("work_name", "Work")
        if (!lat.isNaN() && !lon.isNaN()) {
            return NavigationDestination(latitude = lat.toDouble(), longitude = lon.toDouble(), displayName = name)
        }
        return null
    }
}
