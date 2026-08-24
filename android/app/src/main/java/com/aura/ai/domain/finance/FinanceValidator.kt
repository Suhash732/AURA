package com.aura.ai.domain.finance

import com.aura.ai.data.finance.FinanceTransactionEntity

object FinanceValidator {
    
    fun validate(transaction: FinanceTransactionEntity): Result<Unit> {
        if (transaction.amountMinorUnits <= 0) {
            return Result.failure(IllegalArgumentException("Amount must be greater than zero."))
        }
        
        if (transaction.description.isBlank()) {
            return Result.failure(IllegalArgumentException("Description cannot be empty."))
        }

        try {
            TransactionType.valueOf(transaction.type)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid transaction type: ${transaction.type}"))
        }

        try {
            FinanceCategory.valueOf(transaction.category)
        } catch (e: Exception) {
            return Result.failure(IllegalArgumentException("Invalid category: ${transaction.category}"))
        }
        
        return Result.success(Unit)
    }
}
