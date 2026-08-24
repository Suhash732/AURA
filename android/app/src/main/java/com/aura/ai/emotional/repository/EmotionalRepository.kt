package com.aura.ai.emotional.repository

import com.aura.ai.emotional.database.ActiveSituationDao
import com.aura.ai.emotional.database.ActiveSituationEntity
import com.aura.ai.emotional.database.EmotionalSessionDao
import com.aura.ai.emotional.database.EmotionalSessionEntity
import com.aura.ai.emotional.database.MoodSnapshotDao
import com.aura.ai.emotional.database.MoodSnapshotEntity
import kotlinx.coroutines.flow.Flow

class EmotionalRepository(
    private val sessionDao: EmotionalSessionDao,
    private val moodDao: MoodSnapshotDao,
    private val situationDao: ActiveSituationDao
) {
    suspend fun saveSession(session: EmotionalSessionEntity) = sessionDao.insert(session)
    suspend fun getActiveSession() = sessionDao.getActiveSession()
    suspend fun endSession(id: String, summary: String?) {
        val session = sessionDao.getSessionById(id)
        if (session != null) {
            sessionDao.update(session.copy(isActive = false, endedAt = System.currentTimeMillis(), summary = summary))
        }
    }
    
    suspend fun saveMoodSnapshot(snapshot: MoodSnapshotEntity) = moodDao.insert(snapshot)
    fun getAllMoodSnapshots() = moodDao.getAllSnapshotsFlow()
    
    suspend fun saveActiveSituation(situation: ActiveSituationEntity) = situationDao.insert(situation)
    suspend fun updateActiveSituation(situation: ActiveSituationEntity) = situationDao.update(situation)
    fun getActiveSituations() = situationDao.getActiveSituationsFlow()
    suspend fun getMostRecentActiveSituation() = situationDao.getMostRecentActiveSituation()
}