package com.aura.ai.emotional.capability

import android.content.Context
import android.content.Intent
import com.aura.ai.MainActivity
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.emotional.safety.EmotionalSafetyClassifier
import com.aura.ai.emotional.safety.SafetyClassification

class EmotionalCompanionCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {
    
    private val safetyClassifier = EmotionalSafetyClassifier()
    
    override suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        val transcription = toolCall.arguments["transcription"]?.toString() ?: return ClientActionResult(status = "error", message = "Invalid arguments", errorCode = "INVALID_ARGUMENTS")
        
        val safety = safetyClassifier.classify(transcription)
        if (safety == SafetyClassification.IMMEDIATE_DANGER || safety == SafetyClassification.HIGH_RISK) {
            val response = safetyClassifier.getSafetyResponse(safety)
            return ClientActionResult(
                status = "success",
                message = response
            )
        }
        
        val uiIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("navigate_to", "emotional_conversation")
            putExtra("initial_utterance", transcription)
        }
        context.startActivity(uiIntent)
        
        return ClientActionResult(
            status = "success",
            message = "I am listening."
        )
    }
}