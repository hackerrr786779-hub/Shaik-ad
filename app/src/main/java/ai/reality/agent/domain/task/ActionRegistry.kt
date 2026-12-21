package ai.reality.agent.domain.task

import ai.reality.agent.domain.model.ActionKind
import ai.reality.agent.domain.model.PreparedAction
import ai.reality.agent.domain.model.TaskRequest
import java.net.URI

interface ActionRegistry {
    fun validate(request: TaskRequest): PreparedAction
}

class SafeActionRegistry(
    private val nowMillis: () -> Long = System::currentTimeMillis,
) : ActionRegistry {
    override fun validate(request: TaskRequest): PreparedAction {
        require(request.id.matches(Regex("[A-Za-z0-9_-]{1,80}"))) { "Invalid task identifier." }
        return when (request.kind) {
            ActionKind.OPEN_APP -> {
                val packageName = required(request, "packageName")
                require(packageName.length <= MAX_PACKAGE_LENGTH) { "Application package name is too long." }
                require(packageName.matches(Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+"))) {
                    "Enter a valid installed application package name."
                }
                PreparedAction(request.kind, mapOf("packageName" to packageName), requiresConfirmation = false)
            }
            ActionKind.OPEN_WEBSITE -> {
                val rawUrl = required(request, "url")
                require(rawUrl.length <= MAX_URL_LENGTH) { "Website URL is too long." }
                val uri = runCatching { URI(rawUrl) }.getOrNull()
                    ?: throw IllegalArgumentException("Enter a valid website URL.")
                val scheme = uri.scheme?.lowercase()
                    ?: throw IllegalArgumentException("Website URL must begin with HTTP or HTTPS.")
                require(scheme == "https" || scheme == "http") {
                    "Only HTTP and HTTPS websites can be opened."
                }
                require(!uri.host.isNullOrBlank() && uri.userInfo == null) {
                    "Website URL must have a host and must not contain embedded credentials."
                }
                PreparedAction(
                    request.kind,
                    mapOf("url" to uri.toASCIIString()),
                    requiresConfirmation = false,
                )
            }
            ActionKind.CREATE_REMINDER -> {
                val title = required(request, "title")
                require(title.length <= 120) { "Reminder title must be 120 characters or fewer." }
                val at = required(request, "atEpochMillis").toLongOrNull()
                    ?: throw IllegalArgumentException("Enter a valid reminder time.")
                require(at >= nowMillis() + MIN_REMINDER_DELAY_MS) {
                    "Choose a reminder time at least one minute in the future."
                }
                require(at <= nowMillis() + MAX_REMINDER_DELAY_MS) {
                    "Reminder time must be within the next year."
                }
                PreparedAction(
                    request.kind,
                    mapOf("title" to title, "atEpochMillis" to at.toString()),
                    requiresConfirmation = true,
                )
            }
        }
    }

    private fun required(request: TaskRequest, key: String): String =
        request.parameters[key]?.trim()?.takeIf(String::isNotEmpty)
            ?: throw IllegalArgumentException("Missing action parameter: $key.")

    private companion object {
        const val MIN_REMINDER_DELAY_MS = 60_000L
        const val MAX_REMINDER_DELAY_MS = 365L * 24 * 60 * 60 * 1000
        const val MAX_URL_LENGTH = 2_048
        const val MAX_PACKAGE_LENGTH = 255
    }
}
