package com.aura.ai.device.todo

import android.content.Context
import com.aura.ai.data.AppDatabase
import com.aura.ai.data.todo.TodoItemEntity
import com.aura.ai.data.todo.TodoRepository
import com.aura.ai.device.ClientActionResult
import com.aura.ai.device.ClientToolCall
import com.aura.ai.device.DeviceCapabilityHandler
import com.aura.ai.device.DeviceErrors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class TodoCapabilityHandler(private val context: Context) : DeviceCapabilityHandler {
    private val repository by lazy {
        TodoRepository(AppDatabase.getDatabase(context).todoDao())
    }

    override suspend fun execute(request: ClientToolCall): ClientActionResult {
        if (request.name != "ANDROID_TODO_CREATE") {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.CAPABILITY_NOT_FOUND,
                message = "Unknown Todo Capability"
            )
        }

        val title = request.arguments["title"] as? String
        if (title.isNullOrBlank()) {
            return ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.INVALID_ARGUMENTS,
                message = "I need to know what to add to your to-do list."
            )
        }

        val dateStr = request.arguments["date"] as? String ?: SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        return try {
            val entity = TodoItemEntity(
                id = UUID.randomUUID().toString(),
                title = title,
                description = request.arguments["description"] as? String,
                date = dateStr,
                dueTime = request.arguments["dueTime"] as? String,
                isCompleted = false,
                priority = request.arguments["priority"] as? String ?: "MEDIUM",
                source = "VOICE",
                position = 0,
                reminderEnabled = false,
                reminderTime = null,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                completedAt = null
            )
            repository.saveTodo(entity)
            ClientActionResult(
                status = "success",
                message = "I've added that to your to-do list."
            )
        } catch (e: Exception) {
            ClientActionResult(
                status = "error",
                errorCode = DeviceErrors.OS_ERROR,
                message = "I couldn't save that to your to-do list right now."
            )
        }
    }
}
