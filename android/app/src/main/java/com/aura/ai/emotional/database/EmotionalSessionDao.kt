package com.aura.ai.emotional.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface EmotionalSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: EmotionalSessionEntity)

    @Update
    suspend fun update(session: EmotionalSessionEntity)

    @Query("SELECT * FROM emotional_sessions WHERE id = :id")
    suspend fun getSessionById(id: String): EmotionalSessionEntity?

    @Query("SELECT * FROM emotional_sessions WHERE isActive = 1 ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSession(): EmotionalSessionEntity?
    
    @Query("SELECT * FROM emotional_sessions ORDER BY startedAt DESC")
    fun getAllSessionsFlow(): Flow<List<EmotionalSessionEntity>>
}