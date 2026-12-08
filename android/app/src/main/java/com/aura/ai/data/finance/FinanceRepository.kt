package com.aura.ai.data.finance

import com.aura.ai.domain.finance.FinanceSummary
import com.aura.ai.domain.finance.FinanceEngine
import com.aura.ai.domain.finance.FinancePeriodType
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.domain.finance.TransactionType
import com.aura.ai.domain.finance.FinanceValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.time.ZoneId

class FinanceRepository(private val financeDao: FinanceDao) {
    
    suspend fun addTransaction(transaction: FinanceTransactionEntity): Result<Unit> {
        val validationResult = FinanceValidator.validate(transaction)
        if (validationResult.isFailure) return validationResult
        
        // Duplicate detection: only flag if EXACT same transaction arrives within 2 seconds
        val recent = financeDao.getActiveTransactionsInDateRange(
            transaction.transactionTimestamp - 2_000, 
            transaction.transactionTimestamp + 2_000
        ).firstOrNull() ?: emptyList()
        
        val isDuplicate = recent.any { 
            it.amountMinorUnits == transaction.amountMinorUnits && 
            it.category == transaction.category &&
            it.type == transaction.type
        }
        
        if (isDuplicate) {
            return Result.failure(Exception("This transaction looks like a duplicate. I've safely ignored it."))
        }
        
        financeDao.insertTransaction(transaction)
        return Result.success(Unit)
    }

    fun getPendingReviewTransactions(): Flow<List<FinanceTransactionEntity>> { return financeDao.getPendingReviewTransactions() }

    fun getTransactionsForPeriod(
        periodType: FinancePeriodType, 
        nowMillis: Long, 
        zoneId: ZoneId
    ): Flow<List<FinanceTransactionEntity>> {
        val period = FinanceEngine.getPeriodForType(periodType, nowMillis, zoneId)
        return financeDao.getActiveTransactionsInDateRange(period.startTime, period.endTime)
    }

    fun getSummaryForPeriod(
        periodType: FinancePeriodType, 
        nowMillis: Long, 
        zoneId: ZoneId
    ): Flow<FinanceSummary> {
        val period = FinanceEngine.getPeriodForType(periodType, nowMillis, zoneId)
        val transactionsFlow = financeDao.getActiveTransactionsInDateRange(period.startTime, period.endTime)
            .onStart { emit(emptyList()) }
            
        val budgetFlow = financeDao.getBudgetForPeriod(periodType.name, period.startTime)
            .onStart { emit(null) }

        return transactionsFlow.combine(budgetFlow) { transactions, budget ->
            FinanceEngine.calculateSummary(transactions, budget)
        }
    }

    suspend fun undoLastTransaction(): Result<FinanceTransactionEntity> {
        // Find latest active transaction to reverse
        val latest = financeDao.getAllActiveTransactionsSync().firstOrNull()
        if (latest != null) {
            val reversed = latest.copy(
                status = TransactionStatus.REVERSED.name,
                updatedAt = System.currentTimeMillis()
            )
            financeDao.updateTransaction(reversed)
            return Result.success(latest)
        }
        return Result.failure(Exception("No active transactions found to undo."))
    }
    
    suspend fun setBudget(budget: FinanceBudgetEntity): Result<Unit> {
        financeDao.insertBudget(budget)
        return Result.success(Unit)
    }

    suspend fun setPeriodInitialFunds(amountMinorUnits: Long, periodType: FinancePeriodType, nowMillis: Long, zoneId: ZoneId): Result<Unit> {
        val period = FinanceEngine.getPeriodForType(periodType, nowMillis, zoneId)
        val activeTransactions = financeDao.getActiveTransactionsInDateRangeSync(period.startTime, period.endTime)
        
        // Find existing initial funds transactions
        val existingFunds = activeTransactions.filter { it.type == TransactionType.INCOME.name && it.description == "Initial Funds" }
        
        if (existingFunds.isNotEmpty()) {
            val primary = existingFunds.first()
            val updated = primary.copy(
                amountMinorUnits = amountMinorUnits,
                updatedAt = nowMillis
            )
            financeDao.updateTransaction(updated)
            
            // Clean up any duplicates caused by previous bugs
            for (i in 1 until existingFunds.size) {
                val duplicate = existingFunds[i].copy(
                    status = TransactionStatus.DELETED.name,
                    updatedAt = nowMillis
                )
                financeDao.updateTransaction(duplicate)
            }
        } else {
            val transaction = FinanceTransactionEntity(
                id = java.util.UUID.randomUUID().toString(),
                type = TransactionType.INCOME.name,
                amountMinorUnits = amountMinorUnits,
                category = "OTHER",
                description = "Initial Funds",
                transactionTimestamp = nowMillis,
                recordedTimestamp = nowMillis,
                timezone = zoneId.id,
                status = TransactionStatus.ACTIVE.name,
                source = "VOICE",
                periodId = null,
                createdAt = nowMillis,
                updatedAt = nowMillis
            )
            financeDao.insertTransaction(transaction)
        }
        return Result.success(Unit)
    }

    suspend fun updateTransaction(id: String, amountMinorUnits: Long?, category: String?, description: String?, timestamp: Long?): Result<FinanceTransactionEntity> {
        val existing = financeDao.getTransactionById(id)
            ?: return Result.failure(Exception("I couldn't find that transaction."))
        
        if (existing.status != TransactionStatus.ACTIVE.name) {
            return Result.failure(Exception("That transaction is not active."))
        }

        if (amountMinorUnits != null && amountMinorUnits <= 0) {
            return Result.failure(Exception("The amount must be greater than zero."))
        }

        val updated = existing.copy(
            amountMinorUnits = amountMinorUnits ?: existing.amountMinorUnits,
            category = category ?: existing.category,
            description = description ?: existing.description,
            transactionTimestamp = timestamp ?: existing.transactionTimestamp,
            updatedAt = System.currentTimeMillis()
        )
        
        val validationResult = FinanceValidator.validate(updated)
        if (validationResult.isFailure) return Result.failure(validationResult.exceptionOrNull() ?: Exception("Validation failed"))

        financeDao.updateTransaction(updated)
        return Result.success(updated)
    }

    suspend fun updatePendingTransaction(id: String, amountMinorUnits: Long, category: String, description: String): Result<FinanceTransactionEntity> {
        val existing = financeDao.getTransactionById(id)
            ?: return Result.failure(Exception("Not found"))
            
        if (existing.status != TransactionStatus.PENDING.name) {
            return Result.failure(Exception("That transaction is not pending."))
        }

        val updated = existing.copy(
            amountMinorUnits = amountMinorUnits,
            category = category,
            description = description,
            updatedAt = System.currentTimeMillis()
        )
        
        val validationResult = com.aura.ai.domain.finance.FinanceValidator.validate(updated)
        if (validationResult.isFailure) return Result.failure(validationResult.exceptionOrNull() ?: Exception("Validation failed"))

        financeDao.updateTransaction(updated)
        return Result.success(updated)
    }

    suspend fun updateReviewStatus(id: String, reviewStatus: String): Result<Unit> {
        val existing = financeDao.getTransactionById(id) ?: return Result.failure(Exception("Not found"))
        val updated = existing.copy(reviewStatus = reviewStatus, status = TransactionStatus.ACTIVE.name, updatedAt = System.currentTimeMillis())
        financeDao.updateTransaction(updated)
        return Result.success(Unit)
    }

    suspend fun deleteTransaction(id: String): Result<Unit> {
        val existing = financeDao.getTransactionById(id)
            ?: return Result.failure(Exception("I couldn't find that transaction."))
            
        if (existing.status == TransactionStatus.DELETED.name) {
            return Result.failure(Exception("That transaction has already been deleted."))
        }
        if (existing.status == TransactionStatus.REVERSED.name) {
            return Result.failure(Exception("That transaction has already been undone."))
        }

        val updated = existing.copy(
            status = TransactionStatus.DELETED.name,
            updatedAt = System.currentTimeMillis()
        )
        financeDao.updateTransaction(updated)
        return Result.success(Unit)
    }

    suspend fun resetPeriod(periodType: FinancePeriodType, nowMillis: Long, zoneId: ZoneId): Result<Unit> {
        val period = FinanceEngine.getPeriodForType(periodType, nowMillis, zoneId)
        financeDao.resetTransactionsInDateRange(period.startTime, period.endTime, System.currentTimeMillis())
        
        val zeroBudget = FinanceBudgetEntity(
            id = java.util.UUID.randomUUID().toString(),
            periodType = periodType.name,
            amountMinorUnits = 0L,
            startDate = period.startTime,
            endDate = period.endTime,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        financeDao.insertBudget(zeroBudget)
        
        return Result.success(Unit)
    }

    suspend fun deleteHistoricalPeriod(startTime: Long, endTime: Long): Result<Unit> {
        financeDao.resetTransactionsInDateRange(startTime, endTime, System.currentTimeMillis())
        return Result.success(Unit)
    }

    suspend fun getActiveTransactionsSync(): List<FinanceTransactionEntity> {
        return financeDao.getAllActiveTransactionsSync()
    }

    suspend fun getRecentTransactionsForDuplicateCheckSync(): List<FinanceTransactionEntity> { return financeDao.getRecentTransactionsForDuplicateCheckSync() }

    suspend fun findLatestTransaction(type: TransactionType?, category: String?, amountMinorUnits: Long?): FinanceTransactionEntity? {
        val active = financeDao.getAllActiveTransactionsSync()
        return active.firstOrNull { t ->
            val typeMatches = type == null || t.type == type.name
            val categoryMatches = category == null || t.category == category
            val amountMatches = amountMinorUnits == null || t.amountMinorUnits == amountMinorUnits
            typeMatches && categoryMatches && amountMatches
        }
    }
}






