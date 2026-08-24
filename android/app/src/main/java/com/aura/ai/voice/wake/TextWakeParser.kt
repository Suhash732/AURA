package com.aura.ai.voice.wake

object TextWakeParser {
    
    /**
     * Determines whether the provided text strictly represents the wake phrase.
     * 
     * Allowed:
     * - "Hey AURA"
     * - "hey aura"
     * - "Hey Aura!"
     * - "  hey aura  "
     * 
     * Disallowed (returns false):
     * - "Hey Aura set a reminder" (contains additional command text)
     * - "Tell me about Aura"
     * - "Hello Aura"
     */
    fun isWakePhrase(input: String): Boolean {
        val trimmed = input.trim()
        
        // Remove trailing punctuation like ! or .
        val sanitized = trimmed.replace(Regex("[!.,?]+$"), "").trim()
        
        // Convert to lowercase and normalize spaces
        val normalized = sanitized.lowercase().replace(Regex("\\s+"), " ")
        
        return normalized == "hey aura" || normalized == "heyaura"
    }
}
