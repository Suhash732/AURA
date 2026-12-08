package com.aura.ai.domain.finance

enum class TransactionType {
    INCOME,
    EXPENSE,
    ADJUSTMENT,
    REVERSAL
}

enum class TransactionStatus {
    ACTIVE,
    REVERSED,
    DELETED,
    PENDING
}

enum class FinancePeriodType {
    WEEKLY,
    MONTHLY,
    CUSTOM
}

enum class FinanceCategory {
    FOOD,
    GROCERIES,
    TRANSPORT,
    PETROL,
    ENTERTAINMENT,
    SHOPPING,
    BILLS,
    RENT,
    HEALTH,
    EDUCATION,
    TRAVEL,
    SUBSCRIPTIONS,
    UTILITIES,
    PERSONAL,
    FAMILY,
    OTHER,
    INCOME
}

data class FinancePeriod(
    val type: FinancePeriodType,
    val startTime: Long,
    val endTime: Long
)

data class FinanceIntent(
    val type: TransactionType,
    val amountMinorUnits: Long?,
    val category: FinanceCategory?,
    val description: String?,
    val isBudgetSet: Boolean = false,
    val budgetPeriod: FinancePeriodType? = null
)

