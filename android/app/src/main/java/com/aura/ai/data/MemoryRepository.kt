package com.aura.ai.data

import kotlinx.coroutines.flow.Flow
import java.util.UUID

class MemoryRepository(private val dao: MemoryDao) {
    fun getMemories(): Flow<List<MemoryEntity>> = dao.observeMemories()
    fun searchMemories(query: String): Flow<List<MemoryEntity>> = dao.searchMemories(query)

    suspend fun insert(fact: String, category: String, confidence: Float = 1.0f, importance: Float = 0.5f, isExplicit: Boolean = true, title: String? = null) {
        val now = System.currentTimeMillis()
        val mem = MemoryEntity(
            id = UUID.randomUUID().toString(),
            fact = fact,
            category = category,
            confidence = confidence,
            source = if (isExplicit) "USER_EXPLICIT" else "AI_INFERRED",
            importance = importance,
            createdAt = now,
            updatedAt = now,
            isExplicit = isExplicit,
            normalizedContent = fact.lowercase(),
            isDeleted = false,
            metadataJson = if (title != null) "{\"title\": \"$title\"}" else null
        )
        dao.insertMemory(mem)
    }

    suspend fun update(memory: MemoryEntity) {
        dao.updateMemory(memory.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun delete(memory: MemoryEntity) {
        dao.deleteMemory(memory)
    }

    suspend fun deleteAll() {
        dao.deleteAllMemories()
    }
}

