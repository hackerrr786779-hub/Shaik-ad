package ai.reality.agent.domain.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentConsentGateTest {
    private val gate = AgentConsentGate()

    @Test
    fun readOnlyCallCanProceedWithoutExtraConfirmation() {
        val call = AgentToolCall("read-1", "read_file", mapOf("path" to "notes.txt"))
        val result = gate.evaluate(call, AgentExecutionContext(emptySet(), emptySet()))
        assertEquals(AgentExecutionDecision.Ready(call), result)
    }

    @Test
    fun missingOsPermissionBlocksExecution() {
        val call = AgentToolCall(
            "mic-1",
            "start_microphone",
            emptyMap(),
            requiredPermissions = setOf("android.permission.RECORD_AUDIO"),
        )
        val result = gate.evaluate(call, AgentExecutionContext(emptySet(), emptySet()))
        assertTrue(result is AgentExecutionDecision.NeedsPermissions)
        assertEquals(
            setOf("android.permission.RECORD_AUDIO"),
            (result as AgentExecutionDecision.NeedsPermissions).permissions,
        )
    }

    @Test
    fun externalActionRequiresExplicitConfirmation() {
        val call = AgentToolCall(
            "send-1",
            "send_message",
            mapOf("recipient" to "contact"),
            risk = ToolRisk.EXTERNAL_OR_DESTRUCTIVE,
        )
        val result = gate.evaluate(call, AgentExecutionContext(emptySet(), emptySet()))
        assertEquals(AgentExecutionDecision.NeedsConfirmation(call), result)
    }

    @Test
    fun confirmedExternalActionCanProceed() {
        val call = AgentToolCall(
            "publish-1",
            "publish_post",
            mapOf("visibility" to "public"),
            risk = ToolRisk.EXTERNAL_OR_DESTRUCTIVE,
        )
        val result = gate.evaluate(call, AgentExecutionContext(emptySet(), setOf("publish-1")))
        assertEquals(AgentExecutionDecision.Ready(call), result)
    }

    @Test
    fun deniedActionNeverProceedsEvenIfPreviouslyConfirmed() {
        val call = AgentToolCall(
            "delete-1",
            "delete_file",
            mapOf("path" to "important.txt"),
            risk = ToolRisk.EXTERNAL_OR_DESTRUCTIVE,
        )
        val result = gate.evaluate(
            call,
            AgentExecutionContext(emptySet(), setOf("delete-1"), setOf("delete-1")),
        )
        assertEquals(AgentExecutionDecision.Rejected("The user denied this action."), result)
    }
}
