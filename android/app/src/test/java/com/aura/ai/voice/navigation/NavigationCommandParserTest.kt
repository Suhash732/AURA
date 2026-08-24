package com.aura.ai.voice.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class NavigationCommandParserTest {

    private val parser = NavigationCommandParser()

    @Test
    fun testDirectNavigation() {
        val cases = listOf(
            "navigate to Bangalore",
            "go to Bangalore",
            "take me to Bangalore",
            "drive to Bangalore",
            "directions to Bangalore",
            "navigate to 25 MG Road",
            "navigate to Bangalore airport",
            "navigate to Amma's house",
            "navigate to Dr. B. R. Ambedkar Road"
        )
        for (case in cases) {
            val result = parser.parse(case)
            assertNotNull("Failed on: $case", result)
            assertEquals("ANDROID_NAVIGATION", result!!.name)
            assertEquals("NAVIGATE", result.arguments["intentType"])
        }
    }

    @Test
    fun testNearby() {
        val cases = listOf(
            "find hospitals near me",
            "find restaurants nearby",
            "find dentists near me",
            "find petrol stations nearby"
        )
        for (case in cases) {
            val result = parser.parse(case)
            assertNotNull("Failed on: $case", result)
            assertEquals("FIND_NEARBY", result!!.arguments["intentType"])
        }
    }

    @Test
    fun testSearch() {
        val cases = listOf(
            "find Bangalore Palace",
            "search for Starbucks",
            "where is Mysore Palace"
        )
        for (case in cases) {
            val result = parser.parse(case)
            assertNotNull("Failed on: $case", result)
            assertEquals("SEARCH_PLACE", result!!.arguments["intentType"])
        }
    }

    @Test
    fun testRouteOptions() {
        val cases = listOf(
            "navigate to Bangalore avoiding tolls" to Pair("avoidTolls", true),
            "navigate to Mysore avoiding highways" to Pair("avoidHighways", true),
            "navigate to Goa avoiding ferries" to Pair("avoidFerries", true),
            "walking directions to Starbucks" to Pair("travelMode", "WALKING"),
            "driving directions to airport" to Pair("travelMode", "DRIVING")
        )
        for ((case, expected) in cases) {
            val result = parser.parse(case)
            assertNotNull("Failed on: $case", result)
            assertEquals(expected.second, result!!.arguments[expected.first])
        }
    }

    @Test
    fun testOriginDestination() {
        val case = "directions from Bangalore to Mysore"
        val result = parser.parse(case)
        assertNotNull(result)
        assertEquals("NAVIGATE", result!!.arguments["intentType"])
        assertEquals("bangalore", result.arguments["origin"])
        assertEquals("mysore", result.arguments["destination"])
    }

    @Test
    fun testNegativeCases() {
        val cases = listOf(
            "what is GPS",
            "what is navigation",
            "explain Google Maps",
            "open Google Maps"
        )
        for (case in cases) {
            val result = parser.parse(case)
            assertNull("Should be null for: $case", result)
        }
    }
}
