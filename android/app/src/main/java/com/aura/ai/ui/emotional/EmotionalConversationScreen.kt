
package com.aura.ai.ui.emotional

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.ui.voice.VoiceViewModel
import com.aura.ai.ui.voice.VoiceInteractionOverlay
import com.aura.ai.domain.voice.VoiceState
import kotlinx.coroutines.launch
import androidx.lifecycle.ViewModelProvider
import androidx.activity.ComponentActivity

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmotionalConversationScreen(
    situationId: String?,
    onNavigateBack: () -> Unit,
    viewModel: EmotionalConversationViewModel = viewModel()
) {
    val context = LocalContext.current
    val voiceViewModel: VoiceViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return VoiceViewModel(context as ComponentActivity) as T
            }
        }
    )
    
    val messages by viewModel.messages.collectAsState()
    val conversationState by viewModel.conversationState.collectAsState()
    val responseState by viewModel.responseState.collectAsState()
    val supportMode by viewModel.supportMode.collectAsState()
    
    val voiceState by voiceViewModel.voiceState.collectAsState()
    val transcription by voiceViewModel.transcription.collectAsState()
    
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    
    var showVoiceOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size, conversationState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }
    
    LaunchedEffect(voiceState) {
        if (showVoiceOverlay && voiceState == VoiceState.PROCESSING && transcription.isNotBlank()) {
            val textToSend = transcription
            showVoiceOverlay = false
            voiceViewModel.onStopTap()
            viewModel.sendMessage(textToSend)
        } else if (showVoiceOverlay && (voiceState == VoiceState.IDLE || voiceState == VoiceState.STOPPED || voiceState == VoiceState.TIMEOUT || voiceState == VoiceState.ERROR)) {
             kotlinx.coroutines.delay(2500)
             if (voiceState == VoiceState.IDLE || voiceState == VoiceState.STOPPED || voiceState == VoiceState.TIMEOUT || voiceState == VoiceState.ERROR) {
                 showVoiceOverlay = false
             }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        ) {
            val subtitleText = when (supportMode) {
                CompanionMode.PROBLEM_SOLVING -> "Let's work through this together."
                CompanionMode.PLANNING -> "Let's figure out a plan."
                CompanionMode.REFLECTION -> "Taking a moment to reflect."
                else -> "AURA is here with you."
            }
            
            Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).padding(bottom = 8.dp)) {
                AuraTopBar(title = "Emotional Companion", actionIcon = Icons.AutoMirrored.Filled.ArrowBack, onActionClick = onNavigateBack)
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = AuraSpacing.xxl),
                    textAlign = TextAlign.Center
                )
            }
            
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).padding(horizontal = AuraSpacing.md),
                contentPadding = PaddingValues(vertical = AuraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                items(messages) { message ->
                    val isUser = message.sender == Sender.USER
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Text(
                                text = message.text,
                                modifier = Modifier.padding(AuraSpacing.md),
                                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                
                if (conversationState == ConversationState.THINKING || conversationState == ConversationState.RESPONDING) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Text(
                                    text = "AURA is thinking...",
                                    modifier = Modifier.padding(AuraSpacing.md),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                
                if (conversationState == ConversationState.ERROR && responseState is CompanionResponse.BackendError) {
                    val errorState = responseState as CompanionResponse.BackendError
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.widthIn(max = 280.dp)
                            ) {
                                Column(modifier = Modifier.padding(AuraSpacing.md)) {
                                    Text(
                                        text = errorState.message,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    if (errorState.retryable) {
                                        Spacer(modifier = Modifier.height(AuraSpacing.sm))
                                        Button(
                                            onClick = { viewModel.retryLastMessage() },
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Retry")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Add a dummy item at the end to ensure we can scroll past the error/thinking indicator
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = AuraSpacing.md, vertical = AuraSpacing.sm),
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                SuggestionChip(onClick = { viewModel.setSupportMode(CompanionMode.LISTENING) }, label = { Text("Just listen") })
                SuggestionChip(onClick = { viewModel.setSupportMode(CompanionMode.PROBLEM_SOLVING) }, label = { Text("Help me solve it") })
                SuggestionChip(onClick = { viewModel.setSupportMode(CompanionMode.PLANNING) }, label = { Text("Make a plan") })
                SuggestionChip(onClick = { viewModel.acknowledgeFeelingBetter() }, label = { Text("I'm feeling better") })
                SuggestionChip(onClick = { 
                    viewModel.endConversation() 
                    onNavigateBack()
                }, label = { Text("End conversation") })
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AuraSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Message AURA...") },
                    shape = RoundedCornerShape(24.dp),
                    enabled = conversationState != ConversationState.THINKING && conversationState != ConversationState.RESPONDING,
                    maxLines = 4
                )
                
                Spacer(modifier = Modifier.width(AuraSpacing.sm))
                
                if (inputText.isNotBlank()) {
                    IconButton(
                        onClick = {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                        enabled = conversationState != ConversationState.THINKING && conversationState != ConversationState.RESPONDING
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
                    }
                } else {
                    IconButton(
                        onClick = { showVoiceOverlay = true },
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                        enabled = conversationState != ConversationState.THINKING && conversationState != ConversationState.RESPONDING
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Voice Input")
                    }
                }
            }
        }
        
        if (showVoiceOverlay) {
            VoiceInteractionOverlay(
                voiceViewModel = voiceViewModel,
                onClose = { 
                    showVoiceOverlay = false
                    voiceViewModel.onStopTap()
                }
            )
        }
    }
}
