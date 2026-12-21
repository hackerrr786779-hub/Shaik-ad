package ai.reality.agent.domain.chat

class LocalDevelopmentProvider : AiProvider {
    override suspend fun replyTo(request: AiRequest): String =
        "Local development response: I received your message. No AI model is connected yet."
}
