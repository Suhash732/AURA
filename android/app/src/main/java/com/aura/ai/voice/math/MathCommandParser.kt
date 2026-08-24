package com.aura.ai.voice.math

import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.math.MathModuleRegistry
import com.aura.ai.device.math.parser.NumberWordParser
import android.util.Log

class MathCommandParser(private val registry: MathModuleRegistry) {

    companion object {
        const val TAG = "MathCommandParser"
    }

    /**
     * Tries to parse the transcript into a mathematical tool call.
     * Returns null if no mathematical intent is confidently detected.
     */
    fun parse(transcript: String): ClientToolCall? {
        // Reject educational / conceptual queries
        val lowerTranscript = transcript.lowercase()
        if (isConceptualQuery(lowerTranscript)) {
            Log.d(TAG, "Rejected conceptual query: $transcript")
            return null
        }

        // Normalize the transcript
        val normalized = normalizeTranscript(lowerTranscript)

        // Try each registered module
        for (module in registry.getModules()) {
            val parseResult = module.parse(normalized)
            if (parseResult != null) {
                Log.d(TAG, "Matched math module: ${module.moduleId} for transcript: $transcript")
                return ClientToolCall(
                    id = java.util.UUID.randomUUID().toString(),
                    name = "ANDROID_CALCULATOR",
                    arguments = mapOf(
                        "moduleId" to module.moduleId,
                        "parseResult" to parseResult
                    )
                )
            }
        }

        return null
    }

    private fun isConceptualQuery(text: String): Boolean {
        val conceptPhrases = listOf(
            "what is mathematics", "history of", "explain ", "teach me ",
            "tell me about ", "why is ", "what does ", " mean"
        )
        for (phrase in conceptPhrases) {
            if (text.contains(phrase)) return true
        }
        
        // Also if it lacks any math operators or numbers, it's likely not a math query.
        // We will let the modules decide, but the above heuristic catches the explicit negatives.
        return false
    }

    private fun normalizeTranscript(text: String): String {
        var normalized = text

        // Strip polite framing
        normalized = normalized.replace(Regex("^(can you )?(please )?(calculate|solve|find|compute|tell me|what is|whats|what's|what do i get if i) "), "")

        // Normalize numbers ("twenty five" -> "25")
        normalized = NumberWordParser.normalizeNumbers(normalized)

        // Normalize operators
        normalized = normalized.replace(" multiplied by ", " * ")
        normalized = normalized.replace(" times ", " * ")
        normalized = normalized.replace(" divided by ", " / ")
        normalized = normalized.replace(" over ", " / ")
        normalized = normalized.replace(" plus ", " + ")
        normalized = normalized.replace(" added to ", " + ")
        normalized = normalized.replace(" minus ", " - ")
        normalized = normalized.replace(" modulo ", " mod ")
        normalized = normalized.replace(" remainder when ", " ") // simplified handling 
        normalized = normalized.replace(" to the power of ", " ^ ")
        normalized = normalized.replace(" raised to ", " ^ ")
        normalized = normalized.replace(" squared", " ^ 2")
        normalized = normalized.replace(" cubed", " ^ 3")
        normalized = normalized.replace(" percent", "%")
        normalized = normalized.replace(" square root of ", " sqrt ")
        normalized = normalized.replace(" cube root of ", " cbrt ") // if supported
        normalized = normalized.replace(" equals ", " = ")

        return normalized.trim()
    }
}