package com.aura.ai.domain.voice

data class VoiceConfig(
    val speechSilenceTimeoutMs: Long = 6000L,
    val backendRequestTimeoutMs: Long = 10000L,
    val ttsTimeoutMs: Long = 15000L,
    val conversationIdleTimeoutMs: Long = 120000L,
    
    // Config mechanism for wake-word provider selection
    // Current options: "mock", "porcupine", "speech"
    val wakeWordProvider: String = "speech"
)
