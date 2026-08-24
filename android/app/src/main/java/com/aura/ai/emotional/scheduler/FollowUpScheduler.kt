package com.aura.ai.emotional.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

class FollowUpScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleFollowUp(situationId: String, triggerAtMillis: Long) {
        if (!canScheduleExactAlarms()) return

        try {
            val intent = Intent(context, FollowUpReceiver::class.java).apply {
                putExtra("situation_id", situationId)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, situationId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } catch (e: Exception) {
            android.util.Log.e("AURA_EMOTIONAL", "Failed to schedule follow up", e)
        }
    }
}