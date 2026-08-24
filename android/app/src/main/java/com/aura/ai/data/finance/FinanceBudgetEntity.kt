package com.aura.ai.data.finance

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "finance_budgets")
data class FinanceBudgetEntity(
    @PrimaryKey val id: String,
    val periodType: String,         // WEEKLY, MONTHLY, CUSTOM
    val amountMinorUnits: Long,
    val startDate: Long,            // Epoch millis
    val endDate: Long,              // Epoch millis
    val createdAt: Long,
    val updatedAt: Long
)
