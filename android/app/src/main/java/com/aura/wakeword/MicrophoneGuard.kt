package com.aura.wakeword

import android.content.Context
import android.media.AudioManager

object MicrophoneGuard {
    private var isLeasedLocally = false

    /**
     * Checks if we can safely acquire the microphone.
     * Uses AudioManager on API 24+ to detect if another part of the app (or system) is currently recording.
     */
    fun canAcquireMicrophone(context: Context): Boolean {
        if (isLeasedLocally) return false

        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager?
        if (audioManager != null) {
            val configs = audioManager.activeRecordingConfigurations
            if (configs.isNotEmpty()) {
                // If anything is recording right now, be conservative and assume busy
                return false
            }
        }
        return true
    }

    /**
     * Acquires the lease. Callers MUST check canAcquireMicrophone first.
     */
    @Synchronized
    fun acquireLease(): Boolean {
        if (isLeasedLocally) return false
        isLeasedLocally = true
        return true
    }

    /**
     * Releases the lease. MUST be called in all paths (success, error, timeout, cancel).
     */
    @Synchronized
    fun releaseLease() {
        isLeasedLocally = false
    }
}
