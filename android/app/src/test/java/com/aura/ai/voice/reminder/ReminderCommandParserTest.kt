package com.aura.ai.voice.reminder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId

class ReminderCommandParserTest {

    // 2026-08-16T12:00:00Z (Sunday)
    private val testClock = Clock.fixed(Instant.parse("2026-08-16T12:00:00Z"), ZoneId.of("UTC"))
    // 2026-08-16 is a Sunday.
    
    @Test
    fun `test exact time tomorrow`() {
        val original = "remind me to call amma tomorrow at 7 pm"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("Call amma", call!!.arguments["title"])
        // Tomorrow = Aug 17, 7 PM UTC = 19:00:00
        val expectedIso = "2026-08-17T19:00:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }

    @Test
    fun `test relative duration in minutes`() {
        val original = "remind me to check the oven in 30 minutes"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("Check the oven", call!!.arguments["title"])
        // 12:00:00 + 30 mins = 12:30:00
        val expectedIso = "2026-08-16T12:30:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }

    @Test
    fun `test relative duration in hours and minutes`() {
        val original = "remind me to send the report in 1 hour and 30 minutes"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        // 12:00:00 + 90 mins = 13:30:00
        val expectedIso = "2026-08-16T13:30:00Z[UTC]"
        assertEquals(expectedIso, call!!.arguments["triggerDateTimeIso"])
    }

    @Test
    fun `test ordinal date next month`() {
        val original = "remind me about the project meeting on August 25th at 10 am"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("The project meeting", call!!.arguments["title"])
        // Aug 25 2026 10 AM
        val expectedIso = "2026-08-25T10:00:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }

    @Test
    fun `test explicit year`() {
        val original = "create a reminder to renew passport on September 15 2027 at 9 am"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("Renew passport", call!!.arguments["title"])
        val expectedIso = "2027-09-15T09:00:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }

    @Test
    fun `test missing time returns null`() {
        val original = "remind me to submit my assignment tomorrow"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        // Should return clarification required
        assertNotNull(call)
        assertEquals("ANDROID_CLARIFICATION_REQUIRED", call!!.name)
    }

    @Test
    fun `test false positive definition query`() {
        val original = "what does reminder mean"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNull(call)
    }
    
    @Test
    fun `test past date returns null`() {
        val originalPast = "remind me to call John on August 10th 2025 at 10 am"
        val call = ReminderCommandParser.parse(originalPast, originalPast.lowercase(), testClock)
        assertNull(call) // 2025 is in the past
    }
    
    @Test
    fun `test ambiguous evening time`() {
        val original = "remind me to lock the door tonight at 8"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("Lock the door", call!!.arguments["title"])
        // Tonight at 8 should mean 8 PM (20:00)
        val expectedIso = "2026-08-16T20:00:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }
    
    @Test
    fun `test oclock`() {
        val original = "remind me to feed the dog at 5 oclock"
        val call = ReminderCommandParser.parse(original, original.lowercase(), testClock)
        assertNotNull(call)
        assertEquals("Feed the dog", call!!.arguments["title"])
        // 5 oclock will assume 5 PM (17:00) since it's < 7
        val expectedIso = "2026-08-16T17:00:00Z[UTC]"
        assertEquals(expectedIso, call.arguments["triggerDateTimeIso"])
    }
}