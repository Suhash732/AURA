package com.aura.ai.device.math.parser

object NumberWordParser {

    private val numberWords = mapOf(
        "zero" to 0L, "one" to 1L, "two" to 2L, "three" to 3L, "four" to 4L,
        "five" to 5L, "six" to 6L, "seven" to 7L, "eight" to 8L, "nine" to 9L,
        "ten" to 10L, "eleven" to 11L, "twelve" to 12L, "thirteen" to 13L,
        "fourteen" to 14L, "fifteen" to 15L, "sixteen" to 16L, "seventeen" to 17L,
        "eighteen" to 18L, "nineteen" to 19L,
        "twenty" to 20L, "thirty" to 30L, "forty" to 40L, "fifty" to 50L,
        "sixty" to 60L, "seventy" to 70L, "eighty" to 80L, "ninety" to 90L
    )

    private val multipliers = mapOf(
        "hundred" to 100L,
        "thousand" to 1000L,
        "million" to 1000000L,
        "billion" to 1000000000L,
        "trillion" to 1000000000000L
    )

    /**
     * Replaces number words with digits in a given text.
     * E.g. "what is twenty five plus one hundred" -> "what is 25 plus 100"
     * This is a basic implementation that can handle simple cases up to billions.
     */
    fun normalizeNumbers(text: String): String {
        // A robust number word parser is quite complex.
        // For AURA, we'll implement a greedy token consumer that builds numbers when it sees number words.
        val tokens = text.lowercase().split(Regex("\\s+"))
        val result = mutableListOf<String>()

        var i = 0
        while (i < tokens.size) {
            var token = tokens[i].trim(',', '.', '?', '!')
            val originalPunctuation = tokens[i].substring(token.length)

            // Lookahead to see if this is the start of a number phrase
            val parseResult = parseNumberWords(tokens, i)
            if (parseResult != null) {
                val parsedNumber = parseResult.first
                val nextIdx = parseResult.second
                // Formatting the number back to string, keeping decimals if needed
                // Currently only parsing integer words.
                result.add(parsedNumber.toString() + originalPunctuation)
                i = nextIdx
            } else {
                result.add(tokens[i])
                i++
            }
        }

        // Special handling for "point" for decimals, e.g. "two point five"
        // And negative numbers "minus five", "negative seven"
        var joined = result.joinToString(" ")
        joined = joined.replace(Regex("(?<=\\d)\\s+point\\s+(?=\\d)"), ".")
        joined = joined.replace(Regex("\\bnegative\\s+(?=\\d)"), "-")
        
        return joined
    }

    private fun parseNumberWords(tokens: List<String>, startIndex: Int): Pair<Long, Int>? {
        var current = 0L
        var total = 0L
        var i = startIndex
        var foundNumber = false

        while (i < tokens.size) {
            val token = tokens[i].trim(',', '.', '?', '!')
            if (token == "and") {
                // "one hundred and five"
                if (foundNumber && i + 1 < tokens.size && (numberWords.containsKey(tokens[i + 1].trim(',', '.', '?', '!')))) {
                    i++
                    continue
                } else {
                    break
                }
            }

            val num = numberWords[token]
            if (num != null) {
                current += num
                foundNumber = true
                i++
                continue
            }

            val mult = multipliers[token]
            if (mult != null) {
                if (current == 0L) current = 1L // "hundred" -> 100
                current *= mult
                total += current
                current = 0L
                foundNumber = true
                i++
                continue
            }

            // Not a number word or multiplier
            break
        }

        total += current

        return if (foundNumber) Pair(total, i) else null
    }
}