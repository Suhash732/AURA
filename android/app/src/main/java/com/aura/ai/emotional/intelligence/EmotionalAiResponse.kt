package com.aura.ai.emotional.intelligence

data class EmotionalAiResponse(
    val responseText: String,
    val detectedEmotion: String?,
    val situationCategory: String?,
    val needsClarification: Boolean,
    val supportStrategy: String,
    val situationUpdate: SituationUpdate?,
    val suggestedActions: List<String>?,
    val followUpSuggestion: Long?, // Timestamp if suggested
    val confidence: Float
)

data class SituationUpdate(
    val title: String?,
    val description: String?,
    val status: String?,
    val resolutionNotes: String?
)
