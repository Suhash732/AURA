package com.aura.ai.emotional.scheduler

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aura.ai.MainActivity

class EmotionalActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(EmotionalCheckInReceiver.NOTIFICATION_ID)

        val action = intent.action
        val uiIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        if (action == EmotionalCheckInReceiver.ACTION_MOOD) {
            val mood = intent.getStringExtra(EmotionalCheckInReceiver.EXTRA_MOOD)
            uiIntent.putExtra("navigate_to", "emotional_checkin")
            uiIntent.putExtra("initial_mood", mood)
        } else if (action == EmotionalCheckInReceiver.ACTION_TALK) {
            uiIntent.putExtra("navigate_to", "emotional_conversation")
        }

        context.startActivity(uiIntent)
    }
}