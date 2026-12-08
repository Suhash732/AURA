package com.aura.ai.data.finance

import com.aura.ai.domain.finance.FinanceCategory
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.domain.finance.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class FinanceRepositoryPendingTest {

    class FakeFinanceDao : FinanceDao {
        val transactions = mutableMapOf<String, FinanceTransactionEntity>()
        var lastUpdated: FinanceTransactionEntity? = null
        var lastInserted: FinanceTransactionEntity? = null

        override suspend fun insertTransaction(transaction: FinanceTransactionEntity) {
            transactions[transaction.id] = transaction
            lastInserted = transaction
        }

        override suspend fun updateTransaction(transaction: FinanceTransactionEntity) {
            transactions[transaction.id] = transaction
            lastUpdated = transaction
        }

        override suspend fun getTransactionById(id: String): FinanceTransactionEntity? {
            return transactions[id]
        }

        override fun getAllActiveTransactions(): Flow<List<FinanceTransactionEntity>> = flowOf()
        override fun getPendingReviewTransactions(): Flow<List<FinanceTransactionEntity>> = flowOf()
        override suspend fun getAllActiveTransactionsSync(): List<FinanceTransactionEntity> = emptyList()
        override suspend fun getRecentTransactionsForDuplicateCheckSync(): List<FinanceTransactionEntity> = emptyList()
        override fun getActiveTransactionsInDateRange(startTime: Long, endTime: Long): Flow<List<FinanceTransactionEntity>> = flowOf()
        override suspend fun getActiveTransactionsInDateRangeSync(startTime: Long, endTime: Long): List<FinanceTransactionEntity> = emptyList()
        override suspend fun resetTransactionsInDateRange(startTime: Long, endTime: Long, updatedAt: Long) {}
        override suspend fun insertBudget(budget: FinanceBudgetEntity) {}
        override suspend fun updateBudget(budget: FinanceBudgetEntity) {}
        override fun getBudgetForPeriod(periodType: String, periodStart: Long): Flow<FinanceBudgetEntity?> = flowOf(null)
    }

    private lateinit var dao: FakeFinanceDao
    private lateinit var repository: FinanceRepository

    @Before
    fun setup() {
        dao = FakeFinanceDao()
        repository = FinanceRepository(dao)
    }

    @Test
    fun `edit preserves pending status`() = runBlocking {
        val tx = FinanceTransactionEntity(
            id = "test_1",
            type = TransactionType.EXPENSE.name,
            amountMinorUnits = 50000L,
            category = FinanceCategory.OTHER.name,
            description = "Store",
            transactionTimestamp = 1000L,
            recordedTimestamp = 1000L,
            timezone = "UTC",
            status = TransactionStatus.PENDING.name,
            source = "AUTOMATIC_SMS",
            periodId = null,
            createdAt = 1000L,
            updatedAt = 1000L,
            reviewStatus = "PENDING_REVIEW"
        )
        dao.transactions["test_1"] = tx

        val result = repository.updatePendingTransaction(
            "test_1",
            75000L,
            FinanceCategory.FOOD.name,
            "Grocery Store"
        )

        assertTrue(result.isSuccess)
        val updated = dao.lastUpdated!!
        
        assertEquals(75000L, updated.amountMinorUnits)
        assertEquals(FinanceCategory.FOOD.name, updated.category)
        assertEquals("Grocery Store", updated.description)
        
        // CRITICAL: Status must remain PENDING
        assertEquals(TransactionStatus.PENDING.name, updated.status)
        assertEquals("PENDING_REVIEW", updated.reviewStatus)
    }

    @Test
    fun `invalid amount rejection`() = runBlocking {
        val tx = FinanceTransactionEntity(
            id = "test_1",
            type = TransactionType.EXPENSE.name,
            amountMinorUnits = 50000L,
            category = FinanceCategory.OTHER.name,
            description = "Store",
            transactionTimestamp = 1000L,
            recordedTimestamp = 1000L,
            timezone = "UTC",
            status = TransactionStatus.PENDING.name,
            source = "AUTOMATIC_SMS",
            periodId = null,
            createdAt = 1000L,
            updatedAt = 1000L,
            reviewStatus = "PENDING_REVIEW"
        )
        dao.transactions["test_1"] = tx

        val result = repository.updatePendingTransaction(
            "test_1",
            -100L, // Invalid
            FinanceCategory.FOOD.name,
            "Grocery Store"
        )

        assertTrue(result.isFailure)
        assertNull(dao.lastUpdated)
    }

    @Test
    fun `confirm after edit activates the transaction`() = runBlocking {
        val tx = FinanceTransactionEntity(
            id = "test_1",
            type = TransactionType.EXPENSE.name,
            amountMinorUnits = 50000L,
            category = FinanceCategory.OTHER.name,
            description = "Store",
            transactionTimestamp = 1000L,
            recordedTimestamp = 1000L,
            timezone = "UTC",
            status = TransactionStatus.PENDING.name,
            source = "AUTOMATIC_SMS",
            periodId = null,
            createdAt = 1000L,
            updatedAt = 1000L,
            reviewStatus = "PENDING_REVIEW"
        )
        dao.transactions["test_1"] = tx

        val result = repository.updateReviewStatus("test_1", "CONFIRMED")
        
        assertTrue(result.isSuccess)
        val updated = dao.lastUpdated!!
        assertEquals(TransactionStatus.ACTIVE.name, updated.status)
        assertEquals("CONFIRMED", updated.reviewStatus)
    }

    @Test
    fun `ignored transactions remain excluded`() = runBlocking {
        val tx = FinanceTransactionEntity(
            id = "test_1",
            type = TransactionType.EXPENSE.name,
            amountMinorUnits = 50000L,
            category = FinanceCategory.OTHER.name,
            description = "Store",
            transactionTimestamp = 1000L,
            recordedTimestamp = 1000L,
            timezone = "UTC",
            status = TransactionStatus.PENDING.name,
            source = "AUTOMATIC_SMS",
            periodId = null,
            createdAt = 1000L,
            updatedAt = 1000L,
            reviewStatus = "PENDING_REVIEW"
        )
        dao.transactions["test_1"] = tx

        val result = repository.deleteTransaction("test_1")
        
        assertTrue(result.isSuccess)
        val updated = dao.lastUpdated!!
        assertEquals(TransactionStatus.DELETED.name, updated.status)
    }

    @Test
    fun `manual finance functionality remains unchanged`() = runBlocking {
        val tx = FinanceTransactionEntity(
            id = "manual_1",
            type = TransactionType.EXPENSE.name,
            amountMinorUnits = 50000L,
            category = FinanceCategory.OTHER.name,
            description = "Store",
            transactionTimestamp = 1000L,
            recordedTimestamp = 1000L,
            timezone = "UTC",
            status = TransactionStatus.ACTIVE.name,
            source = "MANUAL",
            periodId = null,
            createdAt = 1000L,
            updatedAt = 1000L,
            reviewStatus = null 
        )
        dao.transactions["manual_1"] = tx
        
        val result = repository.updateTransaction("manual_1", 10000L, null, null, null)
        
        assertTrue(result.isSuccess)
        val updated = dao.lastUpdated!!
        assertEquals(TransactionStatus.ACTIVE.name, updated.status)
        assertEquals(10000L, updated.amountMinorUnits)
        assertNull(updated.reviewStatus)
    }
}

