package com.aura.ai.emotional.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aura.ai.emotional.EmotionalPreferences
import java.util.Calendar

class EmotionalCheckInScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = EmotionalPreferences(context)

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleNextCheckIn() {
        if (!prefs.checkInsEnabled) return
        if (!canScheduleExactAlarms()) return

        val now = Calendar.getInstance()
        val nextTimes = listOf(
            getTodayAt(9, 0),
            getTodayAt(14, 0),
            getTodayAt(19, 0),
            getTodayAt(9, 0).apply { add(Calendar.DAY_OF_YEAR, 1) },
            getTodayAt(14, 0).apply { add(Calendar.DAY_OF_YEAR, 1) },
            getTodayAt(19, 0).apply { add(Calendar.DAY_OF_YEAR, 1) }
        ).filter { time ->
            time.timeInMillis > now.timeInMillis && isEnabledTime(time) && !isQuietHour(time)
        }.sortedBy { it.timeInMillis }

        val nextTime = nextTimes.firstOrNull() ?: return

        try {
            val intent = Intent(context, EmotionalCheckInReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context, 1001, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextTime.timeInMillis, pendingIntent)
        } catch (e: Exception) {
            android.util.Log.e("AURA_EMOTIONAL", "Failed to schedule check-in", e)
        }
    }

    private fun getTodayAt(hour: Int, minute: Int): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun isEnabledTime(time: Calendar): Boolean {
        val hour = time.get(Calendar.HOUR_OF_DAY)
        return when {
            hour < 12 -> prefs.checkInMorningEnabled
            hour < 17 -> prefs.checkInAfternoonEnabled
            else -> prefs.checkInEveningEnabled
        }
    }

    private fun isQuietHour(time: Calendar): Boolean {
        val start = prefs.quietHoursStartHour
        val end = prefs.quietHoursEndHour
        val current = time.get(Calendar.HOUR_OF_DAY)
        
        return if (start < end) {
            current in start until end
        } else {
            current >= start || current < end
        }
    }
}