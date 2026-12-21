package ai.reality.agent.domain.coding

import ai.reality.agent.domain.model.ProjectType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodingProtocolParserTest {
    @Test
    fun acceptsPlanAndValidatedFileWriteCalls() {
        val response = CodingProtocolParser.parsePlanResponse(
            """
            {
              "summary":"Create a small Hindi-friendly app",
              "tool_calls":[
                {"name":"create_plan","arguments":{"summary":"Plan","tasks":["Add UI","Add tests"]}},
                {"name":"write_files","arguments":{"files":[
                  {"path":"src/main.py","content":"print('namaste')"}
                ]}}
              ]
            }
            """.trimIndent(),
        )

        assertEquals(2, response.calls.size)
        assertEquals(2, (response.calls.first() as CodingToolCall.CreatePlan).tasks.size)
        assertEquals("src/main.py", (response.calls.last() as CodingToolCall.WriteFiles).files.single().path)
    }

    @Test
    fun rejectsUnregisteredExecutionToolsAndMissingFileCalls() {
        val arbitraryCommand = """
            {"tool_calls":[{"name":"run_shell","arguments":{"command":"rm -rf /"}}]}
        """.trimIndent()
        val missingWriter = """
            {"tool_calls":[{"name":"create_plan","arguments":{"summary":"Plan","tasks":["Create app"]}}]}
        """.trimIndent()

        assertTrue(runCatching { CodingProtocolParser.parsePlanResponse(arbitraryCommand) }.isFailure)
        assertTrue(runCatching { CodingProtocolParser.parsePlanResponse(missingWriter) }.isFailure)
    }

    @Test
    fun asksForOnlyOneEssentialClarification() {
        val response = CodingProtocolParser.parsePlanResponse(
            """{"tool_calls":[{"name":"request_clarification","arguments":{"question":"Which platform should this target?"}}]}""",
        )

        assertEquals("Which platform should this target?", (response.calls.single() as CodingToolCall.RequestClarification).question)
    }

    @Test
    fun promptNamesHindiEnglishAndHinglishAndTheSelectedStack() {
        val prompt = CodingAgentPrompt.planning("Game", ProjectType.GAME_2D, "मुझे गेम चाहिए", emptyList())
        assertTrue(prompt.contains("Hindi, English, or Hinglish"))
        assertTrue(prompt.contains(ProjectType.GAME_2D.stack))
        assertTrue(prompt.contains("Never return shell commands"))
    }
}
