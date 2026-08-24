
package com.aura.ai.ui.tasks

import com.aura.ai.data.ReminderEntity
import com.aura.ai.data.ReminderRepository
import com.aura.ai.device.reminder.ReminderScheduler
import io.mockk.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TaskViewModelTest {

    private lateinit var viewModel: TaskViewModel
    private val repository: ReminderRepository = mockk(relaxed = true)
    private val scheduler: ReminderScheduler = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { repository.getActiveRemindersFlow() } returns flowOf(emptyList())
        viewModel = TaskViewModel(repository, scheduler)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createReminder() = ReminderEntity(
        id = "test_id", title = "Test", status = "ACTIVE",
        triggerAtEpochMillis = 0L, nextTriggerAtEpochMillis = 0L,
        repeatType = "NONE", createdAt = 0L, updatedAt = 0L,
        memoryId = null, timezoneId = "UTC", repeatInterval = 0,
        dayOfWeek = 0, dayOfMonth = 0, monthOfYear = 0,
        originalDateText = null, originalTimeText = null
    )

    @Test
    fun `deleteReminder cancels scheduled job and deletes from database`() = runTest {
        val reminder = createReminder()
        
        viewModel.deleteReminder(reminder)
        advanceUntilIdle()

        verify(exactly = 1) { scheduler.cancel("test_id") }
        coVerify(exactly = 1) { repository.delete(reminder) }
        
        assert(viewModel.deleteState.value is TaskViewModel.DeleteState.Success)
    }
    
    @Test
    fun `deleteReminder handles failure`() = runTest {
        val reminder = createReminder()

        every { scheduler.cancel("test_id") } throws RuntimeException("Scheduler failed")

        viewModel.deleteReminder(reminder)
        advanceUntilIdle()

        verify(exactly = 1) { scheduler.cancel("test_id") }
        coVerify(exactly = 0) { repository.delete(reminder) }
        
        assert(viewModel.deleteState.value is TaskViewModel.DeleteState.Error)
    }

    @Test
    fun `deleteReminder prevents duplicate concurrent deletions`() = runTest {
        val reminder = createReminder()

        coEvery { repository.delete(reminder) } coAnswers {
            kotlinx.coroutines.delay(50)
            Unit
        }

        viewModel.deleteReminder(reminder)
        viewModel.deleteReminder(reminder) // Second call should be ignored
        
        advanceTimeBy(100)
        advanceUntilIdle()

        verify(exactly = 1) { scheduler.cancel("test_id") }
        coVerify(exactly = 1) { repository.delete(reminder) }
    }
}
