package com.aura.ai.voice.wake

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.aura.ai.voice.AuraSpeechRecognizer

class AndroidSpeechWakeWordDetector(private val context: Context) : WakeWordDetector {

    private var listener: WakeWordDetector.Listener? = null
    private var isMonitoring = false
    private var restartScheduled = false
    private var speechRecognizer: AuraSpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    
    // Controlled fuzzy matching variations
    private val validVariations = listOf(
        "hey aura",
        "hey auro",
        "hey ara",
        "hey orra",
        "hey yara",
        "yara",
        "ara",
        "auro",
        "aura"
    )

    override fun setListener(listener: WakeWordDetector.Listener?) {
        this.listener = listener
    }

    override fun start() {
        if (isMonitoring) return
        isMonitoring = true
        Log.i("AURA_VOICE", "Wake-word monitoring started using SpeechRecognizer")
        startListeningCycle()
    }

    private fun startListeningCycle() {
        if (!isMonitoring) return
        
        speechRecognizer?.destroy()
        speechRecognizer = AuraSpeechRecognizer(context)

        speechRecognizer?.startListening(
            onPartialResult = { partial ->
                Log.d("AURA_VOICE", "PARTIAL_TRANSCRIPT: \"$partial\"")
                processTranscript(partial)
            },
            onFinalResult = { final ->
                Log.d("AURA_VOICE", "FINAL_TRANSCRIPT: \"$final\"")
                if (isMonitoring && !processTranscript(final)) {
                    // Safe restart on final result if not matched
                    scheduleRestart()
                }
            },
            onError = { error ->
                Log.e("AURA_VOICE", "Wake-word recognition error: $error")
                if (isMonitoring) {
                    speechRecognizer?.destroy()
                    speechRecognizer = null
                    scheduleRestart()
                }
            }
        )
    }

    private fun scheduleRestart() {
        if (!isMonitoring) return
        if (restartScheduled) return
        
        restartScheduled = true
        Log.i("AURA_VOICE_PIPELINE", "scheduling recognizer recovery")
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            restartScheduled = false
            if (isMonitoring) {
                Log.i("AURA_VOICE_PIPELINE", "executing recognizer recovery")
                Log.d("AURA_VOICE", "Restarting wake-word recognizer cycle")
                startListeningCycle()
            }
        }, 500)
    }

    /**
     * Processes the transcript for the wake word.
     * Returns true if wake word detected, false otherwise.
     */
    private fun processTranscript(transcript: String): Boolean {
        if (transcript.isBlank()) return false
        
        val normalized = normalizeTranscript(transcript)
        Log.d("AURA_VOICE", "NORMALIZED_TRANSCRIPT: \"$normalized\"")

        for (variant in validVariations) {
            val normalizedVariant = normalizeTranscript(variant)
            // Check if transcript equals variant or starts with variant + space
            if (normalized == normalizedVariant || normalized.startsWith("$normalizedVariant ")) {
                Log.i("AURA_VOICE", "WAKE_WORD: DETECTED (Matched variant: '$variant')")
                
                // Stop monitoring immediately
                stopInternal()
                
                // Extract command portion if any
                val commandPortion = extractCommand(normalized, normalizedVariant)
                if (commandPortion.isNotBlank()) {
                    Log.i("AURA_VOICE", "EXTRACTED COMMAND: \"$commandPortion\"")
                    listener?.onWakeWordDetected(commandPortion)
                } else {
                    listener?.onWakeWordDetected(null)
                }
                return true
            }
        }
        return false
    }

    private fun normalizeTranscript(transcript: String): String {
        return transcript
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), "") // Remove punctuation
            .replace(Regex("\\s+"), " ") // Collapse whitespace
            .trim()
    }

    private fun extractCommand(normalizedTranscript: String, normalizedVariant: String): String {
        if (normalizedTranscript.length <= normalizedVariant.length) return ""
        val remaining = normalizedTranscript.substring(normalizedVariant.length).trim()
        return remaining
    }

    private fun stopInternal() {
        isMonitoring = false
        restartScheduled = false
        handler.removeCallbacksAndMessages(null)
        speechRecognizer?.stopListening()
        speechRecognizer?.destroy()
        speechRecognizer = null
        Log.i("AURA_VOICE", "Wake-word monitoring stopped")
    }

    override fun stop() {
        stopInternal()
    }

    override fun pause() {
        stopInternal()
    }

    override fun resume() {
        if (!isMonitoring) {
            start()
        }
    }

    override fun isRunning(): Boolean = isMonitoring
}