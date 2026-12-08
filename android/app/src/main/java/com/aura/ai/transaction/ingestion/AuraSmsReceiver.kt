package com.aura.ai.transaction.ingestion

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.transaction.categorization.ExpenseCategoryClassifier
import com.aura.ai.transaction.filtering.FilterResult
import com.aura.ai.transaction.filtering.TransactionMessageFilter
import com.aura.ai.transaction.parser.TransactionMessageParser
import com.aura.ai.transaction.validation.DuplicateTransactionChecker
import com.aura.ai.transaction.validation.TransactionValidator
import com.aura.ai.transaction.validation.ValidationStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.UUID

class AuraSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val prefs = context.getSharedPreferences("aura_settings", Context.MODE_PRIVATE)
        val isAutoTrackingEnabled = prefs.getBoolean("auto_expense_tracking_enabled", false)
        if (!isAutoTrackingEnabled) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        
        val fullMessage = StringBuilder()
        var sender: String? = null
        val timestamp = messages[0].timestampMillis

        for (msg in messages) {
            fullMessage.append(msg.displayMessageBody)
            if (sender == null) sender = msg.displayOriginatingAddress
        }

        val messageBody = fullMessage.toString()

        val filterResult = TransactionMessageFilter.filter(messageBody, sender)
        if (filterResult != FilterResult.TRANSACTION_CANDIDATE) return

        val parserResult = TransactionMessageParser.parse(messageBody, timestamp)
        val validationResult = TransactionValidator.validate(parserResult)
        
        if (validationResult == ValidationStatus.INVALID_AMOUNT || validationResult == ValidationStatus.INVALID_TYPE) {
            return
        }

        val pendingResult = goAsync()
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getDatabase(context)
                val repository = FinanceRepository(db.financeDao())
                val activeTransactions = repository.getRecentTransactionsForDuplicateCheckSync()

                val isDuplicate = DuplicateTransactionChecker.isDuplicate(parserResult, activeTransactions)
                if (isDuplicate) {
                    return@launch
                }
                
                val category = ExpenseCategoryClassifier.classify(parserResult.merchant, null)
                val isAutoSaveHighConf = prefs.getBoolean("auto_save_high_confidence", false)

                val reviewStatus = if (parserResult.confidence >= 0.9f && isAutoSaveHighConf && validationResult == ValidationStatus.VALID) {
                    "CONFIRMED"
                } else {
                    "PENDING_REVIEW"
                }

                val entity = FinanceTransactionEntity(
                    id = UUID.randomUUID().toString(),
                    type = parserResult.type!!.name,
                    amountMinorUnits = parserResult.amountMinorUnits!!,
                    category = category.name,
                    description = parserResult.merchant ?: "Unknown Merchant",
                    transactionTimestamp = parserResult.transactionDateMillis ?: System.currentTimeMillis(),
                    recordedTimestamp = System.currentTimeMillis(),
                    timezone = java.util.TimeZone.getDefault().id,
                    status = if (reviewStatus == "PENDING_REVIEW") TransactionStatus.PENDING.name else TransactionStatus.ACTIVE.name,
                    source = "AUTOMATIC_SMS",
                    periodId = null,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    externalReferenceId = parserResult.externalReferenceId,
                    detectionConfidence = parserResult.confidence,
                    reviewStatus = reviewStatus
                )

                db.financeDao().insertTransaction(entity)
            } catch (e: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}


