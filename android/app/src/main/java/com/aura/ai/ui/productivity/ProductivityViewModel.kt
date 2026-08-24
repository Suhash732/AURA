package com.aura.ai.ui.productivity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.productivity.ProductivityGoalEntity
import com.aura.ai.data.productivity.ProductivityHabitEntity
import com.aura.ai.data.productivity.ProductivityRepository
import com.aura.ai.data.productivity.GoalContributionEntity
import com.aura.ai.data.productivity.HabitCompletionEntity
import com.aura.ai.domain.productivity.GoalEngine
import com.aura.ai.domain.productivity.StreakEngine
import com.aura.ai.domain.productivity.GoalCalculationResult
import com.aura.ai.domain.productivity.HabitCalculationResult
import com.aura.ai.domain.productivity.MilestoneEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.util.UUID

data class GoalWithProgress(
    val goal: ProductivityGoalEntity,
    val result: GoalCalculationResult,
    val contributions: List<GoalContributionEntity>
)

data class HabitWithProgress(
    val habit: ProductivityHabitEntity,
    val result: HabitCalculationResult,
    val history: List<HabitCompletionEntity>
)

data class ProductivityUiState(
    val isLoading: Boolean = true,
    val goals: List<GoalWithProgress> = emptyList(),
    val habits: List<HabitWithProgress> = emptyList()
)

class ProductivityViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = ProductivityRepository(db.productivityDao())

    private val _uiState = MutableStateFlow(ProductivityUiState())
    val uiState: StateFlow<ProductivityUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            repository.getActiveGoals().collectLatest { goals ->
                val goalsWithProgress = goals.map { goal ->
                    val contributions = repository.getContributionsForGoalSync(goal.id)
                    val result = GoalEngine.calculate(goal, contributions, System.currentTimeMillis())
                    GoalWithProgress(goal, result, contributions)
                }
                
                repository.getActiveHabits().collectLatest { habits ->
                    val habitsWithProgress = habits.map { habit ->
                        val completions = repository.getCompletionsForHabitSync(habit.id)
                        val result = StreakEngine.calculate(habit, completions, System.currentTimeMillis())
                        HabitWithProgress(habit, result, completions)
                    }
                    
                    _uiState.value = ProductivityUiState(
                        isLoading = false,
                        goals = goalsWithProgress,
                        habits = habitsWithProgress
                    )
                }
            }
        }
    }

    fun createGoal(title: String, targetValue: Long, unit: String?, category: String = "CUSTOM", measurementType: String = "CUSTOM", direction: String = "INCREASE", startingValue: Long = 0L) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val newGoal = ProductivityGoalEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                description = null,
                category = category,
                measurementType = measurementType,
                direction = direction,
                startingValue = startingValue,
                targetValue = targetValue,
                currentValue = startingValue,
                unit = unit,
                deadline = null,
                createdAt = now,
                updatedAt = now,
                completedAt = null,
                status = "ACTIVE",
                priority = "NORMAL",
                archived = false
            )
            repository.createGoal(newGoal)
        }
    }

    fun editGoal(goalId: String, title: String, targetValue: Long, unit: String?, category: String = "CUSTOM", measurementType: String = "CUSTOM", direction: String = "INCREASE") {
        viewModelScope.launch {
            val goal = repository.getGoalById(goalId)
            if (goal != null) {
                repository.updateGoal(goal.copy(
                    title = title,
                    targetValue = targetValue,
                    unit = unit,
                    category = category,
                    measurementType = measurementType,
                    direction = direction,
                    updatedAt = System.currentTimeMillis()
                ))
            }
        }
    }

    fun pauseGoal(goalId: String) {
        viewModelScope.launch {
            val goal = repository.getGoalById(goalId)
            if (goal != null) {
                repository.updateGoal(goal.copy(status = "PAUSED", updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun resumeGoal(goalId: String) {
        viewModelScope.launch {
            val goal = repository.getGoalById(goalId)
            if (goal != null) {
                repository.updateGoal(goal.copy(status = "ACTIVE", updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun addGoalProgress(goalId: String, amount: Long) {
        if (amount <= 0) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val localDate = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val contribution = GoalContributionEntity(
                id = UUID.randomUUID().toString(),
                goalId = goalId,
                amount = amount,
                timestamp = now,
                localDate = localDate,
                description = "Manual progress",
                source = "UI",
                status = "ACTIVE",
                createdAt = now
            )
            repository.addGoalContribution(contribution)
            
            val goal = repository.getGoalById(goalId)
            if (goal != null) {
                val contributions = repository.getContributionsForGoalSync(goalId)
                val result = GoalEngine.calculate(goal, contributions, System.currentTimeMillis())
                val milestones = repository.getMilestonesForEntity(goalId)
                val newMilestone = MilestoneEngine.checkGoalMilestone(goalId, result.percentage, milestones, System.currentTimeMillis())
                if (newMilestone != null) {
                    repository.addMilestone(newMilestone)
                }
            }
        }
    }

    fun deleteGoalContribution(goalId: String, contributionId: String) {
        viewModelScope.launch {
            repository.removeGoalContribution(contributionId, goalId)
        }
    }

    fun deleteGoal(goalId: String) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
        }
    }

    fun createHabit(name: String, frequencyType: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val newHabit = ProductivityHabitEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                description = null,
                frequencyType = frequencyType,
                schedule = null,
                createdAt = now,
                updatedAt = now,
                startDate = now,
                endDate = null,
                status = "ACTIVE",
                reminderEnabled = false,
                reminderTime = null,
                color = null
            )
            repository.createHabit(newHabit)
        }
    }

    fun editHabit(habitId: String, name: String, frequencyType: String) {
        viewModelScope.launch {
            val habit = repository.getHabitById(habitId)
            if (habit != null) {
                repository.updateHabit(habit.copy(
                    name = name,
                    frequencyType = frequencyType,
                    updatedAt = System.currentTimeMillis()
                ))
            }
        }
    }

    fun pauseHabit(habitId: String) {
        viewModelScope.launch {
            val habit = repository.getHabitById(habitId)
            if (habit != null) {
                repository.updateHabit(habit.copy(status = "PAUSED", updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun resumeHabit(habitId: String) {
        viewModelScope.launch {
            val habit = repository.getHabitById(habitId)
            if (habit != null) {
                repository.updateHabit(habit.copy(status = "ACTIVE", updatedAt = System.currentTimeMillis()))
            }
        }
    }

    fun completeHabit(habitId: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val localDate = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
            
            // Prevent duplicate completions for the same date locally before writing
            val existingCompletions = repository.getCompletionsForHabitSync(habitId)
            if (existingCompletions.any { it.completionDate == localDate && it.status == "ACTIVE" }) {
                return@launch
            }

            val completion = HabitCompletionEntity(
                id = UUID.randomUUID().toString(),
                habitId = habitId,
                completionDate = localDate,
                timestamp = now,
                quantity = 1,
                note = null,
                source = "UI",
                status = "ACTIVE",
                createdAt = now,
                updatedAt = now
            )
            repository.addHabitCompletion(completion)
            
            val habit = repository.getHabitById(habitId)
            if (habit != null) {
                val updatedCompletions = repository.getCompletionsForHabitSync(habitId)
                val result = StreakEngine.calculate(habit, updatedCompletions, System.currentTimeMillis())
                val milestones = repository.getMilestonesForEntity(habitId)
                val newMilestone = MilestoneEngine.checkStreakMilestone(habitId, result.currentStreak, milestones, System.currentTimeMillis())
                if (newMilestone != null) {
                    repository.addMilestone(newMilestone)
                }
            }
        }
    }

    fun undoHabitCompletion(habitId: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val localDate = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
            val completions = repository.getCompletionsForHabitSync(habitId)
            val target = completions.find { it.completionDate == localDate && it.status == "ACTIVE" }
            if (target != null) {
                repository.removeHabitCompletion(target.id, habitId)
            }
        }
    }
    
    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
        }
    }
}
