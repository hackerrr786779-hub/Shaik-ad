package ai.reality.agent.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.chat.SendMessage
import ai.reality.agent.domain.model.ChatMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversationId: Long? = null,
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val error: String? = null,
)

class ChatViewModel(
    private val repository: ChatRepository,
    private val sendMessage: SendMessage,
) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val conversation = repository.ensureDefaultConversation()
                _state.value = _state.value.copy(conversationId = conversation.id, isLoading = false)
                repository.observeMessages(conversation.id).collect { messages ->
                    _state.value = _state.value.copy(messages = messages, isLoading = false)
                }
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Conversation storage is unavailable. Please restart the app and try again.",
                )
            }
        }
    }

    fun send(input: String) {
        val conversationId = _state.value.conversationId ?: return
        if (_state.value.isSending) return
        viewModelScope.launch {
            _state.value = _state.value.copy(isSending = true, error = null)
            try {
                sendMessage(conversationId, input)
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    error = "The message could not be completed. Your sent message may still be saved.",
                )
            } finally {
                _state.value = _state.value.copy(isSending = false)
            }
        }
    }

    fun clearConversation() {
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
