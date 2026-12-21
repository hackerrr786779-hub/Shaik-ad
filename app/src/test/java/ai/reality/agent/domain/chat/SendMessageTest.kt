package ai.reality.agent.domain.chat

import ai.reality.agent.domain.memory.MemoryRepository
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MemoryEntry
import ai.reality.agent.domain.model.MessageRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendMessageTest {
    @Test
    fun storesUserMessageAndExplicitLocalProviderResponse() = runTest {
        val repository = FakeChatRepository()
        val useCase = SendMessage(repository, EmptyMemoryRepository, LocalDevelopmentProvider())

        assertTrue(useCase(1L, "  Hi  "))

        assertEquals(
            listOf(
                MessageRole.USER to "Hi",
                MessageRole.ASSISTANT to "Local development response: I received your message. No AI model is connected yet.",
            ),
            repository.messages,
        )
    }

    @Test
    fun doesNotPersistBlankMessage() = runTest {
        val repository = FakeChatRepository()

        assertFalse(SendMessage(repository, EmptyMemoryRepository, LocalDevelopmentProvider())(1L, "   "))
        assertTrue(repository.messages.isEmpty())
    }

    @Test
    fun includesOnlyRepositoryProvidedMemoryInProviderContext() = runTest {
        val repository = FakeChatRepository()
        var captured: AiRequest? = null
        val provider = object : AiProvider {
            override suspend fun replyTo(request: AiRequest): String {
                captured = request
                return "Provider response"
            }
        }
        val memories = object : MemoryRepository by EmptyMemoryRepository {
            override suspend fun findRelevant(query: String, limit: Int) =
                listOf(MemoryEntry(1, "The user prefers Hindi.", 1, 1))
        }

        SendMessage(repository, memories, provider)(1, "Which language?")

        assertTrue(captured?.turns?.first()?.content.orEmpty().contains("user-approved local memories"))
        assertTrue(captured?.turns?.first()?.content.orEmpty().contains("prefers Hindi"))
        assertEquals(2, repository.messages.size)
    }

    private class FakeChatRepository : ChatRepository {
        val messages = mutableListOf<Pair<MessageRole, String>>()

        override suspend fun ensureDefaultConversation() = Conversation(1, "Conversation", 0)
        override fun observeConversations(): Flow<List<Conversation>> =
            flowOf(listOf(Conversation(1, "Conversation", 0)))

        override suspend fun createConversation() = Conversation(2, "New conversation", 1)
        override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> = emptyFlow()
        override suspend fun getMessages(conversationId: Long) =
            messages.mapIndexed { index, (role, content) ->
                ChatMessage(index.toLong() + 1, conversationId, role, content, index.toLong())
            }

        override fun searchMessages(query: String): Flow<List<ChatMessage>> = emptyFlow()
        override suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String) {
            messages += (if (isUser) MessageRole.USER else MessageRole.ASSISTANT) to content
        }

        override suspend fun addMessage(conversationId: Long, role: MessageRole, content: String) {
            messages += role to content
        }

        override suspend fun clearConversation(conversationId: Long) = Unit
        override suspend fun clearAllMessages() = Unit
        override suspend fun clearAllConversations() = Unit
    }

    private object EmptyMemoryRepository : MemoryRepository {
        override fun observeMemories(): Flow<List<MemoryEntry>> = flowOf(emptyList())
        override suspend fun findRelevant(query: String, limit: Int) = emptyList<MemoryEntry>()
        override suspend fun addMemory(content: String) = 1L
        override suspend fun updateMemory(id: Long, content: String) = Unit
        override suspend fun deleteMemory(id: Long) = Unit
        override suspend fun clearMemories() = Unit
    }
}
