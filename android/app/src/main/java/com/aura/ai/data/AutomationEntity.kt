package com.aura.ai.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
    val enabled: Boolean,
    val triggerType: String,
    val triggerConfig: String,
    val actionCapabilityId: String,
    val actionArguments: String,
    val status: String,
    val nextRunAt: String?,
    val lastRunAt: String?,
    val lastResult: String?,
    val runCount: Int,
    val failureCount: Int,
    val executionState: String
)
