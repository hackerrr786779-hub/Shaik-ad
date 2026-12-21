package ai.reality.agent.presentation.memory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.chat.ChatRepository
import ai.reality.agent.domain.model.ChatMessage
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
    val error: String? = null,
)

class MemoryViewModel(private val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(MemoryUiState())
    val state: StateFlow<MemoryUiState> = _state.asStateFlow()
    private var searchJob: Job? = null

    init {
        search("")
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
}
