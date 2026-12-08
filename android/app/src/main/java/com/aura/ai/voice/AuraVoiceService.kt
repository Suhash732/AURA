package com.aura.ai.voice

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.aura.ai.MainActivity
import com.aura.ai.voiceactivation.AuraVoiceActivationManager
import com.aura.ai.voiceactivation.AuraVoiceActivationPreferences

class AuraVoiceService : Service() {

    private val binder = LocalBinder()
    // Provide a read-only property to the underlying sessionManager
    val sessionManager: AuraVoiceSessionManager
        get() = AuraVoiceActivationManager.getSessionManager(this)

    inner class LocalBinder : Binder() {
        fun getService(): AuraVoiceService = this@AuraVoiceService
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        
        // Ensure hands-free is enabled if the service is recreated by the system
        val prefs = AuraVoiceActivationPreferences(this)
        if (prefs.isHandsFreeEnabled) {
            sessionManager.setHandsFree(true)
        } else {
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "STOP_SERVICE") {
            sessionManager.setHandsFree(false)
            stopForeground(true)
            stopSelf()
            return START_NOT_STICKY
        }

        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val stopIntent = Intent(this, AuraVoiceService::class.java).apply {
            action = "STOP_SERVICE"
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 1, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, "AURA_VOICE_SERVICE")
            .setContentTitle("AURA Hands-Free")
            .setContentText("Listening for 'Hey AURA'")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now) // Default mic icon
            .setContentIntent(pendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Turn Off", stopPendingIntent)
            .setOngoing(true)
            .build()

        startForeground(2, notification)
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                "AURA_VOICE_SERVICE",
                "Voice Monitoring Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(serviceChannel)
        }
    }
}
