package com.aura.ai.fcm

import android.util.Log
import com.aura.ai.device.DeviceIdManager
import com.aura.ai.network.AuraApiClient
import com.aura.ai.network.DeviceRegistrationRequestDto
import com.aura.ai.notifications.AuraNotificationManager
import com.aura.ai.notifications.NotificationChannels
import com.aura.ai.notifications.NotificationPayload
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AuraFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "Refreshed token: $token")
        sendRegistrationToServer(token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d(TAG, "From: ${remoteMessage.from}")

        // Check if message contains a data payload.
        if (remoteMessage.data.isNotEmpty()) {
            Log.d(TAG, "Message data payload: ${remoteMessage.data}")
            handleNow(remoteMessage.data)
        }
    }

    private fun handleNow(data: Map<String, String>) {
        val type = data["type"]
        if (type != "AURA_NOTIFICATION") {
            Log.w(TAG, "Unknown notification payload type: $type")
            return
        }

        val notificationId = data["notification_id"] ?: return
        val notifType = data["notification_type"] ?: "SYSTEM"
        val priority = data["priority"] ?: "DEFAULT"
        val title = data["title"] ?: "AURA"
        val body = data["body"] ?: ""

        val channel = when (priority) {
            "LOW", "DEFAULT" -> NotificationChannels.AURA_GENERAL
            "HIGH" -> NotificationChannels.AURA_REMINDERS
            "URGENT" -> NotificationChannels.AURA_IMPORTANT
            else -> NotificationChannels.AURA_GENERAL
        }

        CoroutineScope(Dispatchers.IO).launch {
            val db = com.aura.ai.data.AppDatabase.getDatabase(applicationContext)
            val exists = db.notificationDao().exists(notificationId)

            if (exists > 0) {
                Log.d(TAG, "Notification $notificationId already exists, deduplicating.")
                return@launch
            }

            val entity = com.aura.ai.data.NotificationEntity(
                id = notificationId,
                title = title,
                body = body,
                notificationType = notifType,
                priority = priority,
                status = "PENDING",
                createdAt = System.currentTimeMillis(),
                isRead = false
            )
            db.notificationDao().insert(entity)

            val payload = NotificationPayload(
                id = notificationId,
                type = notifType,
                title = title,
                body = body,
                priority = priority,
                channel = channel
            )

            val notificationManager = AuraNotificationManager(applicationContext)
            notificationManager.showNotification(payload)
        }
    }

    private fun sendRegistrationToServer(token: String?) {
        if (token == null) return
        
        val deviceIdManager = DeviceIdManager(applicationContext)
        val deviceId = deviceIdManager.getOrCreateDeviceId()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                AuraApiClient.apiService.registerDevice(
                    DeviceRegistrationRequestDto(
                        deviceId = deviceId,
                        fcmToken = token,
                        platform = "android",
                        appVersion = "1.0"
                    )
                )
                Log.d(TAG, "Device registered successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to register device", e)
            }
        }
    }

    companion object {
        private const val TAG = "AuraFCMService"
    }
}
