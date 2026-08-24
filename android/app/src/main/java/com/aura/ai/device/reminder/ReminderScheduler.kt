package com.aura.ai.device.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aura.ai.data.ReminderEntity
import java.time.ZonedDateTime
import java.time.ZoneId
import java.time.Instant

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun schedule(reminder: ReminderEntity): Boolean {
        if (!canScheduleExactAlarms()) return false
        
        val triggerAt = reminder.nextTriggerAtEpochMillis
        if (triggerAt <= System.currentTimeMillis()) return false

        try {
            val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
                putExtra("reminder_id", reminder.id)
            }
            
            val requestCode = reminder.id.hashCode()
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            return true
        } catch (e: Exception) {
            android.util.Log.e("AURA_REMINDER", "Failed to schedule exact alarm for ${reminder.id}", e)
            return false
        }
    }

    fun cancel(reminderId: String) {
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra("reminder_id", reminderId)
        }
        val requestCode = reminderId.hashCode()
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }
}
