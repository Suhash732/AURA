
package com.aura.ai.data.todo

import kotlinx.coroutines.flow.Flow

class TodoRepository(private val dao: TodoDao) {
    fun observeTodos(date: String): Flow<List<TodoItemEntity>> {
        return dao.observeTodosByDate(date)
    }

    suspend fun getTodo(id: String): TodoItemEntity? {
        return dao.getTodoById(id)
    }

    suspend fun saveTodo(todo: TodoItemEntity) {
        dao.insertTodo(todo)
    }

    suspend fun deleteTodo(id: String) {
        dao.deleteTodo(id)
    }

    suspend fun clearCompleted(date: String) {
        dao.deleteCompletedForDate(date)
    }

    suspend fun toggleCompletion(id: String, isCompleted: Boolean) {
        val todo = dao.getTodoById(id)
        if (todo != null) {
            val updated = todo.copy(
                isCompleted = isCompleted,
                completedAt = if (isCompleted) System.currentTimeMillis() else null,
                updatedAt = System.currentTimeMillis()
            )
            dao.updateTodo(updated)
        }
    }
}
