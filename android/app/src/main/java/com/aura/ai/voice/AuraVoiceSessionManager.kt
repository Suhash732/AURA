package com.aura.ai.voice

import android.content.Context
import android.util.Log
import android.media.ToneGenerator
import android.media.AudioManager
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
    val config: VoiceConfig = VoiceConfig(),
    var transcriptionInterceptor: ((String) -> Unit)? = null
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
    private var isSessionActive = false
    private var hasAcceptedFinalResult = false
    private var currentSessionId = 0

    private val deviceCapabilityExecutor = DeviceCapabilityExecutor(context)
    private val deviceContextSnapshotProvider = DeviceContextSnapshotProvider(context)
    private val userId = "demo-user"

    
    
    
    val wakeWordDetector: WakeWordDetector = com.aura.ai.voice.wake.WakeWordDetectorFactory.create(context, config.wakeWordProvider)

    private val managerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var sessionJob: Job? = null
    private var timeoutJob: Job? = null
    private var assistantCompletionCallback: (() -> Unit)? = null
    private var conversationIdleJob: Job? = null

    init {
        wakeWordDetector.setListener(object : WakeWordDetector.Listener {
            override fun onWakeWordDetected(commandPortion: String?) {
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
        if (isSessionActive || _voiceState.value == VoiceState.STARTING || _voiceState.value == VoiceState.LISTENING || _voiceState.value == VoiceState.PROCESSING) {
            Log.w("AuraVoiceSessionManager", "Ignoring start request, session already active")
            return
        }
        isSessionActive = true
        hasAcceptedFinalResult = false
        currentSessionId++
        val sessionId = currentSessionId
        Log.i("AURA-HOME-MIC", "1. Microphone button tapped / start request.")
        Log.i("AURA-HOME-MIC", "3. Start request. Session ID created: $sessionId")

        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            _error.value = null
            _transcription.value = ""
            transitionTo(VoiceState.STARTING)
            delay(50) // Allow UI to recompose before blocking
            transitionTo(VoiceState.LISTENING)
            wakeWordDetector.pause()

            speechRecognizer.startListening(
                onPartialResult = { partial ->
                    _transcription.value = partial
                    resetSilenceTimeout()
                },
                onFinalResult = { final ->
                    if (sessionId != currentSessionId || hasAcceptedFinalResult) {
                        Log.i("AURA-HOME-MIC", "15. Duplicate final result ignored.")
                        return@startListening
                    }
                    hasAcceptedFinalResult = true
                    Log.i("AURA-HOME-MIC", "14. First final result accepted.")
                    speechRecognizer.cancel() // Force terminate recognizer and invalidate session to prevent duplicate callbacks
                    val trimmed = final.trim()
                    _transcription.value = trimmed
                    timeoutJob?.cancel()
                    
                    if (trimmed.isNotEmpty()) {
                        val localCommand = LocalCommandRouter.route(trimmed)
                        if (localCommand != null) {
                            Log.i("AURA-HOME-CMD", "13. Command router called locally: ${localCommand.name}")
                            executeLocalCommand(localCommand)
                        } else {
                            processTextWithBackend(trimmed)
                        }
                    } else {
                        handleError("I didn't hear a command.")
                    }
                },
                onError = { errorMsg ->
                    if (sessionId != currentSessionId) return@startListening
                    timeoutJob?.cancel()
                    Log.i("AURA-HOME-MIC", "17. onError and exact error code: $errorMsg")
                    if (errorMsg == "No match found" || errorMsg == "No speech input") {
                        handleTimeout("Silence timeout")
                    } else {
                        if (errorMsg == "Insufficient permissions") { handleError("Microphone permission is required.") } else { handleError("Voice recognition failed. Please try again.") }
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

    private fun executeLocalCommand(toolCall: ClientToolCall) {
        transitionTo(VoiceState.PROCESSING)
        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            try {
                Log.i("AURA-HOME-CMD", "14. Command executor called locally for ${toolCall.name}")
                val result = deviceCapabilityExecutor.executeAction(toolCall)
                Log.i("AURA-HOME-CMD", "15. Command result: ${result.status}")
                if (result.status == "success") {
                    val msg = result.message ?: "Done."
                    speakResponse(msg)
                } else {
                    handleError("The command could not be completed.")
                }
            } catch (e: Exception) {
                handleError("The command could not be completed.")
            }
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
                            
                            Log.i("AURA-HOME-CMD", "14. Command executor called from backend for ${clientToolCall.name}")
                            val result = deviceCapabilityExecutor.executeAction(clientToolCall)
                            Log.i("AURA-HOME-CMD", "15. Command result: ${result.status}")
                            val resultMap = mutableMapOf<String, Any>()
                            resultMap["status"] = result.status
                            if (result.errorCode != null) resultMap["error_code"] = result.errorCode
                            if (result.message != null) resultMap["message"] = result.message
                            if (result.data != null) resultMap["data"] = result.data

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
        isSessionActive = false
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
            // Optional: Start a brief listening window for followups could go here.
            // For now, return to wake word monitoring.
            startConversationIdleTimer()
        } else {
            transitionTo(VoiceState.COMPLETED)
            managerScope.launch {
                delay(1500)
                if (_voiceState.value == VoiceState.COMPLETED) transitionTo(VoiceState.IDLE)
            }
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
        isSessionActive = false
        Log.i("VoiceSession", "Session forcefully stopped")
        if (_voiceState.value == VoiceState.SPEAKING) {
            transitionTo(VoiceState.BARGE_IN)
        }
        sessionJob?.cancel()
        timeoutJob?.cancel()
        speechRecognizer.cancel()
        textToSpeech.stop()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            transitionTo(VoiceState.CANCELLED)
            managerScope.launch {
                delay(1500)
                if (_voiceState.value == VoiceState.CANCELLED) transitionTo(VoiceState.IDLE)
            }
        }
    }

    private fun handleTimeout(message: String) {
        isSessionActive = false
        assistantCompletionCallback?.invoke()
        assistantCompletionCallback = null
        Log.w("VoiceSession", "Timeout: $message")
        transitionTo(VoiceState.TIMEOUT)
        speechRecognizer.cancel()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            transitionTo(VoiceState.CANCELLED)
            managerScope.launch {
                delay(1500)
                if (_voiceState.value == VoiceState.CANCELLED) transitionTo(VoiceState.IDLE)
            }
        }
    }

    private fun handleError(message: String) {
        isSessionActive = false
        assistantCompletionCallback?.invoke()
        assistantCompletionCallback = null
        Log.e("VoiceSession", "Error: $message")
        _error.value = VoiceError(message)
        transitionTo(VoiceState.ERROR)
        speechRecognizer.cancel()
        textToSpeech.stop()
        if (_handsFreeEnabled.value) {
            transitionTo(VoiceState.WAKE_WORD_MONITORING)
            wakeWordDetector.resume()
        } else {
            managerScope.launch {
                delay(1500)
                if (_voiceState.value == VoiceState.ERROR) transitionTo(VoiceState.IDLE)
            }
        }
    }

    private fun transitionTo(newState: VoiceState) {
        _voiceState.value = newState
    }

    
    fun startCommandListeningFromAssistant(onComplete: () -> Unit) {
        assistantCompletionCallback = onComplete
        
        // Stop wake word logic if it's running
        wakeWordDetector.stop()
        
        // Play activation beep
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            toneGen.startTone(ToneGenerator.TONE_PROP_BEEP, 150)
        } catch (e: Exception) {}
        
        // Start listening immediately
        startListening()
    }

    fun stopSessionFromAssistant() {
        Log.i("VoiceSession", "Assistant session hidden/stopped")
        assistantCompletionCallback?.invoke()
        assistantCompletionCallback = null
        stopSession()
    }

    fun destroy() {
        managerScope.cancel()
        speechRecognizer.destroy()
        textToSpeech.destroy()
        wakeWordDetector.stop()
    }
}
