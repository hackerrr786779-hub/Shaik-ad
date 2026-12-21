package ai.reality.agent.presentation.coding

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ai.reality.agent.domain.coding.CodingAgentService
import ai.reality.agent.domain.coding.CodingProjectRepository
import ai.reality.agent.domain.coding.CodingTaskRepository
import ai.reality.agent.domain.coding.ProjectFileStore
import ai.reality.agent.domain.coding.UserScope

class CodingAgentViewModelFactory(
    private val context: Context,
    private val service: CodingAgentService,
    private val projects: CodingProjectRepository,
    private val tasks: CodingTaskRepository,
    private val files: ProjectFileStore,
    private val userScope: UserScope,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(CodingAgentViewModel::class.java))
        return CodingAgentViewModel(context.applicationContext, service, projects, tasks, files, userScope) as T
    }
}
