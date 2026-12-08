package com.aura.wakeword

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class WakeWordService : Service() {

    companion object {
        const val ACTION_START = "com.aura.wakeword.ACTION_START"
        const val ACTION_STOP = "com.aura.wakeword.ACTION_STOP"
        const val ACTION_MANUAL_WAKE = "com.aura.wakeword.ACTION_MANUAL_WAKE"
        private const val CHANNEL_ID = "AURA_WAKE_WORD_ISOLATED"
        private const val NOTIFICATION_ID = 1001
        
        var controller: WakeWordController? = null
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onCreate() {
        super.onCreate()
        if (controller == null) {
            controller = WakeWordController(applicationContext)
        }
        createNotificationChannel()
        
        controller?.state?.onEach { state ->
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (state == WakeWordState.DISABLED) {
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    stopForeground(true)
                }
                stopSelf()
            } else {
                manager.notify(NOTIFICATION_ID, buildNotification(state))
            }
        }?.launchIn(serviceScope)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val currentStateStr = controller?.state?.value?.name ?: "UNKNOWN"
        
        
        safeStartForeground(controller?.state?.value ?: WakeWordState.READY)
        

        when (action) {
            ACTION_START -> {
                controller?.enable()
            }
            ACTION_MANUAL_WAKE -> {
                
                WakeWordForensicLogger.startSession() // Start session here
                val newStateStr = controller?.state?.value?.name ?: "UNKNOWN"
                
                controller?.simulateWakeWordDetected()
            }
            ACTION_STOP -> {
                controller?.disable()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        controller?.destroy()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun safeStartForeground(state: WakeWordState) {
        val notification = buildNotification(state)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    private fun buildNotification(state: WakeWordState): Notification {
        val stopIntent = Intent(this, WakeWordService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        } else {
            PendingIntent.getService(this, 0, stopIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        val wakeIntent = Intent(this, WakeWordService::class.java).apply { action = ACTION_MANUAL_WAKE }
        val wakePendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, 1, wakeIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        } else {
            PendingIntent.getService(this, 1, wakeIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        

        val contentText = when (state) {
            WakeWordState.LISTENING_FOR_COMMAND -> "Listening for one command."
            WakeWordState.COMMAND_COMPLETED -> "Command completed. Voice activation is off."
            WakeWordState.MICROPHONE_BUSY -> "Microphone busy. Please try again."
            WakeWordState.ERROR -> "Error occurred."
            else -> "Tap Listen Now to issue one voice command."
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AURA Manual Voice Activation")
            .setContentText(contentText)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .addAction(android.R.drawable.ic_btn_speak_now, "Listen Now", wakePendingIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Disable", stopPendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "AURA Isolated Wake Word",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Isolated fallback voice activation service"
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }
}
