package com.aura.ai.device.phone

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class PhoneCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "DEVICE_PHONE_DIAL") {
            return ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Phone Capability")
        }

        val phoneNumber = request.arguments["phone_number"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Phone number is required")

        // Validate strictly - must only contain phone characters
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+*#]"), "")
        if (cleanNumber.isEmpty()) {
            return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Invalid phone number format")
        }

        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$cleanNumber")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return try {
            context.startActivity(intent)
            ClientActionResult("success", data = mapOf("dialed_number" to cleanNumber))
        } catch (e: Exception) {
            ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Failed to launch dialer")
        }
    }
}