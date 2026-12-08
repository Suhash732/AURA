package com.aura.ai.device

import android.content.Context
import android.util.Log
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.MemoryRepository
import com.aura.ai.device.alarm.AlarmCapabilityHandler
import com.aura.ai.device.app.AppLaunchCapabilityHandler
import com.aura.ai.device.calendar.CalendarCreateCapabilityHandler
import com.aura.ai.device.calendar.CalendarTodayCapabilityHandler
import com.aura.ai.device.finance.FinanceCapabilityHandler
import com.aura.ai.device.math.CalculatorCapabilityHandler
import com.aura.ai.device.navigation.NavigationCapabilityHandler
import com.aura.ai.device.phone.CallContactCapabilityHandler
import com.aura.ai.device.productivity.ProductivityCapabilityHandler
import com.aura.ai.device.reminder.ReminderCapabilityHandler
import com.aura.ai.device.todo.TodoCapabilityHandler
import kotlinx.coroutines.flow.firstOrNull

class DeviceCapabilityExecutor(private val context: Context) {
    
    private val appLaunchHandler by lazy { AppLaunchCapabilityHandler(context) }
    private val alarmHandler by lazy { AlarmCapabilityHandler(context) }
    private val calendarCreateHandler by lazy { CalendarCreateCapabilityHandler(context) }
    private val calendarTodayHandler by lazy { CalendarTodayCapabilityHandler(context) }
    private val financeHandler by lazy { FinanceCapabilityHandler(context) }
    private val calculatorHandler by lazy { CalculatorCapabilityHandler(context, com.aura.ai.device.math.MathSystem.registry) }
    private val navigationHandler by lazy { NavigationCapabilityHandler(context) }
    private val callContactHandler by lazy { CallContactCapabilityHandler(context) }
    private val productivityHandler by lazy { ProductivityCapabilityHandler(context) }
    private val phoneHandler by lazy { com.aura.ai.device.phone.PhoneCapabilityHandler(context) }
    private val reminderHandler by lazy { ReminderCapabilityHandler(context) }
    private val todoHandler by lazy { TodoCapabilityHandler(context) }

    suspend fun executeAction(action: Any): ClientActionResult {
        if (action !is ClientToolCall) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Invalid action format.")
        }

        return try {
            when (action.name) {
                "ANDROID_APP_OPEN" -> appLaunchHandler.execute(action)
                "ANDROID_ALARM_CREATE" -> alarmHandler.execute(action)
                "ANDROID_CALENDAR_CREATE" -> calendarCreateHandler.execute(action)
                "ANDROID_CALENDAR_TODAY" -> calendarTodayHandler.execute(action)
                "ANDROID_CALL_CONTACT" -> callContactHandler.execute(action)
                "ANDROID_PHONE_DIAL" -> phoneHandler.execute(action)
                "ANDROID_NAVIGATION" -> navigationHandler.execute(action)
                "ANDROID_CALCULATOR" -> calculatorHandler.execute(action)
                "ANDROID_TODO_CREATE" -> todoHandler.execute(action)
                "ANDROID_REMINDER_CREATE", "ANDROID_REMINDER_CANCEL", "ANDROID_REMINDER_LIST" -> reminderHandler.execute(action)
                "ANDROID_PRODUCTIVITY_GOAL_CREATE", "ANDROID_PRODUCTIVITY_GOAL_CONTRIBUTE", "ANDROID_PRODUCTIVITY_GOAL_QUERY",
                "ANDROID_PRODUCTIVITY_HABIT_CREATE", "ANDROID_PRODUCTIVITY_HABIT_COMPLETE", "ANDROID_PRODUCTIVITY_STREAK_QUERY",
                "ANDROID_PRODUCTIVITY_DASHBOARD_QUERY" -> productivityHandler.execute(action)
                "ANDROID_FINANCE_ADD_EXPENSE", "ANDROID_FINANCE_ADD_INCOME", "ANDROID_FINANCE_SET_PERIOD_FUNDS",
                "ANDROID_FINANCE_DELETE_TRANSACTION", "ANDROID_FINANCE_UPDATE_TRANSACTION", "ANDROID_FINANCE_RESET_PERIOD",
                "ANDROID_FINANCE_SET_BUDGET", "ANDROID_FINANCE_GET_BALANCE", "ANDROID_FINANCE_GET_SPENDING",
                "ANDROID_FINANCE_UNDO", "ANDROID_FINANCE_VALIDATION_ERROR" -> financeHandler.execute(action)
                
                "ANDROID_MEMORY_SAVE" -> executeMemorySave(action)
                "ANDROID_MEMORY_DELETE" -> executeMemoryDelete(action)
                "ANDROID_MEMORY_QUERY" -> executeMemoryQuery(action)
                
                else -> ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                    message = "I can't perform that action yet."
                )
            }
        } catch (e: Exception) {
            Log.e("DeviceCapabilityExecutor", "Error executing action", e)
            ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "An error occurred while executing the command.")
        }
    }

    private suspend fun executeMemorySave(action: ClientToolCall): ClientActionResult {
        try {
            val fact = action.arguments["fact"]?.toString()
                ?: return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "No fact provided.")
            val category = action.arguments["category"]?.toString() ?: "GENERAL"
            val db = AppDatabase.getDatabase(context)
            
            // 1. Save the Memory
            val repo = MemoryRepository(db.memoryDao())
            repo.insert(fact, category)
            Log.d("DeviceCapabilityExecutor", "Saved memory: ${fact}")
            
            // 2. Check if it contains a future date, if so, schedule a Reminder
            try {
                val clock = java.time.Clock.systemDefaultZone()
                val pseudoInput = "remind me that ${fact}"
                val reminderCall = com.aura.ai.voice.reminder.ReminderCommandParser.parse(pseudoInput, pseudoInput.lowercase(), clock)
                
                if (reminderCall != null && reminderCall.name == "ANDROID_REMINDER_CREATE") {
                    val triggerIso = reminderCall.arguments["triggerDateTimeIso"]?.toString()
                    if (triggerIso != null) {
                        val zdt = java.time.ZonedDateTime.parse(triggerIso, java.time.format.DateTimeFormatter.ISO_ZONED_DATE_TIME)
                        
                        val reminderRepo = com.aura.ai.data.ReminderRepository(db.reminderDao())
                        val scheduler = com.aura.ai.device.reminder.ReminderScheduler(context)
                        val rem = com.aura.ai.data.ReminderEntity(
                            id = java.util.UUID.randomUUID().toString(),
                            memoryId = null,
                            title = fact,
                            triggerAtEpochMillis = zdt.toInstant().toEpochMilli(),
                            nextTriggerAtEpochMillis = zdt.toInstant().toEpochMilli(),
                            timezoneId = zdt.zone.id,
                            repeatType = reminderCall.arguments["repeatType"]?.toString() ?: "NONE",
                            repeatInterval = 1,
                            dayOfWeek = null,
                            dayOfMonth = null,
                            monthOfYear = null,
                            originalDateText = null,
                            originalTimeText = null,
                            status = "ACTIVE",
                            createdAt = System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        reminderRepo.insert(rem)
                        scheduler.schedule(rem)
                        Log.d("DeviceCapabilityExecutor", "Also scheduled memory as reminder for ${zdt}")
                    }
                }
            } catch (e: Exception) {
                Log.e("DeviceCapabilityExecutor", "Error extracting reminder from memory", e)
            }
            
            return ClientActionResult(status = "success", message = "I will remember that.")
        } catch (e: Exception) {
            Log.e("DeviceCapabilityExecutor", "Error saving memory", e)
            return ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "I couldn't save that memory.")
        }
    }

    private suspend fun executeMemoryDelete(action: ClientToolCall): ClientActionResult {
        try {
            val query = action.arguments["query"]?.toString()
            if (query.isNullOrBlank()) {
                return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "What should I forget?")
            }
            
            val db = AppDatabase.getDatabase(context)
            val repo = MemoryRepository(db.memoryDao())
            
            val matches = repo.searchMemories(query).firstOrNull()
            val target = matches?.firstOrNull()
            
            if (target != null) {
                repo.delete(target)
                return ClientActionResult(status = "success", message = "I've forgotten that.")
            } else {
                return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "I couldn't find a memory matching that.")
            }
        } catch (e: Exception) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "I couldn't process the memory deletion.")
        }
    }

    private suspend fun executeMemoryQuery(action: ClientToolCall): ClientActionResult {
        return ClientActionResult(status = "error", errorCode = DeviceErrors.CAPABILITY_NOT_FOUND, message = "I can't search through memories just yet.")
    }
}