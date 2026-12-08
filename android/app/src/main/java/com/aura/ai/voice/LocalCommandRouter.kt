package com.aura.ai.voice

import com.aura.ai.device.ClientToolCall
import java.util.UUID

object LocalCommandRouter {
    
    // Matches expressions like:
    // "set my alarm to 5 o'clock"
    // "set my alarm to 5 PM"
    // "wake me up at 7 AM"
    // "set an alarm for 6:30 AM"
    // "set an alarm for 17:30"
    // "set alarm for 5"
    private val ALARM_REGEX = Regex(
        """(?:set\s+(?:an\s+|my\s+)?alarm\s+(?:for|to)|wake\s+me\s+up\s+at)\s+""" +
        """(\d{1,2})(?::(\d{2}))?\s*""" +
        """(am|pm|o'clock)?""", 
        RegexOption.IGNORE_CASE
    )

    private val CALL_REGEX = Regex(
        """^(?:please\s+)?(?:make\s+a\s+(?:phone\s+)?call\s+to|call|phone|dial)\s+(?:my\s+friend\s+|contact\s+)?(.+)$""",
        RegexOption.IGNORE_CASE
    )

    fun route(text: String): ClientToolCall? {
        android.util.Log.i("AURA_TRACE", "router_received=\"$text\"")
        val originalText = text.trim()
        val lowerText = normalizeTranscript(originalText)

        // 1. Check for CALL intent
        if (lowerText.contains("call") || lowerText.contains("dial") || lowerText.contains("phone")) {
            val callMatch = CALL_REGEX.find(lowerText)
            if (callMatch != null) {
                val contactName = callMatch.groupValues[1].trim()
                if (contactName.isNotEmpty() && contactName != "me a taxi") {
                    return ClientToolCall(
                        id = java.util.UUID.randomUUID().toString(),
                        name = "ANDROID_CALL_CONTACT",
                        arguments = mapOf("contactName" to contactName)
                    )
                }
            }
        }
        
        // 2. Check for ALARM intent
        if (lowerText.contains("alarm") || lowerText.contains("wake me up")) {
            val match = ALARM_REGEX.find(lowerText)
            if (match != null) {
                val hourStr = match.groupValues[1]
                val minuteStr = match.groupValues[2]
                val amPmStr = match.groupValues[3]

                var hour = hourStr.toIntOrNull() ?: return null
                var minute = if (minuteStr.isNotEmpty()) minuteStr.toIntOrNull() ?: 0 else 0

                if (hour > 23 || minute > 59) return null

                if (amPmStr == "pm" && hour < 12) {
                    hour += 12
                } else if (amPmStr == "am" && hour == 12) {
                    hour = 0
                }
                
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_ALARM_CREATE",
                    arguments = mapOf("hour" to hour.toDouble(), "minute" to minute.toDouble())
                )
            }
        }

        // 3. Check for CALENDAR TODAY intent
        val todayKeywords = listOf("today", "tonight")
        val scheduleKeywords = listOf("calendar", "schedule", "appointment", "appointments", "meeting", "meetings", "events", "anything", "busy", "happening", "got", "have", "has")
        
        val isTodayQuery = todayKeywords.any { lowerText.contains(it) } && 
            scheduleKeywords.any { lowerText.contains(it) } && 
            (lowerText.startsWith("what") || lowerText.startsWith("show") || lowerText.startsWith("do i") || lowerText.startsWith("am i") || lowerText.startsWith("tell me"))

        if (isTodayQuery) {
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_CALENDAR_TODAY",
                arguments = emptyMap()
            )
        }

        // 4. Check for CALENDAR CREATE intent
        val createVerbs = listOf("create", "schedule", "add", "book", "arrange", "put", "make", "plan", "set up", "remind me about")
        val hasCreateVerb = createVerbs.any { lowerText.startsWith(it) || lowerText.contains("can you $it") || lowerText.contains("please $it") || lowerText.contains("i need to $it") }

        if (hasCreateVerb) {
            val parsedCalendarArgs = parseCalendarCreateArgs(originalText, lowerText)
            if (parsedCalendarArgs != null) {
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_CALENDAR_CREATE",
                    arguments = parsedCalendarArgs
                )
            }
        }

        // 5. Check for MEMORY intent
        val memoryToolCall = com.aura.ai.voice.memory.MemoryCommandParser.parse(originalText, lowerText)
        if (memoryToolCall != null) {
            return memoryToolCall
        }

        // 6. Check for REMINDER intent
        val reminderToolCall = checkReminder(originalText, lowerText)
        if (reminderToolCall != null) {
            return reminderToolCall
        }

        // 7. Check for APP OPEN intent
        val appOpenToolCall = com.aura.ai.voice.app.AppCommandParser.parse(originalText, lowerText)
        if (appOpenToolCall != null) {
            android.util.Log.i("AURA_TRACE", "router_route=ANDROID_APP_OPEN")
            return appOpenToolCall
        }

        // 8. Check for MATH intent
        val mathParser = com.aura.ai.voice.math.MathCommandParser(com.aura.ai.device.math.MathSystem.registry)
        val mathToolCall = mathParser.parse(originalText)
        if (mathToolCall != null) {
            return mathToolCall
        }

        // 9. Check for NAVIGATION intent
        val navParser = com.aura.ai.voice.navigation.NavigationCommandParser()
        val navToolCall = navParser.parse(originalText)
        if (navToolCall != null) {
            return navToolCall
        }

                        // 10. Check for FINANCE intent
        val financeToolCall = com.aura.ai.voice.finance.FinanceCommandParser.parse(originalText, lowerText)
        if (financeToolCall != null) {
            return financeToolCall
        }

        // 11. Check for PRODUCTIVITY intent
        if (com.aura.ai.voice.productivity.ProductivityCommandParser.isDeterministicProductivityCommand(originalText)) {
            val prodToolCall = com.aura.ai.voice.productivity.ProductivityCommandParser.parse(originalText, lowerText)
            if (prodToolCall != null) {
                return prodToolCall
            }
        }
        
        // 12. Check for TODO intent locally if missing
        if (lowerText.contains("to do") || lowerText.contains("to-do") || lowerText.contains("todo")) {
            val addMatch = Regex("(?:add|put)\\s+(.+)\\s+(?:to|on)\\s+(?:my\\s+)?(?:to\\s*do\\s*list|todo\\s*list)", RegexOption.IGNORE_CASE).find(originalText)
            if (addMatch != null) {
                return ClientToolCall(
                    id = java.util.UUID.randomUUID().toString(),
                    name = "ANDROID_TODO_CREATE",
                    arguments = mapOf("title" to addMatch.groupValues[1].trim())
                )
            }
        }

        // Return null if unsupported, allowing backend fallback
        return null
    }

    private fun checkReminder(originalText: String, lowerText: String): ClientToolCall? {
        val clock = referenceClockOverride ?: java.time.Clock.systemDefaultZone()
        return com.aura.ai.voice.reminder.ReminderCommandParser.parse(originalText, lowerText, clock)
    }

    private fun normalizeTranscript(text: String): String {
        return text.lowercase()
            .replace(Regex("""\s+"""), " ")
            .replace(Regex("""[.,;?!]"""), "")
            .replace("what's", "what is")
            .replace("a.m.", "am")
            .replace("p.m.", "pm")
            .replace("a m", "am")
            .replace("p m", "pm")
            .replace("o clock", "oclock")
            .replace("o'clock", "oclock")
            .trim()
    }

    // Extracted out so tests can inject reference dates
    var referenceClockOverride: java.time.Clock? = null

    private fun parseCalendarCreateArgs(originalText: String, lowerText: String): Map<String, Any>? {
        val clock = referenceClockOverride ?: java.time.Clock.systemDefaultZone()
        val toolCall = com.aura.ai.voice.calendar.CalendarCommandParser.parse(originalText, lowerText, clock)
        return toolCall?.arguments
    }
}

