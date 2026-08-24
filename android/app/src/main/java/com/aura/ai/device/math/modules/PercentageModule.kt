package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat
import kotlin.math.abs

data class PercentageParseResult(override val moduleId: String, val type: String, val a: Double, val b: Double) : MathParseResult

class PercentageModule : MathModule {
    override val moduleId: String = "PERCENTAGE"

    private val regexOf = Regex("""([\d\.]+)\s*%\s*of\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regexIncrease = Regex("""increase\s*([\d\.]+)\s*by\s*([\d\.]+)\s*%""", RegexOption.IGNORE_CASE)
    private val regexDecrease = Regex("""decrease\s*([\d\.]+)\s*by\s*([\d\.]+)\s*%""", RegexOption.IGNORE_CASE)
    private val regexOff = Regex("""([\d\.]+)\s*%\s*off\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regexDiff = Regex("""percentage\s*(?:difference|change)\s*(?:between|from)\s*([\d\.]+)\s*(?:and|to)\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexOf.find(text)?.let { return PercentageParseResult(moduleId, "OF", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        regexIncrease.find(text)?.let { return PercentageParseResult(moduleId, "INC", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        regexDecrease.find(text)?.let { return PercentageParseResult(moduleId, "DEC", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        regexOff.find(text)?.let { return PercentageParseResult(moduleId, "OFF", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        regexDiff.find(text)?.let { return PercentageParseResult(moduleId, "DIFF", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is PercentageParseResult) return MathResult(false)
        val result = when (input.type) {
            "OF" -> (input.a / 100.0) * input.b
            "INC" -> input.a * (1.0 + (input.b / 100.0))
            "DEC", "OFF" -> input.a * (1.0 - (input.a / 100.0)) // Wait OFF is A% off B, wait regexOff is ([\d\.]+)\s*%\s*off\s*([\d\.]+) -> group 1 is A (%), group 2 is B.
            "DIFF" -> {
                if (input.a == 0.0) return MathResult(false, error = MathError(MathErrorType.DivisionByZero, "Base value is zero"))
                ((input.b - input.a) / input.a) * 100.0
            }
            else -> return MathResult(false)
        }
        
        // Correcting OFF/DEC logic
        val finalResult = if (input.type == "OFF") {
            input.b * (1.0 - (input.a / 100.0))
        } else if (input.type == "DEC") {
            input.a * (1.0 - (input.b / 100.0))
        } else {
            result
        }
        
        return MathResult(true, finalResult, formatResult(finalResult), moduleId = moduleId)
    }

    private fun formatResult(value: Double): String {
        val df = DecimalFormat("#.########")
        return df.format(value)
    }
}