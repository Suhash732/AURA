package com.aura.ai.ui.memory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aura.ai.data.MemoryEntity
import com.aura.ai.data.MemoryRepository
import com.aura.ai.ui.components.AuraEmptyState
import com.aura.ai.ui.components.AuraListRow
import com.aura.ai.ui.components.AuraSearchField
import com.aura.ai.ui.components.AuraTopBar
import com.aura.ai.ui.theme.AuraSpacing
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MemoryScreen(repository: MemoryRepository) {
    val coroutineScope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    
    val memoriesFlow = if (searchQuery.isBlank()) {
        repository.getMemories()
    } else {
        repository.searchMemories(searchQuery)
    }
    
    val memories by memoriesFlow.collectAsState(initial = emptyList())

    Column(modifier = Modifier.fillMaxSize().padding(top = AuraSpacing.xxl)) {
        AuraTopBar(title = "Memory")
        
        Text(
            text = "Things AURA remembers for you",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )
        
        Spacer(modifier = Modifier.height(AuraSpacing.lg))
        
        AuraSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search memories...",
            modifier = Modifier.padding(horizontal = AuraSpacing.xxl)
        )

        Spacer(modifier = Modifier.height(AuraSpacing.md))

        if (memories.isEmpty()) {
            AuraEmptyState(
                title = if (searchQuery.isBlank()) "Nothing remembered yet" else "Nothing found",
                message = if (searchQuery.isBlank()) "Tell AURA something you'd like it to remember." else "Try another phrase.",
                icon = Icons.Default.Psychology,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                items(memories, key = { it.id }) { memory ->
                    MemoryRow(
                        memory = memory,
                        onDelete = {
                            coroutineScope.launch { repository.delete(memory) }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
fun MemoryRow(memory: MemoryEntity, onDelete: () -> Unit) {
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val dateObj = Date(memory.createdAt)
    
    AuraListRow(
        title = memory.fact,
        subtitle = "Category: ${memory.category.uppercase()} • Saved ${dateFormat.format(dateObj)}",
        trailingContent = {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Memory",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    )
}