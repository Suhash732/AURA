package com.aura.ai.transaction.validation

import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.domain.finance.TransactionType
import com.aura.ai.transaction.parser.ParserResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DuplicateTransactionCheckerTest {

    @Test
    fun testExactReferenceDuplicate() {
        val parserResult = ParserResult(
            amountMinorUnits = 50000L,
            type = TransactionType.EXPENSE,
            merchant = "Store",
            paymentMethod = null,
            transactionDateMillis = 1000L,
            externalReferenceId = "REF123456",
            confidence = 0.9f
        )

        val existing = listOf(
            FinanceTransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionType.EXPENSE.name,
                amountMinorUnits = 50000L,
                category = "OTHER",
                description = "Store",
                transactionTimestamp = 1000L,
                recordedTimestamp = 1000L,
                timezone = "UTC",
                status = TransactionStatus.ACTIVE.name,
                source = "AUTOMATIC_SMS",
                periodId = null,
                createdAt = 1000L,
                updatedAt = 1000L,
                externalReferenceId = "REF123456"
            )
        )

        assertTrue(DuplicateTransactionChecker.isDuplicate(parserResult, existing))
    }

    @Test
    fun testNormalizedReferenceDuplicate() {
        val parserResult = ParserResult(
            amountMinorUnits = 50000L,
            type = TransactionType.EXPENSE,
            merchant = "Store",
            paymentMethod = null,
            transactionDateMillis = 1000L,
            externalReferenceId = "TxN-123456", // hyphen and case difference
            confidence = 0.9f
        )

        val existing = listOf(
            FinanceTransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionType.EXPENSE.name,
                amountMinorUnits = 50000L,
                category = "OTHER",
                description = "Store",
                transactionTimestamp = 1000L,
                recordedTimestamp = 1000L,
                timezone = "UTC",
                status = TransactionStatus.ACTIVE.name,
                source = "AUTOMATIC_SMS",
                periodId = null,
                createdAt = 1000L,
                updatedAt = 1000L,
                externalReferenceId = "txn123456"
            )
        )

        assertTrue(DuplicateTransactionChecker.isDuplicate(parserResult, existing))
    }

    @Test
    fun testFallbackDuplicateWithoutReference() {
        // Missing reference but same amount, merchant, type, and within 5 minutes
        val parserResult = ParserResult(
            amountMinorUnits = 50000L,
            type = TransactionType.EXPENSE,
            merchant = "Coffee Shop",
            paymentMethod = null,
            transactionDateMillis = 10000L,
            externalReferenceId = null,
            confidence = 0.9f
        )

        val existing = listOf(
            FinanceTransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionType.EXPENSE.name,
                amountMinorUnits = 50000L,
                category = "FOOD",
                description = "Coffee Shop",
                transactionTimestamp = 12000L, // 2 seconds later
                recordedTimestamp = 12000L,
                timezone = "UTC",
                status = TransactionStatus.ACTIVE.name,
                source = "AUTOMATIC_SMS",
                periodId = null,
                createdAt = 12000L,
                updatedAt = 12000L,
                externalReferenceId = null
            )
        )

        assertTrue(DuplicateTransactionChecker.isDuplicate(parserResult, existing))
    }

    @Test
    fun testNotDuplicateDifferentTime() {
        val parserResult = ParserResult(
            amountMinorUnits = 50000L,
            type = TransactionType.EXPENSE,
            merchant = "Coffee Shop",
            paymentMethod = null,
            transactionDateMillis = 10000L,
            externalReferenceId = null,
            confidence = 0.9f
        )

        val existing = listOf(
            FinanceTransactionEntity(
                id = UUID.randomUUID().toString(),
                type = TransactionType.EXPENSE.name,
                amountMinorUnits = 50000L,
                category = "FOOD",
                description = "Coffee Shop",
                transactionTimestamp = 10000000L, // Much later
                recordedTimestamp = 10000000L,
                timezone = "UTC",
                status = TransactionStatus.ACTIVE.name,
                source = "AUTOMATIC_SMS",
                periodId = null,
                createdAt = 10000000L,
                updatedAt = 10000000L,
                externalReferenceId = null
            )
        )

        assertFalse(DuplicateTransactionChecker.isDuplicate(parserResult, existing))
    }
}
