package com.aura.ai.voice.assistant

import android.content.Context
import android.os.Bundle
import android.service.voice.VoiceInteractionSession
import android.util.Log
import com.aura.ai.voiceactivation.AuraVoiceActivationManager

class AuraAssistantSession(context: Context) : VoiceInteractionSession(context) {

    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        
        if (com.aura.ai.voiceactivation.AuraVoiceActivationManager.IS_HOMESCREEN_VOICE_TEMPORARILY_DISABLED) {
            Log.w("AURA_ASSISTANT", "Global/HomeScreen voice temporarily disabled while repairing inside-app microphone")
            finish()
            return
        }

        Log.i("AURA_ASSISTANT", "Assistant session started")
        
        // Connect to existing VoiceSessionManager and start command listening
        val sessionManager = AuraVoiceActivationManager.getSessionManager(context)
        sessionManager.startCommandListeningFromAssistant {
            // Callback when the voice session is fully completed, failed, or timed out
            Log.i("AURA_ASSISTANT", "Assistant session finished. Closing system session.")
            finish()
        }
    }

    override fun onHide() {
        super.onHide()
        Log.i("AURA_ASSISTANT", "Assistant session hidden")
        val sessionManager = AuraVoiceActivationManager.getSessionManager(context)
        sessionManager.stopSessionFromAssistant()
    }
}
