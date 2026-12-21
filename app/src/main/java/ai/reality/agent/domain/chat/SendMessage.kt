package ai.reality.agent.domain.chat

class SendMessage(
    private val repository: ChatRepository,
    private val provider: AiProvider,
) {
    suspend operator fun invoke(conversationId: Long, input: String): Boolean {
        val message = ChatInput.normalizedOrNull(input) ?: return false
        repository.addMessage(conversationId, isUser = true, content = message)
        val response = provider.replyTo(message).trim()
        if (response.isEmpty()) {
            throw IllegalStateException("The configured AI provider returned an empty response.")
        }
        repository.addMessage(conversationId, isUser = false, content = response)
        return true
    }
}
