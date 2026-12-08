package com.aura.ai.transaction.parser

import com.aura.ai.domain.finance.TransactionType
import java.security.MessageDigest

data class ParserResult(
    val amountMinorUnits: Long?,
    val currency: String = "INR",
    val type: TransactionType?,
    val merchant: String?,
    val paymentMethod: String?,
    val transactionDateMillis: Long?,
    val externalReferenceId: String?,
    val confidence: Float,
    val messageFingerprint: String? = null
)

object TransactionMessageParser {
    // Fixed amount regex: matches Rs, Rs., INR, or ₹, followed by optional space, then number with optional commas and decimals
    private val amountRegex = Regex("""(?:rs\.?|inr|₹)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
    
    // Improved merchant regex to catch PhonePe and Bank formats safely
    private val merchantRegex = Regex("""(?:to|at|from|info:?|vpa:?)\s+([A-Za-z0-9\s@.&]+?)(?:\s+(?:on|ref|via|avl|balance|bal|upi)|[.!?])""", RegexOption.IGNORE_CASE)
    
    // Catch common reference numbers
    private val referenceRegex = Regex("""(?:ref(?:\sno)?\.?|upi ref|txn id|txn)\s*:?\s*([A-Za-z0-9]{8,20})""", RegexOption.IGNORE_CASE)

    fun parse(message: String, timestamp: Long): ParserResult {
        val lowerMsg = message.lowercase()
        
        val amountMatch = amountRegex.find(message)
        val amountMinorUnits = amountMatch?.groupValues?.get(1)?.let { rawAmount ->
            val cleanAmount = rawAmount.replace(",", "")
            try {
                (cleanAmount.toDouble() * 100).toLong()
            } catch (e: Exception) {
                null
            }
        }
        
        val hasDebit = lowerMsg.contains("debited") || lowerMsg.contains("paid") || lowerMsg.contains("sent to") || lowerMsg.contains("spent") || lowerMsg.contains("deducted")
        val hasCredit = lowerMsg.contains("credited") || lowerMsg.contains("received") || lowerMsg.contains("refund") || lowerMsg.contains("added")
        
        val type = when {
            hasDebit && hasCredit -> null // ambiguous
            hasDebit -> TransactionType.EXPENSE
            hasCredit -> TransactionType.INCOME
            else -> null
        }
        
        val merchantMatch = merchantRegex.find(message)
        var merchant = merchantMatch?.groupValues?.get(1)?.trim()
        
        // Basic cleanup for merchant name
        if (merchant != null && merchant.length < 2) {
            merchant = null
        }
        
        val refMatch = referenceRegex.find(message)
        val externalReferenceId = refMatch?.groupValues?.get(1)?.trim()
        
        var confidence = 0.0f
        if (amountMinorUnits != null) confidence += 0.4f
        if (type != null) confidence += 0.3f
        if (merchant != null) confidence += 0.2f
        if (externalReferenceId != null) confidence += 0.1f

        // Generate safe fingerprint for deduplication
        val fingerprintSource = "${amountMinorUnits ?: 0}_${type?.name ?: "UNKNOWN"}_${merchant ?: "UNKNOWN"}_${externalReferenceId ?: "UNKNOWN"}"
        val fingerprint = generateFingerprint(fingerprintSource)
        
        return ParserResult(
            amountMinorUnits = amountMinorUnits,
            type = type,
            merchant = merchant,
            paymentMethod = null,
            transactionDateMillis = timestamp,
            externalReferenceId = externalReferenceId,
            confidence = confidence,
            messageFingerprint = fingerprint
        )
    }

    private fun generateFingerprint(input: String): String {
        return try {
            val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
            bytes.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            input.hashCode().toString()
        }
    }
}
