package studio.latanvillegas.openradio.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    SPANISH("es"),
    ENGLISH("en"),
    PORTUGUESE("pt"),
    FRENCH("fr"),
    ITALIAN("it");

    companion object {
        fun fromTag(tag: String?): AppLanguage = when (tag?.let { Locale.forLanguageTag(it).language }) {
            "es" -> SPANISH
            "en" -> ENGLISH
            "pt" -> PORTUGUESE
            "fr" -> FRENCH
            "it" -> ITALIAN
            else -> SYSTEM
        }
    }
}

/** Android 13+ owns the locale; older Android uses a private, synchronous-readable preference. */
object AppLanguagePreferences {
    private const val FILE = "app_language"
    private const val KEY = "language_tag"

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun current(context: Context): AppLanguage {
        if (Build.VERSION.SDK_INT >= 33) {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            return AppLanguage.fromTag(locales?.get(0)?.toLanguageTag())
        }
        return AppLanguage.fromTag(preferences(context).getString(KEY, null))
    }

    /** Returns true only when an older Android activity needs manual recreation. */
    fun set(context: Context, language: AppLanguage): Boolean {
        LanguagePacks.deactivate(context)
        if (current(context) == language) return false
        if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales =
                LocaleList.forLanguageTags(language.tag)
            return false
        }
        preferences(context).edit().putString(KEY, language.tag).apply()
        return true
    }

    fun migrateLegacySelection(context: Context) {
        if (Build.VERSION.SDK_INT >= 33) {
            val prefs = preferences(context)
            if (!prefs.contains(KEY)) return
            val previous = AppLanguage.fromTag(prefs.getString(KEY, null))
            prefs.edit().remove(KEY).apply()
            val manager = context.getSystemService(LocaleManager::class.java) ?: return
            if (manager.applicationLocales.isEmpty && previous != AppLanguage.SYSTEM) {
                manager.applicationLocales = LocaleList.forLanguageTags(previous.tag)
            }
        }
    }

    fun localizedContext(context: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return context
        val language = current(context)
        if (language == AppLanguage.SYSTEM) return context
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags(language.tag))
        configuration.setLayoutDirection(Locale.forLanguageTag(language.tag))
        return context.createConfigurationContext(configuration)
    }
}
