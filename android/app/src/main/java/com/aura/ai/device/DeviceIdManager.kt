package com.aura.ai.device

import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

class DeviceIdManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getOrCreateDeviceId(): String {
        var deviceId = prefs.getString(KEY_DEVICE_ID, null)
        if (deviceId == null) {
            deviceId = UUID.randomUUID().toString()
            prefs.edit().putString(KEY_DEVICE_ID, deviceId).apply()
        }
        return deviceId
    }

    companion object {
        private const val PREFS_NAME = "aura_device_prefs"
        private const val KEY_DEVICE_ID = "device_id"
    }
}
