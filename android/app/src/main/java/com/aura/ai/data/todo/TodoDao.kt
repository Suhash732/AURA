
package com.aura.ai.data.todo

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todo_items WHERE date = :date ORDER BY isCompleted ASC, CASE priority WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 WHEN 'LOW' THEN 3 END ASC, dueTime ASC, position ASC, createdAt ASC")
    fun observeTodosByDate(date: String): Flow<List<TodoItemEntity>>

    @Query("SELECT * FROM todo_items WHERE id = :id")
    suspend fun getTodoById(id: String): TodoItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTodo(todo: TodoItemEntity)

    @Update
    suspend fun updateTodo(todo: TodoItemEntity)

    @Query("DELETE FROM todo_items WHERE id = :id")
    suspend fun deleteTodo(id: String)

    @Query("DELETE FROM todo_items WHERE date = :date AND isCompleted = 1")
    suspend fun deleteCompletedForDate(date: String)
}
