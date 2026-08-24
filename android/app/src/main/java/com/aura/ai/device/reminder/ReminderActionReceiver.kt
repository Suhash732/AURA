package com.aura.ai.device.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val reminderId = intent.getStringExtra("reminder_id") ?: return
        
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = ReminderRepository(AppDatabase.getDatabase(context).reminderDao())
                val reminder = repository.getReminderById(reminderId) ?: return@launch
                
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                
                when (action) {
                    "ACTION_DISMISS" -> {
                        notificationManager.cancel(reminderId.hashCode())
                        // The BroadcastReceiver already handled the main lifecycle update.
                        // Here we just dismiss the UI.
                    }
                    "ACTION_SNOOZE_5M", "ACTION_SNOOZE_10M", "ACTION_SNOOZE_30M", "ACTION_SNOOZE_1H" -> {
                        notificationManager.cancel(reminderId.hashCode())
                        
                        val mins = when (action) {
                            "ACTION_SNOOZE_5M" -> 5
                            "ACTION_SNOOZE_10M" -> 10
                            "ACTION_SNOOZE_30M" -> 30
                            "ACTION_SNOOZE_1H" -> 60
                            else -> 5
                        }
                        
                        val snoozeTrigger = System.currentTimeMillis() + (mins * 60000L)
                        
                        val snoozedReminder = reminder.copy(
                            nextTriggerAtEpochMillis = snoozeTrigger,
                            updatedAt = System.currentTimeMillis()
                        )
                        repository.update(snoozedReminder)
                        ReminderScheduler(context).schedule(snoozedReminder)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
