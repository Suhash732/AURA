package com.aura.ai.device.math.parser

import kotlin.math.*

class ExpressionParser(tokens: List<Token>) {
    private val tokens = tokens.filter { it.type != TokenType.EOF }
    private var pos = 0

    fun parse(): Double {
        val result = parseExpression()
        if (pos < tokens.size) {
            throw IllegalArgumentException("Unexpected token at end: ${tokens[pos].value}")
        }
        return result
    }

    private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null
    private fun consume(): Token = tokens[pos++]

    private fun match(vararg types: TokenType): Boolean {
        val next = peek() ?: return false
        if (types.contains(next.type)) {
            consume()
            return true
        }
        return false
    }

    // expression = term ( (PLUS | MINUS) term )*
    private fun parseExpression(): Double {
        var result = parseTerm()
        while (true) {
            val next = peek()
            when (next?.type) {
                TokenType.PLUS -> {
                    consume()
                    result += parseTerm()
                }
                TokenType.MINUS -> {
                    consume()
                    result -= parseTerm()
                }
                else -> break
            }
        }
        return result
    }

    // term = factor ( (MULTIPLY | DIVIDE | MODULO) factor )*
    private fun parseTerm(): Double {
        var result = parseFactor()
        while (true) {
            val next = peek()
            when (next?.type) {
                TokenType.MULTIPLY -> {
                    consume()
                    result *= parseFactor()
                }
                TokenType.DIVIDE -> {
                    consume()
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    result /= divisor
                }
                TokenType.MODULO -> {
                    consume()
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Division by zero")
                    result %= divisor
                }
                else -> break
            }
        }
        return result
    }

    // factor = power ( PERCENT )*
    private fun parseFactor(): Double {
        var result = parsePower()
        while (match(TokenType.PERCENT)) {
            result /= 100.0
        }
        return result
    }

    // power = unary ( POWER unary )*
    private fun parsePower(): Double {
        var result = parseUnary()
        while (match(TokenType.POWER)) {
            result = result.pow(parseUnary())
        }
        return result
    }

    // unary = (PLUS | MINUS) unary | postfix
    private fun parseUnary(): Double {
        if (match(TokenType.PLUS)) {
            return parseUnary()
        }
        if (match(TokenType.MINUS)) {
            return -parseUnary()
        }
        return parsePostfix()
    }

    // postfix = primary ( FACTORIAL )*
    private fun parsePostfix(): Double {
        var result = parsePrimary()
        while (match(TokenType.FACTORIAL)) {
            result = factorial(result)
        }
        return result
    }

    // primary = NUMBER | FUNCTION LPAREN expression RPAREN | LPAREN expression RPAREN
    private fun parsePrimary(): Double {
        val next = peek() ?: throw IllegalArgumentException("Unexpected end of expression")
        when (next.type) {
            TokenType.NUMBER -> {
                consume()
                return next.value.toDouble()
            }
            TokenType.LPAREN -> {
                consume()
                val result = parseExpression()
                if (!match(TokenType.RPAREN)) throw IllegalArgumentException("Expected closing parenthesis")
                return result
            }
            TokenType.FUNCTION -> {
                consume()
                val funcName = next.value
                if (funcName == "pi" || funcName == "π") return Math.PI
                if (funcName == "e") return Math.E
                
                // Read args if there are parens or not
                val hasParen = match(TokenType.LPAREN)
                val arg = parseExpression()
                if (hasParen) {
                    if (!match(TokenType.RPAREN)) throw IllegalArgumentException("Expected closing parenthesis for function")
                }
                
                return evaluateFunction(funcName, arg)
            }
            else -> throw IllegalArgumentException("Unexpected token: ${next.value}")
        }
    }

    private fun evaluateFunction(name: String, arg: Double): Double {
        return when (name) {
            "sqrt" -> {
                if (arg < 0) throw ArithmeticException("Square root of negative number")
                sqrt(arg)
            }
            "sin" -> sin(arg) // Expects radians by default here, trigonometry module can pre-convert to radians
            "cos" -> cos(arg)
            "tan" -> tan(arg)
            "ln" -> {
                if (arg <= 0) throw ArithmeticException("Log of non-positive number")
                ln(arg)
            }
            "log" -> {
                if (arg <= 0) throw ArithmeticException("Log of non-positive number")
                log10(arg)
            }
            "abs" -> abs(arg)
            else -> throw IllegalArgumentException("Unknown function: $name")
        }
    }

    private fun factorial(n: Double): Double {
        if (n < 0 || n.toLong().toDouble() != n) throw ArithmeticException("Factorial only defined for non-negative integers")
        val num = n.toLong()
        if (num > 170) throw ArithmeticException("Factorial overflow") // 170! is the max for Double
        var res = 1.0
        for (i in 2..num) res *= i
        return res
    }
}