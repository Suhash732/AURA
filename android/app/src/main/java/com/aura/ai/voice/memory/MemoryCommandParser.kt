package com.aura.ai.voice.memory

import com.aura.ai.device.ClientToolCall
import java.util.UUID

object MemoryCommandParser {

    private val SAVE_INTENT = Regex("""\b(?:remember(?:\s+that)?|keep\s+in\s+mind(?:\s+that)?|don'?t\s+forget(?:\s+that)?)\s+(.+)""", RegexOption.IGNORE_CASE)
    private val QUERY_INTENT = Regex("""\b(?:what\s+do\s+you\s+(?:remember|know)\s+about|what\s+did\s+i\s+tell\s+you\s+about|do\s+you\s+remember)\s+(.+)""", RegexOption.IGNORE_CASE)
    private val DELETE_INTENT = Regex("""\b(?:forget|delete(?:\s+the\s+memory\s+about)?)\s+(.+)""", RegexOption.IGNORE_CASE)
    
    // False positives like "remember to", which are reminders
    private val REMINDER_FALSE_POSITIVES = listOf(
        "remember to",
        "don't forget to",
        "remind me"
    )

    fun parse(originalText: String, normalizedText: String): ClientToolCall? {
        val lowerText = normalizedText.lowercase()

        // 1. Filter out reminders posing as memories
        if (REMINDER_FALSE_POSITIVES.any { lowerText.contains(it) }) {
            return null
        }

        // 2. Check for DELETE intent first
        val deleteMatch = DELETE_INTENT.find(originalText)
        if (deleteMatch != null) {
            val query = deleteMatch.groupValues[1].clean()
            if (query.isNotEmpty()) {
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_MEMORY_DELETE",
                    arguments = mapOf("query" to query)
                )
            }
        }

        // 3. Check for QUERY intent
        val queryMatch = QUERY_INTENT.find(originalText)
        if (queryMatch != null) {
            val query = queryMatch.groupValues[1].clean()
            if (query.isNotEmpty()) {
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_MEMORY_QUERY",
                    arguments = mapOf("query" to query)
                )
            }
        }

        // 4. Check for SAVE intent
        val saveMatch = SAVE_INTENT.find(originalText)
        if (saveMatch != null) {
            val fact = saveMatch.groupValues[1].clean()
            if (fact.isNotEmpty()) {
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_MEMORY_SAVE",
                    arguments = mapOf(
                        "fact" to fact,
                        "category" to "GENERAL"
                    )
                )
            }
        }

        return null
    }

    private fun String.clean(): String {
        return this.trim()
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""^[.,;?!]+|[.,;?!]+$"""), "")
            .trim()
    }
}