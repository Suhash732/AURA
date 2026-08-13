package com.aura.ai.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// MVP Stub Screen
@Composable
fun GoalScreen() {
    Column(modifier = Modifier.padding(16.dp).fillMaxSize()) {
        Text(text = "Active Goals", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Goals sync via Voice commands (e.g. 'Create a goal').")
        
        // MVP: Just show a placeholder list
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(listOf("Read books - 7/20", "Run 5k - 0/5")) { goalStr ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(text = goalStr, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
