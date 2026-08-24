
package com.aura.ai.ui.today

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.components.AuraMicButton
import com.aura.ai.ui.components.AuraStatusIndicator
import com.aura.ai.ui.components.AuraVisualCenter
import com.aura.ai.ui.theme.AuraMotion
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.ui.voice.VoiceViewModel
import com.aura.ai.voice.wake.TextWakeParser

@Composable
fun TodayVoiceControlSection(voiceViewModel: VoiceViewModel) {
    val state by voiceViewModel.voiceState.collectAsState()
    val transcription by voiceViewModel.transcription.collectAsState()
    val error by voiceViewModel.error.collectAsState()
    
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            voiceViewModel.onMicrophoneTap()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuraSpacing.sm),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuraSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val statusColor = if (state == VoiceState.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            val statusText = when(state) {
                VoiceState.IDLE -> "Ready"
                VoiceState.WAKE_WORD_MONITORING -> "Listening for wake word..."
                VoiceState.LISTENING -> "Listening"
                VoiceState.PROCESSING -> "Processing"
                VoiceState.SPEAKING -> "Speaking"
                VoiceState.ERROR -> "Error"
                else -> "Ready"
            }
            
            AuraStatusIndicator(text = statusText, color = statusColor)
            Spacer(modifier = Modifier.height(AuraSpacing.md))
            
            AuraVisualCenter(state = state)
            
            Spacer(modifier = Modifier.height(AuraSpacing.md))
            
            AnimatedVisibility(
                visible = transcription.isNotEmpty(),
                enter = fadeIn() + slideInVertically(initialOffsetY = { 20 }),
                exit = fadeOut()
            ) {
                Text(
                    text = transcription,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(bottom = AuraSpacing.md)
                )
            }
            
            AuraMicButton(
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING || state == VoiceState.PROCESSING) {
                            voiceViewModel.onStopTap()
                        } else {
                            voiceViewModel.onMicrophoneTap()
                        }
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                isListening = state == VoiceState.LISTENING || state == VoiceState.WAKE_WORD_MONITORING || state == VoiceState.BARGE_IN,
                isProcessing = state == VoiceState.PROCESSING
            )
            
            if (state == VoiceState.ERROR && error != null) {
                Spacer(modifier = Modifier.height(AuraSpacing.sm))
                Text(
                    text = error!!.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
