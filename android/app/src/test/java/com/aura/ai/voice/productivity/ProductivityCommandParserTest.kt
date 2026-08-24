package com.aura.ai.voice.productivity

import com.aura.ai.device.productivity.ProductivityCapabilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductivityCommandParserTest {
    @Test
    fun testParseGoalCreation() {
        val variations = listOf(
            "create a goal to save 50000 rupees" to 5000000.0,
            "create a goal of saving 50000 rupees" to 5000000.0,
            "create a goal to save ₹50000" to 5000000.0,
            "set a goal of saving 50000" to 5000000.0,
            "I want to save 50000 rupees" to 5000000.0,
            "create a savings goal of 50k" to 5000000.0,
            "create a goal to save 1.5k" to 150000.0,
            "create a goal to read 20 books" to 20.0
        )
        for ((v, expectedAmount) in variations) {
            val isDeterministic = ProductivityCommandParser.isDeterministicProductivityCommand(v)
            assertTrue("Should be deterministic: $v", isDeterministic)
            
            val result = ProductivityCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", ProductivityCapabilities.GOAL_CREATE, result?.name)
            
            val amount = result?.arguments?.get("targetAmount") as? Double
            System.out.println("Goal Creation: $v -> $amount")
            assertNotNull("Amount missing on: $v", amount)
            assertEquals("Incorrect amount on: $v", expectedAmount, amount!!, 0.001)
        }
    }
    @Test
    fun testParseGoalContribution() {
        val variations = listOf(
            "add 5000 to my savings goal" to 500000.0,
            "add 2 books to my reading goal" to 2.0,
            "i finished 3 books for my reading goal" to 3.0,
            "put 500 into my savings goal" to 50000.0 
        )
        for ((v, expectedAmount) in variations) {
            val result = ProductivityCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", ProductivityCapabilities.GOAL_CONTRIBUTE, result?.name)
            
            val amount = result?.arguments?.get("amount") as? Double
            System.out.println("Goal Contribution: $v -> $amount")
            assertNotNull("Amount missing on: $v", amount)
            assertEquals("Incorrect amount on: $v", expectedAmount, amount!!, 0.001)
        }
    }
}
