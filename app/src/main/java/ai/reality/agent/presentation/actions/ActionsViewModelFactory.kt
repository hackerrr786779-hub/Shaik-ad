package ai.reality.agent.presentation.actions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ai.reality.agent.domain.task.TaskEngine

class ActionsViewModelFactory(private val engine: TaskEngine) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ActionsViewModel::class.java)) {
            return ActionsViewModel(engine) as T
        }
        throw IllegalArgumentException("Unsupported ViewModel type: ${modelClass.name}")
    }
}
