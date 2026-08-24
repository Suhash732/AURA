package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat
import kotlin.math.pow
import kotlin.math.sqrt

data class PowerRootParseResult(override val moduleId: String, val type: String, val base: Double, val exp: Double = 0.0) : MathParseResult

class PowerRootModule : MathModule {
    override val moduleId: String = "POWER_ROOT"

    private val regexSquare = Regex("""([\d\.]+)\s*(?:squared|\^ 2)""", RegexOption.IGNORE_CASE)
    private val regexCube = Regex("""([\d\.]+)\s*(?:cubed|\^ 3)""", RegexOption.IGNORE_CASE)
    private val regexPower = Regex("""([\d\.]+)\s*(?:\^|to the power of|raised to)\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    private val regexSqrt = Regex("""(?:square root of|sqrt)\s*([\d\.]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexPower.find(text)?.let { return PowerRootParseResult(moduleId, "POW", it.groupValues[1].toDouble(), it.groupValues[2].toDouble()) }
        regexSquare.find(text)?.let { return PowerRootParseResult(moduleId, "POW", it.groupValues[1].toDouble(), 2.0) }
        regexCube.find(text)?.let { return PowerRootParseResult(moduleId, "POW", it.groupValues[1].toDouble(), 3.0) }
        regexSqrt.find(text)?.let { return PowerRootParseResult(moduleId, "SQRT", it.groupValues[1].toDouble()) }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is PowerRootParseResult) return MathResult(false)
        return try {
            val res = when (input.type) {
                "POW" -> input.base.pow(input.exp)
                "SQRT" -> {
                    if (input.base < 0) return MathResult(false, error = MathError(MathErrorType.InvalidDomain, "That has no real-number result."))
                    sqrt(input.base)
                }
                else -> return MathResult(false)
            }
            MathResult(true, res, DecimalFormat("#.########").format(res), moduleId = moduleId)
        } catch (e: Exception) {
            MathResult(false, error = MathError(MathErrorType.GeneralError, "Computation failed."))
        }
    }
}