package com.aura.ai.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aura.ai.domain.finance.FinancePeriodType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val DarkNavy = Color(0xFF121418)
val CardBackground = Color(0xFF23252C)
val AuraPurple = Color(0xFF8B5CF6)
val AuraPurpleMuted = Color(0xFF5A3E9F)
val PositiveGreen = Color(0xFF10B981)
val NegativeRed = Color(0xFFEF4444)
val LightText = Color(0xFFF8FAFC)
val MutedText = Color(0xFF94A3B8)
val BorderColor = Color(0xFF334155)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel,
    onNavigateToHistory: () -> Unit
) {
    val summary by viewModel.summary.collectAsState()
    val recent by viewModel.recentTransactions.collectAsState()
    val selectedPeriod by viewModel.selectedPeriod.collectAsState()

    var selectedTransaction by remember { mutableStateOf<com.aura.ai.data.finance.FinanceTransactionEntity?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    selectedTransaction?.let { t ->
        TransactionDetailDialog(
            transaction = t,
            onDismiss = { selectedTransaction = null },
            onSave = { amt, cat, desc ->
                viewModel.updateTransaction(t.id, amt, cat, desc)
                selectedTransaction = null
            },
            onDelete = {
                viewModel.deleteTransaction(t.id)
                selectedTransaction = null
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Finance?") },
            text = { Text("This will reset your current finance balance to ₹0. Your budget and current financial state will be reset.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    viewModel.resetPeriod(selectedPeriod)
                }) {
                    Text("Reset", color = NegativeRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel")
                }
            },
            containerColor = CardBackground,
            titleContentColor = LightText,
            textContentColor = MutedText
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkNavy)
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("AURA FINANCE", style = MaterialTheme.typography.headlineMedium, color = LightText, fontWeight = FontWeight.Bold)
            TextButton(onClick = { showResetConfirm = true }) {
                Text("Reset", color = NegativeRed)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Period Selector
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val isWeekly = selectedPeriod == FinancePeriodType.WEEKLY
            FilterChip(
                selected = isWeekly,
                onClick = { viewModel.setPeriod(FinancePeriodType.WEEKLY) },
                label = { Text("WEEKLY", color = if (isWeekly) LightText else MutedText, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = AuraPurple
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isWeekly,
                    borderColor = if (isWeekly) AuraPurple else BorderColor,
                    selectedBorderColor = AuraPurple
                )
            )
            val isMonthly = selectedPeriod == FinancePeriodType.MONTHLY
            FilterChip(
                selected = isMonthly,
                onClick = { viewModel.setPeriod(FinancePeriodType.MONTHLY) },
                label = { Text("MONTHLY", color = if (isMonthly) LightText else MutedText, fontWeight = FontWeight.Bold) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.Transparent,
                    selectedContainerColor = AuraPurple
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isMonthly,
                    borderColor = if (isMonthly) AuraPurple else BorderColor,
                    selectedBorderColor = AuraPurple
                )
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))

        if (summary != null) {
            val remaining = summary!!.remainingBalance / 100
            val spent = summary!!.totalExpenses / 100
            val income = (summary!!.startingBudget + summary!!.totalIncome) / 100

            Card(
                colors = CardDefaults.cardColors(containerColor = CardBackground),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("₹$remaining", style = MaterialTheme.typography.displayMedium, color = LightText, fontWeight = FontWeight.Bold)
                    Text("Remaining this ${selectedPeriod.name.lowercase()}", style = MaterialTheme.typography.bodyLarge, color = MutedText)

                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(color = BorderColor, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Available", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Text("₹$income", style = MaterialTheme.typography.titleMedium, color = PositiveGreen, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Spent", style = MaterialTheme.typography.bodySmall, color = MutedText)
                            Text("₹$spent", style = MaterialTheme.typography.titleMedium, color = NegativeRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            
            Text("Categories", style = MaterialTheme.typography.titleMedium, color = LightText, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            if (summary!!.categoryTotals.isEmpty()) {
                Text("No expenses yet", style = MaterialTheme.typography.bodyMedium, color = MutedText, modifier = Modifier.padding(vertical = 8.dp))
            } else {
                summary!!.categoryTotals.forEach { (cat, amt) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(cat.name, color = LightText)
                        Text("₹${amt / 100}", color = NegativeRed, fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Recent Transactions", style = MaterialTheme.typography.titleMedium, color = LightText, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onNavigateToHistory) {
                Text("See All", color = AuraPurple, fontWeight = FontWeight.Bold)
            }
        }
        
        val df = SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault())
        LazyColumn(
            contentPadding = PaddingValues(bottom = 96.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(recent) { t ->
                val dateStr = df.format(Date(t.transactionTimestamp))
                val isExpense = t.type == "EXPENSE"
                val prefix = if (isExpense) "-" else "+"
                val amountColor = if (isExpense) NegativeRed else PositiveGreen
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.description, style = MaterialTheme.typography.titleMedium, color = LightText)
                            Text("$prefix₹${t.amountMinorUnits / 100}", style = MaterialTheme.typography.titleMedium, color = amountColor, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${t.category} • $dateStr", style = MaterialTheme.typography.bodySmall, color = MutedText)
                    }
                }
            }
        }
    }
}
