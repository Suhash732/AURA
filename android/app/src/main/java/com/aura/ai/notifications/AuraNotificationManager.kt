package com.aura.ai.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aura.ai.MainActivity
import com.aura.ai.R

class AuraNotificationManager(private val context: Context) {

    init {
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val general = NotificationChannel(
                NotificationChannels.AURA_GENERAL,
                "General",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            val reminders = NotificationChannel(
                NotificationChannels.AURA_REMINDERS,
                "Reminders",
                NotificationManager.IMPORTANCE_HIGH
            )
            val automations = NotificationChannel(
                NotificationChannels.AURA_AUTOMATIONS,
                "Automations",
                NotificationManager.IMPORTANCE_LOW
            )
            val important = NotificationChannel(
                NotificationChannels.AURA_IMPORTANT,
                "Important",
                NotificationManager.IMPORTANCE_HIGH
            )

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannels(listOf(general, reminders, automations, important))
        }
    }

    fun showNotification(payload: NotificationPayload) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("route", getRouteForType(payload.type))
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, payload.id.hashCode(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        // Setup Dismiss Action
        val dismissIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = "DISMISS"
            putExtra("id", payload.id)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context, payload.id.hashCode(), dismissIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Setup Read Action
        val readIntent = Intent(context, NotificationReceiver::class.java).apply {
            action = "MARK_READ"
            putExtra("id", payload.id)
        }
        val readPending = PendingIntent.getBroadcast(
            context, payload.id.hashCode(), readIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, payload.channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Fallback icon
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Dismiss", dismissPending)
            .addAction(android.R.drawable.ic_menu_view, "Mark Read", readPending)

        with(NotificationManagerCompat.from(context)) {
            // Suppress warning because permissions are handled by MainActivity at runtime
            try {
                notify(payload.id.hashCode(), builder.build())
            } catch (e: SecurityException) {
                // Post notifications permission not granted
            }
        }
    }
    
    private fun getRouteForType(type: String): String {
        return when (type) {
            "TASK_REMINDER" -> "tasks"
            "GOAL_UPDATE", "GOAL_COMPLETED" -> "goals"
            "AUTOMATION_RESULT" -> "automations"
            "SYSTEM" -> "notifications"
            else -> "notifications"
        }
    }
}
