package ai.reality.agent.presentation.chat

import androidx.lifecycle.ViewModelStore
import ai.reality.agent.domain.chat.AiProvider
import ai.reality.agent.domain.chat.AiProviderException
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.chat.SendMessage
import ai.reality.agent.domain.memory.MemoryRepository
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MemoryEntry
import ai.reality.agent.domain.model.MessageRole
import ai.reality.agent.domain.model.MessageRole.ASSISTANT
import ai.reality.agent.domain.model.MessageRole.USER
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatViewModelTest {
    @Test
    fun exposesProviderErrorAndRetryCompletesSavedUserMessage() = runTest {
        val viewModelStore = ViewModelStore()
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = FakeChatRepository()
            var requests = 0
            val provider = object : AiProvider {
                override suspend fun replyTo(request: AiRequest): String {
                    requests++
                    if (requests == 1) throw AiProviderException("Provider is offline.")
                    return "Reply from test provider."
                }
            }
            val viewModel = ChatViewModel(
                repository,
                SendMessage(repository, EmptyMemoryRepository, provider),
            )
            viewModelStore.put("chat", viewModel)
            advanceUntilIdle()

            viewModel.send("Namaste")
            advanceUntilIdle()

            assertEquals("Provider is offline.", viewModel.state.value.error)
            assertTrue(viewModel.state.value.canRetry)
            assertEquals(USER, viewModel.state.value.messages.single().role)

            viewModel.retry()
            advanceUntilIdle()

            assertEquals(listOf(USER, ASSISTANT), viewModel.state.value.messages.map(ChatMessage::role))
            assertFalse(viewModel.state.value.canRetry)
            assertEquals(2, requests)
        } finally {
            viewModelStore.clear()
            Dispatchers.resetMain()
        }
    }

    private class FakeChatRepository : ChatRepository {
        private val conversations = MutableStateFlow(listOf(Conversation(1, "Conversation", 1)))
        private val messages = mutableMapOf(1L to MutableStateFlow(emptyList<ChatMessage>()))
        private var nextId = 2L
        private var nextMessageId = 1L

        override suspend fun ensureDefaultConversation() = conversations.value.first()
        override fun observeConversations(): Flow<List<Conversation>> = conversations.asStateFlow()

        override suspend fun createConversation(): Conversation {
            val conversation = Conversation(nextId++, "New conversation", nextId)
            conversations.value = listOf(conversation) + conversations.value
            messages[conversation.id] = MutableStateFlow(emptyList())
            return conversation
        }

        override fun observeMessages(conversationId: Long): Flow<List<ChatMessage>> =
            messages.getOrPut(conversationId) { MutableStateFlow(emptyList()) }.asStateFlow()

        override suspend fun getMessages(conversationId: Long) =
            messages.getOrPut(conversationId) { MutableStateFlow(emptyList()) }.value

        override fun searchMessages(query: String): Flow<List<ChatMessage>> = emptyFlow()

        override suspend fun addMessage(conversationId: Long, isUser: Boolean, content: String) {
            addMessage(conversationId, if (isUser) USER else ASSISTANT, content)
        }

        override suspend fun addMessage(conversationId: Long, role: MessageRole, content: String) {
            val flow = messages.getOrPut(conversationId) { MutableStateFlow(emptyList()) }
            flow.value = flow.value + ChatMessage(
                nextMessageId++,
                conversationId,
                role,
                content,
                nextMessageId,
            )
        }

        override suspend fun clearConversation(conversationId: Long) {
            messages[conversationId]?.value = emptyList()
        }

        override suspend fun clearAllMessages() {
            messages.values.forEach { it.value = emptyList() }
        }

        override suspend fun clearAllConversations() = clearAllMessages()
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
