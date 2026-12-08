package com.aura.ai.emotional.scheduler

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aura.ai.MainActivity
import com.aura.ai.emotional.EmotionalPreferences
import java.util.Calendar

class EmotionalCheckInReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_ID = "aura_emotional_checkins"
        const val NOTIFICATION_ID = 2001
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = EmotionalPreferences(context)
        
        // Safety checks before posting
        if (!prefs.checkInsEnabled) return
        
        val now = Calendar.getInstance()
        val currentHour = now.get(Calendar.HOUR_OF_DAY)
        
        // Check quiet hours
        val start = prefs.quietHoursStartHour
        val end = prefs.quietHoursEndHour
        val inQuietHours = if (start < end) {
            currentHour in start until end
        } else {
            currentHour >= start || currentHour < end
        }
        
        if (inQuietHours) return

        // Prevent duplicate daily notifications
        val lastCheckIn = Calendar.getInstance().apply { timeInMillis = prefs.lastCheckInTime }
        if (now.get(Calendar.YEAR) == lastCheckIn.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == lastCheckIn.get(Calendar.DAY_OF_YEAR)) {
            return // Already sent today
        }

        // We passed all checks, post the notification
        showNotification(context)
        prefs.lastCheckInTime = now.timeInMillis

        // Reschedule for next day
        EmotionalCheckInScheduler(context).scheduleNextCheckIn()
    }

    private fun showNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AURA Emotional Check-ins",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Gentle reminders to check in with how you feel."
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "checkin")
        }
        val pi = PendingIntent.getActivity(
            context, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("How are you feeling?")
            .setContentText("AURA is here if you feel like talking.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }
}
