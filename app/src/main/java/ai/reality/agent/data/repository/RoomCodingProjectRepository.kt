package ai.reality.agent.data.repository

import ai.reality.agent.data.local.CodingProjectDao
import ai.reality.agent.data.local.CodingProjectEntity
import ai.reality.agent.data.local.CodingTaskDao
import ai.reality.agent.data.local.CodingTaskEntity
import ai.reality.agent.domain.coding.CodingProjectRepository
import ai.reality.agent.domain.coding.CodingTaskRepository
import ai.reality.agent.domain.model.CodingProject
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.CodingTaskStatus
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class RoomCodingProjectRepository(
    private val projects: CodingProjectDao,
    private val tasks: CodingTaskDao,
) : CodingProjectRepository, CodingTaskRepository {
    override fun observeProjects(ownerId: String): Flow<List<CodingProject>> =
        projects.observeProjects(ownerId).map { entries -> entries.map { it.toDomain() } }

    override suspend fun findProject(projectId: String, ownerId: String): CodingProject? =
        projects.findProject(projectId, ownerId)?.toDomain()

    override suspend fun createProject(
        ownerId: String,
        name: String,
        description: String,
        type: ProjectType,
    ): CodingProject {
        require(ownerId.isNotBlank() && ownerId.length <= MAX_OWNER_ID_LENGTH) { "Invalid local user scope." }
        val normalizedName = name.trim()
        val normalizedDescription = description.trim()
        require(normalizedName.isNotEmpty() && normalizedName.length <= MAX_PROJECT_NAME_LENGTH) {
            "Project name must be between 1 and $MAX_PROJECT_NAME_LENGTH characters."
        }
        require(normalizedDescription.length <= MAX_DESCRIPTION_LENGTH) {
            "Project description must be $MAX_DESCRIPTION_LENGTH characters or fewer."
        }
        val now = System.currentTimeMillis()
        val entity = CodingProjectEntity(
            id = UUID.randomUUID().toString(),
            ownerId = ownerId,
            name = normalizedName,
            description = normalizedDescription,
            projectType = type.name,
            createdAt = now,
            updatedAt = now,
        )
        projects.insert(entity)
        return entity.toDomain()
    }

    override suspend fun touchProject(projectId: String, ownerId: String) {
        projects.touch(projectId, ownerId, System.currentTimeMillis())
    }

    override suspend fun deleteProject(projectId: String, ownerId: String) {
        projects.delete(projectId, ownerId)
    }

    override fun observeTasks(projectId: String, ownerId: String): Flow<List<CodingTask>> =
        tasks.observeTasks(projectId, ownerId).map { entries -> entries.map { it.toDomain() } }

    override suspend fun findTask(taskId: String, ownerId: String): CodingTask? =
        tasks.findTask(taskId, ownerId)?.toDomain()

    override suspend fun createTask(task: CodingTask) {
        tasks.insert(task.toEntity())
    }

    override suspend fun updateTask(task: CodingTask) {
        check(tasks.update(task.toEntity()) == 1) { "Coding task no longer exists." }
    }

    override suspend fun markInterruptedTasks(ownerId: String) {
        tasks.markInterrupted(ownerId, System.currentTimeMillis())
    }

    private fun CodingProjectEntity.toDomain() = CodingProject(
        id = id,
        ownerId = ownerId,
        name = name,
        description = description,
        type = runCatching { ProjectType.valueOf(projectType) }
            .getOrElse { throw IllegalStateException("Stored project type is unknown.") },
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun CodingTaskEntity.toDomain() = CodingTask(
        id = id,
        projectId = projectId,
        ownerId = ownerId,
        request = request,
        status = runCatching { CodingTaskStatus.valueOf(status) }
            .getOrElse { throw IllegalStateException("Stored coding task status is unknown.") },
        plan = plan,
        result = result,
        error = error,
        filesWritten = filesWritten,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private fun CodingTask.toEntity() = CodingTaskEntity(
        id = id,
        projectId = projectId,
        ownerId = ownerId,
        request = request,
        status = status.name,
        plan = plan,
        result = result,
        error = error,
        filesWritten = filesWritten,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    private companion object {
        const val MAX_OWNER_ID_LENGTH = 160
        const val MAX_PROJECT_NAME_LENGTH = 80
        const val MAX_DESCRIPTION_LENGTH = 2_000
    }
}
