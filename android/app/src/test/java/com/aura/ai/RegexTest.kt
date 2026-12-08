package com.aura.ai

import org.junit.Test
import org.junit.Assert.*

class RegexTest {
    @Test
    fun testRegex() {
        val amountRegex = Regex("""(?:rs\.|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        val match = amountRegex.find("Rs. 50 sent to John")
        println("MATCH 1: " + match?.groupValues)
        
        val match2 = amountRegex.find("₹50 spent at Grocery")
        println("MATCH 2: " + match2?.groupValues)
    }
}
