package com.aura.ai.voice.wake

import android.content.Context
import android.util.Log

object WakeWordDetectorFactory {
    fun create(context: Context, providerName: String): WakeWordDetector {
        Log.i("WakeWordFactory", "Instantiating Wake Word provider: $providerName")
        return when (providerName.lowercase()) {
            "mock" -> MockWakeWordDetector()
            "porcupine" -> PorcupineWakeWordDetector(context)
            "speech" -> AndroidSpeechWakeWordDetector(context)
            else -> {
                Log.w("WakeWordFactory", "Unknown provider: $providerName, falling back to mock but this shouldn't happen in prod.")
                MockWakeWordDetector() // Still keeping fallback for safe defaults if config is somehow completely mangled, but porcupine should be explicit.
            }
        }
    }
}