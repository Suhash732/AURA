package com.aura.ai.voice.wake

interface WakeWordDetector {
    fun start()
    fun stop()
    fun pause()
    fun resume()
    fun isRunning(): Boolean
    
    fun setListener(listener: Listener?)
    
    fun processTranscript(transcript: String): Boolean = false
    
    interface Listener {
        fun onWakeWordDetected(commandPortion: String? = null)
        fun onError(error: String)
    }
}
