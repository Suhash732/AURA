
package com.aura.ai.ui.tasks

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aura.ai.data.ReminderEntity
import com.aura.ai.ui.components.AuraEmptyState
import com.aura.ai.ui.components.AuraListRow
import com.aura.ai.ui.components.AuraSectionHeader
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun TaskScreen(viewModel: TaskViewModel) {
    val reminders by viewModel.reminders.collectAsState()
    val deleteState by viewModel.deleteState.collectAsState()
    var reminderToDelete by remember { mutableStateOf<ReminderEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(deleteState) {
        when (deleteState) {
            is TaskViewModel.DeleteState.Success -> {
                showDeleteDialog = false
                reminderToDelete = null
                viewModel.resetDeleteState()
            }
            is TaskViewModel.DeleteState.Error -> {
                snackbarHostState.showSnackbar((deleteState as TaskViewModel.DeleteState.Error).message)
                viewModel.resetDeleteState()
            }
            else -> {}
        }
    }

    if (showDeleteDialog && reminderToDelete != null) {
        AlertDialog(
            onDismissRequest = { 
                if (deleteState !is TaskViewModel.DeleteState.Deleting) {
                    showDeleteDialog = false 
                    reminderToDelete = null
                }
            },
            title = { Text("Delete reminder?") },
            text = { Text("Are you sure you want to delete \"${reminderToDelete?.title}\"?") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteReminder(reminderToDelete!!) },
                    enabled = deleteState !is TaskViewModel.DeleteState.Deleting,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    if (deleteState is TaskViewModel.DeleteState.Deleting) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Delete")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteDialog = false
                        reminderToDelete = null
                    },
                    enabled = deleteState !is TaskViewModel.DeleteState.Deleting
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues).padding(top = AuraSpacing.xxl)) {
            AuraTopBar(
                title = "Reminders",
                actionIcon = Icons.Default.Add,
                onActionClick = { /* New reminder stub */ }
            )
            
            if (reminders.isEmpty()) {
                AuraEmptyState(
                    title = "No reminders yet",
                    message = "Create a reminder and AURA will notify you at the right time.",
                    icon = Icons.Default.NotificationsActive,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    val calendar = Calendar.getInstance()
                    val todayYear = calendar.get(Calendar.YEAR)
                    val todayDay = calendar.get(Calendar.DAY_OF_YEAR)
                    
                    val todayReminders = reminders.filter {
                        calendar.timeInMillis = it.triggerAtEpochMillis
                        calendar.get(Calendar.YEAR) == todayYear && calendar.get(Calendar.DAY_OF_YEAR) == todayDay
                    }.sortedBy { it.triggerAtEpochMillis }
                    
                    val upcomingReminders = reminders.filter {
                        calendar.timeInMillis = it.triggerAtEpochMillis
                        calendar.get(Calendar.YEAR) > todayYear || (calendar.get(Calendar.YEAR) == todayYear && calendar.get(Calendar.DAY_OF_YEAR) > todayDay)
                    }.sortedBy { it.triggerAtEpochMillis }
                    
                    if (todayReminders.isNotEmpty()) {
                        item { AuraSectionHeader("TODAY") }
                        items(todayReminders, key = { it.id }) { reminder ->
                            calendar.timeInMillis = reminder.triggerAtEpochMillis
                            val displayHour = if (calendar.get(Calendar.HOUR) == 0) 12 else calendar.get(Calendar.HOUR)
                            val timeStr = String.format("%02d:%02d %s", displayHour, calendar.get(Calendar.MINUTE), if (calendar.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM")
                            val dateStr = String.format("%tB %td, %tY", calendar, calendar, calendar)
                            
                            var expanded by remember { mutableStateOf(false) }
                            
                            AuraListRow(
                                title = reminder.title,
                                subtitle = dateStr,
                                metadata = timeStr,
                                trailingContent = {
                                    Box {
                                        IconButton(onClick = { expanded = true }) {
                                            Icon(Icons.Default.MoreVert, contentDescription = "Reminder options")
                                        }
                                        DropdownMenu(
                                            expanded = expanded,
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Delete reminder", color = MaterialTheme.colorScheme.error) },
                                                onClick = {
                                                    expanded = false
                                                    reminderToDelete = reminder
                                                    showDeleteDialog = true
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    
                    if (upcomingReminders.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(AuraSpacing.md))
                            AuraSectionHeader(title = "Upcoming")
                        }
                        items(upcomingReminders.sortedBy { it.triggerAtEpochMillis }, key = { it.id }) { reminder ->
                            ReminderRow(
                                reminder = reminder, 
                                onDeleteClick = { 
                                    reminderToDelete = reminder
                                    showDeleteDialog = true 
                                }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReminderRow(reminder: ReminderEntity, onDeleteClick: () -> Unit) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
    val dateObj = Date(reminder.triggerAtEpochMillis)
    
    val recurrenceText = if (reminder.repeatType != "NONE") "   ${reminder.repeatType}" else ""
    var expanded by remember { mutableStateOf(false) }

    AuraListRow(
        title = reminder.title,
        subtitle = "${dateFormat.format(dateObj)}$recurrenceText",
        metadata = timeFormat.format(dateObj),
        trailingContent = {
            Box {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Reminder options")
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Delete reminder", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            expanded = false
                            onDeleteClick()
                        }
                    )
                }
            }
        }
    )
}
