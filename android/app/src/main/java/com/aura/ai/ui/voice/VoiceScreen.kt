package com.aura.ai.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.aura.ai.domain.voice.VoiceState

@Composable
fun VoiceScreen(viewModel: VoiceViewModel) {
    val state by viewModel.voiceState.collectAsState()
    val transcription by viewModel.transcription.collectAsState()
    val error by viewModel.error.collectAsState()
    val handsFreeEnabled by viewModel.handsFreeEnabled.collectAsState()
    val context = LocalContext.current

    val permissionsToRequest = mutableListOf(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        permissionsToRequest.add(Manifest.permission.FOREGROUND_SERVICE)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { // Android 14 API 34
        permissionsToRequest.add(Manifest.permission.FOREGROUND_SERVICE_MICROPHONE)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] == true
        if (audioGranted) {
            viewModel.toggleHandsFree()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.onMicrophoneTap()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hands-Free Mode", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.width(16.dp))
            Switch(
                checked = handsFreeEnabled,
                onCheckedChange = {
                    val hasAudioPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasAudioPermission) {
                        viewModel.toggleHandsFree()
                    } else {
                        permissionLauncher.launch(permissionsToRequest.toTypedArray())
                    }
                }
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = when (state) {
                VoiceState.IDLE -> "Tap to speak"
                VoiceState.WAKE_WORD_MONITORING -> "Listening for Hey AURA..."
                VoiceState.WAKE_WORD_DETECTED -> "Wake word detected"
                VoiceState.LISTENING -> "Listening..."
                VoiceState.PROCESSING -> "Thinking..."
                VoiceState.SPEAKING -> "Speaking..."
                VoiceState.BARGE_IN -> "Listening..."
                VoiceState.TIMEOUT -> "Timed out"
                VoiceState.ERROR -> "Voice error"
                VoiceState.STOPPED -> "Hands-free off"
            },
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (state == VoiceState.LISTENING || state == VoiceState.PROCESSING || state == VoiceState.SPEAKING) {
            Text(
                text = transcription,
                style = MaterialTheme.typography.bodyLarge
            )
        }

        if (state == VoiceState.ERROR && error != null) {
            Text(
                text = error!!.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        Row {
            Button(
                onClick = {
                    val hasPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED

                    if (hasPermission) {
                        viewModel.onMicrophoneTap()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = state != VoiceState.PROCESSING,
                modifier = Modifier.size(80.dp)
            ) {
                Text(if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING || state == VoiceState.WAKE_WORD_MONITORING) "Barge In" else "Mic")
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Button(
                onClick = { viewModel.onStopTap() },
                modifier = Modifier.size(80.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Stop")
            }
        }
        
        Spacer(modifier = Modifier.height(48.dp))
        
        if (handsFreeEnabled) {
            Button(onClick = { viewModel.simulateWakeWord() }) {
                Text("DEV: Simulate 'Hey AURA'")
            }
        }
    }
}
