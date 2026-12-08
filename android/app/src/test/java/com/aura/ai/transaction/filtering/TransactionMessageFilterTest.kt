package com.aura.ai.transaction.filtering

import org.junit.Assert.assertEquals
import org.junit.Test

class TransactionMessageFilterTest {

    @Test
    fun testValidPhonePeDebit() {
        val message = "₹50 sent to John Doe"
        val result = TransactionMessageFilter.filter(message)
        assertEquals(FilterResult.TRANSACTION_CANDIDATE, result)
    }

    @Test
    fun testValidBankDebit() {
        val message = "INR 100 debited from A/c XX"
        val result = TransactionMessageFilter.filter(message)
        assertEquals(FilterResult.TRANSACTION_CANDIDATE, result)
    }

    @Test
    fun testOTP() {
        val message = "Your OTP is 123456 for Rs. 50"
        val result = TransactionMessageFilter.filter(message)
        assertEquals(FilterResult.OTP, result)
    }

    @Test
    fun testPromotional() {
        val message = "Get 50% cashback on next Rs. 100 spend! Offer valid today."
        val result = TransactionMessageFilter.filter(message)
        assertEquals(FilterResult.PROMOTIONAL, result)
    }
}
