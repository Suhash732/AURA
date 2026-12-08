package com.aura.ai.ui.more

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.ui.components.AuraSectionHeader
import com.aura.ai.ui.components.AuraSettingsRow
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing

@Composable
fun MoreScreen(
    onNavigateToFinance: () -> Unit = {},
    onNavigateToAutoTrackerSettings: () -> Unit = {},
    onNavigateToPendingReview: () -> Unit = {},
    onNavigateToTodo: () -> Unit = {},
    onNavigateToDebug: () -> Unit,
    onNavigateToAutomations: () -> Unit,
    onNavigateToGoals: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToEmotionalSettings: () -> Unit = {},
    onNavigateToVoiceSettings: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = AuraSpacing.xxl, bottom = 100.dp)
    ) {
        AuraTopBar(title = "Settings")
        
        Spacer(modifier = Modifier.height(AuraSpacing.lg))
        
        // Assistant Section
        AuraSectionHeader(title = "Assistant")
        AuraSettingsRow(icon = Icons.Default.Mic, title = "Voice", subtitle = "Voice recognition & processing", onClick = onNavigateToVoiceSettings)
        AuraSettingsRow(icon = Icons.Default.Language, title = "Language", subtitle = "English (US)", onClick = {})
        AuraSettingsRow(icon = Icons.Default.SettingsSuggest, title = "Assistant Preferences", subtitle = "Behavior & Personality", onClick = {})
        
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // Productivity Section
        AuraSectionHeader(title = "Productivity")
        AuraSettingsRow(icon = Icons.Default.AccountBalanceWallet, title = "Finance", subtitle = "Expense tracker", onClick = onNavigateToFinance)
        AuraSettingsRow(icon = Icons.Default.CheckCircle, title = "Goals & Habits", subtitle = "Streaks and personal milestones", onClick = onNavigateToGoals)
        AuraSettingsRow(icon = Icons.Default.Check, title = "Reminders", subtitle = "Manage reminder defaults", onClick = {})
        AuraSettingsRow(icon = Icons.Default.Psychology, title = "Memory", subtitle = "View everything AURA knows", onClick = {})
        AuraSettingsRow(icon = Icons.Default.Bolt, title = "Automations", subtitle = "Custom automated workflows", onClick = onNavigateToAutomations)
        AuraSettingsRow(icon = Icons.Default.Flag, title = "Goals", subtitle = "Long-term AI task tracking", onClick = onNavigateToGoals)
        
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        // System Section
        AuraSectionHeader(title = "System")
        AuraSettingsRow(icon = Icons.Default.Notifications, title = "Notifications", subtitle = "Alert preferences", onClick = onNavigateToNotifications)
        AuraSettingsRow(icon = Icons.Default.Security, title = "Permissions", subtitle = "Review Android access", onClick = {})
        
        Spacer(modifier = Modifier.height(AuraSpacing.md))
        com.aura.wakeword.ui.WakeWordControlUI()
        
        Spacer(modifier = Modifier.height(AuraSpacing.md))
        AuraSettingsRow(icon = Icons.Default.Info, title = "About AURA", subtitle = "Version 3.0.0", onClick = {})
    }
}


