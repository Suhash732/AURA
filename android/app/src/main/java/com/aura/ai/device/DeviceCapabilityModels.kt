package com.aura.ai.device

import com.google.gson.annotations.SerializedName

data class ClientToolCall(
    @SerializedName("id") val id: String?,
    @SerializedName("name") val name: String, // e.g. DEVICE_CALENDAR_SEARCH
    @SerializedName("arguments") val arguments: Map<String, Any>,
    @SerializedName("requires_confirmation") val requiresConfirmation: Boolean = false,
    @SerializedName("status") val status: String? = null
)

data class ClientActionResult(
    @SerializedName("status") val status: String,
    @SerializedName("data") val data: Map<String, Any>? = null,
    @SerializedName("error_code") val errorCode: String? = null,
    @SerializedName("message") val message: String? = null
)

object DeviceErrors {
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val CAPABILITY_NOT_FOUND = "CAPABILITY_NOT_FOUND"
    const val INVALID_ARGUMENTS = "INVALID_ARGUMENTS"
    const val USER_CONFIRMATION_REQUIRED = "USER_CONFIRMATION_REQUIRED"
    const val DEVICE_UNAVAILABLE = "DEVICE_UNAVAILABLE"
    const val OS_ERROR = "OS_ERROR"
    const val TIMEOUT = "TIMEOUT"
    const val CANCELLED = "CANCELLED"
}