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
            // Location requires at least coarse permission; fine is preferred
            "DEVICE_LOCATION_READ" -> Manifest.permission.ACCESS_COARSE_LOCATION
            // Device context reads (battery, network, screen, power) need no dangerous permissions
            "DEVICE_BATTERY_READ", "DEVICE_NETWORK_READ", "DEVICE_CONNECTIVITY_READ",
            "DEVICE_POWER_MODE_READ", "DEVICE_SCREEN_STATE_READ" -> null
            else -> null
        }
    }
}