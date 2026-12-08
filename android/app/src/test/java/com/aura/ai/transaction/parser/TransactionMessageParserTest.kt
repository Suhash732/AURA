package com.aura.ai.transaction.parser

import com.aura.ai.domain.finance.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionMessageParserTest {

    @Test
    fun testNormalDebit() {
        val message = "Rs. 500 spent at Grocery Store on 01-09. Ref 12345678"
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertEquals(50000L, result.amountMinorUnits)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Grocery Store", result.merchant)
        assertEquals("12345678", result.externalReferenceId)
    }

    @Test
    fun testNormalCredit() {
        val message = "INR 1250 credited from Salary on 01-09. txn id 987654321."
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertEquals(125000L, result.amountMinorUnits)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals("Salary", result.merchant)
        assertEquals("987654321", result.externalReferenceId)
    }

    @Test
    fun testRupeeSymbolDebit() {
        val message = "₹1,500.50 spent at Coffee Shop on 10-09."
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertEquals(150050L, result.amountMinorUnits)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("Coffee Shop", result.merchant)
        assertNull(result.externalReferenceId)
    }

    @Test
    fun testPhonePeDebit() {
        val message = "₹50 sent to John Doe on PhonePe."
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertEquals(5000L, result.amountMinorUnits)
        assertEquals(TransactionType.EXPENSE, result.type)
        assertEquals("John Doe", result.merchant)
    }

    @Test
    fun testCommaFormattedAmount() {
        val message = "Rs. 1,50,000.00 credited to account. Ref 11223344"
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertEquals(15000000L, result.amountMinorUnits)
        assertEquals(TransactionType.INCOME, result.type)
        assertEquals("account", result.merchant)
        assertEquals("11223344", result.externalReferenceId)
    }

    @Test
    fun testAmbiguousMessage() {
        val message = "Your refund of Rs. 100 was debited and credited."
        val result = TransactionMessageParser.parse(message, 1000L)
        
        assertNull(result.type)
        assertEquals(10000L, result.amountMinorUnits)
        assertNull(result.merchant)
        assertNull(result.externalReferenceId)
    }
}
