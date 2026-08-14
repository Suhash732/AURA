package com.aura.ai.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET
import retrofit2.http.Path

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

data class NotificationListResponse(val notifications: List<NotificationResponse>)
data class NotificationResponse(
    val id: String,
    val title: String,
    val body: String,
    val notification_type: String,
    val priority: String,
    val status: String,
    val is_active: Boolean,
    val created_at: String
)

data class DeviceRegistrationRequestDto(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("fcm_token") val fcmToken: String,
    @SerializedName("platform") val platform: String = "android",
    @SerializedName("app_version") val appVersion: String = "1.0"
)

data class DeviceRegistrationResponseDto(
    @SerializedName("device_id") val deviceId: String,
    @SerializedName("registered") val registered: Boolean
)

interface AuraApiService {
    @POST("/ai/converse")
    suspend fun converse(@Body request: OrchestratorRequestDto): OrchestratorResponseDto

    @GET("/notifications")
    suspend fun listNotifications(): NotificationListResponse

    @POST("/notifications/{id}/read")
    suspend fun markNotificationRead(@Path("id") id: String)
    
    @POST("/notifications/{id}/dismiss")
    suspend fun dismissNotification(@Path("id") id: String)

    @POST("/devices/register")
    suspend fun registerDevice(@Body request: DeviceRegistrationRequestDto): DeviceRegistrationResponseDto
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
