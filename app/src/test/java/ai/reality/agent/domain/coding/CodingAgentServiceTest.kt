package ai.reality.agent.domain.coding

import ai.reality.agent.domain.chat.AiProvider
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.AiResponseFormat
import ai.reality.agent.domain.model.BuildStatus
import ai.reality.agent.domain.model.CodingProject
import ai.reality.agent.domain.model.CodingTask
import ai.reality.agent.domain.model.CodingTaskStatus
import ai.reality.agent.domain.model.ProjectType
import ai.reality.agent.data.workspace.FileProjectFileStore
import ai.reality.agent.data.workspace.StarterTemplateCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.UUID

class CodingAgentServiceTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun generatesFilesReviewsThemAndReportsThatNoBuildWasRun() = runBlocking {
        val id = UUID.randomUUID().toString()
        val project = CodingProject(id, "local-device", "Starter", "", ProjectType.PYTHON, 1, 1)
        val projects = FakeProjectRepository(project)
        val tasks = FakeTaskRepository()
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val responses = ArrayDeque(
            listOf(
                """
                {"summary":"Added the requested Python entry point.","tool_calls":[
                  {"name":"create_plan","arguments":{"summary":"Implement a small starter","tasks":["Create the module","Add input validation"]}},
                  {"name":"write_files","arguments":{"files":[{"path":"src/main.py","content":"def main():\n    print('hello')"}]}}
                ]}
                """.trimIndent(),
                """{"tool_calls":[{"name":"review_files","arguments":{"findings":["Review completed."],"files":[]}}]}""",
            ),
        )
        var providerCalls = 0
        val requests = mutableListOf<AiRequest>()
        val service = service(projects, tasks, fileStore, AiProvider { request ->
            providerCalls++
            requests += request
            responses.removeFirst()
        })

        val result = service.runTask(id, "Add a Python entry point")

        assertEquals(CodingTaskStatus.COMPLETED, result.status)
        assertEquals(2, providerCalls)
        assertTrue(requests.all { it.responseFormat == AiResponseFormat.JSON_OBJECT })
        assertEquals("def main():\n    print('hello')", fileStore.readFile(id, "src/main.py"))
        assertTrue(result.plan.contains("Implement a small starter"))
        assertTrue(result.result.orEmpty().contains("not been compiled or run"))
        assertEquals(BuildStatus.UNAVAILABLE, service.buildAndTest(id).status)
        assertEquals(CodingTaskStatus.COMPLETED, tasks.findTask(result.id, "local-device")?.status)
    }

    @Test
    fun malformedProviderToolOutputFailsWithoutWritingFiles() = runBlocking {
        val id = UUID.randomUUID().toString()
        val project = CodingProject(id, "local-device", "Starter", "", ProjectType.PYTHON, 1, 1)
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val tasks = FakeTaskRepository()
        val service = service(FakeProjectRepository(project), tasks, fileStore, AiProvider {
            """{"tool_calls":[{"name":"run_shell","arguments":{"command":"echo unsafe"}}]}"""
        })

        val result = service.runTask(id, "Make a feature")

        assertEquals(CodingTaskStatus.FAILED, result.status)
        assertTrue(fileStore.listFiles(id).isEmpty())
        assertTrue(result.error.orEmpty().contains("unregistered tool"))
    }

    @Test
    fun resumeAfterClarificationAppendsAnswerAndContinues() = runBlocking {
        val id = UUID.randomUUID().toString()
        val project = CodingProject(id, "local-device", "Starter", "", ProjectType.PYTHON, 1, 1)
        val tasks = FakeTaskRepository()
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val responses = ArrayDeque(
            listOf(
                """{"tool_calls":[{"name":"request_clarification","arguments":{"question":"Which login method should be used?"}}]}""",
                """
                {"tool_calls":[
                  {"name":"create_plan","arguments":{"summary":"Use email login","tasks":["Add login module"]}},
                  {"name":"write_files","arguments":{"files":[{"path":"src/auth.py","content":"def login(): return True"}]}}
                ]}
                """.trimIndent(),
                """{"tool_calls":[{"name":"review_files","arguments":{"findings":[],"files":[]}}]}""",
            ),
        )
        val service = service(FakeProjectRepository(project), tasks, fileStore, AiProvider { responses.removeFirst() })

        val waiting = service.runTask(id, "Add account sign-in")
        val completed = service.runTask(id, "Email and password", waiting.id)

        assertEquals(CodingTaskStatus.WAITING_FOR_INPUT, waiting.status)
        assertEquals(CodingTaskStatus.COMPLETED, completed.status)
        assertTrue(completed.request.contains("Email and password"))
        assertEquals("def login(): return True", fileStore.readFile(id, "src/auth.py"))
    }

    @Test
    fun createsStarterProjectFilesWithoutCallingAnAiProvider() = runBlocking {
        val id = UUID.randomUUID().toString()
        val project = CodingProject(id, "local-device", "Starter", "", ProjectType.PYTHON, 1, 1)
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val service = service(
            FakeProjectRepository(project),
            FakeTaskRepository(),
            fileStore,
            AiProvider { error("Project templates must not require a provider.") },
        )

        service.createProject(project.name, project.description, project.type)

        assertTrue(fileStore.readFile(id, "src/main.py").contains("Your Python project is ready."))
        assertTrue(fileStore.listFiles(id).any { it.path == "tests/test_main.py" })
    }

    @Test
    fun doesNotReadOrWriteProjectsOwnedByAnotherUser() = runBlocking {
        val id = UUID.randomUUID().toString()
        val foreignProject = CodingProject(id, "another-device", "Private", "", ProjectType.PYTHON, 1, 1)
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val service = service(
            FakeProjectRepository(foreignProject),
            FakeTaskRepository(),
            fileStore,
            AiProvider { error("Foreign project provider must not run.") },
        )

        val result = runCatching { service.runTask(id, "Read this project") }

        assertTrue(result.isFailure)
        assertTrue(fileStore.listFiles(id).isEmpty())
    }

    @Test
    fun cancellationIsPersistedSoTheTaskCanBeResumedAfterward() = runBlocking {
        val id = UUID.randomUUID().toString()
        val project = CodingProject(id, "local-device", "Starter", "", ProjectType.PYTHON, 1, 1)
        val tasks = FakeTaskRepository()
        val fileStore = FileProjectFileStore(temporaryFolder.root)
        val providerStarted = CompletableDeferred<Unit>()
        val service = service(FakeProjectRepository(project), tasks, fileStore, AiProvider {
            providerStarted.complete(Unit)
            awaitCancellation()
        })
        val job = launch { service.runTask(id, "Add a feature") }

        providerStarted.await()
        job.cancelAndJoin()

        assertEquals(CodingTaskStatus.CANCELLED, tasks.allTasks().single().status)
        assertTrue(tasks.allTasks().single().error.orEmpty().contains("Resume"))
    }

    private fun service(
        projects: FakeProjectRepository,
        tasks: FakeTaskRepository,
        fileStore: ProjectFileStore,
        provider: AiProvider,
    ) = CodingAgentService(
        projects = projects,
        tasks = tasks,
        files = fileStore,
        starterProvider = StarterTemplateCatalog,
        provider = provider,
        tools = CodingToolRegistry(fileStore),
        buildWorker = UnavailableCodingBuildWorker(),
        userScope = LocalDeviceUserScope,
        nowMillis = { 100L },
    )

    private class FakeProjectRepository(private val project: CodingProject) : CodingProjectRepository {
        override fun observeProjects(ownerId: String): Flow<List<CodingProject>> = emptyFlow()
        override suspend fun findProject(projectId: String, ownerId: String): CodingProject? =
            project.takeIf { it.id == projectId && it.ownerId == ownerId }
        override suspend fun createProject(
            ownerId: String,
            name: String,
            description: String,
            type: ProjectType,
        ) = project
        override suspend fun touchProject(projectId: String, ownerId: String) = Unit
        override suspend fun deleteProject(projectId: String, ownerId: String) = Unit
    }

    private class FakeTaskRepository : CodingTaskRepository {
        private val entries = mutableMapOf<String, CodingTask>()
        fun allTasks(): List<CodingTask> = entries.values.toList()
        override fun observeTasks(projectId: String, ownerId: String): Flow<List<CodingTask>> = emptyFlow()
        override suspend fun findTask(taskId: String, ownerId: String) = entries[taskId]?.takeIf { it.ownerId == ownerId }
        override suspend fun createTask(task: CodingTask) {
            entries[task.id] = task
        }
        override suspend fun updateTask(task: CodingTask) {
            check(entries.containsKey(task.id))
            entries[task.id] = task
        }
        override suspend fun markInterruptedTasks(ownerId: String) = Unit
    }
}
