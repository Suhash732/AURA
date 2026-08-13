package com.aura.ai.actions

object ActionRegistry {
    private val actions = mutableMapOf<String, AndroidAction<*, *>>()

    fun register(action: AndroidAction<*, *>) {
        actions[action.capabilityId] = action
    }

    fun getAction(capabilityId: String): AndroidAction<*, *>? {
        return actions[capabilityId]
    }
}
