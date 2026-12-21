package ai.reality.agent.presentation.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.memory.MemoryRepository
import ai.reality.agent.domain.model.ChatMessage
import ai.reality.agent.domain.model.MemoryEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class MemoryUiState(
    val query: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val memories: List<MemoryEntry> = emptyList(),
    val error: String? = null,
)

class MemoryViewModel(
    private val repository: ChatRepository,
    private val memoryRepository: MemoryRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(MemoryUiState())
    val state: StateFlow<MemoryUiState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        search("")
        viewModelScope.launch {
            memoryRepository.observeMemories()
                .catch { _state.value = _state.value.copy(error = "Could not load saved memories.") }
                .collect { memories -> _state.value = _state.value.copy(memories = memories) }
        }
    }

    fun search(query: String) {
        _state.value = _state.value.copy(query = query, error = null)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            repository.searchMessages(query)
                .catch {
                    _state.value = _state.value.copy(error = "Could not load saved conversations.")
                }
                .collect { matches -> _state.value = _state.value.copy(messages = matches) }
        }
    }

    fun saveMemory(id: Long?, content: String) {
        viewModelScope.launch {
            try {
                if (id == null) memoryRepository.addMemory(content)
                else memoryRepository.updateMemory(id, content)
                _state.value = _state.value.copy(error = null)
            } catch (exception: IllegalArgumentException) {
                _state.value = _state.value.copy(error = exception.message ?: "This memory could not be saved.")
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "This memory could not be saved.")
            }
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            try {
                memoryRepository.deleteMemory(id)
                _state.value = _state.value.copy(error = null)
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "This memory could not be deleted.")
            }
        }
    }

    fun clearMemories() {
        viewModelScope.launch {
            try {
                memoryRepository.clearMemories()
                _state.value = _state.value.copy(error = null)
            } catch (_: Exception) {
                _state.value = _state.value.copy(error = "Could not clear saved memories.")
            }
        }
    }
}
