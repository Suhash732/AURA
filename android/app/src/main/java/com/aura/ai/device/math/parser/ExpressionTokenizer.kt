package com.aura.ai.device.math.parser

enum class TokenType {
    NUMBER,
    PLUS,
    MINUS,
    MULTIPLY,
    DIVIDE,
    MODULO,
    POWER,
    LPAREN,
    RPAREN,
    PERCENT,
    FUNCTION,
    FACTORIAL,
    COMMA,
    EOF
}

data class Token(val type: TokenType, val value: String)

class ExpressionTokenizer(private val input: String) {
    private var pos = 0
    
    fun tokenize(): List<Token> {
        val tokens = mutableListOf<Token>()
        while (pos < input.length) {
            val c = input[pos]
            when {
                c.isWhitespace() -> pos++
                c == '+' -> { tokens.add(Token(TokenType.PLUS, "+")); pos++ }
                c == '-' -> { tokens.add(Token(TokenType.MINUS, "-")); pos++ }
                c == '*' || c == '×' -> { tokens.add(Token(TokenType.MULTIPLY, "*")); pos++ }
                c == '/' || c == '÷' -> { tokens.add(Token(TokenType.DIVIDE, "/")); pos++ }
                c == '%' -> { tokens.add(Token(TokenType.PERCENT, "%")); pos++ }
                c == '^' -> { tokens.add(Token(TokenType.POWER, "^")); pos++ }
                c == '(' -> { tokens.add(Token(TokenType.LPAREN, "(")); pos++ }
                c == ')' -> { tokens.add(Token(TokenType.RPAREN, ")")); pos++ }
                c == '!' -> { tokens.add(Token(TokenType.FACTORIAL, "!")); pos++ }
                c == ',' -> { tokens.add(Token(TokenType.COMMA, ",")); pos++ }
                c.isDigit() || c == '.' -> tokens.add(readNumber())
                c.isLetter() -> tokens.add(readFunctionOrConstant())
                else -> throw IllegalArgumentException("Unknown character: $c")
            }
        }
        tokens.add(Token(TokenType.EOF, ""))
        return tokens
    }

    private fun readNumber(): Token {
        val start = pos
        var hasDecimal = false
        var hasE = false
        while (pos < input.length) {
            val c = input[pos]
            if (c.isDigit()) {
                pos++
            } else if (c == '.' && !hasDecimal && !hasE) {
                hasDecimal = true
                pos++
            } else if ((c == 'e' || c == 'E') && !hasE) {
                hasE = true
                pos++
                if (pos < input.length && (input[pos] == '+' || input[pos] == '-')) {
                    pos++
                }
            } else {
                break
            }
        }
        return Token(TokenType.NUMBER, input.substring(start, pos))
    }

    private fun readFunctionOrConstant(): Token {
        val start = pos
        while (pos < input.length && input[pos].isLetter()) {
            pos++
        }
        val text = input.substring(start, pos).lowercase()
        // Handle standalone modulo like "mod"
        if (text == "mod") {
            return Token(TokenType.MODULO, "mod")
        }
        return Token(TokenType.FUNCTION, text)
    }
}