package com.aura.ai.emotional.context

import com.aura.ai.emotional.model.MoodState

data class EmotionalContext(
    val topic: String?,
    val problem: String?,
    val peopleInvolved: List<String>,
    val emotion: MoodState,
    val emotionIntensity: Int,
    val desiredOutcome: String?,
    val immediateNeed: String?,
    val potentialAction: String?
)

class EmotionalContextEngine {
    private var currentContext: EmotionalContext? = null

    fun extractContext(userInput: String, currentMood: MoodState): EmotionalContext {
        val lowerInput = userInput.lowercase()
        val topic = when {
            lowerInput.contains("work") || lowerInput.contains("manager") -> "Work"
            lowerInput.contains("exam") || lowerInput.contains("study") -> "Study"
            lowerInput.contains("friend") || lowerInput.contains("relationship") -> "Relationship"
            else -> currentContext?.topic ?: "General"
        }
        
        val problem = when {
            lowerInput.contains("criticiz") -> "Manager criticism"
            lowerInput.contains("fail") -> "Fear of failing"
            else -> currentContext?.problem ?: userInput
        }

        val updatedContext = EmotionalContext(
            topic = topic,
            problem = problem,
            peopleInvolved = currentContext?.peopleInvolved ?: emptyList(),
            emotion = currentMood,
            emotionIntensity = 8,
            desiredOutcome = currentContext?.desiredOutcome,
            immediateNeed = currentContext?.immediateNeed ?: "Support",
            potentialAction = currentContext?.potentialAction
        )
        
        currentContext = updatedContext
        return updatedContext
    }
    
    fun clear() {
        currentContext = null
    }
}