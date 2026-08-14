package com.aura.ai.device

interface DeviceCapabilityHandler {
    suspend fun execute(request: ClientToolCall): ClientActionResult
}