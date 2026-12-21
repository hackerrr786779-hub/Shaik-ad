package ai.reality.agent.presentation.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ai.reality.agent.domain.chat.ChatRepository

class MemoryViewModelFactory(private val repository: ChatRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MemoryViewModel::class.java)) {
            return MemoryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unsupported ViewModel type: ${modelClass.name}")
    }
}
