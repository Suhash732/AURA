package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey val id: String,
    val fact: String,
    val normalizedContent: String,
    val category: String,
    val confidence: Float,
    val source: String,
    val importance: Float,
    val createdAt: Long,
    val updatedAt: Long,
    val isExplicit: Boolean,
    val isDeleted: Boolean,
    val metadataJson: String?
)
