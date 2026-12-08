package com.aura.ai.network

import kotlinx.coroutines.runBlocking
import org.junit.Test
import io.mockk.mockkStatic
import android.util.Log
import org.junit.Assert.*
import java.util.UUID

class NetworkConsecutiveTest {
    @org.junit.Ignore
    @Test
    fun testConsecutiveRequests() = runBlocking {
        mockkStatic(Log::class)
        io.mockk.every { Log.d(any(), any()) } returns 0
        println("Sending request 1...")
        val req1 = EmotionalRequestDto(
            sessionId = UUID.randomUUID().toString(),
            currentMood = "neutral",
            supportMode = "LISTENING",
            currentMessage = "I am sad",
            recentMessages = emptyList(),
            sessionDurationMs = 1000L,
            previousFollowUps = false
        )
        val res1 = AuraApiClient.apiService.emotionalConverse(req1)
        println("Response 1: ${res1.reply}")
        
        Thread.sleep(1000)
        
        println("Sending request 2...")
        val req2 = EmotionalRequestDto(
            sessionId = UUID.randomUUID().toString(),
            currentMood = "neutral",
            supportMode = "LISTENING",
            currentMessage = "I have my exams tomorrow",
            recentMessages = listOf(
                ChatMessageDto("USER", "I am sad", System.currentTimeMillis()),
                ChatMessageDto("AURA", res1.reply, System.currentTimeMillis())
            ),
            sessionDurationMs = 2000L,
            previousFollowUps = false
        )
        val res2 = AuraApiClient.apiService.emotionalConverse(req2)
        println("Response 2: ${res2.reply}")
    }
}


