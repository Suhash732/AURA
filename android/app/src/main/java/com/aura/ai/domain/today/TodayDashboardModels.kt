package com.aura.ai.domain.today

import java.time.LocalDate

data class TodayDashboardState(
    val currentDate: LocalDate = LocalDate.now(),
    val greeting: String = "",
    val dateString: String = "",
    val isLoading: Boolean = true,
    val error: String? = null,
    
    val tasks: List<TodayTaskUiModel> = emptyList(),
    val reminders: List<TodayReminderUiModel> = emptyList(),
    val habits: List<TodayHabitUiModel> = emptyList(),
    val goals: List<TodayGoalUiModel> = emptyList(),
    val financeSummary: TodayFinanceUiModel? = null,
    
    val overallProgressPercentage: Int = 0,
    val progressLabel: String = "",
    val priorityMessage: String? = null
)

data class TodayTaskUiModel(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val dueAtText: String?,
    val isOverdue: Boolean,
    val priority: String, // "HIGH", "MEDIUM", "LOW"
    val dueAtEpochMillis: Long?
)

data class TodayReminderUiModel(
    val id: String,
    val title: String,
    val timeText: String,
    val epochMillis: Long
)

data class TodayHabitUiModel(
    val id: String,
    val name: String,
    val scheduleText: String,
    val isCompletedToday: Boolean,
    val currentStreak: Int,
    val bestStreak: Int,
    val isStreakAtRisk: Boolean
)

data class TodayGoalUiModel(
    val id: String,
    val title: String,
    val category: String,
    val progressText: String,
    val percentage: Int,
    val remainingText: String,
    val hasRecentActivity: Boolean
)

data class TodayFinanceUiModel(
    val spentToday: Long,
    val incomeToday: Long,
    val periodRemaining: Long,
    val topCategory: String?,
    val topCategoryAmount: Long?
)
