package com.aura.ai.ui.todo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.aura.ai.data.todo.TodoItemEntity
import com.aura.ai.ui.theme.AuraSpacing
import com.aura.ai.ui.voice.VoiceViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    voiceViewModel: VoiceViewModel
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val todos by viewModel.todos.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var itemToEdit by remember { mutableStateOf<TodoItemEntity?>(null) }
    var itemToDelete by remember { mutableStateOf<TodoItemEntity?>(null) }
    var showClearCompleted by remember { mutableStateOf(false) }

    val voiceState by voiceViewModel.voiceState.collectAsState()
    var activeVoiceScreen by remember { mutableStateOf(false) }
    var voiceConfirmationText by remember { mutableStateOf<String?>(null) }
    var voiceDestructiveAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(voiceState) {
        if (activeVoiceScreen && (voiceState == com.aura.ai.domain.voice.VoiceState.IDLE || voiceState == com.aura.ai.domain.voice.VoiceState.STOPPED || voiceState == com.aura.ai.domain.voice.VoiceState.TIMEOUT || voiceState == com.aura.ai.domain.voice.VoiceState.ERROR)) {
            kotlinx.coroutines.delay(1500)
            if (voiceState == com.aura.ai.domain.voice.VoiceState.IDLE || voiceState == com.aura.ai.domain.voice.VoiceState.STOPPED || voiceState == com.aura.ai.domain.voice.VoiceState.TIMEOUT || voiceState == com.aura.ai.domain.voice.VoiceState.ERROR) {
                activeVoiceScreen = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("To-Do", style = MaterialTheme.typography.headlineMedium) },
                actions = {
                    IconButton(onClick = { showClearCompleted = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Clear completed tasks")
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .imePadding()
            ) {
                SmallFloatingActionButton(
                    onClick = {
                        voiceViewModel.setTranscriptionInterceptor { text ->
                            val txt = text.trim().lowercase()
                            if (txt == "delete my tasks" || txt == "clear my tasks" || txt == "delete all tasks" || txt == "delete all my tasks" || txt == "clear all tasks") {
                                voiceConfirmationText = text
                                voiceDestructiveAction = { viewModel.clearCompleted() }
                            } else {
                                viewModel.processVoiceResult(text)
                            }
                        }
                        activeVoiceScreen = true
                        voiceViewModel.onMicrophoneTap()
                    },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "Add task by voice")
                }
                
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add task") },
                    text = { Text("Add Task") },
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))
            DateNavigationHeader(
                selectedDate = selectedDate,
                onPrev = { viewModel.previousDay() },
                onNext = { viewModel.nextDay() },
                onToday = { viewModel.goToToday() }
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            TodoProgressSection(todos)

            Spacer(modifier = Modifier.height(24.dp))

            val activeTodos = todos.filter { !it.isCompleted }
            val completedTodos = todos.filter { it.isCompleted }

            if (todos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircleOutline, 
                            contentDescription = null, 
                            modifier = Modifier.size(64.dp), 
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No tasks planned yet", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Add something you'd like to accomplish today.", 
                            style = MaterialTheme.typography.bodyMedium, 
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 120.dp) // space for FABs
                ) {
                    if (activeTodos.isNotEmpty()) {
                        item {
                            Text("ACTIVE TASKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp))
                        }
                        items(items = activeTodos, key = { it.id }) { todo ->
                            TodoItemRow(
                                todo = todo,
                                onCheckedChange = { isChecked -> viewModel.toggleCompletion(todo.id, isChecked) },
                                onEdit = { itemToEdit = todo },
                                onDelete = { itemToDelete = todo }
                            )
                        }
                    }

                    if (completedTodos.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("COMPLETED", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp))
                        }
                        items(items = completedTodos, key = { it.id }) { todo ->
                            TodoItemRow(
                                todo = todo,
                                onCheckedChange = { isChecked -> viewModel.toggleCompletion(todo.id, isChecked) },
                                onEdit = { itemToEdit = todo },
                                onDelete = { itemToDelete = todo }
                            )
                        }
                    }
                }
            }
        }
        
        if (activeVoiceScreen) {
            com.aura.ai.ui.voice.VoiceInteractionOverlay(
                voiceViewModel = voiceViewModel,
                onClose = { 
                    activeVoiceScreen = false
                    voiceViewModel.onStopTap()
                }
            )
        }
    }

    if (voiceConfirmationText != null) {
        AlertDialog(
            onDismissRequest = { voiceConfirmationText = null; voiceDestructiveAction = null },
            title = { Text("Delete all To-Do items?") },
            text = { Text("This cannot be undone.\n\nCommand: \"${voiceConfirmationText}\"") },
            confirmButton = {
                TextButton(onClick = {
                    voiceDestructiveAction?.invoke()
                    voiceConfirmationText = null
                    voiceDestructiveAction = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { voiceConfirmationText = null; voiceDestructiveAction = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddDialog) {
        TodoEditDialog(
            initialTodo = null,
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, time, prio ->
                viewModel.addTodo(title, desc, time, prio)
                showAddDialog = false
            }
        )
    }

    if (itemToEdit != null) {
        TodoEditDialog(
            initialTodo = itemToEdit,
            onDismiss = { itemToEdit = null },
            onSave = { title, desc, time, prio ->
                viewModel.updateTodo(itemToEdit!!.id, title, desc, time, prio)
                itemToEdit = null
            }
        )
    }

    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Delete this task?") },
            text = { Text("\"${itemToDelete?.title}\"") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTodo(itemToDelete!!.id)
                    itemToDelete = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showClearCompleted) {
        AlertDialog(
            onDismissRequest = { showClearCompleted = false },
            title = { Text("Clear completed tasks?") },
            text = { Text("This will permanently delete completed To-Do items. Active tasks will remain.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearCompleted()
                    showClearCompleted = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompleted = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun DateNavigationHeader(selectedDate: LocalDate, onPrev: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    val formatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")
    val today = LocalDate.now()
    
    Row(
        verticalAlignment = Alignment.CenterVertically, 
        horizontalArrangement = Arrangement.SpaceBetween, 
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Day") }
            Text(
                text = selectedDate.format(formatter),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onNext) { Icon(Icons.Default.ChevronRight, contentDescription = "Next Day") }
        }
        
    }
}

@Composable
fun TodoProgressSection(todos: List<TodoItemEntity>) {
    val total = todos.size
    val completed = todos.count { it.isCompleted }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Progress", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$completed of $total", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { if (total > 0) completed.toFloat() / total.toFloat() else 0f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                color = MaterialTheme.colorScheme.primary,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun TodoItemRow(
    todo: TodoItemEntity,
    onCheckedChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    
    val containerColor = if (todo.isCompleted) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (todo.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onEdit() },
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (todo.isCompleted) 0.dp else 1.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Checkbox(
                checked = todo.isCompleted,
                onCheckedChange = onCheckedChange,
                modifier = Modifier.size(48.dp) // Accessible touch target
            )
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (todo.isCompleted) TextDecoration.LineThrough else null,
                    color = textColor
                )
                if (!todo.isCompleted) {
                    val meta = mutableListOf<String>()
                    if (todo.priority != "MEDIUM") meta.add("${todo.priority} priority")
                    if (todo.dueTime != null) meta.add(todo.dueTime)
                    if (meta.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = meta.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { expanded = true }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More options for task", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("Edit") }, onClick = { expanded = false; onEdit() })
                    DropdownMenuItem(text = { Text("Delete") }, onClick = { expanded = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun TodoEditDialog(
    initialTodo: TodoItemEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?, String) -> Unit
) {
    var title by remember { mutableStateOf(initialTodo?.title ?: "") }
    var description by remember { mutableStateOf(initialTodo?.description ?: "") }
    var priority by remember { mutableStateOf(initialTodo?.priority ?: "MEDIUM") }
    var dueTime by remember { mutableStateOf(initialTodo?.dueTime ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialTodo == null) "Add To-Do" else "Edit To-Do") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = priority == "LOW", onClick = { priority = "LOW" }, label = { Text("Low") })
                    FilterChip(selected = priority == "MEDIUM", onClick = { priority = "MEDIUM" }, label = { Text("Medium") })
                    FilterChip(selected = priority == "HIGH", onClick = { priority = "HIGH" }, label = { Text("High") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description.ifEmpty { null }, dueTime.ifEmpty { null }, priority) },
                enabled = title.isNotBlank()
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

