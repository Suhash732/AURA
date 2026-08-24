package com.aura.ai.emotional.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "emotional_sessions")
data class EmotionalSessionEntity(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val endedAt: Long?,
    val moodAtStart: String,
    val currentMood: String,
    val supportMode: String?,
    val summary: String?,
    val userRequestedFollowUp: Boolean,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)