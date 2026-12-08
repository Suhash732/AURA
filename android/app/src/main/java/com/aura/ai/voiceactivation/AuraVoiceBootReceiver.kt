package com.aura.ai.voiceactivation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class AuraVoiceBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.i("AuraVoiceBootReceiver", "Boot completed. Checking hands-free status.")
            val prefs = AuraVoiceActivationPreferences(context)
            if (prefs.isHandsFreeEnabled) {
                Log.i("AuraVoiceBootReceiver", "Hands-free is enabled. Starting service.")
                AuraVoiceActivationManager.enableHandsFree(context)
            }
        }
    }
}
