package com.aura.ai.ui.productivity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun GoalHistoryScreen(
    goalWithProgress: GoalWithProgress,
    onDeleteContribution: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCurrency = goalWithProgress.goal.title.contains("Save", ignoreCase = true) || goalWithProgress.goal.title.contains("money", ignoreCase = true) || goalWithProgress.goal.unit == "INR"
    val unitStr = if (isCurrency) "₹" else goalWithProgress.goal.unit ?: ""
    
    var contributionToDelete by remember { mutableStateOf<String?>(null) }
    
    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Text(goalWithProgress.goal.title, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
        
        Text("Progress", color = Color.Gray, fontSize = 14.sp)
        Text("${formatAmount(goalWithProgress.result.progress, isCurrency, unitStr)} / ${formatAmount(goalWithProgress.goal.targetValue, isCurrency, unitStr)}", fontSize = 16.sp, fontWeight = FontWeight.Medium)
        
        Spacer(modifier = Modifier.height(24.dp))
        Text("Contribution History", fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
        
        val activeContributions = goalWithProgress.contributions.filter { it.status == "ACTIVE" }.sortedByDescending { it.timestamp }
        
        if (activeContributions.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No contributions yet.", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeContributions) { contribution ->
                    val date = Instant.ofEpochMilli(contribution.timestamp).atZone(ZoneId.systemDefault())
                    val formattedDate = date.format(DateTimeFormatter.ofPattern("dd MMM yyyy · h:mm a"))
                    
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("+${formatAmount(contribution.amount, isCurrency, unitStr)}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(formattedDate, fontSize = 12.sp, color = Color.Gray)
                                Text(contribution.source, fontSize = 10.sp, color = Color.Gray)
                            }
                            IconButton(onClick = { contributionToDelete = contribution.id }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }
    
    if (contributionToDelete != null) {
        ConfirmationDialog(
            title = "Delete Contribution?",
            message = "This will reduce your recorded goal progress. Are you sure?",
            onDismiss = { contributionToDelete = null },
            onConfirm = {
                onDeleteContribution(contributionToDelete!!)
                contributionToDelete = null
            }
        )
    }
}
