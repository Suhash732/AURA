package com.aura.ai.device.navigation

import android.content.Context
import android.content.Intent
import android.net.Uri

class GoogleMapsNavigationProvider(private val context: Context) : NavigationProvider {
    private val mapsPackage = "com.google.android.apps.maps"

    override fun isInstalled(): Boolean {
        val pm = context.packageManager
        return try {
            pm.getPackageInfo(mapsPackage, 0)
            true
        } catch (e: Exception) {
            false
        }
    }

    override fun navigate(destination: NavigationDestination, origin: NavigationDestination?, options: NavigationRouteOptions): Boolean {
        return launchMapsUri(buildDirectionsUri(destination, origin, options, "navigate"))
    }

    override fun showDirections(destination: NavigationDestination, origin: NavigationDestination?, options: NavigationRouteOptions): Boolean {
        return launchMapsUri(buildDirectionsUri(destination, origin, options, null))
    }

    override fun searchPlace(destination: NavigationDestination): Boolean {
        val query = getDestinationString(destination) ?: return false
        val uriStr = "geo:0,0?q=${NavigationUtils.encodeUriComponent(query)}"
        return launchMapsUri(uriStr)
    }

    override fun searchNearby(query: String, latitude: Double?, longitude: Double?): Boolean {
        // geo:0,0?q=restaurants
        // If we have lat/lon, geo:lat,lon?q=restaurants
        val coordPrefix = if (latitude != null && longitude != null) "$latitude,$longitude" else "0,0"
        val uriStr = "geo:$coordPrefix?q=${NavigationUtils.encodeUriComponent(query)}"
        return launchMapsUri(uriStr)
    }

    override fun stopNavigation(): Boolean {
        // AURA cannot safely force-stop another app's internal state.
        // It's better to tell the user we cannot do this.
        return false
    }

    private fun launchMapsUri(uriString: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
            intent.setPackage(mapsPackage)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            // Fallback without package specification just in case
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            } catch (ex: Exception) {
                false
            }
        }
    }

    private fun buildDirectionsUri(dest: NavigationDestination, origin: NavigationDestination?, options: NavigationRouteOptions, action: String?): String {
        val destStr = getDestinationString(dest) ?: ""
        val uriBuilder = StringBuilder("https://www.google.com/maps/dir/?api=1")
        
        uriBuilder.append("&destination=${NavigationUtils.encodeUriComponent(destStr)}")
        
        if (origin != null) {
            val originStr = getDestinationString(origin)
            if (originStr != null) {
                uriBuilder.append("&origin=${NavigationUtils.encodeUriComponent(originStr)}")
            }
        }
        
        if (action != null) {
            uriBuilder.append("&dir_action=$action")
        }

        if (options.travelMode != null) {
            val mode = when (options.travelMode) {
                TravelMode.DRIVING -> "driving"
                TravelMode.WALKING -> "walking"
                TravelMode.BICYCLING -> "bicycling"
                TravelMode.TRANSIT -> "transit"
            }
            uriBuilder.append("&travelmode=$mode")
        }

        return uriBuilder.toString()
    }

    private fun getDestinationString(dest: NavigationDestination): String? {
        if (dest.latitude != null && dest.longitude != null) {
            return "${dest.latitude},${dest.longitude}"
        }
        return dest.rawQuery
    }
}
