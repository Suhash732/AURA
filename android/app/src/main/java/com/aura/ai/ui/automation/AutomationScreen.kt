package com.aura.ai.ui.automation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun AutomationScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Automations", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Automations sync via Voice commands (e.g. 'Remind me daily at 8AM').")
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Morning Reminder (07:00) - ENABLED", "Weekly Review (Monday 18:00) - ENABLED")) { autoStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = autoStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
