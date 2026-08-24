package com.aura.ai.ui.finance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.domain.finance.FinancePeriodType
import com.aura.ai.domain.finance.FinanceSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId

class FinanceViewModel(private val repository: FinanceRepository) : ViewModel() {

    private val _selectedPeriod = MutableStateFlow(FinancePeriodType.WEEKLY)
    val selectedPeriod: StateFlow<FinancePeriodType> = _selectedPeriod.asStateFlow()

    private val _summary = MutableStateFlow<FinanceSummary?>(null)
    val summary: StateFlow<FinanceSummary?> = _summary.asStateFlow()

    private val _recentTransactions = MutableStateFlow<List<com.aura.ai.data.finance.FinanceTransactionEntity>>(emptyList())
    val recentTransactions: StateFlow<List<com.aura.ai.data.finance.FinanceTransactionEntity>> = _recentTransactions.asStateFlow()

    init {
        observeData()
    }

    fun setPeriod(period: FinancePeriodType) {
        _selectedPeriod.value = period
        observeData()
    }

    private fun observeData() {
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        
        viewModelScope.launch {
            repository.getSummaryForPeriod(_selectedPeriod.value, now, zone).collect {
                _summary.value = it
            }
        }
        
        viewModelScope.launch {
            repository.getTransactionsForPeriod(_selectedPeriod.value, now, zone).collect {
                _recentTransactions.value = it.take(10) // Show only recent on dashboard
            }
        }
    }

    fun updateTransaction(id: String, amount: Long, category: String, description: String) {
        viewModelScope.launch {
            repository.updateTransaction(id, amount, category, description, null)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    fun resetPeriod(periodType: FinancePeriodType) {
        viewModelScope.launch {
            repository.resetPeriod(periodType, System.currentTimeMillis(), ZoneId.systemDefault())
        }
    }
}
