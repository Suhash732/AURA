package com.aura.ai.device

import android.content.Context
import com.aura.ai.device.context.DeviceContextCapabilityRegistry
import com.aura.ai.device.context.DeviceContextExecutor

/**
 * DeviceCapabilityExecutor
 *
 * Top-level execution boundary for ALL client-side capabilities.
 * Routes to:
 *   - DeviceContextExecutor  → for DEVICE_BATTERY_READ / NETWORK / CONNECTIVITY / POWER_MODE / SCREEN / LOCATION
 *   - DeviceCapabilityRegistry handlers → for Calendar / Contacts / Phone
 */
class DeviceCapabilityExecutor(private val context: Context) {
    private val registry = DeviceCapabilityRegistry(context)
    private val permissionManager = DevicePermissionManager(context)
    private val contextExecutor = DeviceContextExecutor(context)

    suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        val capabilityId = toolCall.name

        // --- Route device context capabilities to the dedicated executor ---
        if (DeviceContextCapabilityRegistry.ALL_CONTEXT_CAPABILITY_IDS.contains(capabilityId)) {
            return contextExecutor.execute(toolCall)
        }

        // --- Existing device capabilities (Calendar, Contacts, Phone) ---

        // 1. Resolve Handler
        val handler = registry.getHandler(capabilityId)
            ?: return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown capability: $capabilityId"
            )

        // 2. Check Permissions
        val requiredPermission = permissionManager.getRequiredPermission(capabilityId)
        if (requiredPermission != null) {
            val state = permissionManager.checkPermission(requiredPermission)
            if (state != DevicePermissionManager.PermissionState.GRANTED) {
                return ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.PERMISSION_DENIED,
                    message = "Missing permission: $requiredPermission"
                )
            }
        }

        // 3. Check Confirmation (destructive operations)
        if (capabilityId == "DEVICE_CALENDAR_DELETE" && toolCall.status != "confirmed") {
            if (toolCall.requiresConfirmation) {
                return ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.USER_CONFIRMATION_REQUIRED,
                    message = "User confirmation is required for $capabilityId"
                )
            }
        }

        // 4. Execute
        return try {
            handler.execute(toolCall)
        } catch (e: Exception) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = e.message ?: "Unknown OS error"
            )
        }
    }
}