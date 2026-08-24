package com.aura.ai.ui.finance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.data.finance.FinanceTransactionEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceHistoryScreen(
    repository: FinanceRepository,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val transactions = remember { mutableStateListOf<FinanceTransactionEntity>() }
    var selectedTransaction by remember { mutableStateOf<FinanceTransactionEntity?>(null) }
    
    fun loadTransactions() {
        scope.launch {
            transactions.clear()
            val all = repository.getTransactionsForPeriod(com.aura.ai.domain.finance.FinancePeriodType.CUSTOM, System.currentTimeMillis(), java.time.ZoneId.systemDefault()).first()
            transactions.addAll(all.sortedByDescending { it.transactionTimestamp })
        }
    }

    LaunchedEffect(Unit) {
        loadTransactions()
    }

    selectedTransaction?.let { t ->
        TransactionDetailDialog(
            transaction = t,
            onDismiss = { selectedTransaction = null },
            onSave = { amt, cat, desc ->
                scope.launch {
                    repository.updateTransaction(t.id, amt, cat, desc, null)
                    selectedTransaction = null
                    loadTransactions()
                }
            },
            onDelete = {
                scope.launch {
                    repository.deleteTransaction(t.id)
                    selectedTransaction = null
                    loadTransactions()
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Transaction History", color = LightText, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = LightText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkNavy)
            )
        },
        containerColor = DarkNavy
    ) { padding ->
        val df = SimpleDateFormat("dd MMM yyyy · h:mm a", Locale.getDefault())
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(transactions) { t ->
                val dateStr = df.format(Date(t.transactionTimestamp))
                val isExpense = t.type == "EXPENSE"
                val prefix = if (isExpense) "-" else "+"
                val amountColor = if (isExpense) NegativeRed else PositiveGreen
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBackground),
                    shape = RoundedCornerShape(12.dp),
                    onClick = { selectedTransaction = t }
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
