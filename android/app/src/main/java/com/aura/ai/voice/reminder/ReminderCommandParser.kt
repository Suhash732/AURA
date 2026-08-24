package com.aura.ai.voice.reminder

import com.aura.ai.device.ClientToolCall
import com.aura.ai.voice.PendingCommandStore
import java.time.Clock
import java.time.DayOfWeek
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

object ReminderCommandParser {

    fun parse(originalText: String, normalizedText: String, clock: Clock): ClientToolCall? {
        val lowerText = normalizedText.lowercase()

        // 1. Check for Pending State Resolutions
        val pendingState = PendingCommandStore.getActiveState()
        if (pendingState == PendingCommandStore.PendingState.WAITING_FOR_REMINDER_TIME) {
            val timeResult = extractTime(lowerText)
            val relativeDuration = extractRelativeDuration(lowerText)
            
            if (timeResult != null || relativeDuration != null) {
                val payload = PendingCommandStore.payload
                PendingCommandStore.clear()
                if (payload != null) {
                    val originalTitle = payload["title"] as String
                    // Try parsing again by prepending the new info to the original
                    val newCombined = "$originalTitle at $lowerText"
                    return parse(newCombined, newCombined, clock)
                }
            }
        } else if (pendingState == PendingCommandStore.PendingState.WAITING_FOR_REMINDER_CONTENT) {
            val payload = PendingCommandStore.payload
            PendingCommandStore.clear()
            if (payload != null) {
                val originalTimeInfo = payload["originalText"] as String
                val newCombined = "remind me $originalTimeInfo to $lowerText"
                return parse(newCombined, newCombined, clock)
            }
        }

        // 2. Check Management Intents
        if (lowerText.contains("cancel") && lowerText.contains("reminder")) {
            val query = extractReminderText(originalText, lowerText, isCancel = true)
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_REMINDER_CANCEL",
                arguments = mapOf("query" to query)
            )
        }

        if (lowerText.contains("what reminders") || lowerText.contains("show my reminders") || lowerText.contains("list reminders")) {
            return ClientToolCall(
                id = UUID.randomUUID().toString(),
                name = "ANDROID_REMINDER_LIST",
                arguments = emptyMap()
            )
        }

        // 3. Create Intent Check
        if (!isReminderIntent(lowerText)) {
            return null
        }

        val now = ZonedDateTime.now(clock)
        var triggerDateTime: ZonedDateTime
        var repeatType = "NONE"
        
        // 4. Extract Recurrence
        val recurrenceMatch = extractRecurrence(lowerText)
        if (recurrenceMatch != null) {
            repeatType = recurrenceMatch
        }

        // 5. Extract Time & Date
        val relativeDuration = extractRelativeDuration(lowerText)
        if (relativeDuration != null) {
            triggerDateTime = now.plusNanos(relativeDuration * 1_000_000L)
        } else {
            val dateResult = extractDate(lowerText, now.toLocalDate())
            val timeResult = extractTime(lowerText)
            
            val title = extractReminderText(originalText, lowerText, isCancel = false)

            if (timeResult == null && dateResult != null) {
                // Missing Time!
                PendingCommandStore.setPending(
                    PendingCommandStore.PendingState.WAITING_FOR_REMINDER_TIME,
                    mapOf("title" to title)
                )
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_CLARIFICATION_REQUIRED",
                    arguments = mapOf("message" to "What time should I remind you?")
                )
            }
            
            if (timeResult != null && title.isEmpty()) {
                // Missing Content!
                PendingCommandStore.setPending(
                    PendingCommandStore.PendingState.WAITING_FOR_REMINDER_CONTENT,
                    mapOf("originalText" to originalText)
                )
                return ClientToolCall(
                    id = UUID.randomUUID().toString(),
                    name = "ANDROID_CLARIFICATION_REQUIRED",
                    arguments = mapOf("message" to "What should I remind you about?")
                )
            }
            
            if (timeResult == null) {
                return null
            }

            val date = dateResult ?: now.toLocalDate()
            var candidateTrigger = ZonedDateTime.of(date, timeResult, clock.zone)
            
            if (dateResult == null && candidateTrigger.isBefore(now)) {
                candidateTrigger = candidateTrigger.plusDays(1)
            }
            
            if (dateResult != null && candidateTrigger.isBefore(now) && !originalText.contains("every year")) {
                return null
            }
            
            triggerDateTime = candidateTrigger
        }

        val title = extractReminderText(originalText, lowerText, isCancel = false)
        if (title.isBlank()) return null

        return ClientToolCall(
            id = UUID.randomUUID().toString(),
            name = "ANDROID_REMINDER_CREATE",
            arguments = mapOf(
                "title" to title,
                "triggerDateTimeIso" to triggerDateTime.format(DateTimeFormatter.ISO_ZONED_DATE_TIME),
                "repeatType" to repeatType,
                "originalText" to originalText
            )
        )
    }

    private fun isReminderIntent(text: String): Boolean {
        val intentRegex = Regex("""\b(remind\s+me|set\s+(a\s+)?reminder|create\s+(a\s+)?reminder|add\s+(a\s+)?reminder)\b""")
        if (!intentRegex.containsMatchIn(text)) return false
        
        val falsePositives = listOf("what does reminder mean", "tell me about reminders", "how do reminders work", "what is a reminder")
        for (fp in falsePositives) {
            if (text.contains(fp)) return false
        }
        return true
    }

    private fun extractRecurrence(text: String): String? {
        if (text.contains("every day") || text.contains("daily")) return "DAILY"
        if (text.contains("every week") || text.contains("weekly")) return "WEEKLY"
        if (text.contains("every month") || text.contains("monthly")) return "MONTHLY"
        if (text.contains("every year") || text.contains("yearly")) return "YEARLY"
        if (text.contains("every weekday")) return "WEEKDAYS"
        
        val days = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
        for (day in days) {
            if (text.contains("every $day")) return "WEEKLY"
        }
        return null
    }

    private fun extractRelativeDuration(text: String): Long? {
        val minRegex = Regex("""in\s+(\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\s+minutes?""")
        val minMatch = minRegex.find(text)
        var totalMinutes = 0L
        if (minMatch != null) {
            val mins = when (minMatch.groupValues[1]) {
                "one" -> 1
                "two" -> 2
                "three" -> 3
                "four" -> 4
                "five" -> 5
                "ten" -> 10
                "fifteen" -> 15
                "twenty" -> 20
                "thirty" -> 30
                "forty" -> 40
                "fifty" -> 50
                "ninety" -> 90
                else -> minMatch.groupValues[1].toInt()
            }
            totalMinutes += mins
        }
        
        val hourRegex = Regex("""in\s+(an?|\d+|one|two|three|four)\s+hours?(?:\s+and\s+(\d+)\s+minutes?)?""")
        val hourMatch = hourRegex.find(text)
        if (hourMatch != null) {
            val hours = when (val h = hourMatch.groupValues[1]) {
                "a", "an", "one" -> 1
                "two" -> 2
                "three" -> 3
                "four" -> 4
                else -> h.toInt()
            }
            val additionalMins = hourMatch.groupValues[2].toIntOrNull() ?: 0
            totalMinutes += (hours * 60) + additionalMins
        }
        
        val daysRegex = Regex("""in\s+(\d+|one|two|three|four|five|six|seven)\s+days?""")
        val daysMatch = daysRegex.find(text)
        if (daysMatch != null) {
            val days = when (val d = daysMatch.groupValues[1]) {
                "one" -> 1
                "two" -> 2
                "three" -> 3
                "four" -> 4
                "five" -> 5
                "six" -> 6
                "seven" -> 7
                else -> d.toInt()
            }
            totalMinutes += (days * 24 * 60)
        }

        if (totalMinutes > 0) return totalMinutes * 60 * 1000L
        return null
    }

    private fun extractDate(text: String, today: LocalDate): LocalDate? {
        if (text.contains("tomorrow")) return today.plusDays(1)
        if (text.contains("today") || text.contains("tonight") || text.contains("this evening") || text.contains("this afternoon") || text.contains("this morning")) {
            return today
        }
        if (text.contains("day after tomorrow")) return today.plusDays(2)

        val daysOfWeek = mapOf(
            "monday" to DayOfWeek.MONDAY,
            "tuesday" to DayOfWeek.TUESDAY,
            "wednesday" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY,
            "friday" to DayOfWeek.FRIDAY,
            "saturday" to DayOfWeek.SATURDAY,
            "sunday" to DayOfWeek.SUNDAY
        )
        
        for ((dayName, dayOfWeek) in daysOfWeek) {
            if (text.contains("this $dayName") || (text.contains(dayName) && !text.contains("every $dayName"))) {
                var daysToAdd = dayOfWeek.value - today.dayOfWeek.value
                if (daysToAdd <= 0 || text.contains("next $dayName")) {
                    daysToAdd += 7
                }
                return today.plusDays(daysToAdd.toLong())
            }
        }
        
        val months = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december", "jan", "feb", "mar", "apr", "aug", "sep", "oct", "nov", "dec")
        
        for ((index, monthName) in months.withIndex()) {
            val monthNumber = if (index > 11) index - 11 else index + 1
            
            val regexes = listOf(
                Regex("""\b$monthName\s+(\d{1,2})(?:st|nd|rd|th)?\b"""),
                Regex("""\b(\d{1,2})(?:st|nd|rd|th)?\s+(?:of\s+)?$monthName\b""")
            )
            
            for (regex in regexes) {
                val match = regex.find(text)
                if (match != null) {
                    val day = match.groupValues[1].toInt()
                    
                    val yearRegex = Regex("""(?:$monthName.*?|.*?(?:of\s+)?$monthName.*?)\s+(\d{4})""")
                    val yearMatch = yearRegex.find(text)
                    var year = if (yearMatch != null) yearMatch.groupValues[1].toInt() else today.year
                    
                    if (text.contains("next year")) year += 1
                    
                    try {
                        var candidate = LocalDate.of(year, monthNumber, day)
                        if (yearMatch == null && !text.contains("next year")) {
                            if (candidate.isBefore(today)) {
                                candidate = candidate.plusYears(1)
                            }
                        }
                        return candidate
                    } catch (e: DateTimeException) {
                        return null
                    }
                }
            }
        }
        
        val numericRegex = Regex("""\b(\d{1,2})[-/](\d{1,2})(?:[-/](\d{4}))?\b""")
        val numericMatch = numericRegex.find(text)
        if (numericMatch != null) {
            val part1 = numericMatch.groupValues[1].toInt()
            val part2 = numericMatch.groupValues[2].toInt()
            val yearStr = numericMatch.groupValues[3]
            val year = if (yearStr.isNotEmpty()) yearStr.toInt() else today.year
            
            var day = part1
            var month = part2
            if (part1 > 12 && part2 <= 12) {
                day = part1
                month = part2
            } else if (part1 <= 12 && part2 > 12) {
                month = part1
                day = part2
            } else {
                if (part1 <= 12 && part2 <= 12 && part1 != part2) {
                    return null 
                }
            }
            
            try {
                var candidate = LocalDate.of(year, month, day)
                if (yearStr.isEmpty() && candidate.isBefore(today)) {
                    candidate = candidate.plusYears(1)
                }
                return candidate
            } catch (e: DateTimeException) {
                return null
            }
        }

        return null
    }

    private fun extractTime(text: String): LocalTime? {
        if (text.contains("midnight")) return LocalTime.MIDNIGHT
        if (text.contains("noon")) return LocalTime.NOON

        val timeRegex = Regex("""(?:\b(?:at)\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm|oclock|o'clock)?""")
        val matches = timeRegex.findAll(text)
        
        for (match in matches) {
            val fullMatch = match.groupValues[0]
            val hourStr = match.groupValues[1]
            val minuteStr = match.groupValues[2]
            val amPm = match.groupValues[3]

            if (minuteStr.isEmpty() && amPm.isEmpty() && !fullMatch.contains("at")) {
                continue
            }

            var hour = hourStr.toInt()
            val minute = minuteStr.toIntOrNull() ?: 0
            
            if (hour > 23 || minute > 59) return null

            if (hour > 12 && hour <= 23) {
                return LocalTime.of(hour, minute)
            }

            if (amPm == "pm" && hour < 12) {
                hour += 12
            } else if (amPm == "am" && hour == 12) {
                hour = 0
            } else if (amPm.isEmpty() || amPm == "oclock" || amPm == "o'clock") {
                if (text.contains("tonight") || text.contains("evening") || text.contains("night") || text.contains("afternoon")) {
                    if (hour < 12) hour += 12
                } else if (text.contains("morning")) {
                    if (hour == 12) hour = 0
                } else if (hour < 7) {
                    hour += 12 
                }
            }
            return LocalTime.of(hour, minute)
        }

        return null
    }

    private fun extractReminderText(originalText: String, lowerText: String, isCancel: Boolean): String {
        var title = originalText
        
        val intentPrefixes = listOf(
            "remind me to", "remind me about", "remind me that", "remind me",
            "set a reminder to", "set a reminder for", "set a reminder about", "set a reminder",
            "create a reminder to", "create a reminder for", "create a reminder about", "create a reminder",
            "add a reminder to", "add a reminder for", "add a reminder about", "add a reminder",
            "set reminder to", "set reminder for", "set reminder about", "set reminder",
            "remember to",
            "cancel my reminder about", "cancel the reminder about", "cancel reminder about",
            "cancel my reminder for", "cancel the reminder for", "cancel reminder for"
        )
        for (prefix in intentPrefixes) {
            val regex = Regex("^(?i)(?:can you\\s+|please\\s+|i need you to\\s+)?$prefix\\s*")
            if (regex.containsMatchIn(title)) {
                title = title.replace(regex, "")
                break 
            }
        }

        title = title.replace(Regex("(?i)\\b(?:every)\\s+(?:day|week|month|year|weekday|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b"), "")
        title = title.replace(Regex("(?i)\\b(?:in)\\s+(?:a|an|\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+(?:hour|minute|day)s?(?:\\s+(?:and\\s+)?(?:\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+minutes?)?\\b"), "")
        title = title.replace(Regex("(?i)\\b(?:for)\\s+(?:a|an|\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+(?:hour|minute|day)s?(?:\\s+(?:and\\s+)?(?:\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+minutes?)?\\b"), "")

        val temporalExpressions = listOf(
            "today", "tomorrow", "tonight", "this morning", "this afternoon", "this evening", "this weekend", "next week", 
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december",
            "jan", "feb", "mar", "apr", "aug", "sep", "oct", "nov", "dec",
            "morning", "afternoon", "evening", "night"
        )
        for (expr in temporalExpressions) {
            title = title.replace(Regex("(?i)\\b(?:on|this|next)?\\s*(?:the\\s+)?(?:\\d{1,2}(?:st|nd|rd|th)?(?:\\s+of)?)?\\s*$expr(?:\\s+\\d{1,2}(?:st|nd|rd|th)?)?(?:\\s+\\d{4})?\\b"), "")
        }

        title = title.replace(Regex("(?i)\\b(?:at)?\\s*\\d{1,2}(?::\\d{2})?\\s*(?:am|pm|oclock|o'clock)\\b"), "")
        title = title.replace(Regex("(?i)\\b(?:at)\\s+\\d{1,2}(?::\\d{2})?\\b"), "")
        title = title.replace(Regex("(?i)\\b(?:at)\\s+(?:midnight|noon)\\b"), "")

        title = title.replace(Regex("""\s+"""), " ")
        title = title.replace(Regex("""^[.,;?!]+\s*"""), "")
        title = title.replace(Regex("""\s*[.,;?!]+$"""), "")
        title = title.trim()
        
        if (title.lowercase() == "that" || title.lowercase() == "about") {
            return ""
        }

        if (title.isBlank()) return ""

        return title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
    }
}
