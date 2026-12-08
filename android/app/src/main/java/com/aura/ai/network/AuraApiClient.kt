package com.aura.ai.network

import com.aura.ai.BuildConfig

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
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

data class ChatMessageDto(
    @SerializedName("sender") val sender: String,
    @SerializedName("text") val text: String,
    @SerializedName("timestamp") val timestamp: Long
)

data class ActiveSituationDto(
    @SerializedName("id") val id: String,
    @SerializedName("title") val title: String,
    @SerializedName("description") val description: String,
    @SerializedName("status") val status: String,
    @SerializedName("emotionalState") val emotionalState: String,
    @SerializedName("supportMode") val supportMode: String? = null
)

data class EmotionalRequestDto(
    @SerializedName("session_id") val sessionId: String,
    @SerializedName("current_mood") val currentMood: String,
    @SerializedName("support_mode") val supportMode: String,
    @SerializedName("current_message") val currentMessage: String,
    @SerializedName("recent_messages") val recentMessages: List<ChatMessageDto>,
    @SerializedName("active_situation") val activeSituation: ActiveSituationDto? = null,
    @SerializedName("session_duration_ms") val sessionDurationMs: Long,
    @SerializedName("previous_follow_ups") val previousFollowUps: Boolean
)

data class SituationUpdateDto(
    @SerializedName("title") val title: String?,
    @SerializedName("summary") val summary: String?,
    @SerializedName("status") val status: String?,
    @SerializedName("confidence") val confidence: Float
)

data class FollowUpDto(
    @SerializedName("suggested") val suggested: Boolean,
    @SerializedName("reason") val reason: String?,
    @SerializedName("suggestedTime") val suggestedTime: Long?
)

data class EmotionalResponseDto(
    @SerializedName("reply") val reply: String,
    @SerializedName("supportMode") val supportMode: String,
    @SerializedName("situationUpdate") val situationUpdate: SituationUpdateDto?,
    @SerializedName("actionItems") val actionItems: List<String>?,
    @SerializedName("followUp") val followUp: FollowUpDto?,
    @SerializedName("memoryCandidate") val memoryCandidate: Map<String, Any>?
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

    @POST("/api/v1/emotional/converse")
    suspend fun emotionalConverse(@Body request: EmotionalRequestDto): EmotionalResponseDto
}

object AuraApiClient {
    init {
        android.util.Log.d("EmotionalCompanion", "AURA_EMOTIONAL_BACKEND_HOST=${BuildConfig.BASE_URL}")
    }
    
    // Increased timeouts to 120 seconds to prevent SocketTimeoutException
    // when Gemini AI requires more time to process large conversation history.
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(120, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val apiService: AuraApiService = retrofit.create(AuraApiService::class.java)
}
