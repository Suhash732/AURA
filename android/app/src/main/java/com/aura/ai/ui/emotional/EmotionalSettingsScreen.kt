package com.aura.ai.ui.emotional

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aura.ai.emotional.EmotionalPreferences
import com.aura.ai.emotional.scheduler.EmotionalCheckInScheduler
import com.aura.ai.ui.components.AuraSectionHeader
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.BuildConfig

@Composable
fun EmotionalSettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: EmotionalSettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val prefs = remember { EmotionalPreferences(context) }
    
    var checkInsEnabled by remember { mutableStateOf(prefs.checkInsEnabled) }
    var memoryEnabled by remember { mutableStateOf(prefs.emotionalMemoryEnabled) }
    var showClearDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            if (isGranted) {
                checkInsEnabled = true
                prefs.checkInsEnabled = true
                EmotionalCheckInScheduler(context).scheduleNextCheckIn()
            } else {
                checkInsEnabled = false
                prefs.checkInsEnabled = false
                EmotionalCheckInScheduler(context).cancelCheckIn()
            }
        }
    )

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear emotional history?") },
            text = { Text("This will permanently remove your saved emotional Companion history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearEmotionalHistory()
                        showClearDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 100.dp)
    ) {
        AuraTopBar(title = "Emotional Settings", actionIcon = Icons.Default.ArrowBack, onActionClick = onNavigateBack)
        
        Text(
            text = "AURA can check in with you and provide a private space to talk.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl, vertical = AuraSpacing.md)
        )
        
        Spacer(modifier = Modifier.height(AuraSpacing.sm))
        
        AuraSectionHeader(title = "Check-ins")
        
        ListItem(
            headlineContent = { Text("Emotional Check-ins") },
            supportingContent = { Text("Let AURA occasionally check in with you.") },
            trailingContent = { 
                Switch(
                    checked = checkInsEnabled, 
                    onCheckedChange = { isChecked ->
                        if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            checkInsEnabled = isChecked
                            prefs.checkInsEnabled = isChecked
                            if (isChecked) {
                                EmotionalCheckInScheduler(context).scheduleNextCheckIn()
                            } else {
                                EmotionalCheckInScheduler(context).cancelCheckIn()
                            }
                        }
                    }
                ) 
            }
        )
        
        if (checkInsEnabled) {
            ListItem(
                headlineContent = { Text("Preferred Time") },
                supportingContent = { Text("Target time: 6:00 PM (1 per day)") }
            )
            ListItem(
                headlineContent = { Text("Quiet Hours") },
                supportingContent = { Text("No check-ins between 9:00 PM and 9:00 AM") }
            )
        }
        
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        
        AuraSectionHeader(title = "Memory")
        
        ListItem(
            headlineContent = { Text("Emotional Memory") },
            supportingContent = { Text("Allow AURA to remember selected emotional context between conversations.") },
            trailingContent = { 
                Switch(
                    checked = memoryEnabled, 
                    onCheckedChange = { 
                        memoryEnabled = it
                        prefs.emotionalMemoryEnabled = it
                    }
                ) 
            }
        )
        
        Spacer(modifier = Modifier.height(AuraSpacing.xl))
        
        AuraSectionHeader(title = "History")
        
        Button(
            onClick = { showClearDialog = true },
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AuraSpacing.xxl)
        ) {
            Text("Clear Emotional History")
        }
        
        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(AuraSpacing.xl))
            
            AuraSectionHeader(title = "Developer / Testing")
            
            Button(
                onClick = {
                    val intent = android.content.Intent(context, com.aura.ai.emotional.scheduler.EmotionalCheckInReceiver::class.java)
                    context.sendBroadcast(intent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuraSpacing.xxl)
            ) {
                Text("Send test check-in")
            }
        }
    }
}
