package ai.reality.agent.data.provider

import ai.reality.agent.domain.chat.AiProvider
import ai.reality.agent.domain.chat.AiProviderException
import ai.reality.agent.domain.chat.AiRequest
import ai.reality.agent.domain.chat.AiTurn
import ai.reality.agent.domain.chat.LocalDevelopmentProvider
import ai.reality.agent.data.preferences.LanguagePreference
import ai.reality.agent.data.preferences.ProviderPreference
import ai.reality.agent.data.preferences.SecureApiKeyStore
import ai.reality.agent.data.preferences.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ConfigurableAiProvider(
    private val settings: SettingsRepository,
    private val apiKeyStore: SecureApiKeyStore,
    private val transport: AiHttpTransport? = null,
) : AiProvider {
    override suspend fun replyTo(request: AiRequest): String {
        val current = settings.settings.value
        if (current.provider == ProviderPreference.LOCAL) {
            return LocalDevelopmentProvider().replyTo(request)
        }
        val config = try {
            withContext(Dispatchers.IO) {
                OpenAiConfig(current.endpoint, current.model, apiKeyStore.read().orEmpty())
            }
        } catch (exception: IllegalStateException) {
            throw AiProviderException(
                exception.message ?: "Provider credentials are unavailable. Re-enter them in Settings.",
            )
        }
        val languageInstruction = when (current.language) {
            LanguagePreference.ENGLISH -> "Prefer English when the user has not indicated another language."
            LanguagePreference.HINDI -> "Prefer Hindi when the user has not indicated another language."
            LanguagePreference.HINGLISH -> "Prefer natural Hinglish when the user has not indicated another language."
        }
        val requestWithLanguage = request.copy(
            turns = listOf(AiTurn("system", languageInstruction)) + request.turns,
        )
        val provider = if (transport == null) OpenAiCompatibleProvider(config)
        else OpenAiCompatibleProvider(config, transport)
        return provider.replyTo(requestWithLanguage)
    }
}
