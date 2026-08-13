import os

base_dir = r"C:\Users\SUHASH\.gemini\antigravity\scratch\android\app\src\main\java\com\aura\ai"

# 1. Voice Domain Models
domain_dir = os.path.join(base_dir, "domain", "voice")
os.makedirs(domain_dir, exist_ok=True)
with open(os.path.join(domain_dir, "VoiceModels.kt"), "w") as f:
    f.write("""package com.aura.ai.domain.voice

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class VoiceError(
    val message: String,
    val canRetry: Boolean = true
)
""")

# 2. Network Layer
network_dir = os.path.join(base_dir, "network")
os.makedirs(network_dir, exist_ok=True)
with open(os.path.join(network_dir, "AuraApiClient.kt"), "w") as f:
    f.write("""package com.aura.ai.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

// Request DTO matching backend OrchestratorRequest
data class OrchestratorRequestDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("message") val message: String?,
    @SerializedName("tool_results") val toolResults: List<ToolResultInputDto>? = null,
    @SerializedName("metadata") val metadata: Map<String, Any>? = null
)

data class ToolResultInputDto(
    @SerializedName("tool_call_id") val toolCallId: String,
    @SerializedName("name") val name: String,
    @SerializedName("result") val result: Map<String, Any>
)

// Response DTO matching backend OrchestratorResponse
data class OrchestratorResponseDto(
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("response") val response: String?,
    @SerializedName("tool_calls") val toolCalls: List<Map<String, Any>>,
    @SerializedName("status") val status: String,
    @SerializedName("metadata") val metadata: Map<String, Any>?
)

interface AuraApiService {
    @POST("/ai/converse")
    suspend fun converse(@Body request: OrchestratorRequestDto): OrchestratorResponseDto
}

object AuraApiClient {
    // 10.0.2.2 is the Android emulator alias to host machine localhost
    private const val BASE_URL = "http://10.0.2.2:8000"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: AuraApiService = retrofit.create(AuraApiService::class.java)
}
""")

# 3. Voice Wrappers
voice_dir = os.path.join(base_dir, "voice")
os.makedirs(voice_dir, exist_ok=True)
with open(os.path.join(voice_dir, "AuraSpeechRecognizer.kt"), "w") as f:
    f.write("""package com.aura.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class AuraSpeechRecognizer(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null

    fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is not available on this device.")
            return
        }

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error"
                        SpeechRecognizer.ERROR_CLIENT -> "Client side error"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Insufficient permissions"
                        SpeechRecognizer.ERROR_NETWORK -> "Network error"
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Network timeout"
                        SpeechRecognizer.ERROR_NO_MATCH -> "No match found"
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "RecognitionService busy"
                        SpeechRecognizer.ERROR_SERVER -> "Error from server"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech input"
                        else -> "Unknown error"
                    }
                    onError(message)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        onFinalResult(matches[0])
                    } else {
                        onError("No text recognized.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        onPartialResult(matches[0])
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }

        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        speechRecognizer?.stopListening()
    }

    fun destroy() {
        speechRecognizer?.destroy()
        speechRecognizer = null
    }
}
""")

with open(os.path.join(voice_dir, "AuraTextToSpeech.kt"), "w") as f:
    f.write("""package com.aura.ai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class AuraTextToSpeech(context: Context, private val onInitError: (String) -> Unit) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                isInitialized = true
                tts?.language = Locale.US
            } else {
                onInitError("Failed to initialize TextToSpeech.")
            }
        }
    }

    fun speak(text: String, onStart: () -> Unit, onDone: () -> Unit, onError: () -> Unit) {
        if (!isInitialized) {
            onError()
            return
        }

        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                onStart()
            }
            override fun onDone(utteranceId: String?) {
                onDone()
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                onError()
            }
        })

        val utteranceId = "aura_utterance_${System.currentTimeMillis()}"
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        tts?.stop()
    }

    fun destroy() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
""")

print("Domain, Network, and Voice wrappers created.")
