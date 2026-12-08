package com.aura.ai.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import java.util.Locale

class AuraSpeechRecognizer(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var currentSessionId: Int = 0

    fun startListening(
        onPartialResult: (String) -> Unit,
        onFinalResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition is not available on this device.")
            return
        }

        // 1. Terminate previous active session safely and destroy recognizer
        cancel()
        destroy()

        // 2. Increment session identifier
        currentSessionId++
        val sessionId = currentSessionId
        Log.i("AuraSpeechRecognizer", "Starting new listening session: $sessionId")

        // 3. Create exactly one new recognizer
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                private fun isValidSession(): Boolean {
                    if (sessionId != currentSessionId) {
                        Log.w("AuraSpeechRecognizer", "Stale callback from session $sessionId ignored (current is $currentSessionId)")
                        return false
                    }
                    return true
                }

                override fun onReadyForSpeech(params: Bundle?) {
                    if (isValidSession()) Log.d("AuraSpeechRecognizer", "onReadyForSpeech")
                }
                override fun onBeginningOfSpeech() {
                    if (isValidSession()) Log.d("AuraSpeechRecognizer", "onBeginningOfSpeech")
                }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    if (isValidSession()) Log.d("AuraSpeechRecognizer", "onEndOfSpeech")
                }

                override fun onError(error: Int) {
                    if (!isValidSession()) return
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
                        else -> "Unknown error ($error)"
                    }
                    Log.e("AuraSpeechRecognizer", "Session $sessionId Error: $message")
                    onError(message)
                }

                override fun onResults(results: Bundle?) {
                    if (!isValidSession()) return
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        onFinalResult(matches[0])
                    } else {
                        onError("No text recognized.")
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (!isValidSession()) return
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        onPartialResult(matches[0])
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        // 4. Configure recognition intent with Language
        val locale = Locale.getDefault().toLanguageTag()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale)
        }

        // 5. Start recognition
        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        Log.i("AuraSpeechRecognizer", "stopListening (session $currentSessionId)")
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.e("AuraSpeechRecognizer", "Error stopping listening", e)
        }
    }
    
    fun cancel() {
        Log.i("AuraSpeechRecognizer", "cancel (session $currentSessionId)")
        try {
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            Log.e("AuraSpeechRecognizer", "Error canceling listening", e)
        }
    }

    fun destroy() {
        Log.i("AuraSpeechRecognizer", "destroy (session $currentSessionId)")
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.e("AuraSpeechRecognizer", "Error destroying recognizer", e)
        }
        speechRecognizer = null
    }
}
