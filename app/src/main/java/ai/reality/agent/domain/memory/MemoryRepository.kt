package ai.reality.agent.domain.memory

import ai.reality.agent.domain.model.MemoryEntry
import kotlinx.coroutines.flow.Flow

interface MemoryRepository {
    fun observeMemories(): Flow<List<MemoryEntry>>
    suspend fun findRelevant(query: String, limit: Int = 5): List<MemoryEntry>
    suspend fun addMemory(content: String): Long
    suspend fun updateMemory(id: Long, content: String)
    suspend fun deleteMemory(id: Long)
    suspend fun clearMemories()
}
