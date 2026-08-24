package com.aura.ai.ui.notifications

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.aura.ai.network.AuraApiClient
import com.aura.ai.ui.components.AuraSecondaryButton
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing

@Composable
fun NotificationScreen() {
    var notifications by remember { mutableStateOf<List<com.aura.ai.network.NotificationResponse>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    LaunchedEffect(Unit) {
        try {
            val fetched = AuraApiClient.apiService.listNotifications().notifications
            notifications = fetched
            
            // Reconcile with Room
            val db = com.aura.ai.data.AppDatabase.getDatabase(context)
            val entities = fetched.map {
                com.aura.ai.data.NotificationEntity(
                    id = it.id,
                    title = it.title,
                    body = it.body,
                    notificationType = it.notification_type,
                    priority = it.priority,
                    status = it.status,
                    createdAt = System.currentTimeMillis(), // We could parse it.created_at
                    isRead = it.status == "READ"
                )
            }
            db.notificationDao().insertAll(entities)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    Column(modifier = Modifier.fillMaxSize().padding(top = AuraSpacing.xxl)) {
        AuraTopBar(title = "Notifications")
        Spacer(modifier = Modifier.height(AuraSpacing.sm))
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(notifications) { notif ->
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = AuraSpacing.xxl, vertical = AuraSpacing.lg)) {
                    Text(notif.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(notif.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row {
                        AuraSecondaryButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        AuraApiClient.apiService.markNotificationRead(notif.id)
                                        notifications = notifications.map { if (it.id == notif.id) it.copy(status = "READ") else it }
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            }, 
                            text = "Read",
                            icon = Icons.Default.Done
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        AuraSecondaryButton(
                            onClick = {
                                scope.launch {
                                    try {
                                        AuraApiClient.apiService.dismissNotification(notif.id)
                                        notifications = notifications.filter { it.id != notif.id }
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            },
                            text = "Dismiss",
                            icon = Icons.Default.Delete
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}