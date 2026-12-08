package com.aura.ai.ui.finance.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomaticTrackingSettingsScreen(
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE)
    
    var isEnabled by remember { mutableStateOf(prefs.getBoolean("auto_expense_tracking_enabled", false)) }
    var autoSave by remember { mutableStateOf(prefs.getBoolean("auto_save_high_confidence", false)) }
    var hasPermission by remember { 
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED) 
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasPermission = granted
            if (!granted) {
                isEnabled = false
                prefs.edit().putBoolean("auto_expense_tracking_enabled", false).apply()
            }
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Automatic Tracking") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text(
                "AURA can detect eligible transaction SMS messages to automatically record expenses. Messages are processed locally on this device. AURA does not upload your SMS content.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Enable Automatic Tracking", style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { checked ->
                        if (checked && !hasPermission) {
                            launcher.launch(Manifest.permission.RECEIVE_SMS)
                        } else {
                            isEnabled = checked
                            prefs.edit().putBoolean("auto_expense_tracking_enabled", checked).apply()
                        }
                    }
                )
            }
            
            if (isEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-save high confidence", style = MaterialTheme.typography.titleMedium)
                        Text("Automatically save clear transactions without review", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = autoSave,
                        onCheckedChange = { checked ->
                            autoSave = checked
                            prefs.edit().putBoolean("auto_save_high_confidence", checked).apply()
                        }
                    )
                }
            }
            
            if (!hasPermission && isEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Text("SMS Permission is required to read transaction messages.", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
