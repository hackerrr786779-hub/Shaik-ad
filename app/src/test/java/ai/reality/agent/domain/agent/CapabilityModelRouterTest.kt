package ai.reality.agent.domain.agent

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CapabilityModelRouterTest {
    private val router = CapabilityModelRouter()

    @Test
    fun selectsCheapestEligibleEndpointThenLowestLatency() {
        val endpoints = listOf(
            ModelEndpoint(
                providerId = "provider-b",
                modelId = "model-fast",
                transport = ProviderTransport.OPENAI_COMPATIBLE_CHAT,
                capabilities = setOf(AgentCapability.CODE_GENERATION),
                configured = true,
                supportsStructuredOutput = true,
                estimatedCostMicrosPerRequest = 30,
                estimatedLatencyMillis = 100,
            ),
            ModelEndpoint(
                providerId = "provider-a",
                modelId = "model-cheap",
                transport = ProviderTransport.OPENAI_COMPATIBLE_CHAT,
                capabilities = setOf(AgentCapability.CODE_GENERATION),
                configured = true,
                supportsStructuredOutput = true,
                estimatedCostMicrosPerRequest = 10,
                estimatedLatencyMillis = 500,
            ),
        )

        val result = router.route(
            AgentCapability.CODE_GENERATION,
            endpoints,
            RoutingPolicy(requireStructuredOutput = true),
        )

        assertTrue(result is RouteDecision.Selected)
        assertEquals("model-cheap", (result as RouteDecision.Selected).endpoint.modelId)
    }

    @Test
    fun rejectsEndpointMissingRequiredCapability() {
        val endpoint = ModelEndpoint(
            providerId = "provider",
            modelId = "text-only",
            transport = ProviderTransport.OPENAI_COMPATIBLE_CHAT,
            capabilities = setOf(AgentCapability.CHAT),
            configured = true,
        )

        val result = router.route(AgentCapability.IMAGE_GENERATION, listOf(endpoint))

        assertTrue(result is RouteDecision.Unavailable)
        assertEquals(AgentCapability.IMAGE_GENERATION, (result as RouteDecision.Unavailable).capability)
    }

    @Test
    fun doesNotTreatUnknownCostAsFreeWhenBudgetIsSet() {
        val endpoint = ModelEndpoint(
            providerId = "provider",
            modelId = "unknown-price",
            transport = ProviderTransport.OPENAI_COMPATIBLE_CHAT,
            capabilities = setOf(AgentCapability.CHAT),
            configured = true,
        )

        val result = router.route(
            AgentCapability.CHAT,
            listOf(endpoint),
            RoutingPolicy(maxEstimatedCostMicros = 0),
        )

        assertTrue(result is RouteDecision.Unavailable)
    }

    @Test
    fun allowsExplicitLocalDevelopmentEndpointWithoutRemoteConfiguration() {
        val endpoint = ModelEndpoint(
            providerId = "device",
            modelId = "local-dev",
            transport = ProviderTransport.LOCAL_ENGINE,
            capabilities = setOf(AgentCapability.CHAT),
        )

        val result = router.route(AgentCapability.CHAT, listOf(endpoint))

        assertTrue(result is RouteDecision.Selected)
    }
}
