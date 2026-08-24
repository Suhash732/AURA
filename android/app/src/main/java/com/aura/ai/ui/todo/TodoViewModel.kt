package com.aura.ai.ui.todo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.todo.TodoItemEntity
import com.aura.ai.data.todo.TodoRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    val todos: StateFlow<List<TodoItemEntity>> = _selectedDate.flatMapLatest { date ->
        repository.observeTodos(date.format(DateTimeFormatter.ISO_LOCAL_DATE))
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun nextDay() {
        _selectedDate.value = _selectedDate.value.plusDays(1)
    }

    fun previousDay() {
        _selectedDate.value = _selectedDate.value.minusDays(1)
    }

    fun goToToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun addTodo(title: String, description: String? = null, dueTime: String? = null, priority: String = "MEDIUM", source: String = "MANUAL") {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        
        viewModelScope.launch {
            val entity = TodoItemEntity(
                id = UUID.randomUUID().toString(),
                title = trimmed,
                description = description,
                date = _selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE),
                dueTime = dueTime,
                isCompleted = false,
                priority = priority,
                source = source,
                position = 0,
                reminderEnabled = false,
                reminderTime = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                completedAt = null
            )
            repository.saveTodo(entity)
        }
    }

    fun updateTodo(id: String, title: String, description: String?, dueTime: String?, priority: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        
        viewModelScope.launch {
            val existing = repository.getTodo(id)
            if (existing != null) {
                val updated = existing.copy(
                    title = trimmed,
                    description = description,
                    dueTime = dueTime,
                    priority = priority,
                    updatedAt = System.currentTimeMillis()
                )
                repository.saveTodo(updated)
            }
        }
    }

    fun toggleCompletion(id: String, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.toggleCompletion(id, isCompleted)
        }
    }

    fun deleteTodo(id: String) {
        viewModelScope.launch {
            repository.deleteTodo(id)
        }
    }

    fun clearCompleted() {
        viewModelScope.launch {
            repository.clearCompleted(_selectedDate.value.format(DateTimeFormatter.ISO_LOCAL_DATE))
        }
    }

    fun processVoiceResult(transcription: String) {
        val text = transcription.trim()
        if (text.isEmpty()) return
        
        // Very basic deterministic NLP
        var targetDate = _selectedDate.value
        var parsedText = text.lowercase()
        
        if (parsedText.contains("tomorrow")) {
            targetDate = LocalDate.now().plusDays(1)
            parsedText = parsedText.replace("tomorrow", "")
        } else if (parsedText.contains("today")) {
            targetDate = LocalDate.now()
            parsedText = parsedText.replace("today", "")
        }
        
        if (parsedText.startsWith("add ")) {
            parsedText = parsedText.substring(4)
        } else if (parsedText.startsWith("remind me to ")) {
            parsedText = parsedText.substring(13)
        }
        
        val finalTitle = parsedText.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        if (finalTitle.isEmpty()) return
        
        viewModelScope.launch {
            val entity = TodoItemEntity(
                id = UUID.randomUUID().toString(),
                title = finalTitle,
                description = null,
                date = targetDate.format(DateTimeFormatter.ISO_LOCAL_DATE),
                dueTime = null,
                isCompleted = false,
                priority = "MEDIUM",
                source = "VOICE",
                position = 0,
                reminderEnabled = false,
                reminderTime = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                completedAt = null
            )
            repository.saveTodo(entity)
            // Optional: Auto switch date view if they said "tomorrow"
            _selectedDate.value = targetDate
        }
    }
}
