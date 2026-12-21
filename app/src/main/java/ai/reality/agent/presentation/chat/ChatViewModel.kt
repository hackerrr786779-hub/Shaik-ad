package ai.reality.agent.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.chat.AiProviderException
import ai.reality.agent.domain.chat.SendMessage
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.Conversation
import ai.reality.agent.domain.model.MessageRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversationId: Long? = null,
    val conversations: List<Conversation> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val error: String? = null,
    val canRetry: Boolean = false,
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val sendMessage: SendMessage,
) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()
    private var messagesJob: Job? = null

    init {
        viewModelScope.launch {
            try {
                repository.ensureDefaultConversation()
                repository.observeConversations().collect { conversations ->
                    _state.value = _state.value.copy(conversations = conversations)
                    if (conversations.none { it.id == _state.value.conversationId }) {
                        conversations.firstOrNull()?.let { selectConversation(it.id) }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Conversation storage is unavailable. Please restart the app and try again.",
                )
            }
        }
    }

    fun selectConversation(conversationId: Long) {
        if (_state.value.isSending) return
        if (_state.value.conversationId == conversationId && messagesJob?.isActive == true) return
        messagesJob?.cancel()
        _state.value = _state.value.copy(
            conversationId = conversationId,
            messages = emptyList(),
            isLoading = true,
            error = null,
            canRetry = false,
        )
        messagesJob = viewModelScope.launch {
            try {
                repository.observeMessages(conversationId).collect { messages ->
                    _state.value = _state.value.copy(
                        messages = messages,
                        isLoading = false,
                        canRetry = messages.lastOrNull()?.role == MessageRole.USER,
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Could not load this conversation.",
                )
            }
        }
    }

    fun createConversation() {
        if (_state.value.isSending) return
        viewModelScope.launch {
            try {
                val conversation = repository.createConversation()
                selectConversation(conversation.id)
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "Could not create a conversation.")
            }
        }
    }

    fun send(input: String) {
        val conversationId = _state.value.conversationId ?: return
        if (_state.value.isSending) return
        _state.value = _state.value.copy(isSending = true, error = null)
        viewModelScope.launch {
            try {
                val sent = sendMessage(conversationId, input)
                if (!sent) _state.value = _state.value.copy(isSending = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: AiProviderException) {
                _state.value = _state.value.copy(
                    error = exception.message ?: "The AI provider could not complete this request.",
                    canRetry = true,
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    error = "The response failed. Your message is saved; retry when the provider is available.",
                    canRetry = true,
                )
            } finally {
                _state.value = _state.value.copy(isSending = false)
            }
        }
    }

    fun retry() {
        val conversationId = _state.value.conversationId ?: return
        if (_state.value.isSending || !_state.value.canRetry) return
        _state.value = _state.value.copy(isSending = true, error = null)
        viewModelScope.launch {
            try {
                sendMessage.retry(conversationId)
                _state.value = _state.value.copy(canRetry = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: AiProviderException) {
                _state.value = _state.value.copy(
                    error = exception.message ?: "The provider request failed.",
                    canRetry = true,
                )
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    error = "Retry failed. Check provider settings or your network and try again.",
                    canRetry = true,
                )
            } finally {
                _state.value = _state.value.copy(isSending = false)
            }
        }
    }

    fun clearConversation() {
        if (_state.value.isSending) return
        val conversationId = _state.value.conversationId ?: return
        viewModelScope.launch {
            try {
                repository.clearConversation(conversationId)
                _state.value = _state.value.copy(error = null)
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "Could not clear this conversation.")
            }
        }
    }

    fun dismissError() {
        _state.value = _state.value.copy(error = null)
    }
}
