package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat
import kotlin.math.pow

data class FinancialParseResult(override val moduleId: String, val type: String, val p: Double, val r: Double, val t: Double) : MathParseResult

class FinancialMathModule : MathModule {
    override val moduleId: String = "FINANCIAL"

    private val regexSimple = Regex("""simple\s*interest\s*on\s*([\d\.]+)\s*at\s*([\d\.]+)%\s*for\s*([\d\.]+)\s*years""", RegexOption.IGNORE_CASE)
    private val regexCompound = Regex("""compound\s*interest\s*on\s*([\d\.]+)\s*at\s*([\d\.]+)%\s*annually\s*for\s*([\d\.]+)\s*years""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexSimple.find(text)?.let {
            return FinancialParseResult(moduleId, "SIMPLE", it.groupValues[1].toDouble(), it.groupValues[2].toDouble(), it.groupValues[3].toDouble())
        }
        regexCompound.find(text)?.let {
            return FinancialParseResult(moduleId, "COMPOUND", it.groupValues[1].toDouble(), it.groupValues[2].toDouble(), it.groupValues[3].toDouble())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is FinancialParseResult) return MathResult(false)
        
        val res = when (input.type) {
            "SIMPLE" -> (input.p * input.r * input.t) / 100.0
            "COMPOUND" -> {
                val base = 1.0 + (input.r / 100.0)
                val amount = input.p * base.pow(input.t)
                amount - input.p
            }
            else -> return MathResult(false)
        }
        val df = DecimalFormat("#.##")
        return MathResult(true, res, df.format(res), moduleId = moduleId)
    }
}