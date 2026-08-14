package com.aura.ai.domain.voice

enum class VoiceState {
    IDLE,
    WAKE_WORD_MONITORING,
    WAKE_WORD_DETECTED,
    LISTENING,
    PROCESSING,
    SPEAKING,
    BARGE_IN,
    STOPPED,
    TIMEOUT,
    ERROR
}

data class VoiceError(
    val message: String,
    val canRetry: Boolean = true
)
