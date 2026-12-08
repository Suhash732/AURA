package com.aura.wakeword

import android.util.Log

data class DiagnosticsEvent(
    val state: WakeWordState,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

object WakeWordDiagnostics {
    private const val TAG = "WakeWordDiagnostics"
    private val history = mutableListOf<DiagnosticsEvent>()
    
    fun logTransition(newState: WakeWordState, message: String = "") {
        val event = DiagnosticsEvent(newState, message)
        history.add(event)
        if (history.size > 50) history.removeAt(0)
        
        Log.i(TAG, "State transitioned to: ${newState.name} - $message")
    }
    
    fun logError(error: String) {
        val event = DiagnosticsEvent(WakeWordState.ERROR, error)
        history.add(event)
        if (history.size > 50) history.removeAt(0)
        
        Log.e(TAG, "Safe Error Log: $error")
    }

    fun getHistory(): List<DiagnosticsEvent> = history.toList()
    
    fun clear() {
        history.clear()
    }
}
