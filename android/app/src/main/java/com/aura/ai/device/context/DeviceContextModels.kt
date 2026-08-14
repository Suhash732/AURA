package com.aura.ai.device.context

import com.google.gson.annotations.SerializedName
import java.time.Instant

// ---------- Freshness Policy ----------
enum class SnapshotFreshness { FRESH, STALE, EXPIRED }

object DeviceContextFreshnessPolicy {
    // Configurable thresholds (seconds)
    const val FRESH_THRESHOLD_SECONDS = 30L
    const val STALE_THRESHOLD_SECONDS = 120L

    fun evaluate(timestampMillis: Long): SnapshotFreshness {
        val ageSeconds = (System.currentTimeMillis() - timestampMillis) / 1000L
        return when {
            ageSeconds <= FRESH_THRESHOLD_SECONDS -> SnapshotFreshness.FRESH
            ageSeconds <= STALE_THRESHOLD_SECONDS -> SnapshotFreshness.STALE
            else -> SnapshotFreshness.EXPIRED
        }
    }
}

// ---------- Battery ----------
data class BatteryContext(
    @SerializedName("percentage") val percentage: Int,
    @SerializedName("charging") val charging: Boolean,
    @SerializedName("charging_type") val chargingType: String = "NONE",
    @SerializedName("battery_saver_enabled") val batterySaverEnabled: Boolean = false
)

// ---------- Network ----------
data class NetworkContext(
    @SerializedName("transport") val transport: String = "UNKNOWN",
    @SerializedName("wifi_connected") val wifiConnected: Boolean = false,
    @SerializedName("cellular_connected") val cellularConnected: Boolean = false,
    @SerializedName("validated") val validated: Boolean = false,
    @SerializedName("metered") val metered: Boolean = false
)

// ---------- Connectivity ----------
enum class ConnectivityState { ONLINE, OFFLINE, LIMITED, UNKNOWN }

data class ConnectivityContext(
    @SerializedName("state") val state: String = ConnectivityState.UNKNOWN.name
)

// ---------- Power Mode ----------
data class PowerModeContext(
    @SerializedName("battery_saver_enabled") val batterySaverEnabled: Boolean = false
)

// ---------- Screen ----------
data class ScreenContext(
    @SerializedName("screen_on") val screenOn: Boolean = true,
    @SerializedName("interactive") val interactive: Boolean = true
)

// ---------- Location ----------
data class LocationContext(
    @SerializedName("status") val status: String,
    @SerializedName("capability") val capability: String = "DEVICE_LOCATION_READ",
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("accuracy_meters") val accuracyMeters: Float? = null,
    @SerializedName("is_stale") val isStale: Boolean = false
) {
    companion object {
        const val STATUS_OK = "OK"
        const val STATUS_PERMISSION_REQUIRED = "PERMISSION_REQUIRED"
        const val STATUS_PERMISSION_DENIED = "PERMISSION_DENIED"
        const val STATUS_UNAVAILABLE = "UNAVAILABLE"
        const val STATUS_STALE = "STALE"
    }
}

// ---------- Main Snapshot ----------
data class DeviceContextSnapshot(
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("timestamp_millis") val timestampMillis: Long,
    @SerializedName("battery") val battery: BatteryContext? = null,
    @SerializedName("network") val network: NetworkContext? = null,
    @SerializedName("connectivity") val connectivity: ConnectivityContext? = null,
    @SerializedName("power_mode") val powerMode: PowerModeContext? = null,
    @SerializedName("screen") val screen: ScreenContext? = null
    // Note: Location is intentionally excluded from the snapshot; it is on-demand only.
)

// ---------- Capability Args (typed, no Dict<String, Any> contracts) ----------
object DeviceBatteryReadArgs         // no arguments needed
object DeviceNetworkReadArgs         // no arguments needed
object DeviceConnectivityReadArgs    // no arguments needed
object DevicePowerModeReadArgs       // no arguments needed
object DeviceScreenStateReadArgs     // no arguments needed
object DeviceLocationReadArgs        // no arguments needed
