package ai.reality.agent.data.preferences

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemePreference {
    SYSTEM,
    DARK,
    LIGHT,
}

enum class LanguagePreference(val label: String) {
    ENGLISH("English"),
    HINDI("हिन्दी"),
    HINGLISH("Hinglish"),
}

enum class ProviderPreference {
    LOCAL,
    OPENAI_COMPATIBLE,
}

data class AppSettings(
    val theme: ThemePreference,
    val language: LanguagePreference,
    val provider: ProviderPreference,
    val endpoint: String,
    val model: String,
    val voiceInputEnabled: Boolean,
    val voiceOutputEnabled: Boolean,
    val voiceLanguageTag: String,
)

class SettingsRepository(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setTheme(theme: ThemePreference) {
        preferences.edit().putString(KEY_THEME, theme.name).apply()
        _settings.value = _settings.value.copy(theme = theme)
    }

    fun setLanguage(language: LanguagePreference) {
        preferences.edit().putString(KEY_LANGUAGE, language.name).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setProvider(provider: ProviderPreference) {
        preferences.edit().putString(KEY_PROVIDER, provider.name).apply()
        _settings.value = _settings.value.copy(provider = provider)
    }

    fun setEndpoint(endpoint: String) {
        preferences.edit().putString(KEY_ENDPOINT, endpoint.trim()).apply()
        _settings.value = _settings.value.copy(endpoint = endpoint.trim())
    }

    fun setModel(model: String) {
        preferences.edit().putString(KEY_MODEL, model.trim()).apply()
        _settings.value = _settings.value.copy(model = model.trim())
    }

    fun setVoiceInputEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_VOICE_INPUT, enabled).apply()
        _settings.value = _settings.value.copy(voiceInputEnabled = enabled)
    }

    fun setVoiceOutputEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_VOICE_OUTPUT, enabled).apply()
        _settings.value = _settings.value.copy(voiceOutputEnabled = enabled)
    }

    fun setVoiceLanguageTag(languageTag: String) {
        val normalized = languageTag.trim().ifEmpty { "en-IN" }
        preferences.edit().putString(KEY_VOICE_LANGUAGE, normalized).apply()
        _settings.value = _settings.value.copy(voiceLanguageTag = normalized)
    }

    private fun readSettings() = AppSettings(
        theme = preferences.getString(KEY_THEME, null)
            ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
            ?: ThemePreference.DARK,
        language = preferences.getString(KEY_LANGUAGE, null)
            ?.let { runCatching { LanguagePreference.valueOf(it) }.getOrNull() }
            ?: LanguagePreference.ENGLISH,
        provider = preferences.getString(KEY_PROVIDER, null)
            ?.let { runCatching { ProviderPreference.valueOf(it) }.getOrNull() }
            ?: ProviderPreference.LOCAL,
        endpoint = preferences.getString(KEY_ENDPOINT, DEFAULT_ENDPOINT) ?: DEFAULT_ENDPOINT,
        model = preferences.getString(KEY_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL,
        voiceInputEnabled = preferences.getBoolean(KEY_VOICE_INPUT, true),
        voiceOutputEnabled = preferences.getBoolean(KEY_VOICE_OUTPUT, false),
        voiceLanguageTag = preferences.getString(KEY_VOICE_LANGUAGE, "en-IN") ?: "en-IN",
    )

    private companion object {
        const val PREFERENCES_NAME = "reality_settings"
        const val KEY_THEME = "theme"
        const val KEY_LANGUAGE = "language"
        const val KEY_PROVIDER = "provider"
        const val KEY_ENDPOINT = "endpoint"
        const val KEY_MODEL = "model"
        const val KEY_VOICE_INPUT = "voice_input"
        const val KEY_VOICE_OUTPUT = "voice_output"
        const val KEY_VOICE_LANGUAGE = "voice_language"
        const val DEFAULT_ENDPOINT = "https://api.openai.com/v1/chat/completions"
        const val DEFAULT_MODEL = "gpt-4o-mini"
    }
}
