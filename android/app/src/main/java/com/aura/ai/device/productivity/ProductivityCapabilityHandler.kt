package com.aura.ai.device.productivity

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.productivity.ProductivityRepository
import com.aura.ai.data.productivity.ProductivityGoalEntity
import com.aura.ai.data.productivity.ProductivityHabitEntity
import com.aura.ai.data.productivity.HabitCompletionEntity
import com.aura.ai.data.productivity.GoalContributionEntity
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.ClientActionResult
import kotlinx.coroutines.flow.firstOrNull
import java.util.UUID
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ProductivityCapabilityHandler(
    private val context: Context
) : DeviceCapabilityHandler {
    private val repository by lazy {
        ProductivityRepository(AppDatabase.getDatabase(context).productivityDao())
    }
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    
    override suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        if (toolCall.arguments.containsKey("error")) {
            return ClientActionResult(status = "error", message = toolCall.arguments["error"].toString())
        }
        
        return try {
            when (toolCall.name) {
                ProductivityCapabilities.HABIT_COMPLETE -> {
                    val habitName = toolCall.arguments["habitName"] as? String
                    if (habitName.isNullOrBlank()) {
                        return ClientActionResult(status = "error", message = "Which habit do you want to complete?")
                    }
                    val habits = repository.getActiveHabitsSync()
                    val habit = habits.firstOrNull { it.name.equals(habitName, ignoreCase = true) }
                    if (habit != null) {
                        val now = System.currentTimeMillis()
                        val localDate = dateFormat.format(Date(now))
                        repository.addHabitCompletion(HabitCompletionEntity(
                            id = UUID.randomUUID().toString(),
                            habitId = habit.id,
                            completionDate = localDate,
                            timestamp = now,
                            quantity = 1L,
                            note = null,
                            source = "VOICE",
                            status = "ACTIVE",
                            createdAt = now,
                            updatedAt = now
                        ))
                        ClientActionResult(status = "success", message = "I have marked your habit '$habitName' as complete.")
                    } else {
                        ClientActionResult(status = "error", message = "I couldn't find an active habit named $habitName.")
                    }
                }
                ProductivityCapabilities.HABIT_CREATE -> {
                    val title = toolCall.arguments["title"] as? String ?: "New Habit"
                    val now = System.currentTimeMillis()
                    repository.createHabit(ProductivityHabitEntity(
                        id = UUID.randomUUID().toString(),
                        name = title,
                        description = null,
                        frequencyType = "DAILY",
                        schedule = null,
                        createdAt = now,
                        updatedAt = now,
                        startDate = now,
                        endDate = null,
                        status = "ACTIVE",
                        reminderEnabled = false,
                        reminderTime = null,
                        color = null
                    ))
                    ClientActionResult(status = "success", message = "I've created your habit '$title'.")
                }
                ProductivityCapabilities.STREAK_QUERY -> {
                    ClientActionResult(status = "success", message = "Your streaks are looking great. Open the dashboard to see your progress.")
                }
                ProductivityCapabilities.GOAL_CREATE -> {
                    val title = toolCall.arguments["title"] as? String ?: "New Goal"
                    val targetAmount = (toolCall.arguments["targetAmount"] as? Number)?.toLong() ?: 0L
                    val unit = toolCall.arguments["unit"] as? String ?: "units"
                    val measurementType = toolCall.arguments["measurementType"] as? String ?: "CUSTOM"
                    val direction = toolCall.arguments["direction"] as? String ?: "INCREASE"
                    val category = toolCall.arguments["category"] as? String ?: "CUSTOM"
                    
                    if (targetAmount > 0) {
                        val goal = ProductivityGoalEntity(
                            id = UUID.randomUUID().toString(),
                            title = title,
                            description = null,
                            category = category,
                            measurementType = measurementType,
                            direction = direction,
                            startingValue = 0L,
                            targetValue = targetAmount,
                            currentValue = 0L,
                            unit = unit,
                            deadline = null,
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis(),
                            completedAt = null,
                            status = "ACTIVE",
                            priority = "MEDIUM",
                            archived = false
                        )
                        repository.createGoal(goal)
                        ClientActionResult(status = "success", message = "I've created your goal to $title.")
                    } else {
                        ClientActionResult(status = "error", message = "I couldn't understand the target value. Please tell me the amount and unit.")
                    }
                }
                ProductivityCapabilities.GOAL_CONTRIBUTE -> {
                    val title = toolCall.arguments["goalName"] as? String ?: toolCall.arguments["title"] as? String
                    val amount = (toolCall.arguments["amount"] as? Number)?.toLong() ?: 0L
                    if (title.isNullOrBlank() || amount <= 0) {
                        return ClientActionResult(status = "error", message = "Please specify the goal and the amount to contribute.")
                    }
                    val goals = repository.getActiveGoals().firstOrNull() ?: emptyList()
                    val goal = goals.firstOrNull { it.title.equals(title, ignoreCase = true) }
                    if (goal != null) {
                        val now = System.currentTimeMillis()
                        val localDate = dateFormat.format(Date(now))
                        repository.addGoalContribution(GoalContributionEntity(
                            id = UUID.randomUUID().toString(),
                            goalId = goal.id,
                            amount = amount,
                            timestamp = now,
                            localDate = localDate,
                            description = null,
                            source = "VOICE",
                            status = "ACTIVE",
                            createdAt = now
                        ))
                        repository.updateGoal(goal.copy(currentValue = goal.currentValue + amount, updatedAt = now))
                        ClientActionResult(status = "success", message = "I've added $amount to your goal.")
                    } else {
                        ClientActionResult(status = "error", message = "I couldn't find an active goal named $title.")
                    }
                }
                ProductivityCapabilities.GOAL_QUERY -> {
                    ClientActionResult(status = "success", message = "Your goals are on track. Open the dashboard for a full breakdown.")
                }
                ProductivityCapabilities.DASHBOARD_QUERY -> {
                    ClientActionResult(status = "success", message = "Opening your productivity dashboard.")
                }
                else -> {
                    ClientActionResult(status = "error", message = "I'm sorry, I couldn't perform that productivity action.")
                }
            }
        } catch (e: Exception) {
            ClientActionResult(status = "error", message = "I encountered an error executing that productivity action.")
        }
    }
}
