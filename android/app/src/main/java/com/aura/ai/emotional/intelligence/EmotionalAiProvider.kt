package com.aura.ai.emotional.intelligence

interface EmotionalAiProvider {
    suspend fun generateResponse(context: EmotionalAiContext): Result<EmotionalAiResponse>
}