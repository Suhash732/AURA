package com.aura.ai.ui.automation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.aura.ai.ui.components.AuraEmptyState
import com.aura.ai.ui.components.AuraListRow
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing

@Composable
fun AutomationScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = AuraSpacing.xxl)) {
        AuraTopBar(title = "Active Automations")
        
        Text(
            text = "Automations sync via Voice commands (e.g. 'Remind me daily at 8AM').",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )
        Spacer(modifier = Modifier.height(AuraSpacing.lg))
        
        val automations = listOf("Morning Reminder (07:00) - ENABLED", "Weekly Review (Monday 18:00) - ENABLED")
        
        if (automations.isEmpty()) {
            AuraEmptyState(
                title = "No automations active",
                message = "Create automations with voice commands.",
                icon = Icons.Default.Bolt,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(automations) { autoStr ->
                    AuraListRow(title = autoStr)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}