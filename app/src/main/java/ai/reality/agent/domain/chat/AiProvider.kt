package ai.reality.agent.domain.chat

data class AiTurn(val role: String, val content: String)

enum class AiResponseFormat {
    JSON_OBJECT,
}

data class AiRequest(
    val turns: List<AiTurn>,
    val responseFormat: AiResponseFormat? = null,
)

fun interface AiProvider {
    suspend fun replyTo(request: AiRequest): String
}

class AiProviderException(message: String, cause: Throwable? = null) : Exception(message, cause)
