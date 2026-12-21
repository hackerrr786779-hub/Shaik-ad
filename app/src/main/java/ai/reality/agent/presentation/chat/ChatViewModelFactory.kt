package ai.reality.agent.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.chat.SendMessage

class ChatViewModelFactory(
    private val repository: ChatRepository,
    private val sendMessage: SendMessage,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
            return ChatViewModel(repository, sendMessage) as T
        }
        throw IllegalArgumentException("Unsupported ViewModel type: ${modelClass.name}")
    }
}
