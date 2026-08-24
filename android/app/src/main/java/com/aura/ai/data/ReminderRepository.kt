package com.aura.ai.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ReminderRepository(private val dao: ReminderDao) {
    fun getActiveRemindersFlow(): Flow<List<ReminderEntity>> = dao.observeActiveReminders()
    
    suspend fun getActiveReminders(): List<ReminderEntity> = dao.getActiveReminders()
    
    suspend fun getReminderById(id: String): ReminderEntity? = dao.getReminderById(id)

    suspend fun insert(reminder: ReminderEntity) {
        dao.insertReminder(reminder.copy(
            createdAt = if (reminder.createdAt == 0L) System.currentTimeMillis() else reminder.createdAt,
            updatedAt = System.currentTimeMillis()
        ))
    }

    suspend fun update(reminder: ReminderEntity) {
        dao.updateReminder(reminder.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun delete(reminder: ReminderEntity) {
        dao.deleteReminder(reminder)
    }
}