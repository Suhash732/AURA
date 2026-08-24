
package com.aura.ai.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.ReminderEntity
import com.aura.ai.data.ReminderRepository
import com.aura.ai.device.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(
    private val repository: ReminderRepository,
    private val scheduler: ReminderScheduler
) : ViewModel() {

    val reminders = repository.getActiveRemindersFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _deleteState = MutableStateFlow<DeleteState>(DeleteState.Idle)
    val deleteState: StateFlow<DeleteState> = _deleteState.asStateFlow()

    fun deleteReminder(reminder: ReminderEntity) {
        if (_deleteState.value is DeleteState.Deleting) return

        _deleteState.value = DeleteState.Deleting(reminder.id)
        viewModelScope.launch {
            try {
                // Cancel scheduled notification/alarm
                scheduler.cancel(reminder.id)
                // Delete from DB
                repository.delete(reminder)
                
                _deleteState.value = DeleteState.Success
            } catch (e: Exception) {
                _deleteState.value = DeleteState.Error("Couldn't delete this reminder. Please try again.")
            }
        }
    }

    fun resetDeleteState() {
        _deleteState.value = DeleteState.Idle
    }

    sealed class DeleteState {
        object Idle : DeleteState()
        data class Deleting(val reminderId: String) : DeleteState()
        object Success : DeleteState()
        data class Error(val message: String) : DeleteState()
    }
}
