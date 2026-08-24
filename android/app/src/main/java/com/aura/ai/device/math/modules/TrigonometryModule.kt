package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import kotlin.math.*
import java.text.DecimalFormat

data class TrigonometryParseResult(override val moduleId: String, val function: String, val value: Double, val isRadians: Boolean) : MathParseResult

class TrigonometryModule : MathModule {
    override val moduleId: String = "TRIGONOMETRY"

    private val regex = Regex("""(sin|cos|tan)\s*([\d\.]+)\s*(degrees|radians)?""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regex.find(text)?.let {
            val isRadian = it.groupValues[3].equals("radians", ignoreCase = true)
            return TrigonometryParseResult(moduleId, it.groupValues[1].lowercase(), it.groupValues[2].toDouble(), isRadian)
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is TrigonometryParseResult) return MathResult(false)
        
        val valueInRadians = if (input.isRadians) input.value else Math.toRadians(input.value)
        val res = when (input.function) {
            "sin" -> sin(valueInRadians)
            "cos" -> cos(valueInRadians)
            "tan" -> {
                // Check if it's 90 degrees or odd multiples
                val deg = if (!input.isRadians) input.value else Math.toDegrees(input.value)
                if (deg % 180 == 90.0) return MathResult(false, error = MathError(MathErrorType.InvalidDomain, "Undefined value."))
                tan(valueInRadians)
            }
            else -> return MathResult(false)
        }
        // Snap to 0 for very small floats due to pi inaccuracy
        val snapped = if (abs(res) < 1e-10) 0.0 else res
        return MathResult(true, snapped, DecimalFormat("#.########").format(snapped), moduleId = moduleId)
    }
}