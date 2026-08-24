package com.aura.ai.data.finance

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "finance_transactions")
data class FinanceTransactionEntity(
    @PrimaryKey val id: String,
    val type: String,               // INCOME, EXPENSE, ADJUSTMENT, REVERSAL
    val amountMinorUnits: Long,     // e.g. 10050 paise for ₹100.50
    val category: String,           // FOOD, PETROL, etc.
    val description: String,
    val transactionTimestamp: Long, // When the user said they spent it (epoch millis)
    val recordedTimestamp: Long,    // When AURA actually processed the record
    val timezone: String,           // e.g. "Asia/Kolkata"
    val status: String,             // ACTIVE, REVERSED
    val source: String,             // VOICE, MANUAL, RECURRING
    val periodId: String?,          // Optional link to a specific budget period if applicable
    val createdAt: Long,
    val updatedAt: Long
)
