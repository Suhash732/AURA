import os

def create_file(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(content.strip())
    print(f"Created {path}")

# 1. DeviceCapability.kt
create_file("android/app/src/main/java/com/aura/ai/device/DeviceCapability.kt", """
package com.aura.ai.device

interface DeviceCapabilityHandler {
    suspend fun execute(request: ClientToolCall): ClientActionResult
}
""")

# 2. DeviceCapabilityModels.kt
create_file("android/app/src/main/java/com/aura/ai/device/DeviceCapabilityModels.kt", """
package com.aura.ai.device

import com.google.gson.annotations.SerializedName

data class ClientToolCall(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String, // e.g. DEVICE_CALENDAR_SEARCH
    @SerializedName("arguments") val arguments: Map<String, Any>,
    @SerializedName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerializedName("status") val status: String? = null
)

data class ClientActionResult(
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: Map<String, Any>? = null,
    @SerializedName("error_code") val errorCode: String? = null,
    @SerializedName("message") val message: String? = null
)

object DeviceErrors {
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val CAPABILITY_NOT_FOUND = "CAPABILITY_NOT_FOUND"
    const val INVALID_ARGUMENTS = "INVALID_ARGUMENTS"
    const val USER_CONFIRMATION_REQUIRED = "USER_CONFIRMATION_REQUIRED"
    const val DEVICE_UNAVAILABLE = "DEVICE_UNAVAILABLE"
    const val OS_ERROR = "OS_ERROR"
    const val TIMEOUT = "TIMEOUT"
    const val CANCELLED = "CANCELLED"
}
""")

# 3. DeviceCapabilityRegistry.kt
create_file("android/app/src/main/java/com/aura/ai/device/DeviceCapabilityRegistry.kt", """
package com.aura.ai.device

import android.content.Context
import com.aura.ai.device.calendar.CalendarCapabilityHandler
import com.aura.ai.device.contacts.ContactCapabilityHandler
import com.aura.ai.device.phone.PhoneCapabilityHandler

class DeviceCapabilityRegistry(private val context: Context) {

    private val handlers: Map<String, DeviceCapabilityHandler> by lazy {
        val calendarHandler = CalendarCapabilityHandler(context)
        val contactHandler = ContactCapabilityHandler(context)
        val phoneHandler = PhoneCapabilityHandler(context)

        mapOf(
            "DEVICE_CALENDAR_READ" to calendarHandler,
            "DEVICE_CALENDAR_SEARCH" to calendarHandler,
            "DEVICE_CALENDAR_CREATE" to calendarHandler,
            "DEVICE_CALENDAR_UPDATE" to calendarHandler,
            "DEVICE_CALENDAR_DELETE" to calendarHandler,
            
            "DEVICE_CONTACT_READ" to contactHandler,
            "DEVICE_CONTACT_SEARCH" to contactHandler,
            
            "DEVICE_PHONE_DIAL" to phoneHandler
        )
    }

    fun getHandler(capabilityId: String): DeviceCapabilityHandler? {
        return handlers[capabilityId]
    }
}
""")

# 4. DevicePermissionManager.kt
create_file("android/app/src/main/java/com/aura/ai/device/DevicePermissionManager.kt", """
package com.aura.ai.device

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

class DevicePermissionManager(private val context: Context) {
    
    enum class PermissionState {
        GRANTED, DENIED, UNAVAILABLE
    }

    fun checkPermission(permission: String): PermissionState {
        return if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            PermissionState.GRANTED
        } else {
            PermissionState.DENIED
        }
    }

    fun getRequiredPermission(capabilityId: String): String? {
        return when (capabilityId) {
            "DEVICE_CALENDAR_READ", "DEVICE_CALENDAR_SEARCH" -> Manifest.permission.READ_CALENDAR
            "DEVICE_CALENDAR_CREATE", "DEVICE_CALENDAR_UPDATE", "DEVICE_CALENDAR_DELETE" -> Manifest.permission.WRITE_CALENDAR
            "DEVICE_CONTACT_READ", "DEVICE_CONTACT_SEARCH" -> Manifest.permission.READ_CONTACTS
            // Phone dialing uses ACTION_DIAL, which doesn't require CALL_PHONE permission
            "DEVICE_PHONE_DIAL" -> null
            else -> null
        }
    }
}
""")

# 5. DeviceCapabilityExecutor.kt
create_file("android/app/src/main/java/com/aura/ai/device/DeviceCapabilityExecutor.kt", """
package com.aura.ai.device

import android.content.Context

class DeviceCapabilityExecutor(private val context: Context) {
    private val registry = DeviceCapabilityRegistry(context)
    private val permissionManager = DevicePermissionManager(context)

    suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        val capabilityId = toolCall.name
        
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

        // 3. Check Confirmation
        // For destructive operations like DEVICE_CALENDAR_DELETE, the backend handles confirmation loops.
        // It injects a status or arguments confirming the action if it requires it.
        // In this MVP, we ensure the backend passed required confirmation.
        if (capabilityId == "DEVICE_CALENDAR_DELETE" && toolCall.status != "confirmed") {
            // Note: The LLM could pass status in arguments? The backend handles this by updating status in toolCall.
            // But we can check a generic rule: if requiresConfirmation is true, and it wasn't confirmed.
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
""")
