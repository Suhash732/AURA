package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DateMathParseResult(override val moduleId: String, val type: String, val params: Map<String, Any>) : MathParseResult

class DateMathModule(private val clock: Clock = Clock.systemDefaultZone()) : MathModule {
    override val moduleId: String = "DATE_MATH"

    private val regexAdd = Regex("""what\s*date\s*is\s*([\d]+)\s*(days|weeks|months)\s*(?:from\s*today|after)""", RegexOption.IGNORE_CASE)
    
    override fun parse(text: String): MathParseResult? {
        regexAdd.find(text)?.let {
            return DateMathParseResult(moduleId, "ADD", mapOf("amount" to it.groupValues[1].toLong(), "unit" to it.groupValues[2].lowercase()))
        }
        // More parsing logic for differences between specific dates could be added here
        return null
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is DateMathParseResult) return MathResult(false)
        val today = LocalDate.now(clock)
        
        val res = when (input.type) {
            "ADD" -> {
                val amount = input.params["amount"] as Long
                val unit = input.params["unit"] as String
                when (unit) {
                    "days" -> today.plusDays(amount)
                    "weeks" -> today.plusWeeks(amount)
                    "months" -> today.plusMonths(amount)
                    else -> return MathResult(false)
                }
            }
            else -> return MathResult(false)
        }
        return MathResult(true, res, res.toString(), moduleId = moduleId)
    }
}