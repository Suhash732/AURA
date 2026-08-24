package com.aura.ai.domain.finance

import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.data.finance.FinanceBudgetEntity
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.util.UUID

class FinanceEngineTest {

    @Test
    fun testBalanceCalculation() {
        val budget = FinanceBudgetEntity(
            id = "b1",
            periodType = "WEEKLY",
            amountMinorUnits = 500000, // ₹5000
            startDate = 0L,
            endDate = 1000L,
            createdAt = 0L,
            updatedAt = 0L
        )

        val transactions = listOf(
            createTx(10000, TransactionType.EXPENSE, FinanceCategory.FOOD), // ₹100
            createTx(50000, TransactionType.EXPENSE, FinanceCategory.PETROL), // ₹500
            createTx(100000, TransactionType.INCOME, FinanceCategory.INCOME) // ₹1000
        )

        val summary = FinanceEngine.calculateSummary(transactions, budget)
        
        assertEquals(500000L, summary.startingBudget)
        assertEquals(100000L, summary.totalIncome)
        assertEquals(60000L, summary.totalExpenses)
        assertEquals(540000L, summary.remainingBalance) // 5000 + 1000 - 600 = 5400
        
        assertEquals(10000L, summary.categoryTotals[FinanceCategory.FOOD])
        assertEquals(50000L, summary.categoryTotals[FinanceCategory.PETROL])
    }

    private fun createTx(amount: Long, type: TransactionType, category: FinanceCategory): FinanceTransactionEntity {
        return FinanceTransactionEntity(
            id = UUID.randomUUID().toString(),
            type = type.name,
            amountMinorUnits = amount,
            category = category.name,
            description = "Test",
            transactionTimestamp = 0L,
            recordedTimestamp = 0L,
            timezone = "UTC",
            status = TransactionStatus.ACTIVE.name,
            source = "TEST",
            periodId = null,
            createdAt = 0L,
            updatedAt = 0L
        )
    }
}
