package ai.reality.agent.domain.chat

object ChatInput {
    const val MAX_MESSAGE_LENGTH = 20_000

    fun normalizedOrNull(input: String): String? =
        input.trim().takeIf { it.isNotEmpty() && it.length <= MAX_MESSAGE_LENGTH }
}
