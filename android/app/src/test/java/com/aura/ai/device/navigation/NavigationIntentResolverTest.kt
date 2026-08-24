package com.aura.ai.device.navigation

import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class NavigationIntentResolverTest {

    @Test
    fun testResolveCoordinates() {
        val storage = mockk<NavigationHistoryStorage>()
        val resolver = NavigationIntentResolver(storage)
        
        val result = resolver.resolveDestination("12.9716, 77.5946")
        assertNotNull(result)
        assertEquals(12.9716, result!!.latitude)
        assertEquals(77.5946, result.longitude)
    }

    @Test
    fun testResolveHome() {
        val storage = mockk<NavigationHistoryStorage>()
        val resolver = NavigationIntentResolver(storage)
        
        every { storage.getHome() } returns NavigationDestination(latitude = 12.0, longitude = 77.0, displayName = "Home")
        
        val result = resolver.resolveDestination("home")
        assertNotNull(result)
        assertEquals(12.0, result!!.latitude)
        assertEquals(77.0, result.longitude)
    }

    @Test
    fun testResolveRawQuery() {
        val storage = mockk<NavigationHistoryStorage>()
        val resolver = NavigationIntentResolver(storage)
        
        val result = resolver.resolveDestination("MG Road")
        assertNotNull(result)
        assertEquals("MG Road", result!!.rawQuery)
    }
}
