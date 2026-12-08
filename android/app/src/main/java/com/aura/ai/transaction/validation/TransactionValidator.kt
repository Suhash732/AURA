package com.aura.ai.transaction.validation

import com.aura.ai.domain.finance.TransactionType
import com.aura.ai.transaction.parser.ParserResult

enum class ValidationStatus {
    VALID,
    INVALID_AMOUNT,
    INVALID_TYPE,
    AMBIGUOUS
}

object TransactionValidator {
    fun validate(parserResult: ParserResult): ValidationStatus {
        if (parserResult.amountMinorUnits == null || parserResult.amountMinorUnits <= 0) {
            return ValidationStatus.INVALID_AMOUNT
        }
        
        if (parserResult.type == null) {
            return ValidationStatus.INVALID_TYPE
        }
        
        if (parserResult.confidence < 0.3f) {
            return ValidationStatus.AMBIGUOUS
        }
        
        return ValidationStatus.VALID
    }
}
