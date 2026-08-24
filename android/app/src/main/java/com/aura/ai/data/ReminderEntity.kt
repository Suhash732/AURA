package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey
    val id: String,
    val memoryId: String?,
    val title: String,
    val triggerAtEpochMillis: Long,
    val nextTriggerAtEpochMillis: Long,
    val timezoneId: String,
    val repeatType: String,
    val repeatInterval: Int,
    val dayOfWeek: Int?, // 1=Mon..7=Sun
    val dayOfMonth: Int?, // 1..31
    val monthOfYear: Int?, // 1..12
    val originalDateText: String?,
    val originalTimeText: String?,
    val status: String, // ACTIVE, CANCELLED, COMPLETED
    val createdAt: Long,
    val updatedAt: Long
)
