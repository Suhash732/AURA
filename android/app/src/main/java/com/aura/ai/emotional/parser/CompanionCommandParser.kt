package com.aura.ai.emotional.parser

import com.aura.ai.device.ClientToolCall
import java.util.UUID

object CompanionCommandParser {
    fun parse(originalText: String, lowerText: String): ClientToolCall? {
        val emotionalKeywords = listOf(
            "i'm stressed", "i am stressed", 
            "i'm sad", "i am sad",
            "i'm lonely", "i am lonely", "i feel lonely",
            "i'm anxious", "i am anxious", "i feel anxious",
            "i'm overwhelmed", "i am overwhelmed",
            "i'm having a bad day", "had a bad day",
            "i need someone to talk to", "can i talk to you",
            "i need advice", "i want advice"
        )
        
        val exclusionKeywords = listOf(
            "remind me", "calculate", "navigate", "alarm", "calendar", "memory", "open"
        )
        
        if (exclusionKeywords.any { lowerText.contains(it) }) {
            return null
        }
        
        if (emotionalKeywords.any { lowerText.contains(it) }) {
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_EMOTIONAL_COMPANION",
                arguments = mapOf("transcription" to originalText)
            )
        }
        
        return null
    }
}