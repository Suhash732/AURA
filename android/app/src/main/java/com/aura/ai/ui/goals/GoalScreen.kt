package com.aura.ai.ui.goals

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.aura.ai.ui.components.AuraEmptyState
import com.aura.ai.ui.components.AuraListRow
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing

@Composable
fun GoalScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = AuraSpacing.xxl)) {
        AuraTopBar(title = "Active Goals")
        
        Text(
            text = "Goals sync via Voice commands (e.g. 'Create a goal').",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )
        Spacer(modifier = Modifier.height(AuraSpacing.lg))
        
        val goals = listOf("Read books - 7/20", "Run 5k - 0/5")

        if (goals.isEmpty()) {
            AuraEmptyState(
                title = "No goals active",
                message = "Create goals with voice commands.",
                icon = Icons.Default.Flag,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(goals) { goalStr ->
                    AuraListRow(title = goalStr)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}