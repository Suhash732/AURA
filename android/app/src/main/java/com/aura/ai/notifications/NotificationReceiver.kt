package com.aura.ai.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.aura.ai.network.AuraApiClient

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val id = intent.getStringExtra("id") ?: return

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    "DISMISS" -> {
                        AuraApiClient.apiService.dismissNotification(id)
                    }
                    "MARK_READ" -> {
                        AuraApiClient.apiService.markNotificationRead(id)
                    }
                }
            } catch (e: Exception) {
                // Ignore API failures on background action
            }
        }
        
        // Cancel notification from drawer
        with(NotificationManagerCompat.from(context)) {
            cancel(id.hashCode())
        }
    }
}
