package ai.reality.agent.domain.model

data class MemoryEntry(
    val id: Long,
    val content: String,
    val createdAt: Long,
    val updatedAt: Long,
)
