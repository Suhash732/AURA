package com.aura.ai.device.navigation

import android.content.Context
import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationHistoryStorageTest {

    @Test
    fun testSaveAndGetLastDestination() {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>()

        every { context.getSharedPreferences("navigation_history", Context.MODE_PRIVATE) } returns prefs
        every { prefs.edit() } returns editor
        every { editor.putString("last_destination_query", "Bangalore") } returns editor
        every { editor.apply() } returns Unit
        every { prefs.getString("last_destination_query", null) } returns "Bangalore"

        val storage = NavigationHistoryStorage(context)
        storage.saveLastDestination("Bangalore")
        
        verify { editor.putString("last_destination_query", "Bangalore") }
        verify { editor.apply() }

        val result = storage.getLastDestinationQuery()
        assertEquals("Bangalore", result)
    }
}
