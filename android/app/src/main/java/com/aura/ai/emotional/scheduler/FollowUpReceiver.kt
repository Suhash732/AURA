package com.aura.ai.emotional.scheduler

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.aura.ai.MainActivity

class FollowUpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val situationId = intent.getStringExtra("situation_id") ?: return
        
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "emotional_conversation")
            putExtra("situation_id", situationId)
        }
        val pi = PendingIntent.getActivity(
            context, situationId.hashCode(), openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, EmotionalCheckInReceiver.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("AURA Follow-up")
            .setContentText("Hey, just checking in. How are you feeling about what we talked about?")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        nm.notify(situationId.hashCode(), notification)
    }
}