package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*

data class LogarithmParseResult(override val moduleId: String, val type: String, val base: Double, val value: Double) : MathParseResult

class LogarithmModule : MathModule {
    override val moduleId: String = "LOGARITHM"

    private val regexLog = Regex("""log\s*(?:base\s*([\d\.]+))?\s*of\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regexLn = Regex("""(?:natural\s*log(?:arithm)?\s*of|ln)\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexLn.find(text)?.let {
            return LogarithmParseResult(moduleId, "LN", Math.E, it.groupValues[1].toDouble())
        }
        regexLog.find(text)?.let {
            val base = if (it.groupValues[1].isEmpty()) 10.0 else it.groupValues[1].toDouble()
            return LogarithmParseResult(moduleId, "LOG", base, it.groupValues[2].toDouble())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is LogarithmParseResult) return MathResult(false)
        if (input.value <= 0 || input.base <= 0 || input.base == 1.0) {
            return MathResult(false, error = MathError(MathErrorType.InvalidDomain, "Invalid domain for logarithm."))
        }
        
        val res = if (input.type == "LN") {
            kotlin.math.ln(input.value)
        } else {
            kotlin.math.log(input.value, input.base)
        }
        
        val df = java.text.DecimalFormat("#.########")
        return MathResult(true, res, df.format(res), moduleId = moduleId)
    }
}