package com.aura.ai.device.alarm

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class AlarmCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_ALARM_CREATE") {
            return ClientActionResult(
                status = "error", 
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, 
                message = "Unknown Alarm Capability"
            )
        }

        return createAlarm(request.arguments)
    }

    private fun createAlarm(arguments: Map<String, Any>): ClientActionResult {
        val hourDouble = arguments["hour"] as? Double
        val minuteDouble = arguments["minute"] as? Double

        if (hourDouble == null || minuteDouble == null) {
            return ClientActionResult(
                status = "error", 
                errorCode = DeviceErrors.INVALID_ARGUMENTS, 
                message = "hour and minute are required"
            )
        }

        val hour = hourDouble.toInt()
        val minute = minuteDouble.toInt()

        // 1. Validation
        if (hour !in 0..23 || minute !in 0..59) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "Invalid alarm time. Hour must be 0-23 and minute 0-59."
            )
        }

        // 2. Permission Check
        val requiredPermission = "com.android.alarm.permission.SET_ALARM"
        if (ContextCompat.checkSelfPermission(context, requiredPermission) != PackageManager.PERMISSION_GRANTED) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "SET_ALARM permission is required."
            )
        }

        // 3. Execution (AlarmClock API delegates to the system alarm app)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                
                // The Android AlarmClock API (ACTION_SET_ALARM) does not provide an immediate 
                // callback. We assume success if the intent is handled.
                ClientActionResult(
                    status = "success",
                    data = mapOf("message" to "Alarm requested for $hour:${String.format("%02d", minute)}")
                )
            } else {
                ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.OS_ERROR,
                    message = "No clock application found to handle alarm intent."
                )
            }
        } catch (e: SecurityException) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "Security exception: ${e.message}"
            )
        } catch (e: Exception) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "Execution failed: ${e.message}"
            )
        }
    }
}
