package com.aura.ai.voice

object PendingCommandStore {
    var state: PendingState = PendingState.NONE
    var payload: Map<String, Any>? = null
    var timestamp: Long = 0L

    enum class PendingState {
        NONE,
        WAITING_FOR_REMINDER_TIME,
        WAITING_FOR_REMINDER_CONTENT,
        WAITING_FOR_MEMORY_CONFIRMATION
    }

    fun setPending(newState: PendingState, newPayload: Map<String, Any>) {
        state = newState
        payload = newPayload
        timestamp = System.currentTimeMillis()
    }

    fun clear() {
        state = PendingState.NONE
        payload = null
        timestamp = 0L
    }

    fun getActiveState(): PendingState {
        // Expire after 1 minute
        if (state != PendingState.NONE && System.currentTimeMillis() - timestamp > 60000) {
            clear()
        }
        return state
    }
}
