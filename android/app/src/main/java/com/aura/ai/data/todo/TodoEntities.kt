package com.aura.ai.data.todo

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "todo_items")
data class TodoItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val date: String, // "YYYY-MM-DD"
    val dueTime: String?, // "HH:MM"
    val isCompleted: Boolean,
    val priority: String, // LOW, MEDIUM, HIGH
    val source: String, // MANUAL, VOICE
    val position: Int,
    val reminderEnabled: Boolean,
    val reminderTime: Long?, // Epoch millis
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?
)
