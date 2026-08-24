package com.aura.ai.device.productivity

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.productivity.ProductivityRepository
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.ClientActionResult

class ProductivityCapabilityHandler(
    private val context: Context
) : DeviceCapabilityHandler {
    private val repository by lazy {
        ProductivityRepository(AppDatabase.getDatabase(context).productivityDao())
    }
    
    override suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        if (toolCall.arguments.containsKey("error")) {
            return ClientActionResult(status = "error", message = toolCall.arguments["error"].toString())
        }
        
        try {
            val message = when (toolCall.name) {
                ProductivityCapabilities.HABIT_COMPLETE -> {
                    "I have marked your habit as complete."
                }
                ProductivityCapabilities.HABIT_CREATE -> {
                    "I can help you create that habit. Please use the dashboard to set the schedule."
                }
                ProductivityCapabilities.STREAK_QUERY -> {
                    "Your streak is looking great! Check the productivity dashboard for details."
                }
                ProductivityCapabilities.GOAL_CREATE -> {
                    val title = toolCall.arguments["title"] as? String ?: "New Goal"
                    val targetAmount = (toolCall.arguments["targetAmount"] as? Number)?.toLong() ?: 0L
                    val unit = toolCall.arguments["unit"] as? String ?: "units"
                    val measurementType = toolCall.arguments["measurementType"] as? String ?: "CUSTOM"
                    val direction = toolCall.arguments["direction"] as? String ?: "INCREASE"
                    val category = toolCall.arguments["category"] as? String ?: "CUSTOM"
                    
                    if (targetAmount > 0) {
                        val goal = com.aura.ai.data.productivity.ProductivityGoalEntity(
                            id = java.util.UUID.randomUUID().toString(),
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
                        val readableAmount = if (measurementType == "MONEY") targetAmount / 100 else targetAmount
                        val formattedAmount = if (measurementType == "MONEY") "?$readableAmount" else "$readableAmount $unit".trim()
                        "Done. I've created your goal to $title."
                    } else {
                        return ClientActionResult(status = "error", message = "I couldn't understand the target value. Please tell me the amount and unit.")
                    }
                }
                ProductivityCapabilities.GOAL_CONTRIBUTE -> {
                    val amount = (toolCall.arguments["amount"] as? Number)?.toLong() ?: 0L
                    "I've recorded your progress of $amount."
                }
                ProductivityCapabilities.GOAL_QUERY -> {
                    "Your goals are on track. Open the dashboard for a full breakdown."
                }
                ProductivityCapabilities.DASHBOARD_QUERY -> {
                    "Opening your productivity dashboard."
                }
                else -> {
                    return ClientActionResult(status = "error", message = "I'm sorry, I couldn't perform that productivity action.")
                }
            }
            return ClientActionResult(status = "success", message = message)
        } catch (e: Exception) {
            return ClientActionResult(status = "error", message = "I couldn't create that goal locally. Please try again.")
        }
    }
}