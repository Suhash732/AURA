package com.aura.ai.ui.tasks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// MVP Stub Screen
@Composable
fun TaskScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Tasks", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Tasks sync via Voice commands (e.g. 'Create a task').")
        
        // MVP: Just show a placeholder list
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Finish project (HIGH)", "Call John (MEDIUM)")) { taskStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = taskStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
