package com.aura.ai.voice.wake

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * MockWakeWordDetector = development/testing only.
 * Simulates deterministic wake word detection for the MVP.
 */
class MockWakeWordDetector : WakeWordDetector {
    private var isRunning = false
    private var listener: WakeWordDetector.Listener? = null
    
    // For manual simulation
    fun simulateWakeWord() {
        if (isRunning) {
            listener?.onWakeWordDetected()
        }
    }

    override fun start() {
        isRunning = true
    }

    override fun stop() {
        isRunning = false
    }

    override fun pause() {
        isRunning = false
    }

    override fun resume() {
        isRunning = true
    }

    override fun isRunning(): Boolean = isRunning

    override fun setListener(listener: WakeWordDetector.Listener?) {
        this.listener = listener
    }
}
