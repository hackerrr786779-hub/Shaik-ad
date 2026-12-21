package ai.reality.agent.domain.chat

import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SendMessageTest {
    @Test
    fun storesUserMessageAndExplicitLocalProviderResponse() = runTest {
        val repository = FakeChatRepository()
        val useCase = SendMessage(repository, LocalDevelopmentProvider())

        assertTrue(useCase(1L, "  Hi  "))

        assertEquals(
            listOf(
                1L to "Hi",
                0L to "Local development response: I received your message. No AI model is connected yet.",
            ),
            repository.messages,
        )
    }

    @Test
    fun doesNotPersistBlankMessage() = runTest {
        val repository = FakeChatRepository()

        assertFalse(SendMessage(repository, LocalDevelopmentProvider())(1L, "   "))
        assertTrue(repository.messages.isEmpty())
    }

    private class FakeChatRepository : ChatRepository {
        val messages = mutableListOf<Pair<Long, String>>()

        override suspend fun ensureDefaultConversation() = Conversation(1, "Conversation", 0)
        override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> = emptyFlow()
        override fun searchMessages(query: String): Flow<List<ChatMessage>> = emptyFlow()
        override suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String) {
            messages += (if (isUser) 1L else 0L) to content
        }
        override suspend fun clearConversation(conversationId: Long) = Unit
        override suspend fun clearAllMessages() = Unit
    }
}
