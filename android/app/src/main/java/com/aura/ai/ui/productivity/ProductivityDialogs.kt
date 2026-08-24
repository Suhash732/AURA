package com.aura.ai.ui.productivity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

fun formatAmount(amount: Long, isCurrency: Boolean, unitStr: String): String {
    if (isCurrency) {
        val format = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
        format.maximumFractionDigits = 0
        return format.format(amount / 100.0)
    }
    return "$amount ${unitStr}".trim()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProgressBottomSheet(
    goalWithProgress: GoalWithProgress,
    onDismiss: () -> Unit,
    onSubmit: (Long) -> Unit
) {
    val isCurrency = goalWithProgress.goal.measurementType == "MONEY"
    val unitStr = if (isCurrency) "" else (goalWithProgress.goal.unit ?: "")
    val direction = goalWithProgress.goal.direction.uppercase()
    
    var inputValue by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    
    val parsedInput = inputValue.toDoubleOrNull() ?: 0.0
    val parsedInputMinor = if (isCurrency) (parsedInput * 100).toLong() else parsedInput.toLong()
    
    // For DECREASE goals, progress is subtractive
    val newTotalDelta = goalWithProgress.result.progress + parsedInputMinor
    val targetDelta = abs(goalWithProgress.goal.targetValue - goalWithProgress.goal.startingValue)
    
    val newPercentage = if (targetDelta > 0) ((newTotalDelta.toDouble() / targetDelta.toDouble()) * 100.0).toInt().coerceAtLeast(0) else 100
    val newRemaining = (targetDelta - newTotalDelta).coerceAtLeast(0L)
    
    val isCompleted = newTotalDelta >= targetDelta
    val isOverCompletion = newTotalDelta > targetDelta

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
            Text("Add Progress", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = inputValue,
                onValueChange = { 
                    inputValue = it
                    inputError = null
                },
                label = { Text("Amount ${if (isCurrency) "(₹)" else if (unitStr.isNotBlank()) "($unitStr)" else ""}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                isError = inputError != null,
                supportingText = { if (inputError != null) Text(inputError!!) }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Live Preview Card
            if (inputValue.isNotBlank() && parsedInputMinor > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("After adding ${formatAmount(parsedInputMinor, isCurrency, unitStr)}...", fontWeight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        LinearProgressIndicator(
                            progress = { (newPercentage / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (isCompleted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${formatAmount(newTotalDelta, isCurrency, unitStr)} / ${formatAmount(targetDelta, isCurrency, unitStr)}")
                            Text("$newPercentage%")
                        }
                        
                        if (isCompleted) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("🎯 Goal Target Reached!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            if (isOverCompletion) {
                                Text("${formatAmount(newTotalDelta - targetDelta, isCurrency, unitStr)} above target", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                        } else {
                            Text("${formatAmount(newRemaining, isCurrency, unitStr)} remaining", fontSize = 12.sp, color = Color.Gray)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, enabled = !isSubmitting) { Text("Cancel") }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (parsedInputMinor <= 0) {
                            inputError = "Enter an amount greater than 0."
                            return@Button
                        }
                        isSubmitting = true
                        onSubmit(parsedInputMinor)
                    },
                    enabled = !isSubmitting && parsedInputMinor > 0
                ) {
                    Text(if (isSubmitting) "Adding..." else if (isCompleted) "Complete Goal" else "Add Progress")
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun QuickAddButton(label: String, value: String, onClick: (String) -> Unit) {
    FilledTonalButton(onClick = { onClick(value) }, modifier = Modifier.height(36.dp), contentPadding = PaddingValues(horizontal = 12.dp)) {
        Text(label, fontSize = 13.sp)
    }
}

@Composable
fun EditGoalDialog(
    goalWithProgress: GoalWithProgress,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String?, String, String, String) -> Unit
) {
    val isCurrency = goalWithProgress.goal.measurementType == "MONEY"
    var title by remember { mutableStateOf(goalWithProgress.goal.title) }
    var target by remember { mutableStateOf(if (isCurrency) (goalWithProgress.goal.targetValue / 100).toString() else goalWithProgress.goal.targetValue.toString()) }
    var unit by remember { mutableStateOf(goalWithProgress.goal.unit ?: "") }
    var category by remember { mutableStateOf(goalWithProgress.goal.category) }
    var measurementType by remember { mutableStateOf(goalWithProgress.goal.measurementType) }
    var direction by remember { mutableStateOf(goalWithProgress.goal.direction) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Goal") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("Target Value") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (optional)") }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rawTarget = target.toDoubleOrNull() ?: 0.0
                    val targetMinor = if (isCurrency) (rawTarget * 100).toLong() else rawTarget.toLong()
                    if (title.isNotBlank()) {
                        onConfirm(title, targetMinor, if (unit.isBlank()) null else unit, category, measurementType, direction)
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ConfirmationDialog(
    title: String,
    message: String,
    confirmText: String = "Delete",
    isDestructive: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        icon = { if (isDestructive) Icon(Icons.Filled.Warning, contentDescription = null, tint = Color.Red) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) ButtonDefaults.buttonColors(containerColor = Color.Red) else ButtonDefaults.buttonColors()
            ) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddGoalDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long, String?, String, String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("") }
    var startingValue by remember { mutableStateOf("") }
    var isDecrease by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Goal") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal Title") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = startingValue,
                        onValueChange = { startingValue = it },
                        label = { Text("Starting Value (0)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        label = { Text("Target") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (e.g. kg, books)") }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isDecrease, onCheckedChange = { isDecrease = it })
                    Text("This is a reduction goal (e.g. lose weight)")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rawTarget = target.toDoubleOrNull() ?: 0.0
                    val rawStart = startingValue.toDoubleOrNull() ?: 0.0
                    
                    val isCurrency = title.contains("Save", true) || title.contains("money", true)
                    
                    val targetMinor = if (isCurrency) (rawTarget * 100).toLong() else rawTarget.toLong()
                    val startMinor = if (isCurrency) (rawStart * 100).toLong() else rawStart.toLong()
                    
                    val measurementType = if (isCurrency) "MONEY" else "CUSTOM"
                    val direction = if (isDecrease) "DECREASE" else "INCREASE"
                    val category = if (isCurrency) "FINANCE" else "CUSTOM"
                    
                    if (title.isNotBlank()) {
                        onConfirm(title, targetMinor, if (unit.isBlank()) null else unit, category, measurementType, direction, startMinor)
                    }
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Daily Habit") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Habit Name") }
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onConfirm(name)
                    }
                }
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}