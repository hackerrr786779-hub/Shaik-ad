package ai.reality.agent.domain.task

import ai.reality.agent.domain.model.ActionKind
import ai.reality.agent.domain.model.TaskRequest
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeActionRegistryTest {
    private val registry = SafeActionRegistry { FIXED_NOW }

    @Test
    fun onlyAllowsHttpWebsitesWithoutEmbeddedCredentials() {
        assertTrue(
            registry.validate(
                TaskRequest("website_1", ActionKind.OPEN_WEBSITE, mapOf("url" to "https://example.com/path")),
            ).parameters.getValue("url").startsWith("https://"),
        )
        assertInvalid(ActionKind.OPEN_WEBSITE, mapOf("url" to "javascript:alert(1)"))
        assertInvalid(ActionKind.OPEN_WEBSITE, mapOf("url" to "https://user:pass@example.com"))
        assertInvalid(ActionKind.OPEN_WEBSITE, mapOf("url" to "//example.com"))
        assertInvalid(ActionKind.OPEN_WEBSITE, mapOf("url" to "https://example.com/${"a".repeat(2_050)}"))
    }

    @Test
    fun reminderRequiresFutureTimeAndExplicitConfirmation() {
        val request = reminderRequest(FIXED_NOW + 120_000)
        val prepared = registry.validate(request)
        assertTrue(prepared.requiresConfirmation)

        val engine = TaskEngine(FakeTasks(), registry, { "scheduled" }) { FIXED_NOW }
        val result = runCatching { kotlinx.coroutines.runBlocking { engine.execute(request, confirmed = false) } }
        assertTrue(result.isFailure)
    }

    @Test
    fun completedTaskIsNotExecutedTwice() = kotlinx.coroutines.runBlocking {
        val tasks = FakeTasks()
        var executionCount = 0
        val engine = TaskEngine(tasks, registry, {
            executionCount++
            "Opened website."
        }) { FIXED_NOW }
        val request = TaskRequest("website_once", ActionKind.OPEN_WEBSITE, mapOf("url" to "https://example.com"))

        engine.execute(request, confirmed = false)
        engine.execute(request, confirmed = false)

        assertTrue(executionCount == 1)
    }

    @Test
    fun failedActionIsRecordedAndCanBeRetried() = kotlinx.coroutines.runBlocking {
        val tasks = FakeTasks()
        var attempts = 0
        val engine = TaskEngine(tasks, registry, {
            attempts++
            if (attempts == 1) error("private executor details")
            "Opened website."
        }) { FIXED_NOW }
        val request = TaskRequest("website_retry", ActionKind.OPEN_WEBSITE, mapOf("url" to "https://example.com"))

        val failed = engine.execute(request, confirmed = false)
        val retried = engine.execute(request, confirmed = false)

        assertTrue(failed.state == ai.reality.agent.domain.model.TaskState.FAILED)
        assertTrue(failed.result.orEmpty().contains("could not be completed"))
        assertTrue(!failed.result.orEmpty().contains("private executor details"))
        assertTrue(retried.state == ai.reality.agent.domain.model.TaskState.COMPLETED)
        assertTrue(attempts == 2)
    }

    private fun assertInvalid(kind: ActionKind, parameters: Map<String, String>) {
        val result = runCatching {
            registry.validate(TaskRequest("invalid_1", kind, parameters))
        }
        assertTrue(result.isFailure)
    }

    private fun reminderRequest(at: Long) = TaskRequest(
        "reminder_1",
        ActionKind.CREATE_REMINDER,
        mapOf("title" to "Test reminder", "atEpochMillis" to at.toString()),
    )

    private class FakeTasks : TaskRepository {
        private val entries = mutableMapOf<String, ai.reality.agent.domain.model.AssistantTask>()
        override suspend fun find(id: String) = entries[id]
        override suspend fun create(task: ai.reality.agent.domain.model.AssistantTask) {
            entries.putIfAbsent(task.id, task)
        }
        override suspend fun setState(
            id: String,
            state: ai.reality.agent.domain.model.TaskState,
            result: String?,
        ) {
            entries[id]?.let { entries[id] = it.copy(state = state, result = result) }
        }
    }

    private companion object {
        const val FIXED_NOW = 1_800_000_000_000L
    }
}
