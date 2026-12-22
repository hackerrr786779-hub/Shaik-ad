package ai.reality.agent.domain.agent

/**
 * Capability-first model routing primitives.
 *
 * Provider names and model IDs are user/configuration supplied. This registry never
 * assumes that a model supports a capability merely because of its vendor or name.
 */
enum class AgentCapability {
    CHAT,
    REASONING,
    TOOL_CALLING,
    CODE_GENERATION,
    CODE_REVIEW,
    IMAGE_UNDERSTANDING,
    IMAGE_GENERATION,
    IMAGE_EDITING,
    VIDEO_GENERATION,
    VIDEO_EDITING,
    SPEECH_TO_TEXT,
    TEXT_TO_SPEECH,
    REAL_TIME_VOICE,
    WEB_RESEARCH,
}

enum class ProviderTransport {
    OPENAI_COMPATIBLE_CHAT,
    DEVICE_SPEECH_RECOGNIZER,
    DEVICE_TEXT_TO_SPEECH,
    LOCAL_ENGINE,
}

data class ModelEndpoint(
    val providerId: String,
    val modelId: String,
    val transport: ProviderTransport,
    val capabilities: Set<AgentCapability>,
    val enabled: Boolean = true,
    val configured: Boolean = false,
    val supportsStructuredOutput: Boolean = false,
    val supportsStreaming: Boolean = false,
    val supportsImageInput: Boolean = false,
    val estimatedCostMicrosPerRequest: Long? = null,
    val estimatedLatencyMillis: Long? = null,
) {
    init {
        require(providerId.isNotBlank()) { "Provider ID is required." }
        require(modelId.isNotBlank()) { "Model ID is required." }
        require(estimatedCostMicrosPerRequest == null || estimatedCostMicrosPerRequest >= 0) {
            "Estimated cost cannot be negative."
        }
        require(estimatedLatencyMillis == null || estimatedLatencyMillis >= 0) {
            "Estimated latency cannot be negative."
        }
        require(!supportsImageInput || AgentCapability.IMAGE_UNDERSTANDING in capabilities) {
            "Image input requires the image-understanding capability."
        }
    }
}

data class RoutingPolicy(
    val allowUnconfiguredLocal: Boolean = true,
    val requireStructuredOutput: Boolean = false,
    val requireStreaming: Boolean = false,
    val requireImageInput: Boolean = false,
    val maxEstimatedCostMicros: Long? = null,
    val maxEstimatedLatencyMillis: Long? = null,
)

sealed interface RouteDecision {
    data class Selected(val endpoint: ModelEndpoint) : RouteDecision
    data class Unavailable(val capability: AgentCapability, val reasons: List<String>) : RouteDecision
}

/**
 * Selects only explicitly registered, enabled endpoints that advertise the requested
 * capability. Unknown cost/latency is not treated as free or fast when a limit is set.
 */
class CapabilityModelRouter {
    fun route(
        capability: AgentCapability,
        endpoints: List<ModelEndpoint>,
        policy: RoutingPolicy = RoutingPolicy(),
    ): RouteDecision {
        val candidates = endpoints.filter { it.enabled && capability in it.capabilities }
        if (candidates.isEmpty()) {
            return RouteDecision.Unavailable(capability, listOf("No enabled endpoint advertises this capability."))
        }

        val rejected = mutableListOf<String>()
        val eligible = candidates.filter { endpoint ->
            val reasons = buildList {
                if (!endpoint.configured &&
                    !(policy.allowUnconfiguredLocal && endpoint.transport == ProviderTransport.LOCAL_ENGINE)
                ) add("Endpoint is not configured.")
                if (policy.requireStructuredOutput && !endpoint.supportsStructuredOutput) {
                    add("Structured output is required.")
                }
                if (policy.requireStreaming && !endpoint.supportsStreaming) add("Streaming is required.")
                if (policy.requireImageInput && !endpoint.supportsImageInput) add("Image input is required.")
                policy.maxEstimatedCostMicros?.let { max ->
                    val cost = endpoint.estimatedCostMicrosPerRequest
                    if (cost == null || cost > max) add("Cost is unknown or exceeds the configured limit.")
                }
                policy.maxEstimatedLatencyMillis?.let { max ->
                    val latency = endpoint.estimatedLatencyMillis
                    if (latency == null || latency > max) add("Latency is unknown or exceeds the configured limit.")
                }
            }
            if (reasons.isNotEmpty()) rejected += "${endpoint.providerId}/${endpoint.modelId}: ${reasons.joinToString()}"
            reasons.isEmpty()
        }

        val selected = eligible.minWithOrNull(
            compareBy<ModelEndpoint> { it.estimatedCostMicrosPerRequest ?: Long.MAX_VALUE }
                .thenBy { it.estimatedLatencyMillis ?: Long.MAX_VALUE }
                .thenBy { it.providerId }
                .thenBy { it.modelId },
        )
        return selected?.let(RouteDecision::Selected)
            ?: RouteDecision.Unavailable(capability, rejected.ifEmpty { listOf("No endpoint satisfies the routing policy.") })
    }
}
