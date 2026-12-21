package ai.reality.agent.domain.model

enum class TaskState {
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
}

enum class ActionKind {
    OPEN_APP,
    OPEN_WEBSITE,
    CREATE_REMINDER,
}

data class TaskRequest(
    val id: String,
    val kind: ActionKind,
    val parameters: Map<String, String>,
)

data class AssistantTask(
    val id: String,
    val kind: ActionKind,
    val state: TaskState,
    val result: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class PreparedAction(
    val kind: ActionKind,
    val parameters: Map<String, String>,
    val requiresConfirmation: Boolean,
)
