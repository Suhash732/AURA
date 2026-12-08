package com.aura.wakeword

import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class MicrophoneGuardTest {

    @Before
    fun setup() {
        MicrophoneGuard.releaseLease()
    }

    @Test
    fun `test acquire and release lease`() {
        assertTrue(MicrophoneGuard.acquireLease())
        assertFalse(MicrophoneGuard.acquireLease()) // Already leased
        
        MicrophoneGuard.releaseLease()
        assertTrue(MicrophoneGuard.acquireLease()) // Can lease again
    }
}
