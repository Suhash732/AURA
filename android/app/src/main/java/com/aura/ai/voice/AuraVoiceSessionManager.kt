package com.aura.ai.voice

import android.content.Context
import android.util.Log
import com.aura.ai.domain.voice.VoiceConfig
import com.aura.ai.domain.voice.VoiceError
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.network.AuraApiClient
import com.aura.ai.network.OrchestratorRequestDto
import com.aura.ai.voice.wake.MockWakeWordDetector
import com.aura.ai.voice.wake.PorcupineWakeWordDetector

import com.aura.ai.voice.wake.WakeWordDetector
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.aura.ai.network.ToolResultInputDto
import com.aura.ai.device.DeviceCapabilityExecutor
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.context.DeviceContextSnapshotProvider
import com.google.gson.Gson

import java.util.UUID

class AuraVoiceSessionManager(
    private val context: Context,
    private val speechRecognizer: AuraSpeechRecognizer = AuraSpeechRecognizer(context),
    private val textToSpeech: AuraTextToSpeech = AuraTextToSpeech(context) { },
    val config: VoiceConfig = VoiceConfig()
) {

    
    private val _voiceState = MutableStateFlow(VoiceState.IDLE)
    val voiceState: StateFlow<VoiceState> = _voiceState

    private val _transcription = MutableStateFlow("")
    val transcription: StateFlow<String> = _transcription

    private val _error = MutableStateFlow<VoiceError?>(null)
    val error: StateFlow<VoiceError?> = _error
    
    private val _handsFreeEnabled = MutableStateFlow(false)
    val handsFreeEnabled: StateFlow<Boolean> = _handsFreeEnabled

    private var conversationId: String = UUID.randomUUID().toString()
    private val deviceCapabilityExecutor = DeviceCapabilityExecutor(context)
    private val deviceContextSnapshotProvider = DeviceContextSnapshotProvider(context)
    private val userId = "demo-user"

    
    
    
    val wakeWordDetector: WakeWordDetector = com.aura.ai.voice.wake.WakeWordDetectorFactory.create(context, config.wakeWordProvider)

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sessionJob: Job? = null
    private var timeoutJob: Job? = null
    private var conversationIdleJob: Job? = null

    init {
        wakeWordDetector.setListener(object : WakeWordDetector.Listener {
            override fun onWakeWordDetected() {
                if (_voiceState.value == VoiceState.WAKE_WORD_MONITORING) {
                    Log.i("VoiceSession", "Wake word detected")
                    transitionTo(VoiceState.WAKE_WORD_DETECTED)
                    // Start listening immediately
                    startListening()
                }
            }

            override fun onError(error: String) {
                handleError("Wake Word Error: $error")
            }
        })
    }
    
    fun setHandsFree(enabled: Boolean) {
        _handsFreeEnabled.value = enabled
        if (enabled) {
            startHandsFree()
        } else {
            stopHandsFree()
        }
    }

    private fun startHandsFree() {
        if (_voiceState.value == VoiceState.IDLE || _voiceState.value == VoiceState.STOPPED) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.start()
        }
    }

    private fun stopHandsFree() {
        stopSession()
        wakeWordDetector.stop()
        transitionTo(VoiceState.STOPPED)
        transitionTo(VoiceState.IDLE)
    }

    fun startListening() {
        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            _error.value = null
            _transcription.value = ""
            transitionTo(VoiceState.LISTENING)
            wakeWordDetector.pause()

            speechRecognizer.startListening(
                onPartialResult = { partial ->
                    _transcription.value = partial
                    resetSilenceTimeout()
                },
                onFinalResult = { final ->
                    _transcription.value = final
                    timeoutJob?.cancel()
                    processTextWithBackend(final)
                },
                onError = { errorMsg ->
                    timeoutJob?.cancel()
                    if (errorMsg == "No match found" || errorMsg == "No speech input") {
                        handleTimeout("Silence timeout")
                    } else {
                        handleError(errorMsg)
                    }
                }
            )
            resetSilenceTimeout()
        }
    }

    private fun resetSilenceTimeout() {
        timeoutJob?.cancel()
        timeoutJob = managerScope.launch {
            delay(config.speechSilenceTimeoutMs)
            Log.i("VoiceSession", "Speech silence timeout triggered")
            speechRecognizer.stopListening()
            handleTimeout("Silence timeout")
        }
    }

    private fun processTextWithBackend(text: String?, toolResults: List<ToolResultInputDto>? = null, loopCount: Int = 0) {
        if (loopCount >= 3) {
            handleError("CLIENT_ACTION_LOOP_LIMIT exceeded.")
            return
        }

        transitionTo(VoiceState.PROCESSING)
        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            try {
                // Backend timeout
                withTimeout(config.backendRequestTimeoutMs * 2) {
                    // Build lightweight device context snapshot for ambient LLM awareness
                    val snapshotRaw = try {
                        val snapshot = deviceContextSnapshotProvider.getSnapshot()
                        val gson = Gson()
                        @Suppress("UNCHECKED_CAST")
                        gson.fromJson(gson.toJson(snapshot), Map::class.java) as Map<String, Any>
                    } catch (e: Exception) {
                        null
                    }

                    val request = OrchestratorRequestDto(
                        userId = userId,
                        conversationId = conversationId,
                        message = text,
                        toolResults = toolResults,
                        metadata = if (snapshotRaw != null) mapOf("device_context" to snapshotRaw) else null
                    )
                    Log.i("VoiceSession", "Sending request to backend (loop=$loopCount)")
                    val response = AuraApiClient.apiService.converse(request)
                    
                    if (response.status == "client_action_required") {
                        val gson = Gson()
                        val toolCallResults = mutableListOf<ToolResultInputDto>()
                        
                        for (tc in response.toolCalls) {
                            val jsonStr = gson.toJson(tc)
                            val clientToolCall = gson.fromJson(jsonStr, ClientToolCall::class.java)
                            
                            val result = deviceCapabilityExecutor.execute(clientToolCall)
                            val resultMap = mutableMapOf<String, Any>("status" to result.status)
                            if (result.data != null) resultMap["data"] = result.data
                            if (result.errorCode != null) resultMap["error_code"] = result.errorCode
                            if (result.message != null) resultMap["message"] = result.message

                            toolCallResults.add(
                                ToolResultInputDto(
                                    toolCallId = clientToolCall.id ?: "",
                                    name = clientToolCall.name,
                                    result = resultMap
                                )
                            )
                        }
                        
                        // Recurse with results
                        processTextWithBackend(null, toolCallResults, loopCount + 1)
                    } else {
                        val replyText = response.response ?: "Done."
                        speakResponse(replyText)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                handleError("Backend request timed out.")
            } catch (e: Exception) {
                handleError("Backend error: ${e.message}")
            }
        }
    }

    private fun speakResponse(text: String) {
        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            try {
                withTimeout(config.ttsTimeoutMs) {
                    textToSpeech.speak(
                        text = text,
                        onStart = { transitionTo(VoiceState.SPEAKING) },
                        onDone = { 
                            onSpeechFinished()
                        },
                        onError = { handleError("TTS Failed") }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                handleError("TTS Timed out.")
            }
        }
    }
    
    private fun onSpeechFinished() {
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
            // Optional: Start a brief listening window for followups could go here.
            // For now, return to wake word monitoring.
            startConversationIdleTimer()
        } else {
            transitionTo(VoiceState.IDLE)
        }
    }
    
    private fun startConversationIdleTimer() {
        conversationIdleJob?.cancel()
        conversationIdleJob = managerScope.launch {
            delay(config.conversationIdleTimeoutMs)
            // Generate a new conversation ID for the next completely distinct interaction
            conversationId = UUID.randomUUID().toString()
        }
    }

    fun bargeIn() {
        if (_voiceState.value == VoiceState.SPEAKING) {
            Log.i("VoiceSession", "Barge-in triggered")
            transitionTo(VoiceState.BARGE_IN)
            textToSpeech.stop()
            sessionJob?.cancel()
            startListening()
        }
    }

    fun stopSession() {
        Log.i("VoiceSession", "Session forcefully stopped")
        if (_voiceState.value == VoiceState.SPEAKING) {
            transitionTo(VoiceState.BARGE_IN)
        }
        sessionJob?.cancel()
        timeoutJob?.cancel()
        speechRecognizer.stopListening()
        textToSpeech.stop()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            transitionTo(VoiceState.IDLE)
        }
    }

    private fun handleTimeout(message: String) {
        Log.w("VoiceSession", "Timeout: $message")
        transitionTo(VoiceState.TIMEOUT)
        speechRecognizer.stopListening()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            transitionTo(VoiceState.IDLE)
        }
    }

    private fun handleError(message: String) {
        Log.e("VoiceSession", "Error: $message")
        _error.value = VoiceError(message)
        transitionTo(VoiceState.ERROR)
        speechRecognizer.stopListening()
        textToSpeech.stop()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            transitionTo(VoiceState.IDLE)
        }
    }

    private fun transitionTo(newState: VoiceState) {
        _voiceState.value = newState
    }

    fun destroy() {
        managerScope.cancel()
        speechRecognizer.destroy()
        textToSpeech.destroy()
        wakeWordDetector.stop()
    }
}
