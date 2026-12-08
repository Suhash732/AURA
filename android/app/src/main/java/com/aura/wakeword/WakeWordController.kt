package com.aura.wakeword

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class WakeWordController(private val context: Context) : WakeWordEngine.Listener {

    private val _state = MutableStateFlow(WakeWordState.DISABLED)
    val state: StateFlow<WakeWordState> = _state
    
    private val settings = WakeWordSettings(context)
    private var engine: WakeWordEngine? = null

    fun enable() {
        if (!settings.isEnabled) {
            settings.isEnabled = true
        }
        transitionTo(WakeWordState.STARTING)
        transitionTo(WakeWordState.READY)
        transitionTo(WakeWordState.WAITING_FOR_MANUAL_ACTIVATION)
    }

    fun disable() {
        transitionTo(WakeWordState.STOPPING)
        settings.isEnabled = false
        stopEverythingAndDisable()
    }
    
    fun simulateWakeWordDetected() {
        
        if (_state.value == WakeWordState.LISTENING_FOR_COMMAND) {
            
            return
        }
        if (_state.value == WakeWordState.DISABLED) {
             _state.value = WakeWordState.WAITING_FOR_MANUAL_ACTIVATION
        }
        
        onWakeWordDetected()
    }

    override fun onWakeWordDetected() {
        if (_state.value == WakeWordState.DISABLED) return
        
        transitionTo(WakeWordState.WAKE_WORD_DETECTED)
        
        
        if (MicrophoneGuard.canAcquireMicrophone(context) && MicrophoneGuard.acquireLease()) {
            
            transitionTo(WakeWordState.STARTING_COMMAND_CAPTURE)
            
            engine?.destroy()
            engine = ManualWakeWordEngine(context)
            engine?.setListener(this)
            
            transitionTo(WakeWordState.LISTENING_FOR_COMMAND)
            engine?.startListening()
        } else {
            
            transitionTo(WakeWordState.MICROPHONE_BUSY)
        }
    }

    override fun onCommandRecognized(text: String) {
        if (_state.value != WakeWordState.LISTENING_FOR_COMMAND) {
            return
        }
        
        transitionTo(WakeWordState.COMMAND_RECEIVED)
        
        
        transitionTo(WakeWordState.EXECUTING_COMMAND)
        WakeWordCommandBridge.submitCommand(context, text) {
            transitionTo(WakeWordState.COMMAND_COMPLETED)
            releaseAndDisable()
        }
    }

    override fun onError(error: String) {
        WakeWordDiagnostics.logError(error)
        transitionTo(WakeWordState.ERROR)
        releaseAndDisable()
    }

    override fun onTimeout() {
        transitionTo(WakeWordState.TIMEOUT)
        releaseAndDisable()
    }
    
    private fun releaseAndDisable() {
        
        engine?.stopListening()
        MicrophoneGuard.releaseLease()
        
        stopEverythingAndDisable()
    }

    private fun stopEverythingAndDisable() {
        engine?.stopListening()
        engine?.destroy()
        engine = null
        MicrophoneGuard.releaseLease()
        transitionTo(WakeWordState.DISABLED)
        settings.isEnabled = false
    }

    private fun transitionTo(newState: WakeWordState) {
        _state.value = newState
        WakeWordDiagnostics.logTransition(newState)
    }
    
    fun destroy() {
        stopEverythingAndDisable()
    }
}
