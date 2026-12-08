package com.aura.ai.data.finance

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FinanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: FinanceTransactionEntity)

    @Update
    suspend fun updateTransaction(transaction: FinanceTransactionEntity)

    @Query("SELECT * FROM finance_transactions WHERE id = :id")
    suspend fun getTransactionById(id: String): FinanceTransactionEntity?

    @Query("SELECT * FROM finance_transactions WHERE status = 'ACTIVE' ORDER BY transactionTimestamp DESC")
    fun getAllActiveTransactions(): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE status = 'PENDING' ORDER BY transactionTimestamp DESC")
    fun getPendingReviewTransactions(): Flow<List<FinanceTransactionEntity>>
    
    @Query("SELECT * FROM finance_transactions WHERE status = 'ACTIVE' ORDER BY transactionTimestamp DESC")
    suspend fun getAllActiveTransactionsSync(): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE status IN ('ACTIVE', 'PENDING') ORDER BY transactionTimestamp DESC LIMIT 100")
    suspend fun getRecentTransactionsForDuplicateCheckSync(): List<FinanceTransactionEntity>

    @Query("SELECT * FROM finance_transactions WHERE transactionTimestamp >= :startTime AND transactionTimestamp <= :endTime AND status = 'ACTIVE' ORDER BY transactionTimestamp DESC")
    fun getActiveTransactionsInDateRange(startTime: Long, endTime: Long): Flow<List<FinanceTransactionEntity>>

    @Query("SELECT * FROM finance_transactions WHERE transactionTimestamp >= :startTime AND transactionTimestamp <= :endTime AND status = 'ACTIVE' ORDER BY transactionTimestamp DESC")
    suspend fun getActiveTransactionsInDateRangeSync(startTime: Long, endTime: Long): List<FinanceTransactionEntity>

    @Query("UPDATE finance_transactions SET status = 'DELETED', updatedAt = :updatedAt WHERE transactionTimestamp >= :startTime AND transactionTimestamp <= :endTime AND status = 'ACTIVE'")
    suspend fun resetTransactionsInDateRange(startTime: Long, endTime: Long, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: FinanceBudgetEntity)

    @Update
    suspend fun updateBudget(budget: FinanceBudgetEntity)

    @Query("SELECT * FROM finance_budgets WHERE periodType = :periodType AND startDate = :periodStart ORDER BY createdAt DESC LIMIT 1")
    fun getBudgetForPeriod(periodType: String, periodStart: Long): Flow<FinanceBudgetEntity?>
}



