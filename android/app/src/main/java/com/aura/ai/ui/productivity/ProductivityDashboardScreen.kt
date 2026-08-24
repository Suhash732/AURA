package com.aura.ai.ui.productivity

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductivityDashboardScreen(
    onNavigateBack: () -> Unit,
    viewModel: ProductivityViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var showAddGoalDialog by remember { mutableStateOf(false) }
    var showAddHabitDialog by remember { mutableStateOf(false) }
    var goalToAddProgress by remember { mutableStateOf<GoalWithProgress?>(null) }
    var goalToEdit by remember { mutableStateOf<GoalWithProgress?>(null) }
    var goalToViewHistory by remember { mutableStateOf<GoalWithProgress?>(null) }
    
    // Auto-update references if DB changes
    if (goalToAddProgress != null) {
        val updated = uiState.goals.find { it.goal.id == goalToAddProgress!!.goal.id }
        if (updated != null && updated != goalToAddProgress) goalToAddProgress = updated
    }
    if (goalToViewHistory != null) {
        val updated = uiState.goals.find { it.goal.id == goalToViewHistory!!.goal.id }
        if (updated != null && updated != goalToViewHistory) goalToViewHistory = updated
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (goalToViewHistory != null) "Goal History" else "Productivity") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (goalToViewHistory != null) {
                            goalToViewHistory = null
                        } else {
                            onNavigateBack()
                        }
                    }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (goalToViewHistory == null) {
                var expanded by remember { mutableStateOf(false) }
                Column(horizontalAlignment = Alignment.End) {
                    if (expanded) {
                        ExtendedFloatingActionButton(
                            onClick = { showAddHabitDialog = true; expanded = false },
                            modifier = Modifier.padding(bottom = 8.dp),
                            icon = { Icon(Icons.Filled.Add, "Create Habit") },
                            text = { Text("Create Habit") }
                        )
                        ExtendedFloatingActionButton(
                            onClick = { showAddGoalDialog = true; expanded = false },
                            modifier = Modifier.padding(bottom = 16.dp),
                            icon = { Icon(Icons.Filled.Add, "Create Goal") },
                            text = { Text("Create Goal") }
                        )
                    }
                    FloatingActionButton(
                        onClick = { expanded = !expanded }
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add")
                    }
                }
            }
        },
        // Ensure FAB does not overlap bottom navigation
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Bottom)
    ) { padding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (goalToViewHistory != null) {
            GoalHistoryScreen(
                goalWithProgress = goalToViewHistory!!,
                onDeleteContribution = { contributionId -> 
                    viewModel.deleteGoalContribution(goalToViewHistory!!.goal.id, contributionId)
                },
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 80.dp) // extra padding for FAB
            ) {
                if (uiState.goals.isEmpty() && uiState.habits.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Your Productivity",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Text(
                                text = "Build your goals and habits.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 24.dp)
                            )
                            Button(
                                onClick = { showAddGoalDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Text("+ Create Goal")
                            }
                            Button(
                                onClick = { showAddHabitDialog = true },
                                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Text("+ Create Habit")
                            }
                            
                            Spacer(modifier = Modifier.height(32.dp))
                            
                            Text("Suggestions:", fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("🎯 Save ₹50,000", modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("📚 Read every day", modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text("🏃 Exercise 3x per week", modifier = Modifier.padding(16.dp), fontWeight = FontWeight.Medium)
                            }
                            
                            Text("Try saying:", color = Color.Gray, fontSize = 12.sp)
                            Text("\"Hey AURA, create a goal to save ₹50,000\"", fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
                        }
                    }
                }

                if (uiState.habits.isNotEmpty()) {
                    item {
                        Text("Active Habits", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(vertical = 8.dp))
                    }
                    items(uiState.habits) { habitProgress ->
                        HabitCard(
                            habitWithProgress = habitProgress,
                            onComplete = { viewModel.completeHabit(habitProgress.habit.id) },
                            onEdit = { /* To be implemented */ },
                            onHistory = { /* To be implemented */ },
                            onPause = { viewModel.pauseHabit(habitProgress.habit.id) },
                            onResume = { viewModel.resumeHabit(habitProgress.habit.id) },
                            onDelete = { viewModel.deleteHabit(habitProgress.habit.id) }
                        )
                    }
                }

                if (uiState.goals.isNotEmpty()) {
                    item {
                        Text("Active Goals", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                    }
                    items(uiState.goals) { goalProgress ->
                        GoalCard(
                            goalWithProgress = goalProgress,
                            onAddProgress = { goalToAddProgress = goalProgress },
                            onEdit = { goalToEdit = goalProgress },
                            onHistory = { goalToViewHistory = goalProgress },
                            onPause = { viewModel.pauseGoal(goalProgress.goal.id) },
                            onResume = { viewModel.resumeGoal(goalProgress.goal.id) },
                            onDelete = { viewModel.deleteGoal(goalProgress.goal.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddGoalDialog) {
        AddGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onConfirm = { title, target, unit, category, measurementType, direction, startingValue ->
                viewModel.createGoal(title, target, unit, category, measurementType, direction, startingValue)
                showAddGoalDialog = false
            }
        )
    }

    if (showAddHabitDialog) {
        AddHabitDialog(
            onDismiss = { showAddHabitDialog = false },
            onConfirm = { name ->
                viewModel.createHabit(name, "DAILY")
                showAddHabitDialog = false
            }
        )
    }
    
    if (goalToAddProgress != null) {
        AddProgressBottomSheet(
            goalWithProgress = goalToAddProgress!!,
            onDismiss = { goalToAddProgress = null },
            onSubmit = { amount -> 
                viewModel.addGoalProgress(goalToAddProgress!!.goal.id, amount)
                goalToAddProgress = null
            }
        )
    }
    
    if (goalToEdit != null) {
        EditGoalDialog(
            goalWithProgress = goalToEdit!!,
            onDismiss = { goalToEdit = null },
            onConfirm = { title, target, unit, category, measurementType, direction ->
                viewModel.editGoal(goalToEdit!!.goal.id, title, target, unit, category, measurementType, direction)
                goalToEdit = null
            }
        )
    }
}
