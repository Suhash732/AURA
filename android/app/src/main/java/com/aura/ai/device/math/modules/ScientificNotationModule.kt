package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import kotlin.math.pow
import java.text.DecimalFormat

data class ScientificNotationParseResult(override val moduleId: String, val mantissa: Double, val exponent: Double) : MathParseResult

class ScientificNotationModule : MathModule {
    override val moduleId: String = "SCIENTIFIC_NOTATION"

    private val regex = Regex("""([\d\.]+)\s*(?:times\s*10\s*to\s*the\s*power\s*of|x\s*10\^|e)\s*([+-]?[\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regex.find(text)?.let {
            return ScientificNotationParseResult(moduleId, it.groupValues[1].toDouble(), it.groupValues[2].toDouble())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is ScientificNotationParseResult) return MathResult(false)
        val res = input.mantissa * 10.0.pow(input.exponent)
        
        // We probably want to return it formatted normally if it's not huge, otherwise in scientific format
        val formatStr = if (input.exponent > 9 || input.exponent < -4) "0.######E0" else "#.########"
        val df = DecimalFormat(formatStr)
        return MathResult(true, res, df.format(res), moduleId = moduleId)
    }
}