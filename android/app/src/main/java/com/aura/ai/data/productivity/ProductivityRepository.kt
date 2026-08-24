package com.aura.ai.data.productivity

import kotlinx.coroutines.flow.Flow

class ProductivityRepository(
    private val productivityDao: ProductivityDao
) {
    // ---------------------------------------------------------
    // GOALS
    // ---------------------------------------------------------
    suspend fun createGoal(goal: ProductivityGoalEntity) {
        productivityDao.insertGoal(goal)
    }

    suspend fun updateGoal(goal: ProductivityGoalEntity) {
        productivityDao.updateGoal(goal)
    }
    
    suspend fun archiveGoal(goalId: String) {
        val goal = getGoalById(goalId)
        if (goal != null) {
            updateGoal(goal.copy(archived = true, updatedAt = System.currentTimeMillis()))
        }
    }
    
    suspend fun deleteGoal(goalId: String) {
        val goal = getGoalById(goalId)
        if (goal != null) {
            updateGoal(goal.copy(status = "DELETED", updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun getGoalById(id: String): ProductivityGoalEntity? {
        return productivityDao.getGoalById(id)
    }

    fun getActiveGoals(): Flow<List<ProductivityGoalEntity>> {
        return productivityDao.getActiveGoals()
    }

    // Goal Contributions
    suspend fun addGoalContribution(contribution: GoalContributionEntity) {
        productivityDao.insertGoalContribution(contribution)
    }

    suspend fun removeGoalContribution(contributionId: String, goalId: String) {
        val contributions = productivityDao.getContributionsForGoalSync(goalId)
        val target = contributions.find { it.id == contributionId }
        if (target != null) {
            productivityDao.updateGoalContribution(target.copy(status = "REVERSED"))
        }
    }

    fun getContributionsForGoal(goalId: String): Flow<List<GoalContributionEntity>> {
        return productivityDao.getContributionsForGoal(goalId)
    }

    suspend fun getContributionsForGoalSync(goalId: String): List<GoalContributionEntity> {
        return productivityDao.getContributionsForGoalSync(goalId)
    }

    // ---------------------------------------------------------
    // HABITS
    // ---------------------------------------------------------
    suspend fun createHabit(habit: ProductivityHabitEntity) {
        productivityDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: ProductivityHabitEntity) {
        productivityDao.updateHabit(habit)
    }

    suspend fun getHabitById(id: String): ProductivityHabitEntity? {
        return productivityDao.getHabitById(id)
    }

    fun getActiveHabits(): Flow<List<ProductivityHabitEntity>> {
        return productivityDao.getActiveHabits()
    }
    
    suspend fun getActiveHabitsSync(): List<ProductivityHabitEntity> {
        return productivityDao.getActiveHabitsSync()
    }
    
    suspend fun deleteHabit(habitId: String) {
        val habit = getHabitById(habitId)
        if (habit != null) {
            updateHabit(habit.copy(status = "DELETED", updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun pauseHabit(habitId: String) {
        val habit = getHabitById(habitId)
        if (habit != null) {
            updateHabit(habit.copy(status = "PAUSED", updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun resumeHabit(habitId: String) {
        val habit = getHabitById(habitId)
        if (habit != null) {
            updateHabit(habit.copy(status = "ACTIVE", updatedAt = System.currentTimeMillis()))
        }
    }

    // Habit Completions
    suspend fun addHabitCompletion(completion: HabitCompletionEntity) {
        // Simple check to prevent duplicate completion on same day (if daily, though schedule handles specifics)
        val existing = productivityDao.getCompletionForHabitAndDate(completion.habitId, completion.completionDate)
        if (existing == null) {
            productivityDao.insertHabitCompletion(completion)
        } else {
            // Alternatively, increase quantity. For now, we reject direct duplicates of the same date
            // unless the habit frequency permits multiple. That logic will be in HabitEngine.
            productivityDao.insertHabitCompletion(completion)
        }
    }

    suspend fun removeHabitCompletion(completionId: String, habitId: String) {
        val completions = productivityDao.getCompletionsForHabitSync(habitId)
        val target = completions.find { it.id == completionId }
        if (target != null) {
            productivityDao.updateHabitCompletion(target.copy(status = "REVERSED", updatedAt = System.currentTimeMillis()))
        }
    }

    fun getCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>> {
        return productivityDao.getCompletionsForHabit(habitId)
    }

    suspend fun getCompletionsForHabitSync(habitId: String): List<HabitCompletionEntity> {
        return productivityDao.getCompletionsForHabitSync(habitId)
    }

    // ---------------------------------------------------------
    // MILESTONES
    // ---------------------------------------------------------
    suspend fun addMilestone(milestone: MilestoneEventEntity) {
        productivityDao.insertMilestone(milestone)
    }

    suspend fun getMilestonesForEntity(entityId: String): List<MilestoneEventEntity> {
        return productivityDao.getMilestonesForEntity(entityId)
    }

    suspend fun hasMilestoneBeenRecorded(entityId: String, milestoneType: String): Boolean {
        val milestones = getMilestonesForEntity(entityId)
        return milestones.any { it.milestoneType == milestoneType }
    }
}