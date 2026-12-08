package com.aura.ai.voice.finance

import org.junit.Test
import org.junit.Assert.*

class FinanceCommandParserTest {

    @Test
    fun testParseInitialFunds() {
        val variations = listOf(
            "I have 5000 this week",
            "I have 5000 for this week",
            "I have 5000 this month",
            "My available money this week is 5000",
            "I have 5000 available this week"
        )
        for (v in variations) {
            val result = FinanceCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", "ANDROID_FINANCE_SET_PERIOD_FUNDS", result?.name)
            assertEquals("Failed on: $v", 500000.0, result?.arguments?.get("amountMinorUnits"))
        }
    }

    @Test
    fun testParseAdditionalIncome() {
        val variations = listOf(
            "Add 5000 to my balance",
            "I received 5000",
            "I got paid 5000",
            "I received a salary of 5000",
            "Add another 5000"
        )
        for (v in variations) {
            val result = FinanceCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", "ANDROID_FINANCE_ADD_INCOME", result?.name)
            assertEquals("Failed on: $v", 500000.0, result?.arguments?.get("amountMinorUnits"))
        }
    }

    @Test
    fun testParseExpense() {
        val variations = listOf(
            "I have 100 on food",
            "I have 200 on food",
            "I have spent 100 on food",
            "I have spent 200 on food",
            "I spent 100 on food",
            "I've spent 100 on food",
            "I just spent 100 on food",
            "I paid 100 for food",
            "I have paid 100 for food",
            "I bought food for 100",
            "I spent ₹100 on food",
            "I spent Rs 100 on food",
            "I spent 100 rupees on food"
        )
        for (v in variations) {
            val result = FinanceCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", "ANDROID_FINANCE_ADD_EXPENSE", result?.name)
            assertEquals("Failed on: $v", "FOOD", result?.arguments?.get("category"))
        }
    }

    @Test
    fun testParseDelete() {
        val variations = listOf(
            "Delete my last expense",
            
            "Remove the 100 food expense",
            "Delete the petrol transaction from today"
        )
        for (v in variations) {
            val result = FinanceCommandParser.parse(v, v.lowercase())
            assertNotNull("Failed on: $v", result)
            assertEquals("Failed on: $v", "ANDROID_FINANCE_DELETE_TRANSACTION", result?.name)
        }
    }


    @Test
    fun testParseUndo() {
        val v = "Undo my last expense"
        val result = FinanceCommandParser.parse(v, v.lowercase())
        assertNotNull("Failed on: $v", result)
        assertEquals("Failed on: $v", "ANDROID_FINANCE_UNDO", result?.name)
    }

    @Test
    fun testParseUpdate() {
        val v1 = "Change my last expense to 300"
        val r1 = FinanceCommandParser.parse(v1, v1.lowercase())
        assertNotNull(r1)
        assertEquals("ANDROID_FINANCE_UPDATE_TRANSACTION", r1?.name)
        assertEquals(30000.0, r1?.arguments?.get("newAmountMinorUnits"))

        val v2 = "Change my 500 food expense to 300"
        val r2 = FinanceCommandParser.parse(v2, v2.lowercase())
        assertNotNull(r2)
        assertEquals("ANDROID_FINANCE_UPDATE_TRANSACTION", r2?.name)
        assertEquals(30000.0, r2?.arguments?.get("newAmountMinorUnits"))
        assertEquals(50000.0, r2?.arguments?.get("targetAmountMinorUnits"))
        assertEquals("FOOD", r2?.arguments?.get("targetCategory"))

        val v3 = "Change my last food expense to petrol"
        val r3 = FinanceCommandParser.parse(v3, v3.lowercase())
        assertNotNull(r3)
        assertEquals("ANDROID_FINANCE_UPDATE_TRANSACTION", r3?.name)
        assertEquals("PETROL", r3?.arguments?.get("newCategory"))
        assertEquals("FOOD", r3?.arguments?.get("targetCategory"))
    }

    @Test
    fun testParseReset() {
        val v1 = "Reset this week"
        val r1 = FinanceCommandParser.parse(v1, v1.lowercase())
        assertNotNull(r1)
        assertEquals("ANDROID_FINANCE_RESET_PERIOD", r1?.name)
        assertEquals("WEEKLY", r1?.arguments?.get("periodType"))

        val v2 = "Reset this month"
        val r2 = FinanceCommandParser.parse(v2, v2.lowercase())
        assertNotNull(r2)
        assertEquals("ANDROID_FINANCE_RESET_PERIOD", r2?.name)
        assertEquals("MONTHLY", r2?.arguments?.get("periodType"))
    }
}