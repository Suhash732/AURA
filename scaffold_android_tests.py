import os

def create_file(path, content):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(content.strip())
    print(f"Created {path}")

# 1. DeviceCapabilityExecutorTest.kt
create_file("android/app/src/test/java/com/aura/ai/device/DeviceCapabilityExecutorTest.kt", """
package com.aura.ai.device

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DeviceCapabilityExecutorTest {

    private lateinit classUnderTest: DeviceCapabilityExecutor
    private val mockContext: Context = mockk()

    @Before
    fun setup() {
        mockkStatic(ContextCompat::class)
        every { ContextCompat.checkSelfPermission(any(), any()) } returns PackageManager.PERMISSION_GRANTED
        classUnderTest = DeviceCapabilityExecutor(mockContext)
    }

    @Test
    fun `test unknown capability returns CAPABILITY_NOT_FOUND`() = runBlocking {
        val request = ClientToolCall(id = "1", name = "UNKNOWN_CAP", arguments = emptyMap())
        val result = classUnderTest.execute(request)
        assertEquals(DeviceErrors.CAPABILITY_NOT_FOUND, result.errorCode)
    }

    @Test
    fun `test missing permission returns PERMISSION_DENIED`() = runBlocking {
        every { ContextCompat.checkSelfPermission(any(), any()) } returns PackageManager.PERMISSION_DENIED
        val request = ClientToolCall(id = "2", name = "DEVICE_CALENDAR_READ", arguments = mapOf("start_time" to "a", "end_time" to "b"))
        val result = classUnderTest.execute(request)
        assertEquals(DeviceErrors.PERMISSION_DENIED, result.errorCode)
    }
    
    @Test
    fun `test unconfirmed destructive operation returns USER_CONFIRMATION_REQUIRED`() = runBlocking {
        val request = ClientToolCall(id = "3", name = "DEVICE_CALENDAR_DELETE", arguments = mapOf("event_id" to "123"), requiresConfirmation = true, status = "pending")
        val result = classUnderTest.execute(request)
        assertEquals(DeviceErrors.USER_CONFIRMATION_REQUIRED, result.errorCode)
    }

    @Test
    fun `test confirmed destructive operation executes successfully`() = runBlocking {
        val request = ClientToolCall(id = "4", name = "DEVICE_CALENDAR_DELETE", arguments = mapOf("event_id" to "123"), requiresConfirmation = true, status = "confirmed")
        val result = classUnderTest.execute(request)
        assertEquals("success", result.status)
        assertEquals("123", result.data?.get("deleted_event_id"))
    }

    @Test
    fun `test contact read limits fields`() = runBlocking {
        val request = ClientToolCall(id = "5", name = "DEVICE_CONTACT_READ", arguments = mapOf("contact_id" to "1"))
        val result = classUnderTest.execute(request)
        assertEquals("success", result.status)
        val contactMap = result.data?.get("contact") as? Map<*, *>
        assertEquals("1", contactMap?.get("contact_id"))
    }
}
""")
