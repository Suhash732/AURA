package com.aura.ai.transaction.validation

import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.transaction.parser.ParserResult

object DuplicateTransactionChecker {
    fun isDuplicate(parsed: ParserResult, existingTransactions: List<FinanceTransactionEntity>): Boolean {
        return existingTransactions.any { existing ->
            // Skip deleted or reversed
            if (existing.status == TransactionStatus.DELETED.name || existing.status == TransactionStatus.REVERSED.name) {
                return@any false
            }
            
            // 1. Exact Reference ID match
            if (parsed.externalReferenceId != null && parsed.externalReferenceId == existing.externalReferenceId) {
                return@any true
            }
            
            // 2. Fallback heuristic: Same amount, same type, roughly same time (e.g., within 5 minutes)
            val isSameAmount = existing.amountMinorUnits == parsed.amountMinorUnits
            val isSameType = existing.type == parsed.type?.name
            val timeDiffMillis = Math.abs(existing.transactionTimestamp - (parsed.transactionDateMillis ?: 0L))
            
            val isSameTime = timeDiffMillis < 5 * 60 * 1000 // 5 minutes
            
            // Need a bit more than just amount and time to be safe, ideally merchant match or source
            val isSameMerchant = parsed.merchant != null && existing.description.contains(parsed.merchant, ignoreCase = true)
            
            if (isSameAmount && isSameType && isSameTime && isSameMerchant) {
                return@any true
            }
            
            false
        }
    }
}
