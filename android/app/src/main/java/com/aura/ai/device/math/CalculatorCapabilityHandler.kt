package com.aura.ai.device.math

import android.content.Context
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors
import android.util.Log

class CalculatorCapabilityHandler(
    private val context: Context,
    private val registry: MathModuleRegistry
) : DeviceCapabilityHandler {

    companion object {
        const val TAG = "AURA_MATH"
    }

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_CALCULATOR") {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown Math Capability"
            )
        }

        val moduleId = request.arguments["moduleId"] as? String
        val parseResultData = request.arguments["parseResult"]

        if (moduleId == null || parseResultData == null) {
            Log.e(TAG, "MATH_CALCULATION_ERROR: Missing moduleId or parseResult")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I couldn't understand that calculation."
            )
        }

        val module = registry.getModule(moduleId)
        if (module == null) {
            Log.e(TAG, "MATH_CALCULATION_ERROR: Module not found: $moduleId")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I couldn't understand that calculation."
            )
        }

        Log.i(TAG, "MATH_MODULE_SELECTED: ${module.moduleId}")

        // Re-construct parse result. Since the router passes arguments as a Map through ClientToolCall, 
        // we might need a generic or string-based way to pass the parse result, 
        // OR the MathCommandParser can just pass a simple query string and we re-parse here?
        // Wait, ClientToolCall arguments is Map<String, Any>. We can't pass arbitrary Kotlin interfaces 
        // across the router easily if it serializes to JSON. But if it's local in-memory, we can just cast it.
        // Let's assume it's in-memory, so we can cast it.
        
        val parseResult = parseResultData as? MathParseResult
        if (parseResult == null) {
            Log.e(TAG, "MATH_CALCULATION_ERROR: Invalid parse result type")
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I couldn't understand that calculation."
            )
        }

        return try {
            val result = module.calculate(parseResult)
            if (result.success && result.formattedResult != null) {
                Log.i(TAG, "MATH_CALCULATION_SUCCESS: ${result.formattedResult}")
                ClientActionResult(
                    status = "success",
                    data = mapOf("message" to result.formattedResult)
                )
            } else {
                val errorMsg = result.error?.message ?: "I couldn't compute that."
                Log.e(TAG, "MATH_CALCULATION_ERROR: $errorMsg")
                ClientActionResult(
                    status = "error",
                    errorCode = DeviceErrors.INVALID_ARGUMENTS, // Or math specific
                    message = errorMsg
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "MATH_CALCULATION_ERROR: Exception during calculation", e)
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "I couldn't compute that."
            )
        }
    }
}