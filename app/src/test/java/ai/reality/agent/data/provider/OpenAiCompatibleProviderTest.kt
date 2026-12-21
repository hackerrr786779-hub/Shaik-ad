package ai.reality.agent.data.provider

import ai.reality.agent.domain.chat.AiProviderException
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.AiResponseFormat
import ai.reality.agent.domain.chat.AiTurn
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class OpenAiCompatibleProviderTest {
    @Test
    fun requiresHttpsForRemoteEndpointAndDoesNotAcceptMissingKey() {
        assertFailsWithSync<AiProviderException> {
            ProviderConfigValidation.validate(OpenAiConfig("http://api.example.com/chat", "model", "secret"))
        }
        assertFailsWithSync<AiProviderException> {
            ProviderConfigValidation.validate(OpenAiConfig("https://api.example.com/chat", "model", ""))
        }
    }

    @Test
    fun neverIncludesApiKeyInConfigurationString() {
        val config = OpenAiConfig("https://example.com/chat", "model", "unique-secret-value")
        assertTrue(config.toString().contains("[REDACTED]"))
        assertTrue(!config.toString().contains("unique-secret-value"))
    }

    @Test
    fun permitsLocalHttpAndNormalizesConfig() {
        val config = ProviderConfigValidation.validate(
            OpenAiConfig("http://localhost:8080/v1/chat/completions/", " model ", ""),
        )
        assertEquals("http://localhost:8080/v1/chat/completions", config.endpoint)
        assertEquals("model", config.model)
    }

    @Test
    fun reportsNetworkFailureWithoutExposingTransportDetails() = runTest {
        val provider = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "secret-value"),
            AiHttpTransport { _, _, _ -> throw IllegalStateException("secret-value transport debug") },
        )
        val error = assertFailsWithSuspend<AiProviderException> {
            provider.replyTo(AiRequest(listOf(AiTurn("user", "hello"))))
        }
        assertTrue(error.message.orEmpty().contains("network"))
        assertTrue(!error.message.orEmpty().contains("secret-value"))
    }

    @Test
    fun sendsEscapedRequestAndParsesAssistantContent() = runTest {
        var capturedKey: String? = null
        var capturedBody: String? = null
        val provider = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/v1/chat/completions", "model", "test-only"),
            AiHttpTransport { _, key, body ->
                capturedKey = key
                capturedBody = body
                HttpResult(200, """{"choices":[{"message":{"content":"Hello \"there\""}}]}""")
            },
        )

        assertEquals(
            "Hello \"there\"",
            provider.replyTo(AiRequest(listOf(AiTurn("user", "line 1\nline 2")))),
        )
        assertEquals("test-only", capturedKey)
        assertTrue(capturedBody.orEmpty().contains("line 1\\nline 2"))
    }

    @Test
    fun requestsJsonObjectResponseWhenCallerUsesStructuredTools() = runTest {
        var capturedBody = ""
        val provider = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "test-only"),
            AiHttpTransport { _, _, body ->
                capturedBody = body
                HttpResult(200, """{"choices":[{"message":{"content":"{}"}}]}""")
            },
        )

        provider.replyTo(
            AiRequest(
                listOf(AiTurn("user", "Return a JSON object")),
                responseFormat = AiResponseFormat.JSON_OBJECT,
            ),
        )

        assertTrue(capturedBody.contains(""""response_format":{"type":"json_object"}"""))
    }

    @Test
    fun mapsUnauthorizedAndMalformedResponsesToSafeErrors() = runTest {
        val unauthorized = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "private-test-value"),
            AiHttpTransport { _, _, _ -> HttpResult(401, "sensitive server details") },
        )
        val authError = assertFailsWithSuspend<AiProviderException> {
            unauthorized.replyTo(AiRequest(listOf(AiTurn("user", "hello"))))
        }
        assertTrue(authError.message.orEmpty().contains("API key"))
        assertTrue(!authError.message.orEmpty().contains("sensitive"))

        val malformed = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "test-only"),
            AiHttpTransport { _, _, _ -> HttpResult(200, """{"not_choices":[]}""") },
        )
        assertEquals(
            "The provider returned an invalid response.",
            assertFailsWithSuspend<AiProviderException> {
                malformed.replyTo(AiRequest(listOf(AiTurn("user", "hello"))))
            }.message,
        )
    }

    @Test
    fun rejectsMalformedJsonNumbersInProviderResponse() = runTest {
        val provider = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "test-only"),
            AiHttpTransport { _, _, _ ->
                HttpResult(
                    200,
                    """{"choices":[{"message":{"content":"looks fine"}}],"usage":{"total_tokens":01}}""",
                )
            },
        )

        assertEquals(
            "The provider returned an invalid response.",
            assertFailsWithSuspend<AiProviderException> {
                provider.replyTo(AiRequest(listOf(AiTurn("user", "hello"))))
            }.message,
        )
    }

    @Test
    fun reportsRateLimitsWithoutLeakingProviderResponseBody() = runTest {
        val provider = OpenAiCompatibleProvider(
            OpenAiConfig("https://example.com/chat", "model", "secret-value"),
            AiHttpTransport { _, _, _ -> HttpResult(429, "private provider quota payload") },
        )

        val error = assertFailsWithSuspend<AiProviderException> {
            provider.replyTo(AiRequest(listOf(AiTurn("user", "hello"))))
        }

        assertTrue(error.message.orEmpty().contains("rate limit"))
        assertTrue(!error.message.orEmpty().contains("private provider quota payload"))
        assertTrue(!error.message.orEmpty().contains("secret-value"))
    }

    private inline fun <reified T : Throwable> assertFailsWithSync(block: () -> Unit): T {
        try {
            block()
        } catch (throwable: Throwable) {
            if (throwable is T) return throwable
            throw throwable
        }
        fail("Expected ${T::class.java.simpleName}")
        throw AssertionError("unreachable")
    }

    private suspend inline fun <reified T : Throwable> assertFailsWithSuspend(
        crossinline block: suspend () -> Unit,
    ): T {
        try {
            block()
        } catch (throwable: Throwable) {
            if (throwable is T) return throwable
            throw throwable
        }
        fail("Expected ${T::class.java.simpleName}")
        throw AssertionError("unreachable")
    }
}
