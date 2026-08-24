package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.text.DecimalFormat

data class UnitConversionParseResult(override val moduleId: String, val amount: Double, val fromUnit: String, val toUnit: String) : MathParseResult

class UnitConversionModule : MathModule {
    override val moduleId: String = "UNIT_CONVERSION"

    private val regex = Regex("""convert\s*([\d\.]+)\s*([a-zA-Z]+)\s*(?:to|in)\s*([a-zA-Z]+)""", RegexOption.IGNORE_CASE)
    
    // Very simple fallback for "10 kilometers to miles"
    private val regex2 = Regex("""^([\d\.]+)\s*([a-zA-Z]+)\s*(?:to|in)\s*([a-zA-Z]+)$""", RegexOption.IGNORE_CASE)

    override fun parse(text: String): MathParseResult? {
        regex.find(text)?.let {
            return UnitConversionParseResult(moduleId, it.groupValues[1].toDouble(), it.groupValues[2].lowercase(), it.groupValues[3].lowercase())
        }
        regex2.find(text)?.let {
            return UnitConversionParseResult(moduleId, it.groupValues[1].toDouble(), it.groupValues[2].lowercase(), it.groupValues[3].lowercase())
        }
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is UnitConversionParseResult) return MathResult(false)
        val from = normalizeUnit(input.fromUnit)
        val to = normalizeUnit(input.toUnit)
        
        try {
            val res = convert(input.amount, from, to)
            val df = DecimalFormat("#.########")
            return MathResult(true, res, "${df.format(res)} $to", moduleId = moduleId)
        } catch (e: Exception) {
            return MathResult(false, error = MathError(MathErrorType.UnknownUnit, e.message ?: "Unsupported conversion"))
        }
    }
    
    private fun normalizeUnit(unit: String): String {
        return when (unit) {
            "kilometers", "kilometer", "km" -> "km"
            "meters", "meter", "m" -> "m"
            "miles", "mile", "mi" -> "mi"
            "feet", "foot", "ft" -> "ft"
            "inches", "inch", "in" -> "in"
            "kilograms", "kilogram", "kg" -> "kg"
            "grams", "gram", "g" -> "g"
            "pounds", "pound", "lbs", "lb" -> "lb"
            "ounces", "ounce", "oz" -> "oz"
            "celsius", "c" -> "celsius"
            "fahrenheit", "f" -> "fahrenheit"
            "liters", "liter", "l" -> "l"
            "gallons", "gallon", "gal" -> "gal"
            else -> unit
        }
    }
    
    private fun convert(amount: Double, from: String, to: String): Double {
        if (from == to) return amount
        
        // Temperature
        if (from == "celsius" && to == "fahrenheit") return (amount * 9/5) + 32
        if (from == "fahrenheit" && to == "celsius") return (amount - 32) * 5/9
        
        // Convert to base units first
        val inBase = when (from) {
            "km" -> amount * 1000
            "m" -> amount
            "mi" -> amount * 1609.34
            "ft" -> amount * 0.3048
            "in" -> amount * 0.0254
            
            "kg" -> amount * 1000
            "g" -> amount
            "lb" -> amount * 453.592
            "oz" -> amount * 28.3495
            
            "l" -> amount
            "gal" -> amount * 3.78541
            else -> throw IllegalArgumentException("Unknown unit: $from")
        }
        
        // Convert from base to target
        return when (to) {
            "km" -> inBase / 1000
            "m" -> inBase
            "mi" -> inBase / 1609.34
            "ft" -> inBase / 0.3048
            "in" -> inBase / 0.0254
            
            "kg" -> inBase / 1000
            "g" -> inBase
            "lb" -> inBase / 453.592
            "oz" -> inBase / 28.3495
            
            "l" -> inBase
            "gal" -> inBase / 3.78541
            else -> throw IllegalArgumentException("Unknown unit: $to")
        }
    }
}