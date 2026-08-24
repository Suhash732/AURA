package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat

data class FractionParseResult(override val moduleId: String, val num1: Long, val den1: Long, val op: String, val num2: Long, val den2: Long) : MathParseResult

class FractionModule : MathModule {
    override val moduleId: String = "FRACTION"

    private val regex = Regex("""([\d]+)\s*/\s*([\d]+)\s*(\+|\-|\*|/)\s*([\d]+)\s*/\s*([\d]+)""")
    
    override fun parse(text: String): MathParseResult? {
        regex.find(text)?.let {
            return FractionParseResult(moduleId, it.groupValues[1].toLong(), it.groupValues[2].toLong(), it.groupValues[3], it.groupValues[4].toLong(), it.groupValues[5].toLong())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is FractionParseResult) return MathResult(false)
        if (input.den1 == 0L || input.den2 == 0L) return MathResult(false, error = MathError(MathErrorType.DivisionByZero, "Fraction denominator cannot be zero"))
        
        val n1 = input.num1
        val d1 = input.den1
        val n2 = input.num2
        val d2 = input.den2
        
        var rn: Long
        var rd: Long
        
        when (input.op) {
            "+" -> {
                rn = n1 * d2 + n2 * d1
                rd = d1 * d2
            }
            "-" -> {
                rn = n1 * d2 - n2 * d1
                rd = d1 * d2
            }
            "*" -> {
                rn = n1 * n2
                rd = d1 * d2
            }
            "/" -> {
                if (n2 == 0L) return MathResult(false, error = MathError(MathErrorType.DivisionByZero, "Division by zero fraction"))
                rn = n1 * d2
                rd = d1 * n2
            }
            else -> return MathResult(false)
        }
        
        // Simplify
        val g = gcd(kotlin.math.abs(rn), kotlin.math.abs(rd))
        rn /= g
        rd /= g
        
        val res = if (rd == 1L) rn.toString() else "$rn/$rd"
        return MathResult(true, rn.toDouble() / rd.toDouble(), res, moduleId = moduleId)
    }
    
    private fun gcd(a: Long, b: Long): Long {
        var aTemp = a
        var bTemp = b
        while (bTemp > 0) {
            val temp = bTemp
            bTemp = aTemp % bTemp
            aTemp = temp
        }
        return aTemp
    }
}