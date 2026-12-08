package com.aura.ai.emotional.intelligence

import com.aura.ai.emotional.database.ActiveSituationEntity
import com.aura.ai.ui.emotional.ChatMessage
import com.aura.ai.ui.emotional.CompanionMode
import com.aura.ai.ui.emotional.Sender
import com.aura.ai.network.NetworkErrorClassifier
import android.util.Log

sealed class IntelligenceResult {
    data class Success(
        val text: String,
        val situationUpdate: SituationUpdate?
    ) : IntelligenceResult()

    data class Failure(
        val error: Throwable,
        val errorCategory: com.aura.ai.network.NetworkErrorCategory,
        val retryable: Boolean = true
    ) : IntelligenceResult()

    data object EmptyResponse : IntelligenceResult()
}

class EmotionalIntelligenceEngine {
    
    // Switch to Production Network AI Provider
    private val aiProvider: EmotionalAiProvider = NetworkEmotionalAiProvider()
    private val contextBuilder = EmotionalContextBuilder()
    
    suspend fun generateResponse(
        requestId: String,
        userMessage: String,
        history: List<ChatMessage>,
        currentMood: String,
        supportMode: CompanionMode,
        activeSituation: ActiveSituationEntity?,
        sessionStartTime: Long
    ): IntelligenceResult {
        
        Log.d("EmotionalCompanion", "[$requestId] request started: building context")
        // 1. Build Context
        val context = contextBuilder.buildContext(
            userMessage, 
            history, 
            currentMood, 
            supportMode, 
            activeSituation, 
            sessionStartTime
        )
        
        Log.d("EmotionalCompanion", "[$requestId] HTTP request sent to backend")
        // 2. Call AI Provider
        val result = aiProvider.generateResponse(context)
        
        return result.fold(
            onSuccess = { response ->
                Log.d("EmotionalCompanion", "[$requestId] HTTP response received and parsed successfully")
                if (response.responseText.isBlank()) {
                    Log.d("EmotionalCompanion", "[$requestId] response completed with empty payload")
                    IntelligenceResult.EmptyResponse
                } else {
                    // 3. Prevent Repetition
                    val lastAuraMessage = history.lastOrNull { it.sender == Sender.AURA }?.text
                    if (lastAuraMessage != null && isTooSimilar(lastAuraMessage, response.responseText)) {
                        Log.d("EmotionalCompanion", "[$requestId] response completed with modified repetition")
                        IntelligenceResult.Success(
                            "I want to make sure I'm really understanding. " + response.responseText,
                            response.situationUpdate
                        )
                    } else {
                        Log.d("EmotionalCompanion", "[$requestId] response completed successfully")
                        IntelligenceResult.Success(
                            response.responseText,
                            response.situationUpdate
                        )
                    }
                }
            },
            onFailure = { error ->
                val category = NetworkErrorClassifier.classify(error)
                Log.e("EmotionalCompanion", "[$requestId] request failed. Category: $category, Exception: ${error.javaClass.simpleName}")
                IntelligenceResult.Failure(error, category)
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
