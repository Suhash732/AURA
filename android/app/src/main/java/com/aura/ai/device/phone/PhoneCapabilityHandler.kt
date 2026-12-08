package com.aura.ai.device.phone

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class PhoneCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_PHONE_DIAL") {
            return ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Phone Capability")
        }

        val phoneNumber = request.arguments["phone_number"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Phone number is required")

        val cleanNumber = phoneNumber.replace(Regex("[^0-9+*#]"), "")
        if (cleanNumber.isEmpty()) {
            return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Invalid phone number format")
        }


        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(context, Class.forName("com.aura.ai.MainActivity")).apply {
                action = "com.aura.ai.ACTION_REQUEST_PERMISSIONS"
                putExtra("permissions", arrayOf(android.Manifest.permission.CALL_PHONE))
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {}
            
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "I need permission to make phone calls."
            )
        }


        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$cleanNumber")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        return try {
            val isResolvable = intent.resolveActivity(context.packageManager) != null
            if (!isResolvable) {
                return ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Sorry, I couldn't start the call. No calling app is available.")
            }
            context.startActivity(intent)
            ClientActionResult("success", message = "Calling $cleanNumber.", data = mapOf("dialed_number" to cleanNumber))
        } catch (e: Exception) {
            ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Failed to launch dialer")
        }
    }
}
