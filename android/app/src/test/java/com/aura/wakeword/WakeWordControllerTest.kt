package com.aura.wakeword

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class WakeWordControllerTest {
    private lateinit var controller: WakeWordController
    private lateinit var context: Context

    @Before
    fun setup() {
        context = mockk(relaxed = true)
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.getBoolean(any(), any()) } returns false
        every { prefs.edit() } returns editor
        every { editor.putBoolean(any(), any()) } returns editor
        
        mockkStatic(Log::class)
        every { Log.i(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        
        controller = WakeWordController(context)
    }

    @After
    fun teardown() {
        unmockkAll()
    }

    @Test
    fun testInitialStateIsDisabled() {
        assertEquals(WakeWordState.DISABLED, controller.state.value)
    }

    @Test
    fun testEnableTransitionsToReady() {
        controller.enable()
        assertEquals(WakeWordState.WAITING_FOR_MANUAL_ACTIVATION, controller.state.value)
    }

    @Test
    fun testDisableTransitionsToDisabled() {
        controller.enable()
        controller.disable()
        assertEquals(WakeWordState.DISABLED, controller.state.value)
    }
}
