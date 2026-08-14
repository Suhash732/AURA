import os

base = "android/app/src/main/java/com/aura/ai/voice/AuraVoiceSessionManager.kt"

with open(base, "r") as f:
    content = f.read()

# Add imports
imports = """import com.aura.ai.network.ToolResultInputDto
import com.aura.ai.device.DeviceCapabilityExecutor
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.ClientActionResult
import com.google.gson.Gson
"""
if "import com.aura.ai.device.DeviceCapabilityExecutor" not in content:
    content = content.replace("import java.util.UUID", imports + "\nimport java.util.UUID")

# Add executor property
if "private val deviceCapabilityExecutor" not in content:
    content = content.replace("private var conversationId: String = UUID.randomUUID().toString()", "private var conversationId: String = UUID.randomUUID().toString()\n    private val deviceCapabilityExecutor = DeviceCapabilityExecutor(context)")

# Replace processTextWithBackend
new_process = """
    private fun processTextWithBackend(text: String?, toolResults: List<ToolResultInputDto>? = null, loopCount: Int = 0) {
        if (loopCount >= 3) {
            handleError("CLIENT_ACTION_LOOP_LIMIT exceeded.")
            return
        }

        transitionTo(VoiceState.PROCESSING)
        sessionJob?.cancel()
        sessionJob = managerScope.launch {
            try {
                // Backend timeout
                withTimeout(config.backendRequestTimeoutMs * 2) {
                    val request = OrchestratorRequestDto(
                        userId = userId,
                        conversationId = conversationId,
                        message = text,
                        toolResults = toolResults
                    )
                    Log.i("VoiceSession", "Sending request to backend (loop=$loopCount)")
                    val response = AuraApiClient.apiService.converse(request)
                    
                    if (response.status == "client_action_required") {
                        val gson = Gson()
                        val toolCallResults = mutableListOf<ToolResultInputDto>()
                        
                        for (tc in response.toolCalls) {
                            val jsonStr = gson.toJson(tc)
                            val clientToolCall = gson.fromJson(jsonStr, ClientToolCall::class.java)
                            
                            val result = deviceCapabilityExecutor.execute(clientToolCall)
                            val resultMap = mutableMapOf<String, Any>("status" to result.status)
                            if (result.data != null) resultMap["data"] = result.data
                            if (result.errorCode != null) resultMap["error_code"] = result.errorCode
                            if (result.message != null) resultMap["message"] = result.message

                            toolCallResults.add(
                                ToolResultInputDto(
                                    toolCallId = clientToolCall.id ?: "",
                                    name = clientToolCall.name,
                                    result = resultMap
                                )
                            )
                        }
                        
                        // Recurse with results
                        processTextWithBackend(null, toolCallResults, loopCount + 1)
                    } else {
                        val replyText = response.response ?: "Done."
                        speakResponse(replyText)
                    }
                }
            } catch (e: TimeoutCancellationException) {
                handleError("Backend request timed out.")
            } catch (e: Exception) {
                handleError("Backend error: ${e.message}")
            }
        }
    }
"""

old_process_start = "private fun processTextWithBackend(text: String) {"
old_process_end = """        }
    }"""
# Extract the old block safely using string parsing
start_idx = content.find(old_process_start)
if start_idx != -1:
    end_idx = content.find(old_process_end, start_idx) + len(old_process_end)
    content = content[:start_idx] + new_process.strip() + content[end_idx:]

with open(base, "w") as f:
    f.write(content)
print("Replaced processTextWithBackend")
