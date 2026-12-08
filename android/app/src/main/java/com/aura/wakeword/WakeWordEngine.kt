package com.aura.wakeword

interface WakeWordEngine {
    fun startListening()
    fun stopListening()
    fun destroy()
    fun setListener(listener: Listener)

    interface Listener {
        fun onWakeWordDetected()
        fun onCommandRecognized(text: String)
        fun onError(error: String)
        fun onTimeout()
    }
}
