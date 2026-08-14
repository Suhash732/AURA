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