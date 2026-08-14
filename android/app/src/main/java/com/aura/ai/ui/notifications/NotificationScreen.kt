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

@OptIn(ExperimentalMaterial3Api::class)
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
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Notifications") }) }
    ) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.fillMaxSize().padding(16.dp)) {
            items(notifications) { notif ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(notif.title, style = MaterialTheme.typography.titleMedium)
                        Text(notif.body, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row {
                            Button(onClick = {
                                scope.launch {
                                    try {
                                        AuraApiClient.apiService.markNotificationRead(notif.id)
                                        notifications = notifications.map { if (it.id == notif.id) it.copy(status = "READ") else it }
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            }, modifier = Modifier.padding(end = 8.dp)) {
                                Icon(Icons.Default.Done, contentDescription = "Read")
                                Text("Read")
                            }
                            OutlinedButton(onClick = {
                                scope.launch {
                                    try {
                                        AuraApiClient.apiService.dismissNotification(notif.id)
                                        notifications = notifications.filter { it.id != notif.id }
                                    } catch (e: Exception) { e.printStackTrace() }
                                }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Dismiss")
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}
