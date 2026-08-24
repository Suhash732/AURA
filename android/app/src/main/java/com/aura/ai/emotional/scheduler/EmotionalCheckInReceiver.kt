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

class EmotionalCheckInReceiver : BroadcastReceiver() {
    companion object {
        const val CHANNEL_ID = "AURA_EMOTIONAL_COMPANION"
        const val NOTIFICATION_ID = 2001
        
        const val ACTION_MOOD = "com.aura.ai.emotional.ACTION_MOOD"
        const val EXTRA_MOOD = "extra_mood"
        const val ACTION_TALK = "com.aura.ai.emotional.ACTION_TALK"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = EmotionalPreferences(context)
        if (!prefs.checkInsEnabled) return

        showNotification(context)

        EmotionalCheckInScheduler(context).scheduleNextCheckIn()
    }

    private fun showNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AURA Emotional Companion",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Periodic emotional check-ins from AURA"
            }
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "emotional_checkin")
        }
        val pi = PendingIntent.getActivity(
            context, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val goodIntent = createMoodActionIntent(context, "GOOD")
        val okayIntent = createMoodActionIntent(context, "OKAY")
        val stressedIntent = createMoodActionIntent(context, "STRESSED")
        val lowIntent = createMoodActionIntent(context, "LOW")
        val talkIntent = createTalkActionIntent(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AURA")
            .setContentText("Hey, how are you feeling right now?")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .addAction(0, "I'm good", goodIntent)
            .addAction(0, "I'm okay", okayIntent)
            .addAction(0, "I'm stressed", stressedIntent)
            .addAction(0, "I'm feeling low", lowIntent)
            .addAction(0, "Talk to AURA", talkIntent)
            .build()

        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun createMoodActionIntent(context: Context, mood: String): PendingIntent {
        val intent = Intent(context, EmotionalActionReceiver::class.java).apply {
            action = ACTION_MOOD
            putExtra(EXTRA_MOOD, mood)
        }
        return PendingIntent.getBroadcast(
            context, mood.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createTalkActionIntent(context: Context): PendingIntent {
        val intent = Intent(context, EmotionalActionReceiver::class.java).apply {
            action = ACTION_TALK
        }
        return PendingIntent.getBroadcast(
            context, ACTION_TALK.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}