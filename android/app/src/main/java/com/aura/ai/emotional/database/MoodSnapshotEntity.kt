package com.aura.ai.emotional.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mood_snapshots")
data class MoodSnapshotEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val mood: String,
    val intensity: Int,
    val source: String,
    val sessionId: String?,
    val notes: String?
)