package com.aura.ai.emotional.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.aura.ai.emotional.EmotionalPreferences
import java.util.Calendar

class EmotionalCheckInScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = EmotionalPreferences(context)

    fun scheduleNextCheckIn() {
        if (!prefs.checkInsEnabled) {
            cancelCheckIn()
            return
        }

        val now = Calendar.getInstance()
        val targetHour = prefs.preferredCheckInHour
        val targetMinute = prefs.preferredCheckInMinute

        // Calculate next target time
        val nextTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, targetHour)
            set(Calendar.MINUTE, targetMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // If time has already passed today, or we already sent one today, schedule for tomorrow
        val lastCheckIn = Calendar.getInstance().apply { timeInMillis = prefs.lastCheckInTime }
        val sentToday = now.get(Calendar.YEAR) == lastCheckIn.get(Calendar.YEAR) &&
                        now.get(Calendar.DAY_OF_YEAR) == lastCheckIn.get(Calendar.DAY_OF_YEAR)

        if (nextTime.timeInMillis <= now.timeInMillis || sentToday) {
            nextTime.add(Calendar.DAY_OF_YEAR, 1)
        }

        try {
            val intent = Intent(context, EmotionalCheckInReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            // Use set() for inexact alarm, allowing Android to optimize delivery.
            // Avoids exact alarm permission requirements.
            alarmManager.set(AlarmManager.RTC_WAKEUP, nextTime.timeInMillis, pendingIntent)
        } catch (e: Exception) {
            android.util.Log.e("AURA_EMOTIONAL", "Failed to schedule inexact check-in", e)
        }
    }

    fun cancelCheckIn() {
        try {
            val intent = Intent(context, EmotionalCheckInReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pendingIntent)
        } catch (e: Exception) {
            android.util.Log.e("AURA_EMOTIONAL", "Failed to cancel check-in", e)
        }
    }
}
