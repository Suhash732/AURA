package com.aura.wakeword.ui

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aura.wakeword.WakeWordService
import com.aura.wakeword.WakeWordState
import com.aura.wakeword.WakeWordController
import android.util.Log

@Composable
fun WakeWordControlUI() {
    val context = LocalContext.current
    
    // Safety init if UI is loaded before service
    if (WakeWordService.controller == null) {
        WakeWordService.controller = WakeWordController(context.applicationContext)
    }
    
    val stateFlow = WakeWordService.controller?.state ?: kotlinx.coroutines.flow.MutableStateFlow(WakeWordState.DISABLED)
    val state by stateFlow.collectAsState()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = com.aura.ai.ui.theme.AuraSpacing.xxl),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row with Icon and Title
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.SettingsVoice,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AURA Voice Activation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Use Listen Now for one voice command. The microphone turns off automatically afterward.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Status and Description mapping based on requirements
            val statusText: String
            val descriptionText: String
            var statusColor = MaterialTheme.colorScheme.onSurface
            
            when (state) {
                WakeWordState.DISABLED -> {
                    statusText = "Disabled"
                    descriptionText = "Enable this feature to activate one voice command from the notification."
                }
                WakeWordState.STARTING, WakeWordState.STARTING_COMMAND_CAPTURE -> {
                    statusText = "Starting…"
                    descriptionText = "Preparing one voice command."
                    statusColor = MaterialTheme.colorScheme.primary
                }
                WakeWordState.READY, WakeWordState.WAITING_FOR_MANUAL_ACTIVATION, WakeWordState.WAITING_FOR_WAKE_WORD -> {
                    statusText = "Ready"
                    descriptionText = "Tap Listen Now in the notification to issue one command."
                    statusColor = MaterialTheme.colorScheme.primary
                }
                WakeWordState.LISTENING_FOR_COMMAND -> {
                    statusText = "Listening for one command…"
                    descriptionText = "Speak one command now."
                    statusColor = MaterialTheme.colorScheme.primary
                }
                WakeWordState.COMMAND_RECEIVED, WakeWordState.EXECUTING_COMMAND -> {
                    statusText = "Processing command…"
                    descriptionText = "AURA is executing your command."
                    statusColor = MaterialTheme.colorScheme.primary
                }
                WakeWordState.COMMAND_COMPLETED, WakeWordState.STOPPING -> {
                    statusText = "Command completed"
                    descriptionText = "The microphone has been released. Voice activation is now off."
                    statusColor = MaterialTheme.colorScheme.primary
                }
                WakeWordState.MICROPHONE_BUSY -> {
                    statusText = "Microphone busy"
                    descriptionText = "Finish the current AURA voice session before using voice activation."
                    statusColor = MaterialTheme.colorScheme.error
                }
                WakeWordState.ERROR, WakeWordState.TIMEOUT -> {
                    statusText = "Could not start voice activation"
                    // Get the exact error message from the controller if we added an error flow, else generic fallback
                    descriptionText = "An error occurred. Please try again."
                    statusColor = MaterialTheme.colorScheme.error
                }
                else -> {
                    statusText = "Ready"
                    descriptionText = "Voice activation is active."
                    statusColor = MaterialTheme.colorScheme.primary
                }
            }

            Text(text = "Status: $statusText", style = MaterialTheme.typography.labelLarge, color = statusColor)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = descriptionText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Spacer(modifier = Modifier.height(16.dp))

            // Buttons based on State
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state == WakeWordState.DISABLED) {
                    Button(
                        onClick = {
                            Log.i("AURA-WAKEWORD-HOME", "Enable button clicked")
                            try {
                                val intent = Intent(context, WakeWordService::class.java).apply { action = WakeWordService.ACTION_START }
                                context.startForegroundService(intent)
                            } catch (e: Exception) {
                                Log.e("AURA-WAKEWORD-ERROR", "Failed to start foreground service: ${e.message}")
                            }
                        }
                    ) {
                        Text("Enable")
                    }
                } else {
                    Button(
                        onClick = {
                            Log.i("AURA-WAKEWORD-HOME", "Test Listen Now clicked")
                            try {
                                val intent = Intent(context, WakeWordService::class.java).apply { action = WakeWordService.ACTION_MANUAL_WAKE }
                                context.startService(intent)
                            } catch (e: Exception) {
                                Log.e("AURA-WAKEWORD-ERROR", "Failed to start service for manual wake: ${e.message}")
                            }
                        },
                        enabled = state == WakeWordState.READY || state == WakeWordState.WAITING_FOR_MANUAL_ACTIVATION || state == WakeWordState.WAITING_FOR_WAKE_WORD || state == WakeWordState.ERROR || state == WakeWordState.MICROPHONE_BUSY || state == WakeWordState.COMMAND_COMPLETED || state == WakeWordState.TIMEOUT
                    ) {
                        Text("Test Listen Now")
                    }
                    
                    OutlinedButton(
                        onClick = {
                            Log.i("AURA-WAKEWORD-HOME", "Disable button clicked")
                            try {
                                val intent = Intent(context, WakeWordService::class.java).apply { action = WakeWordService.ACTION_STOP }
                                context.startService(intent)
                            } catch (e: Exception) {
                                Log.e("AURA-WAKEWORD-ERROR", "Failed to stop service: ${e.message}")
                            }
                        }
                    ) {
                        Text("Disable")
                    }
                }
            }
        }
    }
}
