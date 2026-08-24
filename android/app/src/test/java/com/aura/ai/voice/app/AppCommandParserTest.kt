package com.aura.ai.voice.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AppCommandParserTest {

    @Test
    fun `test valid exact app name`() {
        val original = "open WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test launch verb`() {
        val original = "launch WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test start verb`() {
        val original = "start WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test run verb`() {
        val original = "run WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test with the and app`() {
        val original = "open the WhatsApp app"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test with application suffix`() {
        val original = "open YouTube application"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("YouTube", call!!.arguments["appName"])
    }

    @Test
    fun `test other apps`() {
        val original = "launch Chrome"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("Chrome", call!!.arguments["appName"])
    }
    
    @Test
    fun `test start telegram`() {
        val original = "start Telegram"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("Telegram", call!!.arguments["appName"])
    }

    @Test
    fun `test case handling uppercase`() {
        val original = "OPEN WHATSAPP"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WHATSAPP", call!!.arguments["appName"])
    }

    @Test
    fun `test case handling mixed`() {
        val original = "Open whatsapp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("whatsapp", call!!.arguments["appName"])
    }

    @Test
    fun `test polite prefix`() {
        val original = "please open WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }
    
    @Test
    fun `test extra spaces`() {
        val original = "open   WhatsApp"
        val call = AppCommandParser.parse(original, original.lowercase().replace(Regex("\\s+"), " "))
        assertNotNull(call)
        assertEquals("WhatsApp", call!!.arguments["appName"])
    }

    @Test
    fun `test false positive the door`() {
        val original = "open the door"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }

    @Test
    fun `test false positive my eyes`() {
        val original = "open my eyes"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }

    @Test
    fun `test false positive definition`() {
        val original = "what does open mean"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }

    @Test
    fun `test empty string`() {
        val original = ""
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }

    @Test
    fun `test whitespace only`() {
        val original = "   "
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }

    @Test
    fun `test just open`() {
        val original = "open"
        val call = AppCommandParser.parse(original, original.lowercase())
        assertNull(call)
    }
}