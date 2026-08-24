package com.aura.ai.emotional.conversation

import com.aura.ai.emotional.repository.EmotionalRepository
import com.aura.ai.emotional.model.SupportMode
import com.aura.ai.emotional.database.EmotionalSessionEntity
import java.util.UUID

class EmotionalSessionManager(
    private val repository: EmotionalRepository
) {
    suspend fun getOrCreateActiveSession(initialMood: String): EmotionalSessionEntity {
        val active = repository.getActiveSession()
        if (active != null) return active
        
        val newSession = EmotionalSessionEntity(
            id = UUID.randomUUID().toString(),
            startedAt = System.currentTimeMillis(),
            endedAt = null,
            moodAtStart = initialMood,
            currentMood = initialMood,
            supportMode = null,
            summary = null,
            userRequestedFollowUp = false,
            isActive = true,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        repository.saveSession(newSession)
        return newSession
    }

    suspend fun updateSessionMood(sessionId: String, newMood: String) {
        val session = repository.getActiveSession()
        if (session != null && session.id == sessionId) {
            repository.saveSession(session.copy(
                currentMood = newMood, 
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    suspend fun updateSupportMode(sessionId: String, mode: SupportMode) {
        val session = repository.getActiveSession()
        if (session != null && session.id == sessionId) {
            repository.saveSession(session.copy(
                supportMode = mode.name,
                updatedAt = System.currentTimeMillis()
            ))
        }
    }

    suspend fun endSession(sessionId: String, summary: String?) {
        repository.endSession(sessionId, summary)
    }

    suspend fun getMostRecentSituation(): com.aura.ai.emotional.database.ActiveSituationEntity? {
        return repository.getMostRecentActiveSituation()
    }

    suspend fun saveSituationUpdate(update: com.aura.ai.emotional.intelligence.SituationUpdate, currentMood: String) {
        val existing = getMostRecentSituation()
        val now = System.currentTimeMillis()
        
        if (existing != null && existing.title == update.title) {
            repository.updateActiveSituation(existing.copy(
                description = update.description ?: existing.description,
                status = update.status ?: existing.status,
                emotionalState = currentMood,
                updatedAt = now,
                lastDiscussedAt = now,
                resolutionNotes = update.resolutionNotes ?: existing.resolutionNotes
            ))
        } else if (update.title != null) {
            val newSituation = com.aura.ai.emotional.database.ActiveSituationEntity(
                id = java.util.UUID.randomUUID().toString(),
                title = update.title,
                description = update.description ?: "",
                status = update.status ?: "ACTIVE",
                emotionalState = currentMood,
                supportMode = null,
                createdAt = now,
                updatedAt = now,
                lastDiscussedAt = now,
                followUpAt = null,
                resolutionNotes = update.resolutionNotes
            )
            repository.saveActiveSituation(newSituation)
        }
    }
}