package com.aura.ai.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

// Request DTO matching backend OrchestratorRequest
data class OrchestratorRequestDto(
    @SerializedName("user_id") val userId: String,
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("message") val message: String?,
    @SerializedName("tool_results") val toolResults: List<ToolResultInputDto>? = null,
    @SerializedName("metadata") val metadata: Map<String, Any>? = null
)

data class ToolResultInputDto(
    @SerializedName("tool_call_id") val toolCallId: String,
    @SerializedName("name") val name: String,
    @SerializedName("result") val result: Map<String, Any>
)

// Response DTO matching backend OrchestratorResponse
data class OrchestratorResponseDto(
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("response") val response: String?,
    @SerializedName("tool_calls") val toolCalls: List<Map<String, Any>>,
    @SerializedName("status") val status: String,
    @SerializedName("metadata") val metadata: Map<String, Any>?
)

interface AuraApiService {
    @POST("/ai/converse")
    suspend fun converse(@Body request: OrchestratorRequestDto): OrchestratorResponseDto
}

object AuraApiClient {
    // 10.0.2.2 is the Android emulator alias to host machine localhost
    private const val BASE_URL = "http://10.0.2.2:8000"

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: AuraApiService = retrofit.create(AuraApiService::class.java)
}
