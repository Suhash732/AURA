package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*

data class CombinatoricsParseResult(override val moduleId: String, val type: String, val n: Long, val r: Long = 0L) : MathParseResult

class CombinatoricsModule : MathModule {
    override val moduleId: String = "COMBINATORICS"

    private val regexFact = Regex("""([\d]+)\s*factorial""", RegexOption.IGNORE_CASE)
    private val regexPerm = Regex("""(?:permutations\s*of\s*)?([\d]+)\s*(?:taken|p)\s*([\d]+)""", RegexOption.IGNORE_CASE)
    private val regexComb = Regex("""(?:combinations\s*of\s*)?([\d]+)\s*(?:choose|c)\s*([\d]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexFact.find(text)?.let {
            return CombinatoricsParseResult(moduleId, "FACT", it.groupValues[1].toLong())
        }
        regexPerm.find(text)?.let {
            return CombinatoricsParseResult(moduleId, "PERM", it.groupValues[1].toLong(), it.groupValues[2].toLong())
        }
        regexComb.find(text)?.let {
            return CombinatoricsParseResult(moduleId, "COMB", it.groupValues[1].toLong(), it.groupValues[2].toLong())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is CombinatoricsParseResult) return MathResult(false)
        if (input.n < 0 || input.r < 0 || input.r > input.n) {
            return MathResult(false, error = MathError(MathErrorType.InvalidDomain, "Invalid combinatorics parameters."))
        }
        if (input.n > 20) {
            return MathResult(false, error = MathError(MathErrorType.Overflow, "Factorial too large for Long."))
        }
        
        val res = when (input.type) {
            "FACT" -> factorial(input.n)
            "PERM" -> factorial(input.n) / factorial(input.n - input.r)
            "COMB" -> factorial(input.n) / (factorial(input.r) * factorial(input.n - input.r))
            else -> return MathResult(false)
        }
        
        return MathResult(true, res, res.toString(), moduleId = moduleId)
    }
    
    private fun factorial(n: Long): Long {
        var res = 1L
        for (i in 2..n) res *= i
        return res
    }
}