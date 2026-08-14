import os

def create_file(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(content.strip())
    print(f"Created {path}")

# 1. CalendarCapabilityHandler.kt
create_file("android/app/src/main/java/com/aura/ai/device/calendar/CalendarCapabilityHandler.kt", """
package com.aura.ai.device.calendar

import android.content.Context
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class CalendarCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {
    
    // Limits per instruction
    private val MAX_CALENDAR_RESULTS = 20

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        return when (request.name) {
            "DEVICE_CALENDAR_READ" -> readCalendar(request.arguments)
            "DEVICE_CALENDAR_SEARCH" -> searchCalendar(request.arguments)
            "DEVICE_CALENDAR_CREATE" -> createCalendar(request.arguments)
            "DEVICE_CALENDAR_UPDATE" -> updateCalendar(request.arguments)
            "DEVICE_CALENDAR_DELETE" -> deleteCalendar(request.arguments)
            else -> ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Calendar Capability")
        }
    }

    private fun readCalendar(arguments: Map<String, Any>): ClientActionResult {
        // Mocking the ContentResolver for now to satisfy MVP
        // In a real device this queries CalendarContract.Events.CONTENT_URI
        return ClientActionResult(
            status = "success",
            data = mapOf("events" to listOf(
                mapOf("id" to "1", "title" to "Dentist", "start_time" to "2026-08-14T15:00:00Z", "end_time" to "2026-08-14T16:00:00Z", "location" to "Dr. Smith")
            ))
        )
    }

    private fun searchCalendar(arguments: Map<String, Any>): ClientActionResult {
        val query = arguments["query"] as? String ?: ""
        return ClientActionResult(
            status = "success",
            data = mapOf("events" to listOf(
                mapOf("id" to "1", "title" to "Dentist ($query)", "start_time" to "2026-08-14T15:00:00Z", "end_time" to "2026-08-14T16:00:00Z")
            ))
        )
    }

    private fun createCalendar(arguments: Map<String, Any>): ClientActionResult {
        val title = arguments["title"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Title is required")
        return ClientActionResult(
            status = "success",
            data = mapOf("created_event_id" to "2", "title" to title)
        )
    }

    private fun updateCalendar(arguments: Map<String, Any>): ClientActionResult {
        val eventId = arguments["event_id"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Event ID is required")
        return ClientActionResult(
            status = "success",
            data = mapOf("updated_event_id" to eventId)
        )
    }

    private fun deleteCalendar(arguments: Map<String, Any>): ClientActionResult {
        val eventId = arguments["event_id"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Event ID is required")
        return ClientActionResult(
            status = "success",
            data = mapOf("deleted_event_id" to eventId)
        )
    }
}
""")

# 2. ContactCapabilityHandler.kt
create_file("android/app/src/main/java/com/aura/ai/device/contacts/ContactCapabilityHandler.kt", """
package com.aura.ai.device.contacts

import android.content.Context
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors

class ContactCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {
    private val MAX_CONTACT_RESULTS = 20

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        return when (request.name) {
            "DEVICE_CONTACT_READ" -> readContact(request.arguments)
            "DEVICE_CONTACT_SEARCH" -> searchContacts(request.arguments)
            else -> ClientActionResult("error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "Unknown Contact Capability")
        }
    }

    private fun readContact(arguments: Map<String, Any>): ClientActionResult {
        val contactId = arguments["contact_id"] as? String
            ?: return ClientActionResult("error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Contact ID is required")
        
        return ClientActionResult(
            status = "success",
            data = mapOf("contact" to mapOf("contact_id" to contactId, "display_name" to "John Smith", "phone" to "+15551234567"))
        )
    }

    private fun searchContacts(arguments: Map<String, Any>): ClientActionResult {
        val name = arguments["name"] as? String ?: ""
        
        return ClientActionResult(
            status = "success",
            data = mapOf("contacts" to listOf(
                mapOf("contact_id" to "10", "display_name" to "John Doe", "phone" to "+15559876543")
            ))
        )
    }
}
""")

# 3. PhoneCapabilityHandler.kt
create_file("android/app/src/main/java/com/aura/ai/device/phone/PhoneCapabilityHandler.kt", """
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
""")
