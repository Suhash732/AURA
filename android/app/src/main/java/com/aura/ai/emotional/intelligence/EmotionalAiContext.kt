package com.aura.ai.emotional.intelligence

import com.aura.ai.emotional.database.ActiveSituationEntity
import com.aura.ai.ui.emotional.ChatMessage
import com.aura.ai.emotional.model.SupportMode

data class EmotionalAiContext(
    val currentUserMessage: String,
    val recentConversationMessages: List<ChatMessage>,
    val currentMood: String,
    val supportMode: SupportMode,
    val activeSituation: ActiveSituationEntity?,
    val sessionDurationMs: Long,
    val previousAURAFollowUps: Boolean
)

