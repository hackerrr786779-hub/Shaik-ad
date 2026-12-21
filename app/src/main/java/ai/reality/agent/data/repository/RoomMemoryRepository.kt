package ai.reality.agent.data.repository

import ai.reality.agent.data.local.MemoryDao
import ai.reality.agent.data.local.MemoryEntity
import ai.reality.agent.domain.memory.MemoryInput
import ai.reality.agent.domain.memory.MemoryRepository
import ai.reality.agent.domain.model.MemoryEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomMemoryRepository(private val dao: MemoryDao) : MemoryRepository {
    override fun observeMemories(): Flow<List<MemoryEntry>> =
        dao.observeAll().map { entries -> entries.map(MemoryEntity::toDomain) }

    override suspend fun findRelevant(query: String, limit: Int): List<MemoryEntry> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return emptyList()
        require(limit in 1..20) { "Memory search limit must be between 1 and 20." }
        val terms = normalized
            .split(Regex("\\s+"))
            .filter { it.length >= MIN_SEARCH_TERM_LENGTH || it.any { char -> char.code > ASCII_MAX } }
            .distinctBy { it.lowercase() }
            .take(MAX_SEARCH_TERMS)
        if (terms.isEmpty()) return emptyList()
        val matches = linkedMapOf<Long, MemoryEntity>()
        terms.forEach { term ->
            dao.findRelevant(term, limit).forEach { matches.putIfAbsent(it.id, it) }
        }
        return matches.values.take(limit).map(MemoryEntity::toDomain)
    }

    override suspend fun addMemory(content: String): Long {
        val now = System.currentTimeMillis()
        return dao.insert(MemoryEntity(content = MemoryInput.validate(content), createdAt = now, updatedAt = now))
    }

    override suspend fun updateMemory(id: Long, content: String) {
        require(id > 0) { "Invalid memory entry." }
        val normalized = MemoryInput.validate(content)
        val existing = dao.findById(id) ?: throw IllegalArgumentException("Memory entry no longer exists.")
        dao.update(existing.copy(content = normalized, updatedAt = System.currentTimeMillis()))
    }

    override suspend fun deleteMemory(id: Long) {
        require(id > 0) { "Invalid memory entry." }
        dao.delete(id)
    }

    override suspend fun clearMemories() = dao.deleteAll()

    private fun MemoryEntity.toDomain() = MemoryEntry(id, content, createdAt, updatedAt)

    private companion object {
        const val MIN_SEARCH_TERM_LENGTH = 3
        const val ASCII_MAX = 127
        const val MAX_SEARCH_TERMS = 8
    }
}
