package com.aura.ai.device.navigation

import android.content.Context
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class NavigationCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    private val provider = GoogleMapsNavigationProvider(context)

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_NAVIGATION") {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Navigation Capability")
        }

        val destinationStr = request.arguments["destination"] as? String
        val isHome = request.arguments["isHome"] as? Boolean ?: false
        val isWork = request.arguments["isWork"] as? Boolean ?: false

        if (destinationStr.isNullOrBlank() && !isHome && !isWork) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "I need a destination to navigate to.")
        }

        val destName = destinationStr ?: if (isHome) "Home" else "Work"
        val destination = NavigationDestination(
            rawQuery = destName,
            latitude = null,
            longitude = null,
            displayName = destinationStr
        )

        return try {
            val success = provider.navigate(destination, null, NavigationRouteOptions())
            if (success) {
                ClientActionResult(status = "success", message = "Navigating to ${destName}.")
            } else {
                ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "I couldn't start navigation.")
            }
        } catch (e: Exception) {
            ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "I couldn't start navigation.")
        }
    }
}
