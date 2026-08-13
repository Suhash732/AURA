package com.aura.ai.domain.voice

enum class VoiceState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING,
    ERROR
}

data class VoiceError(
    val message: String,
    val canRetry: Boolean = true
)
