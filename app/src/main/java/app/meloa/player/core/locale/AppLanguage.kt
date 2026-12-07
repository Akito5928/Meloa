package app.meloa.player.core.locale

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

enum class LanguageMode(val tag: String?) {
    SYSTEM(null),
    JAPANESE("ja"),
    ENGLISH("en"),
}

/**
 * In-app language selection. The mode is kept in SharedPreferences (not DataStore) because it must be
 * read synchronously in attachBaseContext, before any UI exists.
 * "System default" simply leaves the context untouched, so Android's per-app language setting still works.
 */
object AppLanguage {
    private const val PREFS = "meloa_language"
    private const val KEY = "mode"

    fun load(context: Context): LanguageMode {
        val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        return LanguageMode.entries.firstOrNull { it.name == name } ?: LanguageMode.SYSTEM
    }

    fun save(context: Context, mode: LanguageMode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, mode.name).apply()
    }

    /** Returns a context whose resources use the selected language. */
    fun wrap(base: Context): Context {
        val tag = load(base).tag ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }
}
