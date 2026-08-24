package com.aura.ai.device.math.modules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BasicArithmeticModuleTest {

    private val module = BasicArithmeticModule()

    @Test
    fun testParseValidExpressions() {
        assertNotNull(module.parse("25 + 37"))
        assertNotNull(module.parse("(25 + 15) * 3"))
        assertNotNull(module.parse("-8 + 12"))
        assertNotNull(module.parse("3.5 * 2.4"))
        assertNotNull(module.parse("100 / (5 + 5)"))
    }

    @Test
    fun testCalculateAddition() {
        val parseResult = module.parse("25 + 37")
        assertNotNull(parseResult)
        val result = module.calculate(parseResult!!)
        assertTrue(result.success)
        assertEquals("62", result.formattedResult)
    }

    @Test
    fun testCalculatePrecedence() {
        val parseResult = module.parse("2 + 3 * 4")
        assertNotNull(parseResult)
        val result = module.calculate(parseResult!!)
        assertTrue(result.success)
        assertEquals("14", result.formattedResult)
    }

    @Test
    fun testCalculateParentheses() {
        val parseResult = module.parse("(2 + 3) * 4")
        assertNotNull(parseResult)
        val result = module.calculate(parseResult!!)
        assertTrue(result.success)
        assertEquals("20", result.formattedResult)
    }

    @Test
    fun testCalculateNegativeNumbers() {
        val parseResult = module.parse("-15 * -4")
        assertNotNull(parseResult)
        val result = module.calculate(parseResult!!)
        assertTrue(result.success)
        assertEquals("60", result.formattedResult)
    }
    
    @Test
    fun testDivisionByZero() {
        val parseResult = module.parse("10 / 0")
        assertNotNull(parseResult)
        val result = module.calculate(parseResult!!)
        assertTrue(!result.success)
        assertEquals("Division by zero", result.error?.message)
    }
}