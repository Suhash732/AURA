package com.aura.ai.ui.productivity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

@Composable
fun GoalCard(
    goalWithProgress: GoalWithProgress,
    onAddProgress: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val isCurrency = goalWithProgress.goal.measurementType == "MONEY"
    val unitStr = if (isCurrency) "" else (goalWithProgress.goal.unit ?: "")
    val direction = goalWithProgress.goal.direction.uppercase()
    val isCompleted = goalWithProgress.result.percentage >= 100
    val isPaused = goalWithProgress.goal.status == "PAUSED"
    
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    
    val currentAmount = if (direction == "DECREASE") {
        goalWithProgress.goal.startingValue - goalWithProgress.result.progress
    } else {
        goalWithProgress.goal.startingValue + goalWithProgress.result.progress
    }
    
    val targetDelta = abs(goalWithProgress.goal.targetValue - goalWithProgress.goal.startingValue)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompleted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = goalWithProgress.goal.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (isPaused) {
                        Text("PAUSED", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        if (!isCompleted && !isPaused) {
                            DropdownMenuItem(text = { Text("Add Progress") }, onClick = { showMenu = false; onAddProgress() })
                        }
                        DropdownMenuItem(text = { Text("Edit Goal") }, onClick = { showMenu = false; onEdit() })
                        DropdownMenuItem(text = { Text("View History") }, onClick = { showMenu = false; onHistory() })
                        if (isPaused) {
                            DropdownMenuItem(text = { Text("Resume Goal") }, onClick = { showMenu = false; onResume() })
                        } else {
                            DropdownMenuItem(text = { Text("Pause Goal") }, onClick = { showMenu = false; onPause() })
                        }
                        DropdownMenuItem(text = { Text("Delete Goal", color = Color.Red) }, onClick = { showMenu = false; showDeleteConfirm = true })
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val currentAmountStr = formatAmount(currentAmount, isCurrency, unitStr)
            val targetAmountStr = formatAmount(goalWithProgress.goal.targetValue, isCurrency, unitStr)
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column {
                    Text(text = currentAmountStr, fontSize = 20.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.primary)
                    Text(text = "of $targetAmountStr", fontSize = 14.sp, color = Color.Gray)
                }
                Text(text = "${goalWithProgress.result.percentage}%", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            LinearProgressIndicator(
                progress = { (goalWithProgress.result.percentage / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                color = if (isCompleted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.primary
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            if (isCompleted) {
                Text(text = "🎯 Goal Completed!", fontSize = 14.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Medium)
            } else {
                Text(text = "${formatAmount(goalWithProgress.result.remaining, isCurrency, unitStr)} remaining", fontSize = 14.sp, color = Color.Gray)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onAddProgress,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isCompleted && !isPaused
            ) {
                Text(if (isCompleted) "Completed" else "+ Add Progress")
            }
        }
    }
    
    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete Goal?",
            message = "All contribution history associated with this goal will be removed from active productivity views.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = { showDeleteConfirm = false; onDelete() }
        )
    }
}

@Composable
fun HabitCard(
    habitWithProgress: HabitWithProgress,
    onComplete: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val isCompletedToday = habitWithProgress.result.isCompletedToday
    val isPaused = habitWithProgress.habit.status == "PAUSED"
    
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCompletedToday) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = habitWithProgress.habit.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (isPaused) {
                        Text("PAUSED", fontSize = 12.sp, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
                
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(text = { Text("Edit Habit") }, onClick = { showMenu = false; onEdit() })
                        if (isPaused) {
                            DropdownMenuItem(text = { Text("Resume Habit") }, onClick = { showMenu = false; onResume() })
                        } else {
                            DropdownMenuItem(text = { Text("Pause Habit") }, onClick = { showMenu = false; onPause() })
                        }
                        DropdownMenuItem(text = { Text("Delete Habit", color = Color.Red) }, onClick = { showMenu = false; showDeleteConfirm = true })
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(text = "🔥 ${habitWithProgress.result.currentStreak} day streak", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                    Text(text = "Schedule: ${habitWithProgress.habit.frequencyType}", fontSize = 12.sp, color = Color.Gray)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "🏆 ${habitWithProgress.result.longestStreak} best", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                    Text(text = "${habitWithProgress.result.completionRate}% completion", fontSize = 12.sp, color = Color.Gray)
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = onComplete,
                modifier = Modifier.fillMaxWidth(),
                colors = if (isCompletedToday) ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)) else ButtonDefaults.buttonColors(),
                enabled = !isCompletedToday && !isPaused
            ) {
                Text(if (isCompletedToday) "✓ Completed Today" else "Complete Today")
            }
        }
    }
    
    if (showDeleteConfirm) {
        ConfirmationDialog(
            title = "Delete Habit?",
            message = "All completion history associated with this habit will be removed.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = { showDeleteConfirm = false; onDelete() }
        )
    }
}