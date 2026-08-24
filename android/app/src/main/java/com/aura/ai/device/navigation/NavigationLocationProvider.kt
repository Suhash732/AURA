package com.aura.ai.device.navigation
import android.content.Context
class NavigationLocationProvider(private val context: Context) {
    suspend fun getCurrentLocation(): Pair<Double, Double>? { return Pair(0.0, 0.0) }
}
