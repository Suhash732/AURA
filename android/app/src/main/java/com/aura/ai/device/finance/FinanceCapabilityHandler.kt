package com.aura.ai.device.finance

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.data.finance.FinanceBudgetEntity
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.ClientActionResult
import com.aura.ai.domain.finance.TransactionType
import com.aura.ai.domain.finance.TransactionStatus
import com.aura.ai.domain.finance.FinancePeriodType
import com.aura.ai.domain.finance.FinanceCategory
import kotlinx.coroutines.flow.firstOrNull
import java.time.ZoneId
import java.util.UUID

class FinanceCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {

    private val db by lazy { AppDatabase.getDatabase(context) }
    private val repository by lazy { FinanceRepository(db.financeDao()) }

    override suspend fun execute(toolCall: ClientToolCall): ClientActionResult {
        return try {
            when (toolCall.name) {
                "ANDROID_FINANCE_ADD_EXPENSE" -> handleAddTransaction(toolCall, TransactionType.EXPENSE)
                "ANDROID_FINANCE_ADD_INCOME" -> handleAddTransaction(toolCall, TransactionType.INCOME)
                "ANDROID_FINANCE_SET_PERIOD_FUNDS" -> handleSetPeriodFunds(toolCall)
                "ANDROID_FINANCE_UNDO" -> handleUndo()
                "ANDROID_FINANCE_DELETE_TRANSACTION" -> handleDeleteTransaction(toolCall)
                "ANDROID_FINANCE_UPDATE_TRANSACTION" -> handleUpdateTransaction(toolCall)
                "ANDROID_FINANCE_RESET_PERIOD" -> handleResetPeriod(toolCall)
                "ANDROID_FINANCE_SET_BUDGET" -> handleSetBudget(toolCall)
                "ANDROID_FINANCE_GET_BALANCE" -> handleGetBalance(toolCall)
                "ANDROID_FINANCE_GET_SPENDING" -> handleGetSpending(toolCall)
                "ANDROID_FINANCE_VALIDATION_ERROR" -> handleValidationError(toolCall)
                else -> ClientActionResult(status = "ERROR", message = "Unknown command")
            }
        } catch (e: Exception) {
            ClientActionResult(status = "ERROR", message = e.message ?: "Unknown error")
        }
    }

    private fun handleValidationError(toolCall: ClientToolCall): ClientActionResult {
        val reason = toolCall.arguments["reason"] as? String
        if (reason == "MISSING_AMOUNT") {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I couldn't identify the amount. Please tell me how much you spent."))
        } else if (reason == "HISTORICAL_DELETE_NOT_SUPPORTED_VIA_VOICE_YET") {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "Please use the Finance Settings in the app to delete historical data safely."))
        }
        return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I couldn't understand that finance command completely."))
    }

    private suspend fun handleResetPeriod(toolCall: ClientToolCall): ClientActionResult {
        val periodStr = toolCall.arguments["periodType"] as? String ?: "WEEKLY"
        val periodType = FinancePeriodType.valueOf(periodStr)
        val now = System.currentTimeMillis()
        val result = repository.resetPeriod(periodType, now, ZoneId.systemDefault())
        if (result.isSuccess) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I've reset your active finance data for this ${periodType.name.lowercase()}."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleDeleteTransaction(toolCall: ClientToolCall): ClientActionResult {
        val targetCategoryStr = toolCall.arguments["targetCategory"] as? String
        val targetAmount = (toolCall.arguments["targetAmountMinorUnits"] as? Number)?.toLong()
        
        val target = repository.findLatestTransaction(
            type = TransactionType.EXPENSE, // Default voice commands mostly target expenses
            category = targetCategoryStr,
            amountMinorUnits = targetAmount
        )

        if (target == null) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I couldn't find a matching transaction to delete."))
        }

        val result = repository.deleteTransaction(target.id)
        if (result.isSuccess) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "Done. I removed your ₹${target.amountMinorUnits / 100} ${target.category.lowercase()} expense."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleUpdateTransaction(toolCall: ClientToolCall): ClientActionResult {
        val targetCategoryStr = toolCall.arguments["targetCategory"] as? String
        val targetAmount = (toolCall.arguments["targetAmountMinorUnits"] as? Number)?.toLong()
        
        val newCategoryStr = toolCall.arguments["newCategory"] as? String
        val newAmount = (toolCall.arguments["newAmountMinorUnits"] as? Number)?.toLong()
        
        val target = repository.findLatestTransaction(
            type = TransactionType.EXPENSE,
            category = targetCategoryStr,
            amountMinorUnits = targetAmount
        )

        if (target == null) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I couldn't find a matching transaction to change."))
        }

        val result = repository.updateTransaction(
            id = target.id,
            amountMinorUnits = newAmount,
            category = newCategoryStr,
            description = null,
            timestamp = null
        )

        if (result.isSuccess) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "Transaction updated successfully."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleSetPeriodFunds(toolCall: ClientToolCall): ClientActionResult {
        val amount = (toolCall.arguments["amountMinorUnits"] as? Number)?.toLong() ?: return ClientActionResult(status = "ERROR", message = "Missing amount")
        val periodStr = toolCall.arguments["periodType"] as? String ?: "WEEKLY"
        val now = System.currentTimeMillis()
        val periodType = FinancePeriodType.valueOf(periodStr)
        
        val result = repository.setPeriodInitialFunds(amount, periodType, now, ZoneId.systemDefault())
        if (result.isSuccess) {
            val currencyStr = "₹${amount / 100}"
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "Your starting funds for this ${periodType.name.lowercase()} are $currencyStr."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleAddTransaction(toolCall: ClientToolCall, type: TransactionType): ClientActionResult {
        val amount = (toolCall.arguments["amountMinorUnits"] as? Number)?.toLong() ?: return ClientActionResult(status = "ERROR", message = "Missing amount")
        val categoryStr = toolCall.arguments["category"] as? String ?: "OTHER"
        val desc = toolCall.arguments["description"] as? String ?: (if (type == TransactionType.EXPENSE) "Expense" else "Income")
        
        val now = System.currentTimeMillis()
        val transaction = FinanceTransactionEntity(
            id = UUID.randomUUID().toString(),
            type = type.name,
            amountMinorUnits = amount,
            category = categoryStr,
            description = desc,
            transactionTimestamp = now,
            recordedTimestamp = now,
            timezone = ZoneId.systemDefault().id,
            status = TransactionStatus.ACTIVE.name,
            source = "VOICE",
            periodId = null,
            createdAt = now,
            updatedAt = now
        )

        val result = repository.addTransaction(transaction)
        if (result.isSuccess) {
            // Get updated balance to inform the user
            val summary = repository.getSummaryForPeriod(FinancePeriodType.WEEKLY, now, ZoneId.systemDefault()).firstOrNull()
            val remaining = summary?.remainingBalance ?: 0L
            val currencyStr = "₹${remaining / 100}"
            
            val ttsMessage = if (type == TransactionType.EXPENSE) {
                "Recorded $desc expense. You have $currencyStr left this week."
            } else {
                "Recorded income. You have $currencyStr available this week."
            }
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to ttsMessage))
        } else {
            return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
        }
    }
    
    private suspend fun handleUndo(): ClientActionResult {
        val result = repository.undoLastTransaction()
        if (result.isSuccess) {
            val t = result.getOrNull()
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "Reversed the last ${t?.type?.lowercase()} transaction."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleSetBudget(toolCall: ClientToolCall): ClientActionResult {
        val amount = (toolCall.arguments["amountMinorUnits"] as? Number)?.toLong() ?: return ClientActionResult(status = "ERROR", message = "Missing amount")
        val periodStr = toolCall.arguments["periodType"] as? String ?: "WEEKLY"
        val now = System.currentTimeMillis()
        
        val period = com.aura.ai.domain.finance.FinanceEngine.getPeriodForType(
            FinancePeriodType.valueOf(periodStr), now, ZoneId.systemDefault()
        )
        
        val budget = FinanceBudgetEntity(
            id = UUID.randomUUID().toString(),
            periodType = period.type.name,
            amountMinorUnits = amount,
            startDate = period.startTime,
            endDate = period.endTime,
            createdAt = now,
            updatedAt = now
        )
        
        val result = repository.setBudget(budget)
        if (result.isSuccess) {
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "I've set your ${periodStr.lowercase()} budget to ₹${amount / 100}."))
        }
        return ClientActionResult(status = "ERROR", message = result.exceptionOrNull()?.message)
    }

    private suspend fun handleGetBalance(toolCall: ClientToolCall): ClientActionResult {
        val periodStr = toolCall.arguments["periodType"] as? String ?: "WEEKLY"
        val periodType = FinancePeriodType.valueOf(periodStr)
        val summary = repository.getSummaryForPeriod(periodType, System.currentTimeMillis(), ZoneId.systemDefault()).firstOrNull()
        
        val remaining = summary?.remainingBalance ?: 0L
        return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "You have ₹${remaining / 100} remaining this ${periodType.name.lowercase()}."))
    }
    
    private suspend fun handleGetSpending(toolCall: ClientToolCall): ClientActionResult {
        val periodStr = toolCall.arguments["periodType"] as? String ?: "WEEKLY"
        val periodType = FinancePeriodType.valueOf(periodStr)
        val categoryStr = toolCall.arguments["category"] as? String
        
        val summary = repository.getSummaryForPeriod(periodType, System.currentTimeMillis(), ZoneId.systemDefault()).firstOrNull()
        
        if (categoryStr != null) {
            val cat = FinanceCategory.valueOf(categoryStr)
            val spent = summary?.categoryTotals?.get(cat) ?: 0L
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "You've spent ₹${spent / 100} on ${cat.name.lowercase()} this ${periodType.name.lowercase()}."))
        } else {
            val spent = summary?.totalExpenses ?: 0L
            return ClientActionResult(status = "SUCCESS", data = mapOf("tts" to "You've spent ₹${spent / 100} in total this ${periodType.name.lowercase()}."))
        }
    }
}
