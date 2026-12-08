
package com.aura.ai.ui.emotional

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.AppDatabase
import com.aura.ai.emotional.conversation.EmotionalSessionManager
import com.aura.ai.emotional.intelligence.EmotionalIntelligenceEngine
import com.aura.ai.emotional.intelligence.IntelligenceResult
import com.aura.ai.emotional.repository.EmotionalRepository
import com.aura.ai.emotional.safety.EmotionalSafetyClassifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class Sender { USER, AURA, SYSTEM }

enum class MessageStatus { SENDING, SENT, FAILED }

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: Sender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.SENT
)

enum class CompanionEmotion {
    NEUTRAL, HAPPY, SAD, STRESSED, ANGRY, ANXIOUS, OVERWHELMED, FRUSTRATED, EXCITED, CONFUSED, UNKNOWN
}

enum class CompanionMode {
    LISTENING, SUPPORTIVE, PROBLEM_SOLVING, PLANNING, REFLECTION
}

sealed interface CompanionResponse {
    data class Success(val message: String) : CompanionResponse
    data class LocalResponse(val message: String) : CompanionResponse
    data class BackendError(val message: String, val retryable: Boolean) : CompanionResponse
    data object Idle : CompanionResponse
    data object Processing : CompanionResponse
}

sealed class LocalEmotionalIntent {
    data class Detected(val emotion: CompanionEmotion, val response: String) : LocalEmotionalIntent()
    data object NotDetected : LocalEmotionalIntent()
}

enum class ConversationState { IDLE, LISTENING, THINKING, RESPONDING, ERROR, ENDED }

class EmotionalConversationViewModel(application: Application) : AndroidViewModel(application) {
    
    private val database = AppDatabase.getDatabase(application)
    private val repository = EmotionalRepository(
        database.emotionalSessionDao(),
        database.moodSnapshotDao(),
        database.activeSituationDao()
    )
    private val sessionManager = EmotionalSessionManager(repository)
    private val safetyClassifier = EmotionalSafetyClassifier()
    private val intelligenceEngine = EmotionalIntelligenceEngine()
    private val memoryRepository = com.aura.ai.data.MemoryRepository(database.memoryDao())

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages

    private val _conversationState = MutableStateFlow(ConversationState.IDLE)
    val conversationState: StateFlow<ConversationState> = _conversationState
    
    private val _responseState = MutableStateFlow<CompanionResponse>(CompanionResponse.Idle)
    val responseState: StateFlow<CompanionResponse> = _responseState
    
    private val _supportMode = MutableStateFlow(CompanionMode.LISTENING)
    val supportMode: StateFlow<CompanionMode> = _supportMode
    
    private val _currentEmotion = MutableStateFlow(CompanionEmotion.UNKNOWN)
    
    private var sessionId: String? = null
    private var currentMoodStr: String = "OKAY"
    private var sessionStartTime: Long = System.currentTimeMillis()
    
    private val processedMessageIds = mutableSetOf<String>()
    private var lastUserMessageText: String? = null
    
    fun initializeSession(initialMood: String?, initialNotes: String?) {
        viewModelScope.launch {
            currentMoodStr = initialMood ?: "OKAY"
            val session = sessionManager.getOrCreateActiveSession(currentMoodStr)
            sessionId = session.id
            sessionStartTime = session.startedAt
            
            if (_messages.value.isEmpty()) {
                val introText = when (initialMood) {
                    "LOW", "STRESSED", "SAD", "ANXIOUS" -> "I'm here with you. You don't have to figure everything out alone. Do you want to tell me what happened?"
                    else -> "I'm here for you. How can I help today?"
                }
                
                _messages.value = listOf(
                    ChatMessage(sender = Sender.AURA, text = introText)
                )
                
                if (!initialNotes.isNullOrBlank()) {
                    sendMessage(initialNotes)
                }
            }
        }
    }

    fun sendMessage(text: String, messageId: String = UUID.randomUUID().toString()) {
        if (text.isBlank() || _responseState.value is CompanionResponse.Processing) return
        if (processedMessageIds.contains(messageId)) return
        processedMessageIds.add(messageId)
        
        lastUserMessageText = text
        val userMessage = ChatMessage(id = messageId, sender = Sender.USER, text = text)
        _messages.value = _messages.value + userMessage
        
        processMessage(userMessage.text)
    }
    
    fun retryLastMessage() {
        if (_responseState.value is CompanionResponse.Processing) return
        val text = lastUserMessageText ?: return
        processMessage(text)
    }

    private fun detectEmotionLocally(text: String): LocalEmotionalIntent {
        val lower = text.lowercase().trim()
        val exactMatches = listOf(
            "i am sad", "i'm sad", "i feel sad", "i'm feeling sad", "i've been feeling sad"
        )
        if (exactMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.SAD, "I'm really sorry you're feeling sad. I'm here for you, just to listen or to talk.")
        }
        
        val stressedMatches = listOf("i am stressed", "i'm stressed", "i feel stressed", "i'm feeling stressed")
        if (stressedMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.STRESSED, "I hear you. It sounds like things feel heavy right now. Do you want to tell me what's stressing you out?")
        }
        
        val anxiousMatches = listOf("i am anxious", "i'm anxious", "i feel anxious", "i'm feeling anxious", "i'm worried")
        if (anxiousMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.ANXIOUS, "Anxiety can be really tough. Take a slow breath. I'm right here with you.")
        }
        
        val overwhelmMatches = listOf("i am overwhelmed", "i'm overwhelmed", "i feel overwhelmed", "i'm feeling overwhelmed")
        if (overwhelmMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.OVERWHELMED, "When everything feels overwhelming, it's okay to just pause. How can I best support you right now?")
        }
        
        val angryMatches = listOf("i am angry", "i'm angry", "i feel angry", "i'm feeling angry", "i am mad", "i'm mad")
        if (angryMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.ANGRY, "It makes complete sense to feel frustrated. I'm here. You can vent to me as much as you need.")
        }
        
        val lonelyMatches = listOf("i am lonely", "i'm lonely", "i feel lonely", "i'm feeling lonely", "i feel alone")
        if (lonelyMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.UNKNOWN, "I'm sorry you're feeling lonely. You're not alone right now, I'm here with you.")
        }
        
        val tiredMatches = listOf("i am tired", "i'm tired", "i feel tired", "i'm feeling tired", "i'm exhausted")
        if (tiredMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.UNKNOWN, "It sounds like you really need some rest. Take it easy, I'm here if you want to chat.")
        }
        
        val happyMatches = listOf("i am happy", "i'm happy", "i feel happy", "i'm feeling great", "i feel great", "i'm feeling good")
        if (happyMatches.any { lower == it }) {
            return LocalEmotionalIntent.Detected(CompanionEmotion.HAPPY, "That's wonderful to hear! I'm glad things are going well.")
        }
        
        return LocalEmotionalIntent.NotDetected
    }

    private fun processMessage(text: String, requestId: String = java.util.UUID.randomUUID().toString()) {
        val memoryToolCall = com.aura.ai.voice.memory.MemoryCommandParser.parse(text, text.lowercase())
        if (memoryToolCall != null && memoryToolCall.name == "ANDROID_MEMORY_SAVE") {
            val fact = memoryToolCall.arguments["fact"]?.toString()
            val category = memoryToolCall.arguments["category"]?.toString() ?: "GENERAL"
            if (fact != null) {
                viewModelScope.launch { memoryRepository.insert(fact, category, isExplicit = true) }
            }
        }
        viewModelScope.launch {
            _conversationState.value = ConversationState.THINKING
            _responseState.value = CompanionResponse.Processing
            
            // 1. Safety Filter First
            val classification = safetyClassifier.classify(text)
            val isSafe = classification == com.aura.ai.emotional.safety.SafetyClassification.SAFE || classification == com.aura.ai.emotional.safety.SafetyClassification.DISTRESSED
            
            if (!isSafe) {
                val auraResponseText = safetyClassifier.getSafetyResponse(classification) ?: "I'm here for you. Please seek help if you feel unsafe."
                emitResponse(auraResponseText, CompanionResponse.LocalResponse(auraResponseText))
                return@launch
            }
            
            // 2. Local Emotion Match
            val localIntent = detectEmotionLocally(text)
            if (localIntent is LocalEmotionalIntent.Detected) {
                if (localIntent.emotion != CompanionEmotion.UNKNOWN) {
                    _currentEmotion.value = localIntent.emotion
                }
                emitResponse(localIntent.response, CompanionResponse.LocalResponse(localIntent.response))
                return@launch
            }
            
            // 3. Network AI Request
            try {
                val activeSituation = sessionManager.getMostRecentSituation()
                val result = intelligenceEngine.generateResponse(requestId,
                    userMessage = text,
                    history = _messages.value, // Include full context
                    currentMood = currentMoodStr,
                    supportMode = _supportMode.value,
                    activeSituation = activeSituation,
                    sessionStartTime = sessionStartTime
                )
                
                when (result) {
                    is IntelligenceResult.Success -> {
                        val responseTxt = result.text
                        if (result.situationUpdate != null) {
                            sessionManager.saveSituationUpdate(result.situationUpdate, currentMoodStr)
                        }
                        emitResponse(responseTxt, CompanionResponse.Success(responseTxt))
                    }
                    is IntelligenceResult.Failure -> {
                        _conversationState.value = ConversationState.ERROR
                        _responseState.value = CompanionResponse.BackendError(
                            result.error.message ?: "I'm still here. I couldn't reach my full conversation service right now. You can try again, or keep talking to me.",
                            retryable = result.retryable
                        )
                    }
                    is IntelligenceResult.EmptyResponse -> {
                        _conversationState.value = ConversationState.ERROR
                        _responseState.value = CompanionResponse.BackendError(
                            "I'm here, but I didn't get a proper response from the service. You can try again.",
                            retryable = true
                        )
                    }
                }
            } catch (e: Exception) {
                _conversationState.value = ConversationState.ERROR
                _responseState.value = CompanionResponse.BackendError(
                    "I'm still here. I couldn't reach my full conversation service right now. You can try again, or keep talking to me.",
                    retryable = true
                )
            }
        }
    }
    
    private suspend fun emitResponse(text: String, state: CompanionResponse) {
        _conversationState.value = ConversationState.RESPONDING
        delay(400) // Simulated typing
        
        val auraMessage = ChatMessage(sender = Sender.AURA, text = text)
        _messages.value = _messages.value + auraMessage
        
        _conversationState.value = ConversationState.IDLE
        _responseState.value = state
    }
    
    fun setListeningState(isListening: Boolean) {
        if (_conversationState.value != ConversationState.THINKING && _conversationState.value != ConversationState.RESPONDING) {
            _conversationState.value = if (isListening) ConversationState.LISTENING else ConversationState.IDLE
        }
    }

    fun setSupportMode(mode: CompanionMode) {
        _supportMode.value = mode
        
        viewModelScope.launch {
            sessionId?.let {
                val mappedMode = when(mode) {
                    CompanionMode.LISTENING -> com.aura.ai.emotional.model.SupportMode.LISTENING
                    CompanionMode.SUPPORTIVE -> com.aura.ai.emotional.model.SupportMode.EMOTIONAL_SUPPORT
                    CompanionMode.PROBLEM_SOLVING -> com.aura.ai.emotional.model.SupportMode.PROBLEM_SOLVING
                    CompanionMode.PLANNING -> com.aura.ai.emotional.model.SupportMode.ACTION_PLANNING
                    CompanionMode.REFLECTION -> com.aura.ai.emotional.model.SupportMode.FOLLOW_UP
                }
                sessionManager.updateSupportMode(it, mappedMode)
            }
        }
    }

    fun acknowledgeFeelingBetter() {
        setSupportMode(CompanionMode.REFLECTION)
        viewModelScope.launch {
            emitResponse("I'm glad you're feeling a bit better. Would you like to keep talking, or leave it here for now?", CompanionResponse.LocalResponse("Feeling better acknowledged."))
        }
    }

    fun endConversation() {
        viewModelScope.launch {
            sessionId?.let {
                sessionManager.endSession(it, "Completed chat session")
            }
            _conversationState.value = ConversationState.ENDED
        }
    }
}





