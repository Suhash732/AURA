package com.aura.ai.device.reminder

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.ReminderEntity
import com.aura.ai.data.ReminderRepository
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID

class ReminderCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    private val scheduler = ReminderScheduler(context)
    private val repository: ReminderRepository by lazy {
        ReminderRepository(AppDatabase.getDatabase(context).reminderDao())
    }

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        return when (request.name) {
            "ANDROID_REMINDER_CREATE" -> handleCreate(request.arguments)
            "ANDROID_REMINDER_CANCEL" -> handleCancel(request.arguments)
            "ANDROID_REMINDER_LIST" -> handleList()
            else -> ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown Reminder Capability"
            )
        }
    }

    private suspend fun handleCreate(args: Map<String, Any>): ClientActionResult {
        val title = args["title"] as? String
        val triggerIso = args["triggerDateTimeIso"] as? String
        val repeatType = args["repeatType"] as? String ?: "NONE"
        val originalText = args["originalText"] as? String
        
        if (title.isNullOrBlank() || triggerIso.isNullOrBlank()) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Missing title or trigger time")
        }

        val triggerDateTime: ZonedDateTime
        try {
            triggerDateTime = ZonedDateTime.parse(triggerIso, DateTimeFormatter.ISO_ZONED_DATE_TIME)
        } catch (e: DateTimeParseException) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Invalid trigger time format")
        }

        val triggerEpoch = triggerDateTime.toInstant().toEpochMilli()
        
        if (triggerEpoch <= System.currentTimeMillis()) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.INVALID_ARGUMENTS, message = "Cannot schedule a reminder in the past.")
        }

        if (!scheduler.canScheduleExactAlarms()) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            return ClientActionResult(status = "error", errorCode = DeviceErrors.PERMISSION_DENIED, message = "I need permission to schedule exact reminders. Please grant it in Settings.")
        }

        val reminderId = UUID.randomUUID().toString()
        val reminder = ReminderEntity(
            id = reminderId,
            memoryId = null,
            title = title,
            triggerAtEpochMillis = triggerEpoch,
            nextTriggerAtEpochMillis = triggerEpoch,
            timezoneId = triggerDateTime.zone.id,
            repeatType = repeatType,
            repeatInterval = 1,
            dayOfWeek = null,
            dayOfMonth = null,
            monthOfYear = null,
            originalDateText = originalText,
            originalTimeText = null,
            status = "ACTIVE",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )

        try {
            repository.insert(reminder)
        } catch (e: Exception) {
            return ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "Failed to save reminder to database.")
        }

        val scheduled = scheduler.schedule(reminder)
        
        if (!scheduled) {
            // Revert state
            repository.update(reminder.copy(status = "UNSCHEDULED"))
            return ClientActionResult(status = "error", errorCode = DeviceErrors.OS_ERROR, message = "Failed to schedule exact alarm with Android OS.")
        }

        val formattedTime = formatSuccessMessage(triggerEpoch)
        return ClientActionResult(
            status = "success",
            data = mapOf("id" to reminderId, "message" to "Reminder set for $formattedTime.")
        )
    }

    private suspend fun handleCancel(args: Map<String, Any>): ClientActionResult {
        val query = args["query"] as? String ?: ""
        val activeReminders = repository.getActiveReminders()
        
        if (activeReminders.isEmpty()) {
            return ClientActionResult(status = "success", message = "You have no active reminders to cancel.")
        }
        
        val target = if (query.isEmpty()) {
            activeReminders.last()
        } else {
            val lowerQuery = query.lowercase()
            activeReminders.find { it.title.lowercase().contains(lowerQuery) }
        }
        
        if (target != null) {
            scheduler.cancel(target.id)
            repository.update(target.copy(status = "CANCELLED"))
            return ClientActionResult(status = "success", message = "Cancelled your reminder about: ${target.title}")
        } else {
            return ClientActionResult(status = "success", message = "I couldn't find a reminder matching that.")
        }
    }

    private suspend fun handleList(): ClientActionResult {
        val active = repository.getActiveReminders()
        if (active.isEmpty()) {
            return ClientActionResult(status = "success", message = "You have no active reminders.")
        }
        
        val summary = active.take(3).joinToString("\n- ") { 
            val timeStr = formatSuccessMessage(it.nextTriggerAtEpochMillis)
            "${it.title} ($timeStr)" 
        }
        
        return ClientActionResult(status = "success", message = "Here are your upcoming reminders:\n- $summary")
    }

    private fun formatSuccessMessage(triggerAt: Long): String {
        val now = System.currentTimeMillis()
        val diffMins = (triggerAt - now) / 60000
        if (diffMins < 60) return "$diffMins minutes from now"
        
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = triggerAt }
        val hour = cal.get(java.util.Calendar.HOUR).let { if (it == 0) 12 else it }
        val min = cal.get(java.util.Calendar.MINUTE)
        val amPm = if (cal.get(java.util.Calendar.AM_PM) == java.util.Calendar.AM) "AM" else "PM"
        val minStr = if (min > 0) String.format(":%02d", min) else ""
        
        val today = java.util.Calendar.getInstance()
        val tomorrow = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }
        
        val datePrefix = if (cal.get(java.util.Calendar.YEAR) == today.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.DAY_OF_YEAR) == today.get(java.util.Calendar.DAY_OF_YEAR)) {
            "today at"
        } else if (cal.get(java.util.Calendar.YEAR) == tomorrow.get(java.util.Calendar.YEAR) && cal.get(java.util.Calendar.DAY_OF_YEAR) == tomorrow.get(java.util.Calendar.DAY_OF_YEAR)) {
            "tomorrow at"
        } else {
            val month = cal.getDisplayName(java.util.Calendar.MONTH, java.util.Calendar.SHORT, java.util.Locale.getDefault())
            val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
            "on $month $day at"
        }
        return "$datePrefix $hour$minStr $amPm"
    }
}
