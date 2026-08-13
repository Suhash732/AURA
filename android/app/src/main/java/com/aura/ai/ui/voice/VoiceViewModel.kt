package com.aura.ai.ui.voice

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.domain.voice.VoiceError
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.network.AuraApiClient
import com.aura.ai.network.OrchestratorRequestDto
import com.aura.ai.voice.AuraSpeechRecognizer
import com.aura.ai.voice.AuraTextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class VoiceViewModel(context: Context) : ViewModel() {

    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState

    private val _transcription = MutableStateFlow("")
    val transcription: StateFlow<String> = _transcription

    private val _error = MutableStateFlow<VoiceError?>(null)
    val error: StateFlow<VoiceError?> = _error

    // This defines the core identity of the ongoing conversation
    private val conversationId = "voice-session-1"
    private val userId = "demo-user"

    private val speechRecognizer = AuraSpeechRecognizer(context)
    private val textToSpeech = AuraTextToSpeech(context) { errorMsg ->
        handleError(errorMsg)
    }

    fun onMicrophoneTap() {
        when (_voiceState.value) {
            VoiceState.IDLE, VoiceState.ERROR -> startListening()
            VoiceState.LISTENING -> stopListening()
            VoiceState.SPEAKING -> {
                textToSpeech.stop()
                startListening()
            }
            VoiceState.PROCESSING -> { /* Do nothing, waiting for network */ }
        }
    }

    private fun startListening() {
        _error.value = null
        _transcription.value = ""
        _voiceState.value = VoiceState.LISTENING

        speechRecognizer.startListening(
            onPartialResult = { partial ->
                _transcription.value = partial
            },
            onFinalResult = { final ->
                _transcription.value = final
                processTextWithBackend(final)
            },
            onError = { errorMsg ->
                handleError(errorMsg)
            }
        )
    }

    private fun stopListening() {
        speechRecognizer.stopListening()
        _voiceState.value = VoiceState.IDLE
    }

    private fun processTextWithBackend(text: String) {
        _voiceState.value = VoiceState.PROCESSING
        
        viewModelScope.launch {
            try {
                val request = OrchestratorRequestDto(
                    userId = userId,
                    conversationId = conversationId,
                    message = text
                )
                
                val response = AuraApiClient.apiService.converse(request)
                
                val replyText = response.response ?: "I processed your request, but have no spoken response."
                speakResponse(replyText)
            } catch (e: Exception) {
                handleError("AURA can't connect right now. ${e.message}")
            }
        }
    }

    private fun speakResponse(text: String) {
        textToSpeech.speak(
            text = text,
            onStart = { _voiceState.value = VoiceState.SPEAKING },
            onDone = { _voiceState.value = VoiceState.IDLE },
            onError = { handleError("Failed to speak response.") }
        )
    }

    private fun handleError(message: String) {
        _voiceState.value = VoiceState.ERROR
        _error.value = VoiceError(message)
    }

    override fun onCleared() {
        super.onCleared()
        speechRecognizer.destroy()
        textToSpeech.destroy()
    }
}
