package com.aura.ai.emotional

import android.content.Context
import android.content.SharedPreferences

class EmotionalPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aura_emotional_prefs", Context.MODE_PRIVATE)

    var checkInsEnabled: Boolean
        get() = prefs.getBoolean("checkInsEnabled", true)
        set(value) = prefs.edit().putBoolean("checkInsEnabled", value).apply()

    var preferredCheckInHour: Int
        get() = prefs.getInt("preferredCheckInHour", 18) // 6 PM
        set(value) = prefs.edit().putInt("preferredCheckInHour", value).apply()
        
    var preferredCheckInMinute: Int
        get() = prefs.getInt("preferredCheckInMinute", 0)
        set(value) = prefs.edit().putInt("preferredCheckInMinute", value).apply()

    var quietHoursStartHour: Int
        get() = prefs.getInt("quietHoursStartHour", 21) // 9 PM
        set(value) = prefs.edit().putInt("quietHoursStartHour", value).apply()

    var quietHoursEndHour: Int
        get() = prefs.getInt("quietHoursEndHour", 9) // 9 AM
        set(value) = prefs.edit().putInt("quietHoursEndHour", value).apply()
        
    var lastCheckInTime: Long
        get() = prefs.getLong("lastCheckInTime", 0L)
        set(value) = prefs.edit().putLong("lastCheckInTime", value).apply()
        
    var emotionalMemoryEnabled: Boolean
        get() = prefs.getBoolean("emotionalMemoryEnabled", true)
        set(value) = prefs.edit().putBoolean("emotionalMemoryEnabled", value).apply()
}
