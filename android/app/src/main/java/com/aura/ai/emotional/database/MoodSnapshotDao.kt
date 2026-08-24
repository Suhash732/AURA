package com.aura.ai.emotional.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodSnapshotDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: MoodSnapshotEntity)

    @Query("SELECT * FROM mood_snapshots ORDER BY timestamp DESC")
    fun getAllSnapshotsFlow(): Flow<List<MoodSnapshotEntity>>
}