package ai.reality.agent.domain.coding

import ai.reality.agent.domain.json.JsonValueParser
import ai.reality.agent.domain.model.ProjectType

sealed interface CodingToolCall {
    data class CreatePlan(val summary: String, val tasks: List<String>) : CodingToolCall
    data class WriteFiles(val files: List<GeneratedProjectFile>) : CodingToolCall
    data class RequestClarification(val question: String) : CodingToolCall
    data class ReviewFiles(val findings: List<String>, val corrections: List<GeneratedProjectFile>) : CodingToolCall
}

data class CodingAgentResponse(
    val calls: List<CodingToolCall>,
    val summary: String,
)

class CodingProtocolException(message: String) : Exception(message)

object CodingProtocolParser {
    fun parsePlanResponse(json: String): CodingAgentResponse {
        val root = parseObject(json)
        val summary = root.string("summary", MAX_SUMMARY_LENGTH).orEmpty()
        val rawCalls = root["tool_calls"] as? List<*>
            ?: throw CodingProtocolException("The coding provider did not return structured tool calls.")
        if (rawCalls.isEmpty() || rawCalls.size > MAX_TOOL_CALLS) {
            throw CodingProtocolException("The coding provider returned an unsupported number of tool calls.")
        }
        val calls = rawCalls.map { raw ->
            val call = raw as? Map<*, *> ?: throw CodingProtocolException("A tool call was not an object.")
            val name = call["name"] as? String ?: throw CodingProtocolException("A tool call is missing its name.")
            val arguments = call["arguments"] as? Map<*, *>
                ?: throw CodingProtocolException("A tool call is missing its arguments.")
            when (name) {
                "create_plan" -> CodingToolCall.CreatePlan(
                    summary = arguments.string("summary", MAX_SUMMARY_LENGTH)
                        ?: throw CodingProtocolException("The plan summary is required."),
                    tasks = arguments.stringList("tasks", MAX_PLAN_TASKS, MAX_TASK_LENGTH)
                        .also { if (it.isEmpty()) throw CodingProtocolException("The plan must include tasks.") },
                )
                "write_files" -> CodingToolCall.WriteFiles(arguments.files())
                "request_clarification" -> CodingToolCall.RequestClarification(
                    arguments.string("question", MAX_QUESTION_LENGTH)
                        ?: throw CodingProtocolException("The clarification question is required."),
                )
                else -> throw CodingProtocolException("The coding provider requested an unregistered tool.")
            }
        }
        val clarifications = calls.filterIsInstance<CodingToolCall.RequestClarification>()
        if (clarifications.isNotEmpty() && (calls.size != 1 || clarifications.size != 1)) {
            throw CodingProtocolException("A clarification request cannot be combined with file operations.")
        }
        if (clarifications.isEmpty()) {
            requireExactlyOne<CodingToolCall.CreatePlan>(calls, "create_plan")
            requireExactlyOne<CodingToolCall.WriteFiles>(calls, "write_files")
        }
        return CodingAgentResponse(calls, summary)
    }

    fun parseReviewResponse(json: String): CodingToolCall.ReviewFiles {
        val root = parseObject(json)
        val calls = root["tool_calls"] as? List<*>
            ?: throw CodingProtocolException("The coding provider did not return review tool calls.")
        if (calls.size != 1) throw CodingProtocolException("The review must contain exactly one tool call.")
        val call = calls.single() as? Map<*, *> ?: throw CodingProtocolException("The review tool call was not an object.")
        if (call["name"] != "review_files") {
            throw CodingProtocolException("The coding provider requested an unregistered review tool.")
        }
        val args = call["arguments"] as? Map<*, *>
            ?: throw CodingProtocolException("The review tool call is missing its arguments.")
        return CodingToolCall.ReviewFiles(
            findings = args.stringList("findings", MAX_FINDINGS, MAX_FINDING_LENGTH),
            corrections = args.files(allowEmpty = true),
        )
    }

    private fun parseObject(json: String): Map<*, *> =
        try {
            JsonValueParser.parse(json) as? Map<*, *>
                ?: throw CodingProtocolException("The coding provider response must be a JSON object.")
        } catch (exception: CodingProtocolException) {
            throw exception
        } catch (_: Exception) {
            throw CodingProtocolException("The coding provider returned invalid structured JSON.")
        }

    private fun Map<*, *>.string(key: String, maxLength: Int): String? =
        (this[key] as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length <= maxLength }
            ?: if (this[key] == null) null else throw CodingProtocolException("Invalid '$key' value in tool call.")

    private fun Map<*, *>.stringList(key: String, maxItems: Int, maxLength: Int): List<String> {
        val list = this[key] as? List<*> ?: throw CodingProtocolException("The '$key' tool argument must be a list.")
        if (list.size > maxItems) throw CodingProtocolException("The '$key' list exceeds its limit.")
        return list.map { item ->
            (item as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length <= maxLength }
                ?: throw CodingProtocolException("The '$key' list contains an invalid entry.")
        }
    }

    private fun Map<*, *>.files(allowEmpty: Boolean = false): List<GeneratedProjectFile> {
        val list = this["files"] as? List<*> ?: throw CodingProtocolException("The files argument must be a list.")
        if (list.size > MAX_FILES) throw CodingProtocolException("The coding provider returned too many files.")
        if (!allowEmpty && list.isEmpty()) throw CodingProtocolException("The coding provider returned no project files.")
        var totalCharacters = 0
        val paths = mutableSetOf<String>()
        return list.map { raw ->
            val entry = raw as? Map<*, *> ?: throw CodingProtocolException("A generated file was not an object.")
            val path = (entry["path"] as? String)?.trim()
                ?: throw CodingProtocolException("A generated file is missing its path.")
            val content = entry["content"] as? String
                ?: throw CodingProtocolException("A generated file is missing its content.")
            if (path.length > MAX_PATH_LENGTH || content.length > MAX_FILE_CHARACTERS) {
                throw CodingProtocolException("A generated project file exceeds the configured size limit.")
            }
            if (!paths.add(path)) throw CodingProtocolException("The coding provider returned a duplicate file path.")
            totalCharacters += content.length
            if (totalCharacters > MAX_TOTAL_CHARACTERS) {
                throw CodingProtocolException("The generated project exceeds the response size limit.")
            }
            GeneratedProjectFile(path, content)
        }
    }

    private inline fun <reified T : CodingToolCall> requireExactlyOne(calls: List<CodingToolCall>, name: String) {
        if (calls.count { it is T } != 1) {
            throw CodingProtocolException("The coding provider must request exactly one $name tool call.")
        }
    }

    private const val MAX_TOOL_CALLS = 3
    private const val MAX_FILES = 50
    private const val MAX_FILE_CHARACTERS = 40_000
    private const val MAX_TOTAL_CHARACTERS = 40_000
    private const val MAX_PATH_LENGTH = 240
    private const val MAX_PLAN_TASKS = 12
    private const val MAX_TASK_LENGTH = 240
    private const val MAX_SUMMARY_LENGTH = 1_000
    private const val MAX_QUESTION_LENGTH = 500
    private const val MAX_FINDINGS = 30
    private const val MAX_FINDING_LENGTH = 1_000
}

object CodingAgentPrompt {
    fun planning(projectName: String, type: ProjectType, request: String, knownFiles: List<String>): String =
        """
        You are the REALITY AI AGENT coding assistant. Understand the user's request in Hindi, English, or Hinglish.
        Project: $projectName. Selected type: ${type.label}. Recommended stack: ${type.stack}.
        Existing project paths (do not repeat unchanged files): ${knownFiles.take(100).joinToString(", ")}
        User request:
        $request

        Return ONLY a JSON object with "summary" and "tool_calls". Allowed calls:
        {"name":"create_plan","arguments":{"summary":"...","tasks":["..."]}}
        {"name":"write_files","arguments":{"files":[{"path":"relative/path","content":"complete source text"}]}}
        Or, only if essential details are missing:
        {"name":"request_clarification","arguments":{"question":"one concise question"}}
        Include exactly one create_plan and one write_files call unless requesting clarification.
        Generate real, coherent, runnable-intent source files for the selected stack. Do not claim they were compiled.
        Do not include markdown fences. Never return shell commands, credentials, or executable tool names other than those listed.
        Keep the implementation focused and include README instructions where useful.
        """.trimIndent()

    fun review(projectName: String, type: ProjectType, manifest: String, fileContents: String): String =
        """
        Review the actual generated source files for $projectName (${type.label}, ${type.stack}).
        Check for obvious correctness, security, and missing-entrypoint issues. You cannot compile or execute this project.
        File inventory: $manifest
        Bounded source excerpts:
        $fileContents

        Return ONLY {"tool_calls":[{"name":"review_files","arguments":{
          "findings":["specific issue or honest limitation"],
          "files":[{"path":"relative/path","content":"complete corrected file"}]
        }}]}. Use an empty files array when no correction is needed. Never provide shell commands.
        """.trimIndent()
}
