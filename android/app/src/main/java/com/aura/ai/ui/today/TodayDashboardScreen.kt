
package com.aura.ai.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aura.ai.domain.today.*
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.ui.components.AuraQuickAction

@Composable
fun TodayDashboardScreen(
    voiceViewModel: com.aura.ai.ui.voice.VoiceViewModel? = null,
    viewModel: TodayDashboardViewModel = viewModel(),
    onNavigateToTasks: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToHabits: () -> Unit,
    onNavigateToGoals: () -> Unit,
    onNavigateToFinance: () -> Unit,
    onNavigateToEmotional: () -> Unit,
    onNavigateToTaskDetail: (String) -> Unit = {},
    onNavigateToHabitDetail: (String) -> Unit = {},
    onNavigateToGoalDetail: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.error != null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = "Error: ${state.error}", color = MaterialTheme.colorScheme.error)
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = AuraSpacing.md),
            verticalArrangement = Arrangement.spacedBy(AuraSpacing.lg),
            contentPadding = PaddingValues(top = AuraSpacing.lg, bottom = AuraSpacing.lg)
        ) {
            item {
                HeaderSection(state.greeting, state.dateString)
            }


        
        item {
            DailySummarySection(
                taskCount = state.tasks.size,
                habitCount = state.habits.size,
                goalCount = state.goals.size,
                finance = state.financeSummary
            )
        }

        item {
            CompanionCard(onClick = onNavigateToEmotional)
        }

        if (state.tasks.isEmpty() && state.habits.isEmpty() && state.goals.isEmpty() && state.reminders.isEmpty()) {
            item {
                EmptyStateSection(
                    onAddTask = onNavigateToTasks,
                    onAddHabit = onNavigateToHabits,
                    onAddGoal = onNavigateToGoals
                )
            }
        } else {
            if (state.tasks.isNotEmpty()) {
                item {
                    SectionHeader(title = "TODAY'S TASKS", subtitle = "${state.tasks.size} tasks", onViewAll = onNavigateToTasks)
                }
                items(state.tasks) { task ->
                    TaskCard(task, onComplete = { viewModel.completeTask(task.id) }, onClick = { onNavigateToTaskDetail(task.id) })
                }
            }
            
            if (state.reminders.isNotEmpty()) {
                item {
                    SectionHeader(title = "UPCOMING", onViewAll = onNavigateToReminders)
                }
                items(state.reminders) { rem ->
                    ReminderCard(rem)
                }
            }

            if (state.habits.isNotEmpty()) {
                item {
                    SectionHeader(title = "TODAY'S HABITS", onViewAll = onNavigateToHabits)
                }
                items(state.habits) { habit ->
                    HabitCard(habit, onComplete = { viewModel.completeHabit(habit.id) }, onClick = { onNavigateToHabitDetail(habit.id) })
                }
            }

            if (state.goals.isNotEmpty()) {
                item {
                    SectionHeader(title = "GOALS", onViewAll = onNavigateToGoals)
                }
                items(state.goals) { goal ->
                    GoalCard(goal, onClick = { onNavigateToGoalDetail(goal.id) })
                }
            }

            if (state.financeSummary != null) {
                item {
                    SectionHeader(title = "MONEY TODAY", onViewAll = onNavigateToFinance)
                    FinanceCard(state.financeSummary!!)
                }
            }
        }

        item {
            Text(
                text = "QUICK ACTIONS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = AuraSpacing.md, bottom = AuraSpacing.sm)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)
            ) {
                item { QuickActionCard(icon = Icons.Default.Flag, text = "Goal", onClick = onNavigateToGoals) }
                item { QuickActionCard(icon = Icons.Default.Refresh, text = "Habit", onClick = onNavigateToHabits) }
                item { QuickActionCard(icon = Icons.Default.AttachMoney, text = "Expense", onClick = onNavigateToFinance) }
            }
            }
        }

        if (voiceViewModel != null) {
            TodayVoiceControlSection(voiceViewModel)
        }
    }
}

@Composable
fun HeaderSection(greeting: String, dateString: String) {
    Column {
        Text(text = "AURA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = greeting, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = dateString, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun DailySummarySection(taskCount: Int, habitCount: Int, goalCount: Int, finance: TodayFinanceUiModel?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(AuraSpacing.md)) {
            Text(text = "TODAY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(AuraSpacing.sm))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (taskCount > 0) Text(text = "$taskCount Tasks", style = MaterialTheme.typography.bodyMedium)
                if (habitCount > 0) Text(text = "$habitCount Habits", style = MaterialTheme.typography.bodyMedium)
                if (goalCount > 0) Text(text = "$goalCount Goals", style = MaterialTheme.typography.bodyMedium)
                if (finance != null) Text(text = "₹${finance.spentToday / 100} spent", style = MaterialTheme.typography.bodyMedium)
                
                if (taskCount == 0 && habitCount == 0 && goalCount == 0 && finance == null) {
                    Text(text = "Nothing scheduled yet", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, onViewAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = AuraSpacing.xs),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = "View all →",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { onViewAll() }.padding(4.dp)
        )
    }
}

@Composable
fun TaskCard(task: TodayTaskUiModel, onComplete: () -> Unit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onComplete) {
                Icon(
                    imageVector = if (task.isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Complete task",
                    tint = if (task.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(text = task.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (task.dueAtText != null) {
                    Text(
                        text = task.dueAtText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (task.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun HabitCard(habit: TodayHabitUiModel, onComplete: () -> Unit, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = habit.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = "Streak", tint = Color(0xFFFFA000), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "${habit.currentStreak} day streak", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (habit.isCompletedToday) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Completed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            } else {
                OutlinedButton(onClick = onComplete) {
                    Text("Complete Today")
                }
            }
        }
    }
}

@Composable
fun ReminderCard(reminder: TodayReminderUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = reminder.timeText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = reminder.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun GoalCard(goal: TodayGoalUiModel, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth()) {
            Text(text = goal.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(AuraSpacing.xs))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = goal.progressText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "${goal.percentage}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(AuraSpacing.xs))
            LinearProgressIndicator(
                progress = { goal.percentage / 100f },
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }
    }
}

@Composable
fun FinanceCard(finance: TodayFinanceUiModel) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "₹${finance.spentToday / 100}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = "Budget remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = "₹${finance.periodRemaining / 100}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EmptyStateSection(onAddTask: () -> Unit, onAddHabit: () -> Unit, onAddGoal: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AuraSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.WbSunny, contentDescription = null, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(AuraSpacing.md))
            Text("Your Day Starts Here", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Tell AURA what you want to accomplish.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(modifier = Modifier.height(AuraSpacing.lg))
            
            Row(horizontalArrangement = Arrangement.spacedBy(AuraSpacing.sm)) {
                OutlinedButton(onClick = onAddTask, modifier = Modifier.weight(1f)) {
                    Text("Task", maxLines = 1)
                }
                OutlinedButton(onClick = onAddHabit, modifier = Modifier.weight(1f)) {
                    Text("Habit", maxLines = 1)
                }
                OutlinedButton(onClick = onAddGoal, modifier = Modifier.weight(1f)) {
                    Text("Goal", maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun QuickActionCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable { onClick() }.height(80.dp).width(100.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = text, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = text, style = MaterialTheme.typography.labelMedium)
        }
    }
}



@Composable
fun CompanionCard(onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(AuraSpacing.md).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Favorite,
                contentDescription = "Emotional Companion",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(AuraSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Emotional Companion", 
                    style = MaterialTheme.typography.labelSmall, 
                    color = MaterialTheme.colorScheme.primary, 
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "How are you feeling today?", 
                    style = MaterialTheme.typography.titleMedium, 
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Talk >",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

