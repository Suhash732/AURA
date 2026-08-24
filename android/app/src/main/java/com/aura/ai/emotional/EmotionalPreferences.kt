package com.aura.ai.emotional

import android.content.Context
import android.content.SharedPreferences

class EmotionalPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aura_emotional_prefs", Context.MODE_PRIVATE)

    var checkInsEnabled: Boolean
        get() = prefs.getBoolean("checkInsEnabled", true)
        set(value) = prefs.edit().putBoolean("checkInsEnabled", value).apply()

    var checkInMorningEnabled: Boolean
        get() = prefs.getBoolean("checkInMorningEnabled", true)
        set(value) = prefs.edit().putBoolean("checkInMorningEnabled", value).apply()

    var checkInAfternoonEnabled: Boolean
        get() = prefs.getBoolean("checkInAfternoonEnabled", true)
        set(value) = prefs.edit().putBoolean("checkInAfternoonEnabled", value).apply()

    var checkInEveningEnabled: Boolean
        get() = prefs.getBoolean("checkInEveningEnabled", true)
        set(value) = prefs.edit().putBoolean("checkInEveningEnabled", value).apply()

    var quietHoursStartHour: Int
        get() = prefs.getInt("quietHoursStartHour", 22)
        set(value) = prefs.edit().putInt("quietHoursStartHour", value).apply()

    var quietHoursEndHour: Int
        get() = prefs.getInt("quietHoursEndHour", 7)
        set(value) = prefs.edit().putInt("quietHoursEndHour", value).apply()
        
    var emotionalMemoryEnabled: Boolean
        get() = prefs.getBoolean("emotionalMemoryEnabled", true)
        set(value) = prefs.edit().putBoolean("emotionalMemoryEnabled", value).apply()
}