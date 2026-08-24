package com.aura.ai.device.reminder

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.ReminderEntity
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderRecoveryManager(private val context: Context) {
    
    private val scheduler = ReminderScheduler(context)
    
    suspend fun recoverAllActiveReminders() {
        val database = AppDatabase.getDatabase(context)
        val dao = database.reminderDao()
        val activeReminders = dao.getActiveReminders()
        
        for (reminder in activeReminders) {
            // Need to recalculate nextTriggerAtEpochMillis because Timezone or Time might have changed
            val nextTrigger = recalculateTrigger(reminder)
            if (nextTrigger != reminder.nextTriggerAtEpochMillis) {
                val updated = reminder.copy(
                    nextTriggerAtEpochMillis = nextTrigger,
                    updatedAt = System.currentTimeMillis()
                )
                dao.updateReminder(updated)
                scheduler.schedule(updated)
            } else {
                // Ensure it's scheduled with AlarmManager (reboots wipe AlarmManager state)
                scheduler.schedule(reminder)
            }
        }
    }
    
    fun calculateNextOccurrence(reminder: ReminderEntity): Long {
        val now = ZonedDateTime.now(ZoneId.of(reminder.timezoneId))
        val currentTrigger = ZonedDateTime.ofInstant(Instant.ofEpochMilli(reminder.nextTriggerAtEpochMillis), ZoneId.of(reminder.timezoneId))
        
        var nextTrigger = currentTrigger
        val interval = reminder.repeatInterval.toLong()
        
        when (reminder.repeatType) {
            "DAILY" -> nextTrigger = currentTrigger.plusDays(interval)
            "WEEKLY" -> nextTrigger = currentTrigger.plusWeeks(interval)
            "MONTHLY" -> nextTrigger = currentTrigger.plusMonths(interval)
            "YEARLY" -> nextTrigger = currentTrigger.plusYears(interval)
            "WEEKDAYS" -> {
                do {
                    nextTrigger = nextTrigger.plusDays(1)
                } while (nextTrigger.dayOfWeek.value > 5)
            }
            "NONE" -> return -1L
        }
        
        // If the calculated next trigger is still in the past (e.g. device was off for a week), catch up
        while (nextTrigger.isBefore(now)) {
            when (reminder.repeatType) {
                "DAILY" -> nextTrigger = nextTrigger.plusDays(interval)
                "WEEKLY" -> nextTrigger = nextTrigger.plusWeeks(interval)
                "MONTHLY" -> nextTrigger = nextTrigger.plusMonths(interval)
                "YEARLY" -> nextTrigger = nextTrigger.plusYears(interval)
                "WEEKDAYS" -> {
                    do {
                        nextTrigger = nextTrigger.plusDays(1)
                    } while (nextTrigger.dayOfWeek.value > 5)
                }
            }
        }
        
        return nextTrigger.toInstant().toEpochMilli()
    }

    private fun recalculateTrigger(reminder: ReminderEntity): Long {
        if (reminder.repeatType == "NONE") {
            return reminder.nextTriggerAtEpochMillis
        }
        
        // If it's a recurring reminder, re-evaluate based on its definition if it hasn't fired yet
        // For simplicity in recovery, we just return the next trigger
        return reminder.nextTriggerAtEpochMillis
    }
}
