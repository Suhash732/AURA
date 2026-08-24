package com.aura.ai.voice.wake

import android.content.Context
import android.util.Log
import ai.picovoice.porcupine.Porcupine
import ai.picovoice.porcupine.PorcupineException
import ai.picovoice.porcupine.PorcupineManager
import ai.picovoice.porcupine.PorcupineManagerCallback
import com.aura.ai.BuildConfig

/**
 * A production implementation of a real, on-device Wake Word detector using Picovoice Porcupine.
 * 
 * To fully execute this on a physical device:
 * 1. Supply a valid AccessKey in local.properties as WAKE_WORD_ACCESS_KEY.
 * 2. Supply the correct .ppn model asset or use a built-in keyword.
 */
class PorcupineWakeWordDetector(private val context: Context) : WakeWordDetector {

    private var listener: WakeWordDetector.Listener? = null
    private var isMonitoring = false
    private var porcupineManager: PorcupineManager? = null
    
    // We attempt initialization in start() to gracefully handle missing keys
    // and notify the caller, rather than crashing on construction.

    override fun setListener(listener: WakeWordDetector.Listener?) {
        this.listener = listener
    }

    override fun start() {
        if (isMonitoring) return
        
        val accessKey = BuildConfig.PORCUPINE_ACCESS_KEY
        if (accessKey.isEmpty() || accessKey == "YOUR_PICOVOICE_ACCESS_KEY") {
            Log.e("PorcupineWakeWord", "WakeWordProviderUnavailable: Missing AccessKey")
            listener?.onError("WakeWordProviderUnavailable: Real Wake Word provider is blocked due to missing API keys.")
            return
        }

        try {
            // Using a built-in keyword for demo purposes, normally you'd use a .ppn file
            porcupineManager = PorcupineManager.Builder()
                .setAccessKey(accessKey)
                .setKeyword(Porcupine.BuiltInKeyword.PORCUPINE)
                .build(context, PorcupineManagerCallback { keywordIndex ->
                    if (keywordIndex == 0) {
                        Log.i("PorcupineWakeWord", "Wake word detected!")
                        listener?.onWakeWordDetected(null)
                    }
                })
            
            porcupineManager?.start()
            isMonitoring = true
            Log.i("PorcupineWakeWord", "Porcupine started.")
        } catch (e: PorcupineException) {
            Log.e("PorcupineWakeWord", "Initialization failed: ${e.message}")
            listener?.onError("WakeWordProviderUnavailable: Initialization failed - ${e.message}")
            isMonitoring = false
        } catch (e: IllegalArgumentException) {
            Log.e("PorcupineWakeWord", "Invalid config: ${e.message}")
            listener?.onError("WakeWordProviderUnavailable: Invalid config - ${e.message}")
            isMonitoring = false
        }
    }

    override fun stop() {
        if (!isMonitoring && porcupineManager == null) return
        
        try {
            porcupineManager?.stop()
            porcupineManager?.delete()
            porcupineManager = null
        } catch (e: PorcupineException) {
            Log.e("PorcupineWakeWord", "Failed to stop: ${e.message}")
        }
        isMonitoring = false
        Log.i("PorcupineWakeWord", "Porcupine stopped and deleted.")
    }

    override fun pause() {
        if (isMonitoring) {
            try {
                porcupineManager?.stop()
                Log.i("PorcupineWakeWord", "Porcupine paused.")
            } catch (e: PorcupineException) {
                Log.e("PorcupineWakeWord", "Failed to pause: ${e.message}")
            }
            isMonitoring = false
        }
    }

    override fun resume() {
        if (!isMonitoring) {
            // If the manager was deleted or never initialized, we need to start again
            if (porcupineManager == null) {
                // If it failed because of no API key, do not endlessly loop.
                val accessKey = BuildConfig.PORCUPINE_ACCESS_KEY
                if (accessKey.isEmpty() || accessKey == "YOUR_PICOVOICE_ACCESS_KEY") {
                    Log.e("PorcupineWakeWord", "WakeWordProviderUnavailable: Missing AccessKey on resume")
                    return
                }
                start()
            } else {
                try {
                    porcupineManager?.start()
                    isMonitoring = true
                    Log.i("PorcupineWakeWord", "Porcupine resumed.")
                } catch (e: PorcupineException) {
                    Log.e("PorcupineWakeWord", "Failed to resume: ${e.message}")
                    listener?.onError("WakeWordProviderUnavailable: Resume failed - ${e.message}")
                }
            }
        }
    }

    override fun isRunning(): Boolean = isMonitoring
}
