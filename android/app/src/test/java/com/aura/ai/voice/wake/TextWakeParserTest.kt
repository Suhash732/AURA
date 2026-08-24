package com.aura.ai.voice.wake

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextWakeParserTest {

    @Test
    fun testValidWakePhrases() {
        assertTrue(TextWakeParser.isWakePhrase("Hey AURA"))
        assertTrue(TextWakeParser.isWakePhrase("hey aura"))
        assertTrue(TextWakeParser.isWakePhrase("HEY AURA"))
        assertTrue(TextWakeParser.isWakePhrase("Hey Aura!"))
        assertTrue(TextWakeParser.isWakePhrase("  hey aura  "))
        assertTrue(TextWakeParser.isWakePhrase("HeyAura"))
        assertTrue(TextWakeParser.isWakePhrase(" hey aura! "))
    }

    @Test
    fun testInvalidWakePhrases() {
        assertFalse(TextWakeParser.isWakePhrase("Hello Aura"))
        assertFalse(TextWakeParser.isWakePhrase("Aura"))
        assertFalse(TextWakeParser.isWakePhrase("Tell me about Aura"))
        assertFalse(TextWakeParser.isWakePhrase("Hey Aura set reminder"))
        assertFalse(TextWakeParser.isWakePhrase("Hey Aura calculate 50 + 50"))
        assertFalse(TextWakeParser.isWakePhrase("I spent 500 rupees on food"))
        assertFalse(TextWakeParser.isWakePhrase("Hey AURA set a reminder for tomorrow"))
    }
}
