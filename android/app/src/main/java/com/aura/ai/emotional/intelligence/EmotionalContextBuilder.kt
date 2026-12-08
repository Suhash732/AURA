package com.aura.ai.emotional.intelligence

import com.aura.ai.emotional.database.ActiveSituationEntity
import com.aura.ai.ui.emotional.ChatMessage
import com.aura.ai.ui.emotional.CompanionMode
import com.aura.ai.ui.emotional.Sender

class EmotionalContextBuilder {

    fun buildContext(
        latestMessage: String,
        history: List<ChatMessage>,
        currentMood: String,
        supportMode: CompanionMode,
        activeSituation: ActiveSituationEntity?,
        sessionStartTime: Long
    ): EmotionalAiContext {
        // Exclude the current user message from history if it's the last one
        val filteredHistory = if (history.isNotEmpty() && history.last().sender == Sender.USER && history.last().text == latestMessage) {
            history.dropLast(1)
        } else {
            history
        }
        
        // Filter out system messages and get recent history (last 10 turns)
        val recentHistory = filteredHistory
            .filter { it.sender != Sender.SYSTEM }
            .takeLast(10)

        val mappedSupportMode = when (supportMode) {
            CompanionMode.PROBLEM_SOLVING -> com.aura.ai.emotional.model.SupportMode.PROBLEM_SOLVING
            CompanionMode.PLANNING -> com.aura.ai.emotional.model.SupportMode.ACTION_PLANNING
            CompanionMode.SUPPORTIVE -> com.aura.ai.emotional.model.SupportMode.EMOTIONAL_SUPPORT
            else -> com.aura.ai.emotional.model.SupportMode.LISTENING
        }

        return EmotionalAiContext(
            currentUserMessage = latestMessage,
            recentConversationMessages = recentHistory,
            currentMood = currentMood,
            supportMode = mappedSupportMode,
            activeSituation = activeSituation,
            sessionDurationMs = System.currentTimeMillis() - sessionStartTime,
            previousAURAFollowUps = false
        )
    }
}
