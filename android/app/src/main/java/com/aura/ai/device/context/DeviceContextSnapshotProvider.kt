package com.aura.ai.device.context

import android.content.Context
import com.aura.ai.device.context.providers.BatteryContextProvider
import com.aura.ai.device.context.providers.NetworkContextProvider
import com.aura.ai.device.context.providers.PowerModeContextProvider
import com.aura.ai.device.context.providers.ScreenContextProvider
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * DeviceContextSnapshotProvider
 *
 * Provides a lightweight, timestamped snapshot of immediately-readable device state.
 * This snapshot is attached to each /ai/converse request in the metadata field,
 * enabling the LLM to reason about device state without a capability round-trip.
 *
 * IMPORTANT: Location is deliberately excluded.
 *   - Location is sensitive and permission-dependent.
 *   - Location is always fetched on-demand via DEVICE_LOCATION_READ.
 *
 * FRESHNESS: Every snapshot carries a timestamp_millis field.
 *   The backend uses DeviceContextFreshnessPolicy to classify as FRESH / STALE / EXPIRED.
 */
class DeviceContextSnapshotProvider(context: Context) {

    private val batteryProvider = BatteryContextProvider(context)
    private val networkProvider = NetworkContextProvider(context)
    private val screenProvider  = ScreenContextProvider(context)
    private val powerProvider   = PowerModeContextProvider(context)

    fun getSnapshot(): DeviceContextSnapshot {
        val nowMillis = System.currentTimeMillis()
        val timestamp = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(nowMillis))

        val battery = runCatching { batteryProvider.readBattery() }.getOrNull()
        val network = runCatching { networkProvider.readNetwork() }.getOrNull()
        val connectivity = runCatching { networkProvider.readConnectivity() }.getOrNull()
        val powerMode = runCatching { powerProvider.readPowerMode() }.getOrNull()
        val screen = runCatching { screenProvider.readScreen() }.getOrNull()

        return DeviceContextSnapshot(
            timestamp = timestamp,
            timestampMillis = nowMillis,
            battery = battery,
            network = network,
            connectivity = connectivity,
            powerMode = powerMode,
            screen = screen
        )
    }
}
