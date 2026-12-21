package ai.reality.agent.domain.coding

import kotlinx.coroutines.CancellationException

data class CodingToolResult(
    val message: String,
    val filesWritten: Int = 0,
    val findings: List<String> = emptyList(),
    val clarification: String? = null,
)

class CodingToolRegistry(private val fileStore: ProjectFileStore) {
    suspend fun execute(projectId: String, call: CodingToolCall): CodingToolResult =
        when (call) {
            is CodingToolCall.CreatePlan -> CodingToolResult(
                message = call.summary,
                findings = call.tasks,
            )
            is CodingToolCall.WriteFiles -> CodingToolResult(
                message = "Project files written to the private workspace.",
                filesWritten = write(projectId, call.files),
            )
            is CodingToolCall.RequestClarification -> CodingToolResult(
                message = "The task needs one essential detail before files can be generated.",
                clarification = call.question,
            )
            is CodingToolCall.ReviewFiles -> CodingToolResult(
                message = "Generated source files were reviewed.",
                filesWritten = write(projectId, call.corrections),
                findings = call.findings,
            )
        }

    private suspend fun write(projectId: String, files: List<GeneratedProjectFile>): Int {
        if (files.isEmpty()) return 0
        try {
            return fileStore.writeFiles(projectId, files).size
        } catch (cancelled: CancellationException) {
            throw cancelled
        }
    }
}
