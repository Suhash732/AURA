package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String?,
    val status: String,
    val targetValue: Float?,
    val currentValue: Float,
    val unit: String?,
    val deadline: String?
)
