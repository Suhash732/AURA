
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

        return EmotionalAiContext(
            currentUserMessage = latestMessage,
            recentConversationMessages = recentHistory,
            currentMood = currentMood,
            supportMode = com.aura.ai.emotional.model.SupportMode.LISTENING,
            activeSituation = activeSituation,
            sessionDurationMs = System.currentTimeMillis() - sessionStartTime,
            previousAURAFollowUps = false
        )
    }
}
