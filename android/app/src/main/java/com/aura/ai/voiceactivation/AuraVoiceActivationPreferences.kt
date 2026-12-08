package com.aura.ai.voiceactivation

import android.content.Context
import android.content.SharedPreferences

class AuraVoiceActivationPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("voice_activation_prefs", Context.MODE_PRIVATE)

    var isHandsFreeEnabled: Boolean
        get() = prefs.getBoolean("AURA_HANDS_FREE_VOICE_ENABLED", false)
        set(value) = prefs.edit().putBoolean("AURA_HANDS_FREE_VOICE_ENABLED", value).apply()
}
