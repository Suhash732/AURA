package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*

data class EquationParseResult(override val moduleId: String, val a: Double, val b: Double, val c: Double) : MathParseResult

class EquationSolverModule : MathModule {
    override val moduleId: String = "EQUATION_SOLVER"

    // Simple solver for ax + b = c  (or variations)
    private val regex1 = Regex("""(?:solve\s*)?([\d\.]*)x\s*\+\s*([\d\.]+)\s*=\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regex2 = Regex("""(?:solve\s*)?([\d\.]*)x\s*-\s*([\d\.]+)\s*=\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regex1.find(text)?.let {
            val a = if (it.groupValues[1].isEmpty()) 1.0 else it.groupValues[1].toDouble()
            return EquationParseResult(moduleId, a, it.groupValues[2].toDouble(), it.groupValues[3].toDouble())
        }
        regex2.find(text)?.let {
            val a = if (it.groupValues[1].isEmpty()) 1.0 else it.groupValues[1].toDouble()
            return EquationParseResult(moduleId, a, -it.groupValues[2].toDouble(), it.groupValues[3].toDouble())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is EquationParseResult) return MathResult(false)
        if (input.a == 0.0) return MathResult(false, error = MathError(MathErrorType.DivisionByZero, "a cannot be 0 in ax+b=c"))
        
        val x = (input.c - input.b) / input.a
        val df = java.text.DecimalFormat("#.########")
        return MathResult(true, x, "x equals ${df.format(x)}", moduleId = moduleId)
    }
}