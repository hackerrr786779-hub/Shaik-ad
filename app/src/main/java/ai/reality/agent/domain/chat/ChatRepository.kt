package ai.reality.agent.domain.chat

import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MessageRole
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun ensureDefaultConversation(): Conversation
    fun observeConversations(): Flow<List<Conversation>>
    suspend fun createConversation(): Conversation
    fun observeMessages(conversationId: Long): Flow<List<ChatMessage>>
    suspend fun getMessages(conversationId: Long): List<ChatMessage>
    fun searchMessages(query: String): Flow<List<ChatMessage>>
    suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String)
    suspend fun clearConversation(conversationId: Long)
    suspend fun clearAllMessages()
    suspend fun clearAllConversations()
    suspend fun addMessage(conversationId: Long, role: MessageRole, content: String)
}
