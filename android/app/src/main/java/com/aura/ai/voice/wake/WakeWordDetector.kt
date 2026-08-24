package com.aura.ai.voice.wake

interface WakeWordDetector {
    fun start()
    fun stop()
    fun pause()
    fun resume()
    fun isRunning(): Boolean
    
    fun setListener(listener: Listener?)
    
    interface Listener {
        fun onWakeWordDetected(commandPortion: String? = null)
        fun onError(error: String)
    }
}
