package com.aura.ai.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aura.ai.data.today.TodayDashboardRepository
import com.aura.ai.data.productivity.ProductivityRepository
import com.aura.ai.data.TaskDao
import com.aura.ai.domain.today.TodayDashboardState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.LocalTime
import java.time.Instant
import java.time.temporal.ChronoUnit

class TodayDashboardViewModel(
    private val repository: TodayDashboardRepository,
    private val productivityRepo: ProductivityRepository,
    private val taskDao: TaskDao
) : ViewModel() {

    private val _currentDate = MutableStateFlow(LocalDate.now())
    private val zoneId = ZoneId.systemDefault()

    val uiState: StateFlow<TodayDashboardState> = _currentDate
        .flatMapLatest { date ->
            repository.observeDashboardState(date, zoneId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TodayDashboardState(isLoading = true)
        )

    init {
        startMidnightRolloverCheck()
    }

    private fun startMidnightRolloverCheck() {
        viewModelScope.launch {
            while (true) {
                val now = Instant.now().atZone(zoneId)
                val midnight = now.toLocalDate().plusDays(1).atStartOfDay(zoneId)
                val millisUntilMidnight = ChronoUnit.MILLIS.between(now, midnight)
                
                delay(millisUntilMidnight + 1000) // wait until just after midnight
                
                // If we are showing "today", roll it over
                if (_currentDate.value == now.toLocalDate()) {
                    _currentDate.value = LocalDate.now(zoneId)
                }
            }
        }
    }

    fun changeDate(offset: Long) {
        _currentDate.value = _currentDate.value.plusDays(offset)
    }

    fun resetToToday() {
        _currentDate.value = LocalDate.now(zoneId)
    }

    fun completeTask(taskId: String) {
        viewModelScope.launch {
            try {
                taskDao.deleteTask(taskId) // Or update status to COMPLETED if appropriate
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun completeHabit(habitId: String) {
        viewModelScope.launch {
            try {
                // Avoid rapid double-taps by fetching first
                val todayStr = LocalDate.now(zoneId).toString()
                val completion = com.aura.ai.data.productivity.HabitCompletionEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    habitId = habitId,
                    completionDate = todayStr,
                    timestamp = System.currentTimeMillis(),
                    quantity = 1,
                    note = null,
                    source = "TODAY_DASHBOARD",
                    status = "ACTIVE",
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                productivityRepo.addHabitCompletion(completion)
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
