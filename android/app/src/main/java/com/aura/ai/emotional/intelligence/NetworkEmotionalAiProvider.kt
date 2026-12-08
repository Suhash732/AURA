package com.aura.ai.emotional.intelligence

import com.aura.ai.network.AuraApiClient
import com.aura.ai.network.EmotionalRequestDto
import com.aura.ai.network.ChatMessageDto
import com.aura.ai.network.ActiveSituationDto
import java.util.UUID

class NetworkEmotionalAiProvider : EmotionalAiProvider {
    override suspend fun generateResponse(context: EmotionalAiContext): Result<EmotionalAiResponse> {
        return try {
            val requestDto = EmotionalRequestDto(
                sessionId = UUID.randomUUID().toString(),
                currentMood = context.currentMood,
                supportMode = context.supportMode.name,
                currentMessage = context.currentUserMessage,
                recentMessages = context.recentConversationMessages.map { msg ->
                    ChatMessageDto(
                        sender = msg.sender.name,
                        text = msg.text,
                        timestamp = msg.timestamp
                    )
                },
                activeSituation = context.activeSituation?.let {
                    ActiveSituationDto(
                        id = it.id,
                        title = it.title,
                        description = it.description,
                        status = it.status,
                        emotionalState = it.emotionalState,
                        supportMode = it.supportMode
                    )
                },
                sessionDurationMs = context.sessionDurationMs,
                previousFollowUps = context.previousAURAFollowUps
            )

            val responseDto = AuraApiClient.apiService.emotionalConverse(requestDto)

            val mappedResponse = EmotionalAiResponse(
                responseText = responseDto.reply,
                detectedEmotion = null,
                situationCategory = null,
                needsClarification = false,
                supportStrategy = responseDto.supportMode,
                situationUpdate = responseDto.situationUpdate?.let {
                    SituationUpdate(
                        title = it.title,
                        description = it.summary,
                        status = it.status,
                        resolutionNotes = null
                    )
                },
                suggestedActions = responseDto.actionItems,
                followUpSuggestion = responseDto.followUp?.suggestedTime,
                confidence = responseDto.situationUpdate?.confidence ?: 1.0f
            )

            Result.success(mappedResponse)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

