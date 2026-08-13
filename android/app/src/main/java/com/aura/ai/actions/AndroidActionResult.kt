package com.aura.ai.actions

data class AndroidActionResult<T>(
    val status: Status,
    val capability: String,
    val data: T? = null,
    val errorMessage: String? = null,
    val verificationStatus: VerificationStatus
) {
    enum class Status {
        SUCCESS, FAILED, PERMISSION_REQUIRED
    }

    enum class VerificationStatus {
        VERIFIED, VERIFICATION_FAILED, NOT_VERIFIABLE
    }
}
