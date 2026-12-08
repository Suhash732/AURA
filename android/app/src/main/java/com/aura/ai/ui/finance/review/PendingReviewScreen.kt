package com.aura.ai.ui.finance.review

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.data.finance.FinanceRepository
import com.aura.ai.data.finance.FinanceTransactionEntity
import com.aura.ai.domain.finance.FinanceCategory
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingReviewScreen(
    repository: FinanceRepository,
    onNavigateBack: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val pendingTransactions by repository.getPendingReviewTransactions().collectAsState(initial = emptyList())

    var transactionToEdit by remember { mutableStateOf<FinanceTransactionEntity?>(null) }
    var editAmount by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf(FinanceCategory.OTHER) }
    var editError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pending Review") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (pendingTransactions.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Text("No pending transactions.")
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(pendingTransactions) { tx ->
                    Card(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Merchant: ${tx.description}", style = MaterialTheme.typography.titleMedium)
                            Text("Amount: ${tx.amountMinorUnits / 100.0} ${tx.type}")
                            Text("Category: ${tx.category}")
                            Text("Confidence: ${tx.detectionConfidence ?: 0f}")
                            
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = {
                                    coroutineScope.launch {
                                        repository.deleteTransaction(tx.id)
                                    }
                                }) {
                                    Text("Ignore")
                                }
                                
                                TextButton(onClick = {
                                    transactionToEdit = tx
                                    editAmount = (tx.amountMinorUnits / 100.0).toString()
                                    editDescription = tx.description
                                    editCategory = try { FinanceCategory.valueOf(tx.category) } catch (e: Exception) { FinanceCategory.OTHER }
                                    editError = null
                                }) {
                                    Text("Edit")
                                }

                                Button(onClick = {
                                    coroutineScope.launch {
                                        repository.updateReviewStatus(tx.id, "CONFIRMED")
                                    }
                                }) {
                                    Text("Confirm")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (transactionToEdit != null) {
        AlertDialog(
            onDismissRequest = { transactionToEdit = null },
            title = { Text("Edit Pending Transaction") },
            text = {
                Column {
                    OutlinedTextField(
                        value = editAmount,
                        onValueChange = { editAmount = it },
                        label = { Text("Amount") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = editDescription,
                        onValueChange = { editDescription = it },
                        label = { Text("Merchant / Description") },
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Category:")
                    // Simplified dropdown alternative using radio buttons or a smaller list 
                    // (for brevity in this code, we just show a few options or use text field. 
                    // Actually, a simple exposed dropdown is best but we can just use a text field or small list).
                    // For simplicity, let's just make it a TextField or a basic list of common categories.
                    // But we have FinanceCategory enum. Let's just use a simple spinner-like UI or keep it simple.
                    // We'll use a LazyRow for quick selection.
                    androidx.compose.foundation.lazy.LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        items(FinanceCategory.values()) { cat ->
                            FilterChip(
                                selected = cat == editCategory,
                                onClick = { editCategory = cat },
                                label = { Text(cat.name) },
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                    if (editError != null) {
                        Text(editError!!, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amountDouble = editAmount.toDoubleOrNull()
                    if (amountDouble == null || amountDouble <= 0) {
                        editError = "Invalid amount"
                        return@Button
                    }
                    val amountMinor = (amountDouble * 100).toLong()
                    if (editDescription.isBlank()) {
                        editError = "Description cannot be empty"
                        return@Button
                    }

                    coroutineScope.launch {
                        val result = repository.updatePendingTransaction(
                            transactionToEdit!!.id,
                            amountMinor,
                            editCategory.name,
                            editDescription
                        )
                        if (result.isSuccess) {
                            transactionToEdit = null
                        } else {
                            editError = result.exceptionOrNull()?.message ?: "Failed to update"
                        }
                    }
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToEdit = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
