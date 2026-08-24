package com.aura.ai.data.productivity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductivityDao {
    // Goals
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: ProductivityGoalEntity)

    @Update
    suspend fun updateGoal(goal: ProductivityGoalEntity)

    @Query("SELECT * FROM productivity_goals WHERE id = :id")
    suspend fun getGoalById(id: String): ProductivityGoalEntity?

    @Query("SELECT * FROM productivity_goals WHERE status != 'DELETED' AND archived = 0 ORDER BY createdAt DESC")
    fun getActiveGoals(): Flow<List<ProductivityGoalEntity>>

    @Query("SELECT * FROM productivity_goals WHERE status != 'DELETED' ORDER BY createdAt DESC")
    fun getAllGoals(): Flow<List<ProductivityGoalEntity>>

    // Goal Contributions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoalContribution(contribution: GoalContributionEntity)

    @Update
    suspend fun updateGoalContribution(contribution: GoalContributionEntity)

    @Query("SELECT * FROM productivity_goal_contributions WHERE goalId = :goalId AND status = 'ACTIVE' ORDER BY timestamp DESC")
    fun getContributionsForGoal(goalId: String): Flow<List<GoalContributionEntity>>
    
    @Query("SELECT * FROM productivity_goal_contributions WHERE goalId = :goalId AND status = 'ACTIVE' ORDER BY timestamp DESC")
    suspend fun getContributionsForGoalSync(goalId: String): List<GoalContributionEntity>

    // Habits
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: ProductivityHabitEntity)

    @Update
    suspend fun updateHabit(habit: ProductivityHabitEntity)

    @Query("SELECT * FROM productivity_habits WHERE id = :id")
    suspend fun getHabitById(id: String): ProductivityHabitEntity?

    @Query("SELECT * FROM productivity_habits WHERE status != 'DELETED' ORDER BY createdAt DESC")
    fun getActiveHabits(): Flow<List<ProductivityHabitEntity>>

    @Query("SELECT * FROM productivity_habits WHERE status != 'DELETED' ORDER BY createdAt DESC")
    suspend fun getActiveHabitsSync(): List<ProductivityHabitEntity>

    // Habit Completions
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabitCompletion(completion: HabitCompletionEntity)

    @Update
    suspend fun updateHabitCompletion(completion: HabitCompletionEntity)

    @Query("SELECT * FROM productivity_habit_completions WHERE habitId = :habitId AND status = 'ACTIVE' ORDER BY timestamp DESC")
    fun getCompletionsForHabit(habitId: String): Flow<List<HabitCompletionEntity>>

    @Query("SELECT * FROM productivity_habit_completions WHERE habitId = :habitId AND status = 'ACTIVE' ORDER BY timestamp ASC")
    suspend fun getCompletionsForHabitSync(habitId: String): List<HabitCompletionEntity>
    
    @Query("SELECT * FROM productivity_habit_completions WHERE habitId = :habitId AND completionDate = :localDate AND status = 'ACTIVE' LIMIT 1")
    suspend fun getCompletionForHabitAndDate(habitId: String, localDate: String): HabitCompletionEntity?

    // Milestones
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: MilestoneEventEntity)

    @Query("SELECT * FROM productivity_milestone_events WHERE entityId = :entityId ORDER BY timestamp DESC")
    suspend fun getMilestonesForEntity(entityId: String): List<MilestoneEventEntity>

    @Query("SELECT * FROM productivity_milestone_events WHERE acknowledged = 0 ORDER BY timestamp ASC")
    suspend fun getUnacknowledgedMilestones(): List<MilestoneEventEntity>
    
    @Query("UPDATE productivity_milestone_events SET acknowledged = 1 WHERE id = :id")
    suspend fun acknowledgeMilestone(id: String)
}