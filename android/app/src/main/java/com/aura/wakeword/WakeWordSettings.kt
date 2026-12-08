package com.aura.wakeword

import android.content.Context
import android.content.SharedPreferences

class WakeWordSettings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("aura_wakeword_preferences", Context.MODE_PRIVATE)

    var isEnabled: Boolean
        get() = prefs.getBoolean("enabled", true) // Default true for testing
        set(value) {
            prefs.edit().putBoolean("enabled", value).apply()
        }
}
