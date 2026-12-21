package ai.reality.agent.domain.model

enum class MessageRole {
    USER,
    ASSISTANT,
}

data class ChatMessage(
    val id: Long,
    val conversationId: Long,
    val role: MessageRole,
    val content: String,
    val createdAt: Long,
)
