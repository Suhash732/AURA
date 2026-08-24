package com.aura.ai.voice.calendar

import com.aura.ai.device.ClientToolCall
import java.time.Clock
import java.time.DayOfWeek
import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

object CalendarCommandParser {

    fun parse(originalText: String, normalizedText: String, clock: Clock): ClientToolCall? {
        val now = LocalDateTime.now(clock)
        
        // 1. Extract Date
        val dateResult = extractDate(normalizedText, now.toLocalDate())

        // 2. Extract Time or Time Range
        val timeRange = extractTimeRange(normalizedText)
        val timeResult = if (timeRange == null) extractTime(normalizedText) else null
        
        if (dateResult == null && timeResult == null && timeRange == null) {
            return null // Not enough confidence for local parsing
        }

        if (timeResult == null && timeRange == null) {
            return null // Reject if no time
        }

        val date = dateResult ?: now.toLocalDate()

        val beginDateTime: LocalDateTime
        val endDateTime: LocalDateTime

        if (timeRange != null) {
            beginDateTime = LocalDateTime.of(date, timeRange.start)
            var tempEndDateTime = LocalDateTime.of(date, timeRange.end)
            if (tempEndDateTime.isBefore(beginDateTime)) {
                tempEndDateTime = tempEndDateTime.plusDays(1)
            }
            endDateTime = tempEndDateTime
        } else {
            beginDateTime = LocalDateTime.of(date, timeResult!!)
            val durationMillis = extractDuration(normalizedText)
            endDateTime = if (durationMillis != null) {
                beginDateTime.plusNanos(durationMillis * 1_000_000L)
            } else {
                beginDateTime.plusHours(1)
            }
        }
        
        if (beginDateTime.isBefore(now)) {
            if (normalizedText.contains("yesterday")) return null
        }

        val title = extractTitle(originalText, normalizedText)
        
        val zoneId = clock.zone
        val beginEpoch = beginDateTime.atZone(zoneId).toInstant().toEpochMilli()
        val endEpoch = endDateTime.atZone(zoneId).toInstant().toEpochMilli()

        return ClientToolCall(
            id = UUID.randomUUID().toString(),
            name = "ANDROID_CALENDAR_CREATE",
            arguments = mapOf(
                "title" to title,
                "beginTime" to beginEpoch.toDouble(),
                "endTime" to endEpoch.toDouble()
            )
        )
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
            if (text.contains(dayName)) {
                var daysToAdd = dayOfWeek.value - today.dayOfWeek.value
                if (daysToAdd <= 0 || text.contains("next $dayName")) {
                    daysToAdd += 7
                }
                return today.plusDays(daysToAdd.toLong())
            }
        }
        
        val months = listOf("january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december", "jan", "feb", "mar", "apr", "aug", "sep", "oct", "nov", "dec")
        
        for ((index, monthName) in months.withIndex()) {
            val monthNumber = if (index > 11) index - 11 else index + 1 // 1-indexed
            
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
        val timeRegex = Regex("""(?:\b(?:at|from|for)\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm|oclock)?""")
        val matches = timeRegex.findAll(text)
        
        for (match in matches) {
            val fullMatch = match.groupValues[0]
            val hourStr = match.groupValues[1]
            val minuteStr = match.groupValues[2]
            val amPm = match.groupValues[3]

            if (minuteStr.isEmpty() && amPm.isEmpty() && !fullMatch.contains("at") && !fullMatch.contains("from") && !fullMatch.contains("for")) {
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
            } else if (amPm.isEmpty() || amPm == "oclock") {
                if (text.contains("tonight") || text.contains("evening") || text.contains("afternoon")) {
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

    private data class TimeRange(val start: LocalTime, val end: LocalTime)

    private fun extractTimeRange(text: String): TimeRange? {
        val rangeRegex = Regex("""(?:from\s+)?(\d{1,2})(?::(\d{2}))?\s*(am|pm|oclock)?\s+(?:to|until)\s+(\d{1,2})(?::(\d{2}))?\s*(am|pm|oclock)?""")
        val match = rangeRegex.find(text)
        if (match != null) {
            var startHour = match.groupValues[1].toInt()
            val startMin = match.groupValues[2].toIntOrNull() ?: 0
            val startAmPm = match.groupValues[3]

            var endHour = match.groupValues[4].toInt()
            val endMin = match.groupValues[5].toIntOrNull() ?: 0
            val endAmPm = match.groupValues[6]

            if (startHour > 23 || startMin > 59 || endHour > 23 || endMin > 59) return null

            if (startAmPm == "pm" && startHour < 12) startHour += 12
            if (startAmPm == "am" && startHour == 12) startHour = 0
            
            if (endAmPm == "pm" && endHour < 12) endHour += 12
            if (endAmPm == "am" && endHour == 12) endHour = 0

            return TimeRange(LocalTime.of(startHour, startMin), LocalTime.of(endHour, endMin))
        }
        return null
    }

    private fun extractDuration(text: String): Long? {
        val hourRegex = Regex("""for\s+(\d+|one|two|three|four)\s+hours?""")
        val hourMatch = hourRegex.find(text)
        if (hourMatch != null) {
            val hours = when (hourMatch.groupValues[1]) {
                "one" -> 1
                "two" -> 2
                "three" -> 3
                "four" -> 4
                else -> hourMatch.groupValues[1].toInt()
            }
            
            val minMatch = Regex("""\d+\s+hours?\s+(?:and\s+)?(\d+)\s+minutes?""").find(text)
            val addMins = minMatch?.groupValues?.get(1)?.toIntOrNull() ?: 0
            
            return (hours * 60 * 60 * 1000L) + (addMins * 60 * 1000L)
        }

        val minRegex = Regex("""(?:for|lasting)\s+(\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\s+minutes?""")
        val minMatch = minRegex.find(text)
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
            return mins * 60 * 1000L
        }

        return null
    }

    private fun extractTitle(originalText: String, lowerText: String): String {
        var title = originalText
        
        val verbs = listOf("create", "schedule", "add", "book", "arrange", "put", "make", "plan", "set up", "remind me about")
        for (verb in verbs) {
            title = title.replace(Regex("^(?i)(?:can you\\s+|please\\s+|i need to\\s+)?$verb\\s+(?:an|a|the)?\\s*"), "")
        }

        title = title.replace(Regex("(?i)\\s+(?:on\\s+my\\s+calendar|to\\s+my\\s+calendar)"), "")
        title = title.replace(Regex("(?i)^(?:an?\\s+)?(?:event\\s+)?(?:called|named)\\s+"), "")
        
        val temporalExpressions = listOf(
            "today", "tomorrow", "tonight", "this morning", "this afternoon", "this evening", "this weekend", "next week", 
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december",
            "jan", "feb", "mar", "apr", "aug", "sep", "oct", "nov", "dec",
            "morning", "afternoon", "evening"
        )
        for (expr in temporalExpressions) {
            title = title.replace(Regex("(?i)\\s+(?:for|on|this|next)?\\s*(?:the\\s+)?(?:\\d{1,2}(?:st|nd|rd|th)?(?:\\s+of)?)?\\s*$expr(?:\\s+\\d{1,2}(?:st|nd|rd|th)?)?(?:\\s+\\d{4})?"), "")
        }

        title = title.replace(Regex("(?i)\\s+(?:for|lasting)\\s+(?:\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+(?:hour|minute)s?(?:\\s+(?:and\\s+)?(?:\\d+|one|two|three|four|five|ten|fifteen|twenty|thirty|forty|fifty|ninety)\\s+minutes?)?"), "")

        title = title.replace(Regex("(?i)\\s+(?:at|for|from)?\\s*\\d{1,2}(?::\\d{2})?\\s*(?:am|pm|oclock|o'clock)?(?:\\s+(?:to|until)\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm|oclock|o'clock)?)?"), "")
        
        title = title.replace(Regex("(?i)^(?:a|an)\\s+"), "")
        title = title.replace(Regex("""[.,;?!]$"""), "")
        title = title.trim()
        
        if (title.isBlank() || title.lowercase() == "event" || title.lowercase() == "meeting" || title.lowercase() == "appointment") {
            if (lowerText.contains("meeting")) return "Meeting"
            if (lowerText.contains("appointment")) return "Appointment"
            return "Event"
        }

        return title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
    }
}