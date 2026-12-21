package ai.reality.agent.presentation.actions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ai.reality.agent.domain.model.AssistantTask
import ai.reality.agent.domain.model.TaskRequest
import ai.reality.agent.domain.task.TaskEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ActionsUiState(
    val isRunning: Boolean = false,
    val result: AssistantTask? = null,
    val error: String? = null,
)

class ActionsViewModel(private val taskEngine: TaskEngine) : ViewModel() {
    private val _state = MutableStateFlow(ActionsUiState())
    val state: StateFlow<ActionsUiState> = _state.asStateFlow()

    fun requiresConfirmation(request: TaskRequest): Boolean? =
        try {
            taskEngine.validate(request).requiresConfirmation.also { _state.value = _state.value.copy(error = null) }
        } catch (exception: IllegalArgumentException) {
            _state.value = _state.value.copy(error = exception.message ?: "This action is invalid.")
            null
        } catch (_: Exception) {
            _state.value = _state.value.copy(error = "This action could not be validated.")
            null
        }

    fun run(request: TaskRequest, confirmed: Boolean) {
        if (_state.value.isRunning) return
        viewModelScope.launch {
            _state.value = ActionsUiState(isRunning = true)
            try {
                val task = taskEngine.execute(request, confirmed)
                _state.value = ActionsUiState(result = task, error = task.result.takeIf { task.state.name == "FAILED" })
            } catch (exception: IllegalArgumentException) {
                _state.value = ActionsUiState(error = exception.message ?: "This action could not be run.")
            } catch (_: Exception) {
                _state.value = ActionsUiState(error = "This action could not be run.")
            }
        }
    }

    fun dismissResult() {
        _state.value = ActionsUiState()
    }

    fun reportError(message: String) {
        _state.value = _state.value.copy(error = message)
    }
}
