package com.aura.ai.voice

import android.content.Context
import com.aura.ai.domain.voice.VoiceState
import com.aura.ai.voice.wake.MockWakeWordDetector
import com.aura.ai.voice.wake.PorcupineWakeWordDetector
import com.aura.ai.voice.wake.WakeWordDetectorFactory
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuraVoiceSessionManagerTest {

    private val testDispatcher = StandardTestDispatcher()
    private val mockContext = mockk<Context>(relaxed = true)

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        io.mockk.mockkStatic(android.util.Log::class)
        io.mockk.every { android.util.Log.i(any<String>(), any<String>()) } returns 0
        io.mockk.every { android.util.Log.e(any<String>(), any<String>()) } returns 0
        io.mockk.every { android.util.Log.w(any<String>(), any<String>()) } returns 0
        io.mockk.every { android.util.Log.d(any<String>(), any<String>()) } returns 0
        io.mockk.every { mockContext.getSystemService(Context.ALARM_SERVICE) } returns mockk<android.app.AlarmManager>(relaxed = true)
        io.mockk.every { mockContext.applicationContext } returns mockContext
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `WakeWordDetectorFactory selects mock provider correctly`() {
        val detector = WakeWordDetectorFactory.create(mockContext, "mock")
        assertTrue(detector is MockWakeWordDetector)
    }

    @Test
    fun `WakeWordDetectorFactory selects porcupine provider correctly`() {
        val detector = WakeWordDetectorFactory.create(mockContext, "porcupine")
        assertTrue(detector is PorcupineWakeWordDetector)
    }

    @Test
    fun `VoiceSessionManager initial state is IDLE`() {
        val manager = AuraVoiceSessionManager(mockContext, mockk(relaxed=true), mockk(relaxed=true), com.aura.ai.domain.voice.VoiceConfig(wakeWordProvider = "mock"))
        assertTrue(manager.voiceState.value == VoiceState.IDLE)
    }

    @Test
    fun `toggleHandsFree starts wake word monitoring`() {
        val manager = AuraVoiceSessionManager(mockContext, mockk(relaxed=true), mockk(relaxed=true), com.aura.ai.domain.voice.VoiceConfig(wakeWordProvider = "mock"))
        manager.setHandsFree(true)
        assertTrue(manager.voiceState.value == VoiceState.WAKE_WORD_MONITORING)
        assertTrue(manager.wakeWordDetector.isRunning())
    }

    @Test
    fun `stopSession correctly releases resources and transitions state`() {
        val manager = AuraVoiceSessionManager(mockContext, mockk(relaxed=true), mockk(relaxed=true), com.aura.ai.domain.voice.VoiceConfig(wakeWordProvider = "mock"))
        manager.setHandsFree(true)
        manager.stopSession()
        // Because handsFree was true, stopSession returns it to WAKE_WORD_MONITORING
        assertTrue(manager.voiceState.value == VoiceState.WAKE_WORD_MONITORING)
    }
}