package ai.reality.agent.domain.coding

import ai.reality.agent.domain.model.CodingProject
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.ProjectFileInfo
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.flow.Flow
import java.io.OutputStream

interface CodingProjectRepository {
    fun observeProjects(ownerId: String): Flow<List<CodingProject>>
    suspend fun findProject(projectId: String, ownerId: String): CodingProject?
    suspend fun createProject(ownerId: String, name: String, description: String, type: ProjectType): CodingProject
    suspend fun touchProject(projectId: String, ownerId: String)
    suspend fun deleteProject(projectId: String, ownerId: String)
}

interface CodingTaskRepository {
    fun observeTasks(projectId: String, ownerId: String): Flow<List<CodingTask>>
    suspend fun findTask(taskId: String, ownerId: String): CodingTask?
    suspend fun createTask(task: CodingTask)
    suspend fun updateTask(task: CodingTask)
    suspend fun markInterruptedTasks(ownerId: String)
}

interface ProjectFileStore {
    suspend fun listFiles(projectId: String): List<ProjectFileInfo>
    suspend fun readFile(projectId: String, path: String): String
    suspend fun writeFiles(projectId: String, files: List<GeneratedProjectFile>): List<ProjectFileInfo>
    suspend fun deleteFile(projectId: String, path: String)
    suspend fun deleteWorkspace(projectId: String)
    suspend fun exportWorkspace(projectId: String, output: OutputStream)
}

data class GeneratedProjectFile(val path: String, val content: String)

fun interface ProjectStarterProvider {
    fun filesFor(type: ai.reality.agent.domain.model.ProjectType): List<GeneratedProjectFile>
}

fun interface UserScope {
    fun currentUserId(): String
}

object LocalDeviceUserScope : UserScope {
    override fun currentUserId(): String = "local-device"
}

interface CodingBuildWorker {
    suspend fun buildAndTest(project: CodingProject): ai.reality.agent.domain.model.BuildReport
    suspend fun cancel(projectId: String): Boolean
}

interface GitIntegration {
    suspend fun status(projectId: String): String
    suspend fun commit(projectId: String, message: String): String
}
