package com.aura.ai.ui.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.domain.voice.VoiceError
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.voice.AuraVoiceService
import com.aura.ai.voice.AuraVoiceSessionManager
import com.aura.ai.voice.wake.MockWakeWordDetector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class VoiceViewModel(private val context: Context) : ViewModel() {

    private val sessionManager = AuraVoiceSessionManager(context)

    val voiceState: StateFlow<VoiceState> = sessionManager.voiceState
    val transcription: StateFlow<String> = sessionManager.transcription
    val error: StateFlow<VoiceError?> = sessionManager.error
    val handsFreeEnabled: StateFlow<Boolean> = sessionManager.handsFreeEnabled

    fun setTranscriptionInterceptor(interceptor: ((String) -> Unit)?) {
        sessionManager.transcriptionInterceptor = interceptor
    }

    private var voiceService: AuraVoiceService? = null
    private var isBound = false

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(className: ComponentName, service: IBinder) {
            val binder = service as AuraVoiceService.LocalBinder
            voiceService = binder.getService()
            voiceService?.sessionManager = sessionManager
            isBound = true
        }

        override fun onServiceDisconnected(arg0: ComponentName) {
            isBound = false
        }
    }

    fun toggleHandsFree() {
        val newState = !handsFreeEnabled.value
        sessionManager.setHandsFree(newState)
        if (newState) {
            val intent = Intent(context, AuraVoiceService::class.java)
            context.startForegroundService(intent)
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } else {
            if (isBound) {
                context.unbindService(connection)
                isBound = false
            }
            val stopIntent = Intent(context, AuraVoiceService::class.java).apply {
                action = "STOP_SERVICE"
            }
            context.startService(stopIntent)
        }
    }

    fun onMicrophoneTap() {
        when (voiceState.value) {
            VoiceState.IDLE, VoiceState.ERROR, VoiceState.STOPPED, VoiceState.TIMEOUT, VoiceState.WAKE_WORD_MONITORING -> 
                sessionManager.startListening()
            VoiceState.STARTING, VoiceState.LISTENING_READY, VoiceState.LISTENING -> sessionManager.stopSession()
            VoiceState.SPEAKING -> sessionManager.bargeIn()
            else -> {}
        }
    }

    fun onStopTap() {
        sessionManager.stopSession()
    }
    
    fun onTextWakeWordEntered() {
        if (voiceState.value == VoiceState.IDLE || voiceState.value == VoiceState.WAKE_WORD_MONITORING) {
            sessionManager.startListening()
        }
    }
    
    // For Development/Testing only
    fun simulateWakeWord() {
        val detector = sessionManager.wakeWordDetector
        if (detector is MockWakeWordDetector) {
            detector.simulateWakeWord()
        }
    }

    override fun onCleared() {
        super.onCleared()
        sessionManager.destroy()
        if (isBound) {
            context.unbindService(connection)
            isBound = false
        }
    }

    fun onResume() {
        if (voiceState.value == VoiceState.WAKE_WORD_MONITORING) {
            // Force recreation of the recognizer since the OS may have killed it while cached
            sessionManager.wakeWordDetector.stop()
            sessionManager.wakeWordDetector.start()
        }
    }
    
    fun clearTranscriptionInterceptor() {
        sessionManager.transcriptionInterceptor = null
    }
}
