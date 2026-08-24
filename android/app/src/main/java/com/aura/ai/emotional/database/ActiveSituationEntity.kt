package com.aura.ai.emotional.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "active_situations")
data class ActiveSituationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val status: String,
    val emotionalState: String,
    val supportMode: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val lastDiscussedAt: Long,
    val followUpAt: Long?,
    val resolutionNotes: String?
)