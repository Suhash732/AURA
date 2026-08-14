package com.aura.ai.device.context

import android.content.Context
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceErrors
import com.google.gson.Gson

/**
 * DeviceContextExecutor
 *
 * Execution boundary for DEVICE_*_READ capabilities.
 *
 * Responsibilities:
 *   1. Validate capability ID against the Context registry.
 *   2. Dispatch to the correct provider.
 *   3. Handle Android exceptions safely.
 *   4. Return a structured ClientActionResult.
 *
 * It MUST NOT:
 *   - Invoke arbitrary Android Intents.
 *   - Execute arbitrary code.
 *   - Make AI/LLM decisions.
 *   - Modify device settings.
 *   - Request permissions silently.
 */
class DeviceContextExecutor(private val context: Context) {

    private val registry = DeviceContextCapabilityRegistry(context)
    private val gson = Gson()

    suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        val capId = toolCall.name

        if (!registry.isContextCapability(capId)) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown device context capability: $capId"
            )
        }

        return try {
            when (capId) {
                DeviceContextCapabilityRegistry.DEVICE_BATTERY_READ -> {
                    val result = registry.readBattery()
                    ClientActionResult(
                        status = "success",
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                DeviceContextCapabilityRegistry.DEVICE_NETWORK_READ -> {
                    val result = registry.readNetwork()
                    ClientActionResult(
                        status = "success",
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                DeviceContextCapabilityRegistry.DEVICE_CONNECTIVITY_READ -> {
                    val result = registry.readConnectivity()
                    ClientActionResult(
                        status = "success",
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                DeviceContextCapabilityRegistry.DEVICE_POWER_MODE_READ -> {
                    val result = registry.readPowerMode()
                    ClientActionResult(
                        status = "success",
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                DeviceContextCapabilityRegistry.DEVICE_SCREEN_STATE_READ -> {
                    val result = registry.readScreen()
                    ClientActionResult(
                        status = "success",
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                DeviceContextCapabilityRegistry.DEVICE_LOCATION_READ -> {
                    val result = registry.locationProvider.readLocation()
                    ClientActionResult(
                        status = if (result.status == LocationContext.STATUS_OK) "success" else result.status.lowercase(),
                        data = gson.fromJson(gson.toJson(result), Map::class.java) as Map<String, Any>
                    )
                }
                else -> ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                    message = "Unhandled context capability: $capId"
                )
            }
        } catch (e: SecurityException) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "Permission denied when reading $capId"
            )
        } catch (e: Exception) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = e.message ?: "Unknown OS error reading $capId"
            )
        }
    }
}
