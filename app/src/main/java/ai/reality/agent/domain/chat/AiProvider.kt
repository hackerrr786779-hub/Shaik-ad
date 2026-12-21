package ai.reality.agent.domain.chat

data class AiTurn(val role: String, val content: String)

data class AiRequest(val turns: List<AiTurn>)

interface AiProvider {
    suspend fun replyTo(request: AiRequest): String
}

class AiProviderException(message: String, cause: Throwable? = null) : Exception(message, cause)
