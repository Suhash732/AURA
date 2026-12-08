package com.aura.ai.ui.today

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.components.AuraMicButton
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.ui.voice.VoiceViewModel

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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.md),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                val statusColor = if (state == VoiceState.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                val statusText = when(state) {
                    VoiceState.IDLE -> "Tap the microphone to speak"
                    VoiceState.STARTING -> "Starting microphone..."
                    VoiceState.LISTENING -> "Listening..."
                    VoiceState.PROCESSING -> "Processing your request..."
                    VoiceState.COMPLETED -> "Command completed"
                    VoiceState.ERROR -> "Try again"
                    VoiceState.CANCELLED -> "Cancelled"
                    VoiceState.WAKE_WORD_MONITORING -> "Listening for wake word..."
                    VoiceState.SPEAKING -> "Speaking..."
                    else -> "Tap the microphone to speak"
                }

                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor
                )

                AnimatedVisibility(
                    visible = transcription.isNotEmpty() && (state == VoiceState.LISTENING || state == VoiceState.PROCESSING || state == VoiceState.COMPLETED),
                    enter = fadeIn() + slideInVertically(initialOffsetY = { 10 }),
                    exit = fadeOut()
                ) {
                    Text(
                        text = transcription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (state == VoiceState.ERROR && error != null) {
                    Text(
                        text = error!!.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            AuraMicButton(
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasPermission) {
                        if (state == VoiceState.LISTENING || state == VoiceState.STARTING || state == VoiceState.PROCESSING) {
                            voiceViewModel.onStopTap()
                        } else {
                            voiceViewModel.onMicrophoneTap()
                        }
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                isListening = state == VoiceState.LISTENING || state == VoiceState.WAKE_WORD_MONITORING || state == VoiceState.BARGE_IN || state == VoiceState.STARTING,
                isProcessing = state == VoiceState.PROCESSING
            )
        }
    }
}
