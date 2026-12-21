package ai.reality.agent.domain.task

import ai.reality.agent.domain.model.AssistantTask
import ai.reality.agent.domain.model.TaskState

interface TaskRepository {
    suspend fun find(id: String): AssistantTask?
    suspend fun create(task: AssistantTask)
    suspend fun setState(id: String, state: TaskState, result: String?)
}
