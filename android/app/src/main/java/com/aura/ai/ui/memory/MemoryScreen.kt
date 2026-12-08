package com.aura.ai.ui.memory

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aura.ai.data.MemoryEntity
import com.aura.ai.data.MemoryRepository
import com.aura.ai.ui.components.AuraSearchField
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemoryScreen(repository: MemoryRepository) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var showAddSheet by remember { mutableStateOf(false) }
    
    val allMemories by repository.getMemories().collectAsState(initial = emptyList())
    
    val filteredMemories = allMemories.filter { mem ->
        val matchesSearch = if (searchQuery.isBlank()) true else mem.fact.contains(searchQuery, ignoreCase = true) || (getTitle(mem)?.contains(searchQuery, ignoreCase = true) == true)
        val matchesCategory = if (selectedCategory == "ALL") true else mem.category.equals(selectedCategory, ignoreCase = true)
        matchesSearch && matchesCategory
    }
    
    val categories = listOf("ALL") + allMemories.map { it.category.uppercase() }.distinct().sorted()

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                icon = { Icon(Icons.Default.Add, contentDescription = "Add memory") },
                text = { Text("Add memory") },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(16.dp)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(top = AuraSpacing.xxl)) {
            AuraTopBar(title = "Memory")
            
            Text(
                text = if (allMemories.isEmpty()) "Your personal space for meaningful memories." else "${allMemories.size} memories saved",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
            )
            
            Spacer(modifier = Modifier.height(AuraSpacing.lg))
            
            AuraSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search your memories...",
                modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
            )

            if (categories.size > 2 || (categories.size == 2 && allMemories.isNotEmpty())) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = AuraSpacing.md),
                    contentPadding = PaddingValues(horizontal = AuraSpacing.xxl),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedCategory == category,
                                borderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AuraSpacing.md))

            if (allMemories.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Nothing remembered yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Tell AURA something important, and it can keep it here for you.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(onClick = { showAddSheet = true }) {
                            Text("Add your first memory")
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Try saying: Remember that I like coffee.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                    }
                }
            } else if (filteredMemories.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                        Text("No memories found", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Try a different word or phrase.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = AuraSpacing.xxl, end = AuraSpacing.xxl, top = 8.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMemories, key = { it.id }) { memory ->
                        MemoryCard(
                            memory = memory,
                            onDelete = {
                                coroutineScope.launch { repository.delete(memory) }
                            },
                            onEdit = { fact, category, title ->
                                coroutineScope.launch {
                                    val updatedMem = memory.copy(fact = fact, category = category, metadataJson = if (title != null) "{\"title\": \"$title\"}" else memory.metadataJson)
                                    repository.update(updatedMem)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    
    if (showAddSheet) {
        AddMemorySheet(
            onDismiss = { showAddSheet = false },
            onSave = { title, fact, category ->
                coroutineScope.launch {
                    repository.insert(fact = fact, category = category, isExplicit = true, title = title.takeIf { it.isNotBlank() })
                    showAddSheet = false
                }
            }
        )
    }
}

@Composable
fun MemoryCard(memory: MemoryEntity, onDelete: () -> Unit, onEdit: (String, String, String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val dateStr = dateFormat.format(Date(memory.createdAt))
    val title = getTitle(memory)
    
    Card(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text(
                                text = memory.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(text = "Saved $dateStr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    if (title != null) {
                        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Options")
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                showMenu = false
                                onDelete()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) }
                        )
                    }
                }
            }
            
            Text(
                text = memory.fact,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (expanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun getTitle(memory: MemoryEntity): String? {
    return try {
        memory.metadataJson?.let { JSONObject(it).optString("title").takeIf { title -> title.isNotBlank() } }
    } catch (e: Exception) { null }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMemorySheet(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var fact by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("PERSONAL") }
    var isSaving by remember { mutableStateOf(false) }
    
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text("Add Memory", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = fact,
                onValueChange = { fact = it },
                label = { Text("What should AURA remember?") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                isError = fact.isBlank() && isSaving
            )
            if (fact.isBlank() && isSaving) {
                Text("Memory content is required.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 16.dp, top = 4.dp))
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedTextField(
                value = category,
                onValueChange = { category = it.uppercase() },
                label = { Text("Category (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss, modifier = Modifier.padding(end = 8.dp)) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        isSaving = true
                        if (fact.isNotBlank()) {
                            onSave(title.trim(), fact.trim(), if (category.isBlank()) "GENERAL" else category.trim())
                        }
                    },
                    enabled = fact.isNotBlank() || !isSaving
                ) {
                    Text("Save memory")
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

