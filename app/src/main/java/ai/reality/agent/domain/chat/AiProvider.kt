package ai.reality.agent.domain.chat

interface AiProvider {
    suspend fun replyTo(message: String): String
}
