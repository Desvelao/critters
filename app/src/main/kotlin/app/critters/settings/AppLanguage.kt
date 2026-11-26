package app.critters.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Per-app language. "" means follow the system language, which Android already resolves to the closest
 * language the app has and falls back to English (the default resources) when it has none.
 *
 * On Android 13+ the system stores the choice (and shows it in the system's per-app language settings).
 * Before that the choice lives in a small preferences file and is applied in `attachBaseContext`,
 * because it has to be known synchronously, before any screen is drawn.
 */
object AppLanguage {
    const val SYSTEM = ""

    /** Language tags the app is translated into; keep in step with `res/xml/locales_config.xml`. */
    val supported = listOf("en", "es")

    private const val PREFS = "language"
    private const val KEY = "tag"

    fun current(context: Context): String {
        val tag = if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) SYSTEM else locales[0].language
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, SYSTEM) ?: SYSTEM
        }
        return if (tag in supported) tag else SYSTEM
    }

    /** Saves the choice. Android 13+ recreates the activity itself; older versions need [recreateIfNeeded]. */
    fun set(context: Context, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == SYSTEM) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
        }
    }

    fun recreateIfNeeded(context: Context) {
        if (Build.VERSION.SDK_INT >= 33) return
        var c = context
        while (c is ContextWrapper) {
            if (c is Activity) { c.recreate(); return }
            c = c.baseContext
        }
    }

    /** For `attachBaseContext` of the application and the activity. A no-op on Android 13+ and for "system". */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = current(base)
        if (tag == SYSTEM) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = android.content.res.Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
