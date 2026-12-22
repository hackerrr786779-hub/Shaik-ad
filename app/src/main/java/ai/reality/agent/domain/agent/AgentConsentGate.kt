package ai.reality.agent.domain.agent

/**
 * Consent-first execution boundary for agent tools.
 *
 * A model may propose a tool call, but it cannot grant permissions or confirm
 * an action. The host app must obtain runtime permissions and explicit user
 * confirmation before invoking the executor.
 */
enum class ToolRisk {
    READ_ONLY,
    REVERSIBLE,
    EXTERNAL_OR_DESTRUCTIVE,
}

data class AgentToolCall(
    val id: String,
    val tool: String,
    val arguments: Map<String, String>,
    val requiredPermissions: Set<String> = emptySet(),
    val risk: ToolRisk = ToolRisk.READ_ONLY,
) {
    init {
        require(id.isNotBlank()) { "Tool call ID is required." }
        require(tool.isNotBlank()) { "Tool name is required." }
        require(arguments.keys.none { it.isBlank() }) { "Argument names cannot be blank." }
    }
}

sealed interface AgentExecutionDecision {
    data class Ready(val call: AgentToolCall) : AgentExecutionDecision
    data class NeedsPermissions(val permissions: Set<String>) : AgentExecutionDecision
    data class NeedsConfirmation(val call: AgentToolCall) : AgentExecutionDecision
    data class Rejected(val reason: String) : AgentExecutionDecision
}

data class AgentExecutionContext(
    val grantedPermissions: Set<String>,
    val confirmedCallIds: Set<String>,
    val deniedCallIds: Set<String> = emptySet(),
)

/**
 * Pure policy gate. It performs no device action and never treats model output
 * as user consent. The Android host is responsible for showing a clear prompt,
 * requesting OS permissions, and passing the resulting context back here.
 */
class AgentConsentGate {
    fun evaluate(
        call: AgentToolCall,
        context: AgentExecutionContext,
    ): AgentExecutionDecision {
        if (call.id in context.deniedCallIds) {
            return AgentExecutionDecision.Rejected("The user denied this action.")
        }

        val missing = call.requiredPermissions - context.grantedPermissions
        if (missing.isNotEmpty()) {
            return AgentExecutionDecision.NeedsPermissions(missing)
        }

        val requiresConfirmation = call.risk == ToolRisk.EXTERNAL_OR_DESTRUCTIVE
        if (requiresConfirmation && call.id !in context.confirmedCallIds) {
            return AgentExecutionDecision.NeedsConfirmation(call)
        }

        return AgentExecutionDecision.Ready(call)
    }
}
