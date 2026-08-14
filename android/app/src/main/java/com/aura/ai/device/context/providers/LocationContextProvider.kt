package com.aura.ai.device.context.providers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.aura.ai.device.context.LocationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * LocationContextProvider
 *
 * Uses the standard Android LocationManager (no Google Play Services dependency).
 *
 * PRIVACY RULES (Milestone 19 spec §17):
 * - Never logs exact coordinates to standard Android logging.
 * - Never persists location to Room or shared preferences.
 * - Never requests permission silently; returns PERMISSION_REQUIRED if permission absent.
 * - Never returns fake coordinates.
 * - One-shot, on-demand retrieval only. No continuous tracking.
 */
class LocationContextProvider(private val context: Context) {

    suspend fun readLocation(): LocationContext {
        // 1. Permission check — never silently request
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) {
            return LocationContext(
                status = LocationContext.STATUS_PERMISSION_REQUIRED,
                capability = "DEVICE_LOCATION_READ"
            )
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationContext(status = LocationContext.STATUS_UNAVAILABLE)

        // 2. Try last known location (GPS preferred, then NETWORK)
        val providers = if (fineGranted) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        } else {
            listOf(LocationManager.NETWORK_PROVIDER)
        }

        val lastLocation = getLastKnownLocation(locationManager, providers)
        if (lastLocation != null) {
            val ageMs = System.currentTimeMillis() - lastLocation.time
            val isStale = ageMs > 5 * 60 * 1000 // 5 minutes
            return LocationContext(
                status = if (isStale) LocationContext.STATUS_STALE else LocationContext.STATUS_OK,
                latitude = lastLocation.latitude,
                longitude = lastLocation.longitude,
                accuracyMeters = lastLocation.accuracy,
                isStale = isStale
            )
        }

        // 3. Request a single fresh location with 8-second timeout
        val freshLocation = requestSingleUpdate(locationManager, providers.first())
        return if (freshLocation != null) {
            LocationContext(
                status = LocationContext.STATUS_OK,
                latitude = freshLocation.latitude,
                longitude = freshLocation.longitude,
                accuracyMeters = freshLocation.accuracy,
                isStale = false
            )
        } else {
            LocationContext(status = LocationContext.STATUS_UNAVAILABLE)
        }
    }

    private fun getLastKnownLocation(
        locationManager: LocationManager,
        providers: List<String>
    ): Location? {
        return try {
            providers.mapNotNull { provider ->
                try {
                    if (locationManager.isProviderEnabled(provider))
                        locationManager.getLastKnownLocation(provider)
                    else null
                } catch (e: SecurityException) { null }
            }.maxByOrNull { it.time }
        } catch (e: Exception) { null }
    }

    @Suppress("MissingPermission")
    private suspend fun requestSingleUpdate(
        locationManager: LocationManager,
        provider: String
    ): Location? {
        if (!locationManager.isProviderEnabled(provider)) return null

        return withTimeoutOrNull(8000L) {
            suspendCancellableCoroutine { cont ->
                val listener = object : android.location.LocationListener {
                    override fun onLocationChanged(location: Location) {
                        locationManager.removeUpdates(this)
                        cont.resume(location)
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                }
                try {
                    locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    cont.invokeOnCancellation { locationManager.removeUpdates(listener) }
                } catch (e: SecurityException) {
                    cont.resume(null)
                }
            }
        }
    }
}
