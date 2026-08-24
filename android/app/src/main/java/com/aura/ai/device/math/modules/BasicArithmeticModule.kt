package com.aura.ai.device.math.modules

import com.aura.ai.device.math.*
import com.aura.ai.device.math.parser.ExpressionParser
import com.aura.ai.device.math.parser.ExpressionTokenizer
import java.text.DecimalFormat

data class BasicArithmeticParseResult(override val moduleId: String, val expression: String) : MathParseResult

class BasicArithmeticModule : MathModule {
    override val moduleId: String = "BASIC_ARITHMETIC"
    
    // We only try to parse if the string contains a mathematical operator or digit
    private val mathRegex = Regex(".*[\\d\\+\\-\\*\\/\\%\\^\\(\\)e].*")
    
    override fun parse(text: String): MathParseResult? {
        if (!mathRegex.matches(text)) return null

        try {
            // Test if it can be tokenized and parsed successfully
            val tokens = ExpressionTokenizer(text).tokenize()
            // Needs to have more than just EOF
            if (tokens.size <= 1) return null
            
            // Just test parsing it quickly to see if it is valid math
            ExpressionParser(tokens).parse()
            
            return BasicArithmeticParseResult(moduleId, text)
        } catch (e: ArithmeticException) {
            // It's a valid math expression, just mathematically undefined (e.g. division by zero)
            return BasicArithmeticParseResult(moduleId, text)
        } catch (e: Exception) {
            // Syntax error or other failure
            return null
        }
    }

    override fun calculate(input: MathParseResult): MathResult {
        if (input !is BasicArithmeticParseResult) return MathResult(false, error = MathError(MathErrorType.GeneralError, "Invalid input"))

        return try {
            val tokens = ExpressionTokenizer(input.expression).tokenize()
            val result = ExpressionParser(tokens).parse()
            
            MathResult(
                success = true,
                result = result,
                formattedResult = formatResult(result),
                moduleId = moduleId
            )
        } catch (e: ArithmeticException) {
            MathResult(false, error = MathError(MathErrorType.InvalidDomain, e.message ?: "Arithmetic error"))
        } catch (e: Exception) {
            MathResult(false, error = MathError(MathErrorType.InvalidSyntax, "I couldn't compute that."))
        }
    }
    
    private fun formatResult(value: Double): String {
        // Drop unnecessary .0 and use reasonable decimal precision
        val df = DecimalFormat("#.########")
        return df.format(value)
    }
}