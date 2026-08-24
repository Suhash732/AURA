
package com.aura.ai.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.theme.AuraSpacing

@Composable
fun VoiceInteractionOverlay(
    voiceViewModel: VoiceViewModel,
    onClose: () -> Unit
) {
    val state by voiceViewModel.voiceState.collectAsState()
    val transcription by voiceViewModel.transcription.collectAsState()
    val error by voiceViewModel.error.collectAsState()
    
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            voiceViewModel.onMicrophoneTap()
        } else {
            onClose()
        }
    }

    LaunchedEffect(Unit) {
        val hasPermission = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            if (state == VoiceState.IDLE) {
                voiceViewModel.onMicrophoneTap()
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(enabled = false) { /* intercept clicks */ },
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.xxl) 
                .padding(bottom = 80.dp), // Avoid Scaffold FAB overlap
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AuraSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AURA",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                
                Spacer(modifier = Modifier.height(AuraSpacing.md))
                
                val statusText = when(state) {
                    VoiceState.LISTENING -> "Listening..."
                    VoiceState.PROCESSING -> "Thinking..."
                    VoiceState.SPEAKING -> "Speaking..."
                    VoiceState.ERROR -> "Error"
                    else -> "Ready"
                }
                
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state == VoiceState.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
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

                Spacer(modifier = Modifier.height(AuraSpacing.lg))
                
                AnimatedVisibility(visible = transcription.isNotEmpty()) {
                    Text(
                        text = transcription,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = AuraSpacing.lg)
                    )
                }
            }
        }
    }
}
