package com.aura.ai.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import io.mockk.mockkStatic
import io.mockk.every

class LocalCommandRouterTest {

    @Before
    fun setup() {
        mockkStatic(android.util.Log::class)
        every { android.util.Log.i(any(), any()) } returns 0
    }

    @Test
    fun testValidCallCommands() {
        val cases = mapOf(
            "Call Tanish" to "Tanish",
            "call tanish" to "tanish",
            "CALL TANISH" to "TANISH",
            "Please call Tanish" to "Tanish",
            "make a phone call to Tanish" to "Tanish",
            "phone Tanish" to "Tanish",
            "dial Tanish" to "Tanish",
            "call my friend Tanish" to "Tanish",
            "call contact Tanish" to "Tanish",
            "call Tanish Kumar" to "Tanish Kumar",
            "call Tanish Sharma" to "Tanish Sharma"
        )

        for ((input, expectedName) in cases) {
            val result = LocalCommandRouter.route(input)
            assertEquals("Failed for input: $input", "ANDROID_CALL_CONTACT", result?.name)
            assertEquals("Failed for input: $input", expectedName.lowercase(), (result?.arguments?.get("contactName") as String).lowercase())
        }
    }

    @Test
    fun testInvalidCallCommands() {
        val trulyInvalid = listOf("call", "", "   ", "please call")
        for (input in trulyInvalid) {
            val result = LocalCommandRouter.route(input)
            assertNull("Should be null for: $input, got ", result)
        }
        
        val validButFailsAtLookup = "call unknown person"
        val res = LocalCommandRouter.route(validButFailsAtLookup)
        assertEquals("ANDROID_CALL_CONTACT", res?.name)
    }
}
