package ai.reality.agent.domain.memory

object MemoryInput {
    private val secretPatterns = listOf(
        Regex("(?i)\\b(?:api[_ -]?key|password|passwd|secret|access[_ -]?token|refresh[_ -]?token)\\s*[:=]\\s*\\S+"),
        Regex("\\bsk-[A-Za-z0-9_-]{16,}\\b"),
        Regex("\\bgh[pousr]_[A-Za-z0-9]{20,}\\b"),
        Regex("\\bAKIA[0-9A-Z]{16}\\b"),
        Regex("(?i)\\bbearer\\s+[A-Za-z0-9._~+/-]{20,}"),
        Regex("\\beyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\b"),
        Regex("-----BEGIN [A-Z ]*PRIVATE KEY-----"),
    )

    fun validate(input: String): String {
        val content = input.trim()
        require(content.isNotEmpty()) { "Memory cannot be empty." }
        require(content.length <= MAX_LENGTH) { "Memory must be $MAX_LENGTH characters or fewer." }
        require(secretPatterns.none { it.containsMatchIn(content) }) {
            "This looks like a credential or secret. It was not saved."
        }
        return content
    }

    private const val MAX_LENGTH = 2_000
}
