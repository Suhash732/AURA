package com.aura.ai.emotional.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ActiveSituationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(situation: ActiveSituationEntity)

    @Update
    suspend fun update(situation: ActiveSituationEntity)

    @Query("SELECT * FROM active_situations WHERE id = :id")
    suspend fun getSituationById(id: String): ActiveSituationEntity?

    @Query("SELECT * FROM active_situations WHERE status IN ('ACTIVE', 'IMPROVING', 'PAUSED') ORDER BY updatedAt DESC")
    fun getActiveSituationsFlow(): Flow<List<ActiveSituationEntity>>

    @Query("SELECT * FROM active_situations WHERE status IN ('ACTIVE', 'IMPROVING', 'PAUSED') ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getMostRecentActiveSituation(): ActiveSituationEntity?
}