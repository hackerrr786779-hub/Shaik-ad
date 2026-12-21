package ai.reality.agent.domain.task

import ai.reality.agent.domain.model.AssistantTask
import ai.reality.agent.domain.model.PreparedAction
import ai.reality.agent.domain.model.TaskRequest
import ai.reality.agent.domain.model.TaskState
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

fun interface TaskActionExecutor {
    suspend fun execute(action: PreparedAction): String
}

class TaskEngine(
    private val repository: TaskRepository,
    private val registry: ActionRegistry,
    private val executor: TaskActionExecutor,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    private val executionMutex = Mutex()

    fun validate(request: TaskRequest): PreparedAction = registry.validate(request)

    suspend fun execute(request: TaskRequest, confirmed: Boolean): AssistantTask = executionMutex.withLock {
        val action = registry.validate(request)
        require(!action.requiresConfirmation || confirmed) {
            "This action requires confirmation before it can run."
        }
        val previous = repository.find(request.id)
        require(previous == null || previous.kind == action.kind) {
            "Task identifier is already in use for a different action type."
        }
        if (previous?.state == TaskState.COMPLETED) return@withLock previous
        require(previous?.state != TaskState.RUNNING) { "This task is already running." }

        val now = nowMillis()
        val task = previous ?: AssistantTask(
            id = request.id,
            kind = action.kind,
            state = TaskState.PENDING,
            result = null,
            createdAt = now,
            updatedAt = now,
        ).also { repository.create(it) }
        repository.setState(task.id, TaskState.RUNNING, null)
        try {
            val result = executor.execute(action)
            repository.setState(task.id, TaskState.COMPLETED, result)
            task.copy(state = TaskState.COMPLETED, result = result, updatedAt = nowMillis())
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            repository.setState(task.id, TaskState.FAILED, "Task was interrupted before completion.")
            throw cancelled
        } catch (_: Exception) {
            val safeError = "Action could not be completed. Check the app, URL, or notification permission and try again."
            repository.setState(task.id, TaskState.FAILED, safeError)
            task.copy(state = TaskState.FAILED, result = safeError, updatedAt = nowMillis())
        }
    }
}
