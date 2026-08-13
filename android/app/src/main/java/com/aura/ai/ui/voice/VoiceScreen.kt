package com.aura.ai.ui.voice

import android.Manifest
import android.content.pm.PackageManager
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
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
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
        Text(
            text = when (state) {
                VoiceState.IDLE -> "Tap to speak"
                VoiceState.LISTENING -> "Listening..."
                VoiceState.PROCESSING -> "Thinking..."
                VoiceState.SPEAKING -> "Speaking..."
                VoiceState.ERROR -> "Error"
            },
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (state == VoiceState.LISTENING || state == VoiceState.PROCESSING) {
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

        Button(
            onClick = {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (hasPermission) {
                    viewModel.onMicrophoneTap()
                } else {
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            enabled = state != VoiceState.PROCESSING,
            modifier = Modifier.size(80.dp)
        ) {
            Text(if (state == VoiceState.LISTENING || state == VoiceState.SPEAKING) "Stop" else "Mic")
        }
    }
}
