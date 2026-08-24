package com.aura.ai.emotional.intelligence
class NetworkEmotionalAiProvider : EmotionalAiProvider {
    override suspend fun generateResponse(context: EmotionalAiContext): Result<EmotionalAiResponse> {
        return Result.success(
            EmotionalAiResponse(
                responseText = "Mocked response",
                detectedEmotion = "calm",
                situationCategory = "None",
                needsClarification = false,
                supportStrategy = "None",
                situationUpdate = null,
                suggestedActions = emptyList(),
                followUpSuggestion = null,
                confidence = 1.0f
            )
        )
    }
}
