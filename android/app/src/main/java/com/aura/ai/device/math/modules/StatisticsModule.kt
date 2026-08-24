package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat

data class StatisticsParseResult(override val moduleId: String, val type: String, val values: List<Double>) : MathParseResult

class StatisticsModule : MathModule {
    override val moduleId: String = "STATISTICS"

    private val regexMean = Regex("""(?:average|mean)\s*of\s*([\d\.,\sand]+)""", RegexOption.IGNORE_CASE)
    private val regexMedian = Regex("""median\s*of\s*([\d\.,\sand]+)""", RegexOption.IGNORE_CASE)
    private val regexMode = Regex("""mode\s*of\s*([\d\.,\sand]+)""", RegexOption.IGNORE_CASE)
    private val regexRange = Regex("""range\s*of\s*([\d\.,\sand]+)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        val extract = { str: String -> str.replace("and", "").split(Regex("[\\s,]+")).mapNotNull { it.toDoubleOrNull() } }
        
        regexMean.find(text)?.let { return StatisticsParseResult(moduleId, "MEAN", extract(it.groupValues[1])) }
        regexMedian.find(text)?.let { return StatisticsParseResult(moduleId, "MEDIAN", extract(it.groupValues[1])) }
        regexMode.find(text)?.let { return StatisticsParseResult(moduleId, "MODE", extract(it.groupValues[1])) }
        regexRange.find(text)?.let { return StatisticsParseResult(moduleId, "RANGE", extract(it.groupValues[1])) }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is StatisticsParseResult || input.values.isEmpty()) return MathResult(false, error = MathError(MathErrorType.MissingOperand, "Missing data series"))
        val values = input.values.sorted()
        
        val res = when (input.type) {
            "MEAN" -> values.average()
            "MEDIAN" -> {
                val mid = values.size / 2
                if (values.size % 2 == 0) (values[mid - 1] + values[mid]) / 2.0 else values[mid]
            }
            "MODE" -> {
                val frequencies = values.groupingBy { it }.eachCount()
                val maxFreq = frequencies.values.maxOrNull()
                frequencies.filter { it.value == maxFreq }.keys.first() // Returns one of the modes
            }
            "RANGE" -> values.last() - values.first()
            else -> return MathResult(false)
        }
        return MathResult(true, res, DecimalFormat("#.########").format(res), moduleId = moduleId)
    }
}