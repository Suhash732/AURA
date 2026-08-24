package com.aura.ai.device.reminder

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getStringExtra("reminder_id") ?: return
        
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val repository = ReminderRepository(db.reminderDao())
                val reminder = repository.getReminderById(reminderId)
                
                if (reminder == null || reminder.status != "ACTIVE") {
                    return@launch
                }
                
                // Show Notification
                showNotification(context, reminder.id, reminder.title)
                
                // Update Lifecycle
                val recoveryManager = ReminderRecoveryManager(context)
                val nextOccurrence = recoveryManager.calculateNextOccurrence(reminder)
                
                if (nextOccurrence > 0L) {
                    val updated = reminder.copy(
                        nextTriggerAtEpochMillis = nextOccurrence,
                        updatedAt = System.currentTimeMillis()
                    )
                    repository.update(updated)
                    ReminderScheduler(context).schedule(updated)
                } else {
                    val completed = reminder.copy(
                        status = "COMPLETED",
                        updatedAt = System.currentTimeMillis()
                    )
                    repository.update(completed)
                }
                
            } finally {
                pendingResult.finish()
            }
        }
    }
    
    private fun showNotification(context: Context, reminderId: String, title: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "aura_reminders"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "AURA Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }
        
        val dismissIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "ACTION_DISMISS"
            putExtra("reminder_id", reminderId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode() + 1,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = "ACTION_SNOOZE_30M"
            putExtra("reminder_id", reminderId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode() + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Will replace with proper icon if available
            .setContentTitle("AURA Reminder")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPendingIntent)
            .addAction(android.R.drawable.ic_popup_reminder, "Snooze 30m", snoozePendingIntent)
            .build()
            
        notificationManager.notify(reminderId.hashCode(), notification)
    }
}
