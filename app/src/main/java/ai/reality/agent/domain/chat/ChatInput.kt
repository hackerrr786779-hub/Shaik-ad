package ai.reality.agent.domain.chat

object ChatInput {
    fun normalizedOrNull(input: String): String? = input.trim().takeIf(String::isNotEmpty)
}
