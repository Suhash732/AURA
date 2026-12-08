package com.aura.wakeword

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class ManualWakeWordEngine(private val context: Context) : WakeWordEngine {

    private var speechRecognizer: SpeechRecognizer? = null
    private var listener: WakeWordEngine.Listener? = null
    private var isListening = false
    private var hasResult = false

    override fun setListener(listener: WakeWordEngine.Listener) {
        this.listener = listener
    }

    override fun startListening() {
        if (isListening) return
        
        try {
            hasResult = false
            
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context)
            
            
            speechRecognizer?.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    isListening = true
                    
                }
                override fun onBeginningOfSpeech() {
                    
                }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    
                }
                
                override fun onError(error: Int) {
                    isListening = false
                    if (hasResult || error == SpeechRecognizer.ERROR_CLIENT) {
                        return 
                    }
                    if (error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT || error == SpeechRecognizer.ERROR_NO_MATCH) {
                        listener?.onTimeout()
                    } else {
                        listener?.onError("Recognizer error code: $error")
                    }
                }

                override fun onResults(results: Bundle?) {
                    isListening = false
                    hasResult = true
                    
                    
                    if (results != null) {
                        
                    }
                    
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (matches != null) {
                        
                    }
                    
                    val text = matches?.firstOrNull { it.isNotBlank() }?.trim() ?: ""
                    
                    
                    
                    if (text.isNotEmpty()) {
                        listener?.onCommandRecognized(text)
                    } else {
                        listener?.onTimeout()
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            }
            
            
            speechRecognizer?.startListening(intent)
            
        } catch (e: Exception) {
            listener?.onError("Failed to start SpeechRecognizer: ${e.message}")
            isListening = false
        }
    }

    override fun stopListening() {
        isListening = false
        try {
            
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            // Ignore
        }
    }

    override fun destroy() {
        stopListening()
        try {
            
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // Ignore
        }
        speechRecognizer = null
    }
}
