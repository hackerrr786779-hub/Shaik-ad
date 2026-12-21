package ai.reality.agent.domain.chat

import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun ensureDefaultConversation(): Conversation
    fun observeMessages(conversationId: Long): Flow<List<ChatMessage>>
    fun searchMessages(query: String): Flow<List<ChatMessage>>
    suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String)
    suspend fun clearConversation(conversationId: Long)
    suspend fun clearAllMessages()
}
