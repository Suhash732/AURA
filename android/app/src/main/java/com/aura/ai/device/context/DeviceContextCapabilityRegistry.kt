package com.aura.ai.device.context

import android.content.Context
import com.aura.ai.device.context.providers.BatteryContextProvider
import com.aura.ai.device.context.providers.LocationContextProvider
import com.aura.ai.device.context.providers.NetworkContextProvider
import com.aura.ai.device.context.providers.PowerModeContextProvider
import com.aura.ai.device.context.providers.ScreenContextProvider

/**
 * Maps DEVICE_*_READ capability IDs to their respective context providers.
 *
 * Security Rules:
 * - Unknown capability IDs are explicitly rejected (null return).
 * - Classes are never dynamically instantiated from arbitrary strings.
 * - No reflection-based dispatch.
 */
class DeviceContextCapabilityRegistry(context: Context) {

    private val batteryProvider = BatteryContextProvider(context)
    private val networkProvider = NetworkContextProvider(context)
    private val powerProvider   = PowerModeContextProvider(context)
    private val screenProvider  = ScreenContextProvider(context)

    // Location has special suspend semantics and permission handling.
    // It is accessed directly by the executor.
    val locationProvider = LocationContextProvider(context)

    companion object {
        const val DEVICE_BATTERY_READ      = "DEVICE_BATTERY_READ"
        const val DEVICE_NETWORK_READ      = "DEVICE_NETWORK_READ"
        const val DEVICE_CONNECTIVITY_READ = "DEVICE_CONNECTIVITY_READ"
        const val DEVICE_POWER_MODE_READ   = "DEVICE_POWER_MODE_READ"
        const val DEVICE_SCREEN_STATE_READ = "DEVICE_SCREEN_STATE_READ"
        const val DEVICE_LOCATION_READ     = "DEVICE_LOCATION_READ"

        val ALL_CONTEXT_CAPABILITY_IDS = setOf(
            DEVICE_BATTERY_READ,
            DEVICE_NETWORK_READ,
            DEVICE_CONNECTIVITY_READ,
            DEVICE_POWER_MODE_READ,
            DEVICE_SCREEN_STATE_READ,
            DEVICE_LOCATION_READ
        )
    }

    fun isContextCapability(capabilityId: String): Boolean =
        capabilityId in ALL_CONTEXT_CAPABILITY_IDS

    fun readBattery(): BatteryContext = batteryProvider.readBattery()
    fun readNetwork(): NetworkContext = networkProvider.readNetwork()
    fun readConnectivity(): ConnectivityContext = networkProvider.readConnectivity()
    fun readPowerMode(): PowerModeContext = powerProvider.readPowerMode()
    fun readScreen(): ScreenContext = screenProvider.readScreen()
}
