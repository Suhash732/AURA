package com.aura.ai.data.productivity

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "productivity_goals")
data class ProductivityGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val targetValue: Long,
    val currentValue: Long,
    val unit: String?,
    val deadline: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?,
    val status: String,
    val priority: String,
    val archived: Boolean,
    val category: String,
    val measurementType: String,
    val direction: String,
    val startingValue: Long
)

@Entity(tableName = "productivity_goal_contributions")
data class GoalContributionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val amount: Long,
    val timestamp: Long,
    val localDate: String, // format YYYY-MM-DD
    val description: String?,
    val source: String,
    val status: String,
    val createdAt: Long
)

@Entity(tableName = "productivity_habits")
data class ProductivityHabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val frequencyType: String, // DAILY, WEEKLY, CUSTOM
    val schedule: String?, // For custom: "1,3,5" (Mon,Wed,Fri) or "3_times_week"
    val createdAt: Long,
    val updatedAt: Long,
    val startDate: Long,
    val endDate: Long?,
    val status: String,
    val reminderEnabled: Boolean,
    val reminderTime: String?, // e.g., "09:00"
    val color: String?
)

@Entity(tableName = "productivity_habit_completions")
data class HabitCompletionEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val completionDate: String, // Local date "YYYY-MM-DD"
    val timestamp: Long,
    val quantity: Long,
    val note: String?,
    val source: String,
    val status: String, // ACTIVE, REVERSED
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "productivity_milestone_events")
data class MilestoneEventEntity(
    @PrimaryKey val id: String,
    val entityId: String, // Goal ID or Habit ID
    val entityType: String, // "GOAL", "HABIT"
    val milestoneType: String, // e.g., "7_DAY_STREAK", "GOAL_50_PERCENT"
    val milestoneValue: Long,
    val timestamp: Long,
    val acknowledged: Boolean
)