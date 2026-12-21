package ai.reality.agent.data.repository

import ai.reality.agent.data.local.TaskDao
import ai.reality.agent.data.local.TaskEntity
import ai.reality.agent.domain.model.ActionKind
import ai.reality.agent.domain.model.AssistantTask
import ai.reality.agent.domain.model.TaskState
import ai.reality.agent.domain.task.TaskRepository

class RoomTaskRepository(private val dao: TaskDao) : TaskRepository {
    override suspend fun find(id: String): AssistantTask? = dao.findById(id)?.toDomain()

    override suspend fun create(task: AssistantTask) {
        dao.insertIfMissing(
            TaskEntity(
                id = task.id,
                kind = task.kind.name,
                payload = task.kind.name,
                state = task.state.name,
                result = task.result,
                createdAt = task.createdAt,
                updatedAt = task.updatedAt,
            ),
        )
    }

    override suspend fun setState(id: String, state: TaskState, result: String?) {
        dao.updateState(id, state.name, result, System.currentTimeMillis())
    }

    private fun TaskEntity.toDomain() = AssistantTask(
        id = id,
        kind = runCatching { ActionKind.valueOf(kind) }
            .getOrElse { throw IllegalStateException("Stored task has an unknown action kind.") },
        state = runCatching { TaskState.valueOf(state) }
            .getOrElse { throw IllegalStateException("Stored task has an unknown status.") },
        result = result,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
