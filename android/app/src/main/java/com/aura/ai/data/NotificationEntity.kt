package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val notificationType: String,
    val priority: String,
    val status: String,
    val createdAt: Long,
    val isRead: Boolean
)
