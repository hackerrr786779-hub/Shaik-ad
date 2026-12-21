package ai.reality.agent.data.repository

import ai.reality.agent.data.local.ConversationDao
import ai.reality.agent.data.local.ConversationEntity
import ai.reality.agent.data.local.MessageDao
import ai.reality.agent.data.local.MessageEntity
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RoomChatRepository(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao,
) : ChatRepository {
    override suspend fun ensureDefaultConversation(): Conversation {
        val default = ConversationEntity(
            id = DEFAULT_CONVERSATION_ID,
            title = "Conversation",
            createdAt = System.currentTimeMillis(),
        )
        conversationDao.insertIfMissing(default)
        return conversationDao.findById(DEFAULT_CONVERSATION_ID)?.toDomain()
            ?: throw IllegalStateException("Could not load the local conversation.")
    }

    override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> =
        messageDao.observeForConversation(conversationId).map { messages -> messages.map(MessageEntity::toDomain) }

    override fun searchMessages(query: String): Flow<List<ChatMessage>> =
        messageDao.search(query.trim()).map { messages -> messages.map(MessageEntity::toDomain) }

    override suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String) {
        val normalized = content.trim()
        require(normalized.isNotEmpty()) { "A message cannot be empty." }
        messageDao.insert(
            MessageEntity(
                conversationId = conversationId,
                role = if (isUser) MessageRole.USER.name else MessageRole.ASSISTANT.name,
                content = normalized,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun clearConversation(conversationId: Long) =
        messageDao.clearConversation(conversationId)

    override suspend fun clearAllMessages() = messageDao.clearAll()

    private fun ConversationEntity.toDomain() = Conversation(id, title, createdAt)

    private fun MessageEntity.toDomain() = ChatMessage(
        id = id,
        conversationId = conversationId,
        role = runCatching { MessageRole.valueOf(role) }
            .getOrElse { throw IllegalStateException("Stored message has an unknown role.") },
        content = content,
        createdAt = createdAt,
    )

    private companion object {
        const val DEFAULT_CONVERSATION_ID = 1L
    }
}
