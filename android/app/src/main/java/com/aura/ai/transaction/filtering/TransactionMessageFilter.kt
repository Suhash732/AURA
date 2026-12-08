package com.aura.ai.transaction.filtering

enum class FilterResult {
    TRANSACTION_CANDIDATE,
    NON_TRANSACTION,
    OTP,
    PROMOTIONAL,
    BALANCE_ONLY,
    UNSUPPORTED,
    AMBIGUOUS
}

object TransactionMessageFilter {
    fun filter(messageBody: String, sender: String? = null): FilterResult {
        val lowerBody = messageBody.lowercase()
        
        if (lowerBody.contains("otp") || lowerBody.contains("one time password") ||
            lowerBody.contains("verification code") || lowerBody.contains("login code") ||
            lowerBody.contains("do not share this code")) {
            return FilterResult.OTP
        }

        if (lowerBody.contains("offer") || lowerBody.contains("cashback") || 
            lowerBody.contains("loan") || lowerBody.contains("credit card offer") ||
            lowerBody.contains("discount") || lowerBody.contains("buy 1") || lowerBody.contains("unsubscribe")) {
            return FilterResult.PROMOTIONAL
        }
        
        if ((lowerBody.contains("balance") || lowerBody.contains("available bal")) && 
            !(lowerBody.contains("debited") || lowerBody.contains("paid") || lowerBody.contains("credited") || lowerBody.contains("spent"))) {
            return FilterResult.BALANCE_ONLY
        }
        
        val hasDebit = lowerBody.contains("debited") || lowerBody.contains("paid") || lowerBody.contains("sent to") || lowerBody.contains("spent") || lowerBody.contains("purchase") || lowerBody.contains("deducted")
        val hasCredit = lowerBody.contains("credited") || lowerBody.contains("received") || lowerBody.contains("deposited") || lowerBody.contains("salary") || lowerBody.contains("refund") || lowerBody.contains("added")
        
        // Fix: Use correct Rupee symbol and avoid regex syntax errors
        val hasCurrency = lowerBody.contains("rs") || lowerBody.contains("inr") || lowerBody.contains("₹")
        
        if ((hasDebit || hasCredit) && hasCurrency) {
            return FilterResult.TRANSACTION_CANDIDATE
        }
        
        return FilterResult.NON_TRANSACTION
    }
}
