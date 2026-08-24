package com.aura.ai.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.ui.components.AuraMicButton
import com.aura.ai.ui.components.AuraQuickAction
import com.aura.ai.ui.components.AuraStatusIndicator
import com.aura.ai.ui.components.AuraVisualCenter

import com.aura.ai.ui.theme.AuraMotion
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.voice.wake.TextWakeParser
import java.util.Calendar

@Composable
fun VoiceScreen(
    voiceViewModel: VoiceViewModel,
    
    onNavigateToReminders: () -> Unit,
    onNavigateToMemory: () -> Unit
) {
    val state by voiceViewModel.voiceState.collectAsState()
    val transcription by voiceViewModel.transcription.collectAsState()
    val error by voiceViewModel.error.collectAsState()
    val suggestions = emptyList<Any>()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var wakeText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            voiceViewModel.onMicrophoneTap()
        }
    }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 0..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = AuraSpacing.xxxl, bottom = 80.dp), // 80dp to clear bottom nav
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AuraSpacing.xxl),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(AuraSpacing.xs))
            Text(
                text = "What can I help with?",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(AuraSpacing.lg))
            
            // Subtle status indicator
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
        }
        
        Spacer(modifier = Modifier.weight(1f))

        // Center Visual
        AuraVisualCenter(state = state)

        Spacer(modifier = Modifier.weight(1f))

        // Transcript / AURA Response
        AnimatedVisibility(
            visible = transcription.isNotEmpty(),
            enter = fadeIn(animationSpec = AuraMotion.tweenContent()) + slideInVertically(initialOffsetY = { 20 }),
            exit = fadeOut(animationSpec = AuraMotion.tweenMicro())
        ) {
            Text(
                text = transcription,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
            )
        }

        // Text Wake Activation Field
        AnimatedVisibility(
            visible = state == VoiceState.IDLE || state == VoiceState.WAKE_WORD_MONITORING,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OutlinedTextField(
                value = wakeText,
                onValueChange = { newValue ->
                    wakeText = newValue
                    if (TextWakeParser.isWakePhrase(newValue)) {
                        wakeText = ""
                        keyboardController?.hide()
                        voiceViewModel.onTextWakeWordEntered()
                    }
                },
                placeholder = { Text("Type \"Hey AURA\" to activate") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuraSpacing.xxl),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = MaterialTheme.shapes.large,
                singleLine = true
            )
        }

        Spacer(modifier = Modifier.height(AuraSpacing.xl))

        // Microphone Button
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
        
        Spacer(modifier = Modifier.height(AuraSpacing.sm))
        
        val micLabel = when(state) {
            VoiceState.LISTENING -> "Listening..."
            VoiceState.PROCESSING -> "Thinking..."
            VoiceState.SPEAKING -> "Speaking..."
            else -> "Tap to speak"
        }
        Text(
            text = micLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        
        if (state == VoiceState.ERROR && error != null) {
            Spacer(modifier = Modifier.height(AuraSpacing.sm))
            Text(
                text = error!!.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = AuraSpacing.xl)
            )
        }

        Spacer(modifier = Modifier.height(AuraSpacing.xxxl))

        // Quick Actions
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = AuraSpacing.xxl),
            horizontalArrangement = Arrangement.spacedBy(AuraSpacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item {
                AuraQuickAction(icon = Icons.Default.Check, text = "Reminders", onClick = onNavigateToReminders)
            }
            item {
                AuraQuickAction(icon = Icons.Default.Psychology, text = "Memory", onClick = onNavigateToMemory)
            }
            item {
                AuraQuickAction(icon = Icons.Default.Calculate, text = "Calculator", onClick = { /* Hook up if requested */ })
            }
            item {
                AuraQuickAction(icon = Icons.Default.Navigation, text = "Navigate", onClick = { /* Hook up if requested */ })
            }
        }
        
        // Smart Suggestions
        if (false) {
            Spacer(modifier = Modifier.height(AuraSpacing.xl))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AuraSpacing.xxl),
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(AuraSpacing.lg)) {
                    Text(
                        text = "",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(AuraSpacing.xs))
                    Text(
                        text = "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}


