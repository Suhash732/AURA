package com.aura.ai.domain.finance

import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.data.finance.FinanceBudgetEntity
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

data class FinanceSummary(
    val startingBudget: Long,
    val totalIncome: Long,
    val totalExpenses: Long,
    val remainingBalance: Long,
    val categoryTotals: Map<FinanceCategory, Long>
)

object FinanceEngine {

    fun calculateSummary(
        transactions: List<FinanceTransactionEntity>,
        budget: FinanceBudgetEntity? = null
    ): FinanceSummary {
        var totalIncome = 0L
        var totalExpenses = 0L
        val categoryTotals = mutableMapOf<FinanceCategory, Long>()

        transactions.forEach { t ->
            if (t.status != TransactionStatus.ACTIVE.name) return@forEach

            val amount = t.amountMinorUnits
            
            when (t.type) {
                TransactionType.INCOME.name -> {
                    totalIncome += amount
                }
                TransactionType.EXPENSE.name -> {
                    totalExpenses += amount
                    val cat = try {
                        FinanceCategory.valueOf(t.category)
                    } catch (e: Exception) {
                        FinanceCategory.OTHER
                    }
                    categoryTotals[cat] = (categoryTotals[cat] ?: 0L) + amount
                }
                TransactionType.REVERSAL.name -> {
                    // Logic depends on how reversals are represented. 
                    // Usually an expense reversal is recorded as INCOME or a REVERSAL type.
                    // Assuming a pure REVERSAL adds back to balance.
                    totalIncome += amount
                }
            }
        }

        val starting = budget?.amountMinorUnits ?: 0L
        val remaining = starting + totalIncome - totalExpenses

        return FinanceSummary(
            startingBudget = starting,
            totalIncome = totalIncome,
            totalExpenses = totalExpenses,
            remainingBalance = remaining,
            categoryTotals = categoryTotals
        )
    }

    fun getPeriodForType(type: FinancePeriodType, nowMillis: Long, zoneId: ZoneId): FinancePeriod {
        val now = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        
        return when (type) {
            FinancePeriodType.WEEKLY -> {
                val start = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                    .truncatedTo(ChronoUnit.DAYS)
                val end = start.plusWeeks(1).minusNanos(1)
                FinancePeriod(type, start.toInstant().toEpochMilli(), end.toInstant().toEpochMilli())
            }
            FinancePeriodType.MONTHLY -> {
                val start = now.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS)
                val end = start.plusMonths(1).minusNanos(1)
                FinancePeriod(type, start.toInstant().toEpochMilli(), end.toInstant().toEpochMilli())
            }
            FinancePeriodType.CUSTOM -> {
                // Default to monthly if custom isn't specified properly
                val start = now.withDayOfMonth(1).truncatedTo(ChronoUnit.DAYS)
                val end = start.plusMonths(1).minusNanos(1)
                FinancePeriod(type, start.toInstant().toEpochMilli(), end.toInstant().toEpochMilli())
            }
        }
    }
}
