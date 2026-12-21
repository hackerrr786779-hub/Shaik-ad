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

data class AppSettings(
    val theme: ThemePreference,
    val language: LanguagePreference,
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

    private fun readSettings() = AppSettings(
        theme = preferences.getString(KEY_THEME, null)
            ?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
            ?: ThemePreference.DARK,
        language = preferences.getString(KEY_LANGUAGE, null)
            ?.let { runCatching { LanguagePreference.valueOf(it) }.getOrNull() }
            ?: LanguagePreference.ENGLISH,
    )

    private companion object {
        const val PREFERENCES_NAME = "reality_settings"
        const val KEY_THEME = "theme"
        const val KEY_LANGUAGE = "language"
    }
}
