package com.aura.ai.voiceactivation

import android.content.Context
import android.content.Intent
import android.os.Build
import com.aura.ai.voice.AuraVoiceSessionManager
import com.aura.ai.voice.AuraVoiceService

object AuraVoiceActivationManager {
    private var sessionManager: AuraVoiceSessionManager? = null

    const val IS_HOMESCREEN_VOICE_TEMPORARILY_DISABLED = true

    fun syncState(context: Context) {
        if (IS_HOMESCREEN_VOICE_TEMPORARILY_DISABLED) {
            android.util.Log.w("AuraVoice", "Global/HomeScreen voice temporarily disabled while repairing inside-app microphone")
            return
        }
        val prefs = AuraVoiceActivationPreferences(context)
        if (prefs.isHandsFreeEnabled) {
            try {
                enableHandsFree(context)
            } catch (e: Exception) {}
        }
    }

    fun getSessionManager(context: Context): AuraVoiceSessionManager {
        if (sessionManager == null) {
            sessionManager = AuraVoiceSessionManager(context.applicationContext)
            val prefs = AuraVoiceActivationPreferences(context)
            if (prefs.isHandsFreeEnabled) {
                // Delegate to enableHandsFree if needed, but handled by service lifecycle
            }
        }
        return sessionManager!!
    }

    fun enableHandsFree(context: Context) {
        if (IS_HOMESCREEN_VOICE_TEMPORARILY_DISABLED) {
            android.util.Log.w("AuraVoice", "Global/HomeScreen voice temporarily disabled while repairing inside-app microphone")
            // Ensure the service is stopped if it was somehow running
            disableHandsFree(context)
            return
        }
        val prefs = AuraVoiceActivationPreferences(context)
        prefs.isHandsFreeEnabled = true
        
        val sm = getSessionManager(context)
        sm.setHandsFree(true)
        
        val intent = Intent(context, AuraVoiceService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    fun disableHandsFree(context: Context) {
        val prefs = AuraVoiceActivationPreferences(context)
        prefs.isHandsFreeEnabled = false
        
        sessionManager?.setHandsFree(false)
        
        val stopIntent = Intent(context, AuraVoiceService::class.java).apply {
            action = "STOP_SERVICE"
        }
        context.startService(stopIntent)
    }
}


