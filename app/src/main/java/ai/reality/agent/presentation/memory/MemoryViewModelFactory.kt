package ai.reality.agent.presentation.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.memory.MemoryRepository

class MemoryViewModelFactory(
    private val repository: ChatRepository,
    private val memoryRepository: MemoryRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MemoryViewModel::class.java)) {
            return MemoryViewModel(repository, memoryRepository) as T
        }
        throw IllegalArgumentException("Unsupported ViewModel type: ${modelClass.name}")
    }
}
