package ai.reality.agent.domain.coding

import ai.reality.agent.domain.chat.AiProvider
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.AiResponseFormat
import ai.reality.agent.domain.chat.AiTurn
import ai.reality.agent.domain.model.BuildReport
import ai.reality.agent.domain.model.BuildStatus
import ai.reality.agent.domain.model.CodingProject
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.CodingTaskStatus
import ai.reality.agent.domain.model.ProjectType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.util.UUID

class CodingAgentService(
    private val projects: CodingProjectRepository,
    private val tasks: CodingTaskRepository,
    private val files: ProjectFileStore,
    private val starterProvider: ProjectStarterProvider,
    private val provider: AiProvider,
    private val tools: CodingToolRegistry,
    private val buildWorker: CodingBuildWorker,
    private val userScope: UserScope,
    private val nowMillis: () -> Long = System::currentTimeMillis,
) {
    suspend fun createProject(name: String, description: String, type: ProjectType): CodingProject {
        val ownerId = userScope.currentUserId()
        val project = projects.createProject(ownerId, name, description, type)
        try {
            files.writeFiles(project.id, starterProvider.filesFor(type))
        } catch (cancelled: CancellationException) {
            rollbackProject(project.id, ownerId, cancelled)
            throw cancelled
        } catch (exception: Exception) {
            rollbackProject(project.id, ownerId, exception)
            throw exception
        }
        return project
    }

    suspend fun deleteProject(projectId: String) {
        val ownerId = userScope.currentUserId()
        requireProject(projectId, ownerId)
        files.deleteWorkspace(projectId)
        projects.deleteProject(projectId, ownerId)
    }

    suspend fun runTask(projectId: String, request: String, resumeTaskId: String? = null): CodingTask {
        val ownerId = userScope.currentUserId()
        val project = requireProject(projectId, ownerId)
        val normalized = request.trim()
        require(normalized.isNotEmpty() && normalized.length <= MAX_REQUEST_LENGTH) {
            "Describe the coding task in 1 to $MAX_REQUEST_LENGTH characters."
        }
        val existing = resumeTaskId?.let { tasks.findTask(it, ownerId) }
        require(existing == null || existing.projectId == projectId) { "This task does not belong to the selected project." }
        require(
            existing == null || existing.status in setOf(
                CodingTaskStatus.INTERRUPTED,
                CodingTaskStatus.CANCELLED,
                CodingTaskStatus.FAILED,
                CodingTaskStatus.WAITING_FOR_INPUT,
            ),
        ) { "This task cannot be resumed in its current state." }

        val now = nowMillis()
        val initialRequest = when (existing?.status) {
            CodingTaskStatus.WAITING_FOR_INPUT -> "${existing.request}\n\nAdditional details: $normalized"
            else -> existing?.request ?: normalized
        }
        require(initialRequest.length <= MAX_REQUEST_LENGTH) {
            "The original request and clarification together exceed the $MAX_REQUEST_LENGTH character limit."
        }
        var task = existing?.copy(
            request = initialRequest,
            status = CodingTaskStatus.PLANNING,
            error = null,
            result = null,
            filesWritten = 0,
            updatedAt = now,
        ) ?: CodingTask(
            id = UUID.randomUUID().toString(),
            projectId = projectId,
            ownerId = ownerId,
            request = initialRequest,
            status = CodingTaskStatus.PLANNING,
            plan = "",
            result = null,
            error = null,
            filesWritten = 0,
            createdAt = now,
            updatedAt = now,
        ).also { tasks.createTask(it) }
        if (existing != null) tasks.updateTask(task)

        try {
            val knownFiles = files.listFiles(projectId)
            val excerpts = relevantFileExcerpts(projectId, knownFiles, task.request)
            val response = provider.replyTo(
                AiRequest(
                    listOf(
                        AiTurn("system", SYSTEM_INSTRUCTIONS),
                        AiTurn(
                            "user",
                            CodingAgentPrompt.planning(
                                project.name,
                                project.type,
                                task.request,
                                knownFiles.map { it.path },
                            ) + "\n\nRelevant existing source excerpts:\n$excerpts",
                        ),
                    ),
                    responseFormat = AiResponseFormat.JSON_OBJECT,
                ),
            )
            val structured = CodingProtocolParser.parsePlanResponse(response)
            val clarification = structured.calls.filterIsInstance<CodingToolCall.RequestClarification>().singleOrNull()
            if (clarification != null) {
                task = task.copy(
                    status = CodingTaskStatus.WAITING_FOR_INPUT,
                    result = clarification.question,
                    updatedAt = nowMillis(),
                )
                tasks.updateTask(task)
                return task
            }

            val plan = structured.calls.filterIsInstance<CodingToolCall.CreatePlan>().single()
            task = task.copy(
                status = CodingTaskStatus.WRITING_FILES,
                plan = (listOf(plan.summary) + plan.tasks.mapIndexed { index, text -> "${index + 1}. $text" })
                    .joinToString("\n")
                    .take(MAX_PLAN_CHARACTERS),
                result = structured.summary.takeIf(String::isNotBlank),
                updatedAt = nowMillis(),
            )
            tasks.updateTask(task)

            val writeCall = structured.calls.filterIsInstance<CodingToolCall.WriteFiles>().single()
            val writeResult = tools.execute(projectId, writeCall)
            task = task.copy(filesWritten = task.filesWritten + writeResult.filesWritten, updatedAt = nowMillis())
            tasks.updateTask(task)

            task = task.copy(status = CodingTaskStatus.REVIEWING, updatedAt = nowMillis())
            tasks.updateTask(task)
            val reviewMessage = try {
                reviewGeneratedFiles(project, task.request, files.listFiles(projectId))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                "AI review was unavailable; generated files were saved but not AI-reviewed."
            }
            val inspection = inspectWorkspace(project, files.listFiles(projectId))
            task = task.copy(
                status = CodingTaskStatus.COMPLETED,
                result = listOfNotNull(
                    structured.summary.takeIf(String::isNotBlank),
                    reviewMessage,
                    inspection,
                    "No build worker is connected; generated code has not been compiled or run.",
                ).joinToString("\n"),
                updatedAt = nowMillis(),
            )
            tasks.updateTask(task)
            projects.touchProject(projectId, ownerId)
            return task
        } catch (cancelled: CancellationException) {
            withContext(NonCancellable) {
                try {
                    task = task.copy(
                        status = CodingTaskStatus.CANCELLED,
                        error = "Task cancelled. Resume it to retry safely.",
                        updatedAt = nowMillis(),
                    )
                    tasks.updateTask(task)
                } catch (persistenceFailure: Exception) {
                    cancelled.addSuppressed(persistenceFailure)
                }
            }
            throw cancelled
        } catch (exception: Exception) {
            task = task.copy(
                status = CodingTaskStatus.FAILED,
                error = exception.message?.take(MAX_ERROR_LENGTH) ?: "Coding task failed. Check provider settings and retry.",
                updatedAt = nowMillis(),
            )
            tasks.updateTask(task)
            return task
        }
    }

    suspend fun buildAndTest(projectId: String): BuildReport {
        val project = requireProject(projectId, userScope.currentUserId())
        return buildWorker.buildAndTest(project)
    }

    suspend fun export(projectId: String, output: java.io.OutputStream) {
        requireProject(projectId, userScope.currentUserId())
        files.exportWorkspace(projectId, output)
    }

    suspend fun cancelBuild(projectId: String): Boolean {
        requireProject(projectId, userScope.currentUserId())
        return buildWorker.cancel(projectId)
    }

    suspend fun markInterruptedTasks() {
        tasks.markInterruptedTasks(userScope.currentUserId())
    }

    private suspend fun requireProject(projectId: String, ownerId: String): CodingProject =
        projects.findProject(projectId, ownerId)
            ?: throw IllegalArgumentException("Project was not found in the current local user workspace.")

    private suspend fun rollbackProject(projectId: String, ownerId: String, original: Throwable) {
        try {
            withContext(NonCancellable) {
                files.deleteWorkspace(projectId)
                projects.deleteProject(projectId, ownerId)
            }
        } catch (cleanupFailure: Exception) {
            original.addSuppressed(cleanupFailure)
        }
    }

    private suspend fun reviewGeneratedFiles(
        project: CodingProject,
        request: String,
        inventory: List<ai.reality.agent.domain.model.ProjectFileInfo>,
    ): String {
        val codeFiles = inventory.filter { it.path.substringAfterLast('.', "").lowercase() in SOURCE_EXTENSIONS }
        val excerpts = relevantFileExcerpts(project.id, codeFiles, request, maxFiles = MAX_REVIEW_FILES)
        val response = provider.replyTo(
            AiRequest(
                listOf(
                    AiTurn("system", REVIEW_INSTRUCTIONS),
                    AiTurn(
                        "user",
                        CodingAgentPrompt.review(
                            project.name,
                            project.type,
                            inventory.joinToString("\n") { it.path },
                            excerpts,
                        ),
                    ),
                ),
                responseFormat = AiResponseFormat.JSON_OBJECT,
            ),
        )
        val review = CodingProtocolParser.parseReviewResponse(response)
        val fixes = tools.execute(project.id, review)
        val localFindings = review.findings.ifEmpty { listOf("No additional issues were identified by the configured provider.") }
        return (localFindings + "AI code review completed; ${fixes.filesWritten} correction files applied. " +
            "This is not a compiler or test result.").joinToString("\n")
    }

    private suspend fun relevantFileExcerpts(
        projectId: String,
        inventory: List<ai.reality.agent.domain.model.ProjectFileInfo>,
        request: String,
        maxFiles: Int = MAX_CONTEXT_FILES,
    ): String = withContext(Dispatchers.IO) {
        val terms = request.lowercase().split(Regex("[^\\p{L}\\p{N}_]+")).filter { it.length >= 3 }.toSet()
        val selected = inventory
            .filter { it.path.substringAfterLast('.', "").lowercase() in SOURCE_EXTENSIONS }
            .sortedByDescending { file ->
                val path = file.path.lowercase()
                terms.count { it in path }
            }
            .take(maxFiles)
        var remaining = MAX_CONTEXT_CHARACTERS
        selected.mapNotNull { file ->
            if (remaining <= 0 || file.sizeBytes > MAX_CONTEXT_FILE_BYTES) return@mapNotNull null
            val content = files.readFile(projectId, file.path)
            val excerpt = content.take(minOf(MAX_CONTEXT_FILE_CHARACTERS, remaining))
            remaining -= excerpt.length
            "----- ${file.path} -----\n$excerpt"
        }.joinToString("\n\n")
    }

    private fun inspectWorkspace(project: CodingProject, inventory: List<ai.reality.agent.domain.model.ProjectFileInfo>): String {
        val sourceCount = inventory.count { it.path.substringAfterLast('.', "").lowercase() in SOURCE_EXTENSIONS }
        val entryPointFound = when (project.type) {
            ai.reality.agent.domain.model.ProjectType.ANDROID_APP -> inventory.any { it.path.endsWith("MainActivity.kt") } &&
                inventory.any { it.path.endsWith("AndroidManifest.xml") }
            ai.reality.agent.domain.model.ProjectType.KOTLIN -> inventory.any { it.path.endsWith(".kt") }
            ai.reality.agent.domain.model.ProjectType.JAVA -> inventory.any { it.path.endsWith(".java") }
            ai.reality.agent.domain.model.ProjectType.WEB_APP,
            ai.reality.agent.domain.model.ProjectType.HTML_CSS_JS,
            ai.reality.agent.domain.model.ProjectType.GAME_2D -> inventory.any { it.path == "index.html" }
            ai.reality.agent.domain.model.ProjectType.PYTHON,
            ai.reality.agent.domain.model.ProjectType.GENERAL -> inventory.any { it.path.endsWith(".py") }
        }
        return buildString {
            append("Local workspace inspection: ${inventory.size} files, $sourceCount recognized source files.")
            if (!entryPointFound) append(" No expected starter entry point was found.")
        }
    }

    private companion object {
        const val MAX_REQUEST_LENGTH = 4_000
        const val MAX_PLAN_CHARACTERS = 4_000
        const val MAX_ERROR_LENGTH = 1_000
        const val MAX_CONTEXT_FILES = 4
        const val MAX_REVIEW_FILES = 5
        const val MAX_CONTEXT_CHARACTERS = 16_000
        const val MAX_CONTEXT_FILE_CHARACTERS = 4_000
        const val MAX_CONTEXT_FILE_BYTES = 131_072L
        val SOURCE_EXTENSIONS = setOf("kt", "java", "py", "js", "ts", "html", "css", "xml", "json")
        const val SYSTEM_INSTRUCTIONS =
            "Follow the strict JSON tool protocol in the user message. Use only registered tools. No shell execution."
        const val REVIEW_INSTRUCTIONS =
            "Inspect generated source only using the required JSON review_files protocol. No shell execution."
    }
}

class UnavailableCodingBuildWorker : CodingBuildWorker {
    override suspend fun buildAndTest(project: CodingProject) = BuildReport(
        status = BuildStatus.UNAVAILABLE,
        message = "No isolated build worker is configured. The project was not compiled or executed.",
    )

    override suspend fun cancel(projectId: String): Boolean = false
}

class UnavailableGitIntegration : GitIntegration {
    override suspend fun status(projectId: String) =
        "Git integration is not configured for this local project workspace."

    override suspend fun commit(projectId: String, message: String) =
        "Git commit unavailable: no repository backend is connected."
}
