package com.aura.ai.actions

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

data class AlarmInput(val hour: Int, val minute: Int)
data class AlarmOutput(val message: String)

class AlarmAction : AndroidAction<AlarmInput, AlarmOutput> {
    override val capabilityId = "ANDROID_ALARM_CREATE"
    override val requiredPermission = "com.android.alarm.permission.SET_ALARM"

    override fun execute(context: Context, input: AlarmInput): AndroidActionResult<AlarmOutput> {
        // 1. Double Validation (protect device boundary)
        if (input.hour !in 0..23 || input.minute !in 0..59) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.FAILED,
                capability = capabilityId,
                errorMessage = "Invalid time parameters.",
                verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
            )
        }

        // 2. Permission Check
        if (ContextCompat.checkSelfPermission(context, requiredPermission!!) != PackageManager.PERMISSION_GRANTED) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.PERMISSION_REQUIRED,
                capability = capabilityId,
                errorMessage = "SET_ALARM permission is required.",
                verificationStatus = AndroidActionResult.VerificationStatus.NOT_VERIFIABLE
            )
        }

        // 3. Execution (AlarmClock API delegates to the system alarm app)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, input.hour)
            putExtra(AlarmClock.EXTRA_MINUTES, input.minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                
                // 4. Verification
                // The Android AlarmClock API (ACTION_SET_ALARM) does not provide an immediate 
                // callback or programmatic way to definitively verify if the external clock 
                // application actually saved the alarm. Therefore, verification is NOT_VERIFIABLE.
                return AndroidActionResult(
                    status = AndroidActionResult.Status.SUCCESS,
                    capability = capabilityId,
                    data = AlarmOutput("Alarm requested for ${input.hour}:${input.minute}"),
                    verificationStatus = AndroidActionResult.VerificationStatus.NOT_VERIFIABLE
                )
            } else {
                return AndroidActionResult(
                    status = AndroidActionResult.Status.FAILED,
                    capability = capabilityId,
                    errorMessage = "No clock application found to handle alarm intent.",
                    verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
                )
            }
        } catch (e: Exception) {
            return AndroidActionResult(
                status = AndroidActionResult.Status.FAILED,
                capability = capabilityId,
                errorMessage = "Execution failed: ${e.message}",
                verificationStatus = AndroidActionResult.VerificationStatus.VERIFICATION_FAILED
            )
        }
    }
}
