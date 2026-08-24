package com.aura.ai.device.alarm

import android.content.Context
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceErrors
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AlarmCapabilityHandlerTest {

    private lateinit var handler: AlarmCapabilityHandler

    @Before
    fun setup() {
        // Mocking Context using mockk
        val context = mockk<Context>(relaxed = true)
        handler = AlarmCapabilityHandler(context)
    }

    @Test
    fun testInvalidHourNegative() = runBlocking {
        val request = ClientToolCall(id = "1", name = "ANDROID_ALARM_CREATE", arguments = mapOf("hour" to -1.0, "minute" to 0.0))
        val result = handler.execute(request)
        assertEquals("error", result.status)
        assertEquals(DeviceErrors.INVALID_ARGUMENTS, result.errorCode)
    }

    @Test
    fun testInvalidHourTooLarge() = runBlocking {
        val request = ClientToolCall(id = "1", name = "ANDROID_ALARM_CREATE", arguments = mapOf("hour" to 24.0, "minute" to 0.0))
        val result = handler.execute(request)
        assertEquals("error", result.status)
        assertEquals(DeviceErrors.INVALID_ARGUMENTS, result.errorCode)
    }

    @Test
    fun testInvalidMinuteNegative() = runBlocking {
        val request = ClientToolCall(id = "1", name = "ANDROID_ALARM_CREATE", arguments = mapOf("hour" to 5.0, "minute" to -1.0))
        val result = handler.execute(request)
        assertEquals("error", result.status)
        assertEquals(DeviceErrors.INVALID_ARGUMENTS, result.errorCode)
    }

    @Test
    fun testInvalidMinuteTooLarge() = runBlocking {
        val request = ClientToolCall(id = "1", name = "ANDROID_ALARM_CREATE", arguments = mapOf("hour" to 5.0, "minute" to 60.0))
        val result = handler.execute(request)
        assertEquals("error", result.status)
        assertEquals(DeviceErrors.INVALID_ARGUMENTS, result.errorCode)
    }

    @Test
    fun testMissingArguments() = runBlocking {
        val request = ClientToolCall(id = "1", name = "ANDROID_ALARM_CREATE", arguments = mapOf("hour" to 5.0))
        val result = handler.execute(request)
        assertEquals("error", result.status)
        assertEquals(DeviceErrors.INVALID_ARGUMENTS, result.errorCode)
    }
}