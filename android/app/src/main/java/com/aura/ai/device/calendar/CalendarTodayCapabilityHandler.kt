package com.aura.ai.device.calendar

import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CalendarTodayCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_COMMAND_MATCHED (TODAY)")

        if (request.name != "ANDROID_CALENDAR_TODAY") {
            return ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Capability")
        }

        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_PERMISSION_REQUIRED")
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            android.util.Log.w("AURA_VOICE_PIPELINE", "CALENDAR_PERMISSION_DENIED")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.PERMISSION_DENIED,
                message = "I need calendar permission to check your schedule."
            )
        }
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_PERMISSION_GRANTED")

        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_QUERY_STARTED")

        val now = Calendar.getInstance()
        now.set(Calendar.HOUR_OF_DAY, 0)
        now.set(Calendar.MINUTE, 0)
        now.set(Calendar.SECOND, 0)
        now.set(Calendar.MILLISECOND, 0)
        val startOfDay = now.timeInMillis

        now.set(Calendar.HOUR_OF_DAY, 23)
        now.set(Calendar.MINUTE, 59)
        now.set(Calendar.SECOND, 59)
        val endOfDay = now.timeInMillis

        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY
        )

        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(startOfDay.toString())
            .appendPath(endOfDay.toString())
            .build()
        
        val selection = "${CalendarContract.Instances.BEGIN} >= ? AND ${CalendarContract.Instances.BEGIN} <= ?"
        val selectionArgs = arrayOf(startOfDay.toString(), endOfDay.toString())
        val sortOrder = "${CalendarContract.Instances.BEGIN} ASC"

        val events = mutableListOf<String>()

        try {
            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val titleIndex = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIndex = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val allDayIndex = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                while (cursor.moveToNext()) {
                    val title = cursor.getString(titleIndex)
                    val begin = cursor.getLong(beginIndex)
                    val allDay = cursor.getInt(allDayIndex) == 1

                    if (allDay) {
                        events.add("$title all day")
                    } else {
                        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                        val timeStr = timeFormat.format(Date(begin)).replace(":00 ", " ")
                        events.add("$title at $timeStr")
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("AURA_VOICE_PIPELINE", "CALENDAR_ERROR", e)
            return ClientActionResult("error", errorCode = DeviceErrors.OS_ERROR, message = "I couldn't access your calendar.")
        }

        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_QUERY_COMPLETED")
        android.util.Log.i("AURA_VOICE_PIPELINE", "CALENDAR_EVENTS_FOUND count=${events.size}")

        if (events.isEmpty()) {
            return ClientActionResult("success", data = mapOf("message" to "You have no calendar events today."))
        }

        val eventListStr = if (events.size == 1) {
            events[0]
        } else if (events.size == 2) {
            "${events[0]} and ${events[1]}"
        } else {
            val allButLast = events.dropLast(1).joinToString(", ")
            "$allButLast, and ${events.last()}"
        }

        val eventCountWord = if (events.size == 1) "1 event" else "${events.size} events"
        val message = "You have $eventCountWord today. $eventListStr."

        return ClientActionResult("success", data = mapOf("message" to message))
    }
}
