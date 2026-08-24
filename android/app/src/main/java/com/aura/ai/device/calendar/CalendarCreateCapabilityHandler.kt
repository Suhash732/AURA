package com.aura.ai.device.calendar

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class CalendarCreateCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_ROUTE_MATCH (CREATE)")

        if (request.name != "ANDROID_CALENDAR_CREATE") {
            return ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Capability")
        }

        val title = request.arguments["title"] as? String ?: ""
        val beginTime = (request.arguments["beginTime"] as? Number)?.toLong()

        if (beginTime == null) {
            android.util.Log.e("AURA_VOICE_PIPELINE", "CALENDAR_EXCEPTION: Invalid beginTime")
            return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "I couldn't understand the time for the event.")
        }
        
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_ARGUMENTS_VALID: title=$title, beginTime=$beginTime")

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            if (title.isNotBlank()) {
                putExtra(CalendarContract.Events.TITLE, title)
            }
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, beginTime)
            val endTime = (request.arguments["endTime"] as? Number)?.toLong() ?: (beginTime + 60 * 60 * 1000)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endTime)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_INTENT_CREATED: action=${intent.action}, data=${intent.data}")

        return try {
            val isResolvable = intent.resolveActivity(context.packageManager) != null
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_INTENT_RESOLUTION: isResolvable=$isResolvable")
            
            if (!isResolvable) {
                android.util.Log.e("AURA_VOICE_PIPELINE", "CALENDAR_ACTIVITY_LAUNCH_FAILED: Intent not resolvable")
                return ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "I can't access the calendar app.")
            }

            android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_ACTIVITY_LAUNCH: starting activity")
            context.startActivity(intent)
            android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_ACTIVITY_LAUNCH_SUCCESS")
            ClientActionResult("success", data = mapOf("message" to "Opening the calendar to create your event."))
        } catch (e: Exception) {
            android.util.Log.e("AURA_VOICE_PIPELINE", "CALENDAR_EXCEPTION", e)
            ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "Sorry, I couldn't start the calendar app.")
        }
    }
}
