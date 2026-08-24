
package com.aura.ai.emotional.intelligence

import com.aura.ai.emotional.database.ActiveSituationEntity
import com.aura.ai.ui.emotional.ChatMessage
import com.aura.ai.ui.emotional.CompanionMode
import com.aura.ai.ui.emotional.Sender

sealed class IntelligenceResult {
    data class Success(
        val text: String,
        val situationUpdate: SituationUpdate?
    ) : IntelligenceResult()

    data class Failure(
        val error: Throwable,
        val retryable: Boolean = true
    ) : IntelligenceResult()

    data object EmptyResponse : IntelligenceResult()
}

class EmotionalIntelligenceEngine {
    
    // Switch to Production Network AI Provider
    private val aiProvider: EmotionalAiProvider = NetworkEmotionalAiProvider()
    private val contextBuilder = EmotionalContextBuilder()
    
    suspend fun generateResponse(
        userMessage: String,
        history: List<ChatMessage>,
        currentMood: String,
        supportMode: CompanionMode,
        activeSituation: ActiveSituationEntity?,
        sessionStartTime: Long
    ): IntelligenceResult {
        
        // 1. Build Context
        val context = contextBuilder.buildContext(
            userMessage, 
            history, 
            currentMood, 
            supportMode, 
            activeSituation, 
            sessionStartTime
        )
        
        // 2. Call AI Provider
        val result = aiProvider.generateResponse(context)
        
        return result.fold(
            onSuccess = { response ->
                if (response.responseText.isBlank()) {
                    IntelligenceResult.EmptyResponse
                } else {
                    // 3. Prevent Repetition
                    val lastAuraMessage = history.lastOrNull { it.sender == Sender.AURA }?.text
                    if (lastAuraMessage != null && isTooSimilar(lastAuraMessage, response.responseText)) {
                        IntelligenceResult.Success(
                            "I want to make sure I'm really understanding. " + response.responseText,
                            response.situationUpdate
                        )
                    } else {
                        IntelligenceResult.Success(
                            response.responseText,
                            response.situationUpdate
                        )
                    }
                }
            },
            onFailure = { error ->
                IntelligenceResult.Failure(error)
            }
        )
    }

    private fun isTooSimilar(msg1: String, msg2: String): Boolean {
        if (msg1 == msg2) return true
        val words1 = msg1.split(" ").toSet()
        val words2 = msg2.split(" ").toSet()
        val intersection = words1.intersect(words2).size
        val maxWords = maxOf(words1.size, words2.size)
        if (maxWords == 0) return false
        return (intersection.toFloat() / maxWords) > 0.8f
    }
}
